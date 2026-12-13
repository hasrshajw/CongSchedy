package com.harsha.schedy.ui.meetings

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import com.harsha.schedy.services.MeetingTimeUpReceiver
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Meeting timer + chairman mode, shared by the Midweek screen and the floating bubble.
 *
 * Process-wide (an object, not a ViewModel) so the timer keeps going while the chairman
 * switches to JW Library, and the bubble can read it directly without broadcasts.
 * Time is measured from [SystemClock.elapsedRealtime], so it stays exact even if ticks are late.
 *
 *  • Part timer  ([State.durationMinutes] != null): counts DOWN, then counts UP in red as overtime.
 *  • Free timer  ([State.durationMinutes] == null): counts up.
 */
object MeetingTimer {

    data class State(
        val chairmanMode: Boolean = false,
        val label: String = "",
        val durationMinutes: Int? = null,
        val running: Boolean = false,
        val elapsedSeconds: Int = 0,
        /** The meeting page this chairman session belongs to (a PageActivity page name), so the top pill can reopen it. */
        val page: String = "",
        val epochDay: Long = 0L,
    ) {
        /** A part (or the free timer) has been picked. */
        val active: Boolean get() = label.isNotBlank()
        val isCountdown: Boolean get() = durationMinutes != null
        val totalSeconds: Int get() = (durationMinutes ?: 0) * 60
        val isOverrun: Boolean get() = isCountdown && elapsedSeconds > totalSeconds
        val isFree: Boolean get() = active && !isCountdown

        /** Remaining time for a part, overtime once it's past, elapsed time for the free timer. */
        val displaySeconds: Int get() = if (isCountdown) abs(totalSeconds - elapsedSeconds) else elapsedSeconds
        val displayTime: String get() = "%02d:%02d".format(displaySeconds / 60, displaySeconds % 60)

        /** 0..1 progress through the part (0 for the free timer). */
        val progress: Float
            get() = if (isCountdown && totalSeconds > 0) (elapsedSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f) else 0f
    }

    const val FREE_LABEL = "Free Timer"

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var startedAt = 0L      // elapsedRealtime when the current run started
    private var bankedMillis = 0L   // time from earlier runs (before pauses)

    private var appContext: Context? = null
    private var timeUpAlerted = false   // vibrate once per part when it reaches zero

    private fun now() = SystemClock.elapsedRealtime()

    /** Gives the timer a context so it can vibrate at zero, even with the screen off. */
    fun attach(context: Context) {
        appContext = context.applicationContext
        restoreIfNeeded()
    }

    // ── Persistence: survive the process being killed while the screen is locked ──
    // Wall-clock time is stored (elapsedRealtime resets on reboot), and the timer is rebuilt from it.

    private var restored = false
    private fun prefs() = appContext?.getSharedPreferences("meeting_timer", Context.MODE_PRIVATE)

    private fun persist() {
        val st = _state.value
        prefs()?.edit()
            ?.putBoolean("chairman", st.chairmanMode)
            ?.putString("label", st.label)
            ?.putInt("minutes", st.durationMinutes ?: -1)
            ?.putBoolean("running", st.running)
            ?.putLong("banked", if (st.running) bankedMillis else st.elapsedSeconds * 1000L)
            ?.putLong("wallStart", System.currentTimeMillis())
            ?.putBoolean("alerted", timeUpAlerted)
            ?.putString("page", st.page)
            ?.putLong("epochDay", st.epochDay)
            ?.apply()
    }

    private fun restoreIfNeeded() {
        if (restored) return
        restored = true
        val p = prefs() ?: return
        if (_state.value.active || _state.value.chairmanMode) return     // already running in this process
        val label = p.getString("label", "") ?: ""
        val chairman = p.getBoolean("chairman", false)
        if (!chairman && label.isBlank()) return
        val running = p.getBoolean("running", false)
        val minutes = p.getInt("minutes", -1).takeIf { it >= 0 }
        var elapsed = p.getLong("banked", 0L)
        if (running) elapsed += (System.currentTimeMillis() - p.getLong("wallStart", 0L)).coerceAtLeast(0L)
        if (elapsed > 6 * 60 * 60 * 1000L) { p.edit().clear().apply(); return }   // stale: drop it

        val savedBanked = p.getLong("banked", 0L)
        bankedMillis = if (running) savedBanked else elapsed
        startedAt = now() - (elapsed - bankedMillis)
        // Don't buzz late after a restore, but an alarm firing right at zero still must.
        timeUpAlerted = p.getBoolean("alerted", false) ||
            (minutes != null && elapsed >= minutes * 60_000L + 5_000L)
        _state.update {
            it.copy(chairmanMode = chairman, label = label, durationMinutes = minutes,
                running = running, elapsedSeconds = (elapsed / 1000).toInt(),
                page = p.getString("page", "") ?: "", epochDay = p.getLong("epochDay", 0L))
        }
        if (running) tick()
    }

    private fun alarmIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 7001, Intent(ctx, MeetingTimeUpReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * Phones in Doze (screen locked for a while) pause our coroutine, so the zero moment is also
     * handed to the system alarm clock, which wakes the device exactly on time.
     */
    private fun scheduleTimeUpAlarm(remainingMillis: Long) {
        val ctx = appContext ?: return
        if (remainingMillis <= 0) return
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val show = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
                PendingIntent.getActivity(ctx, 7002, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            } ?: alarmIntent(ctx)
            am.setAlarmClock(
                AlarmManager.AlarmClockInfo(System.currentTimeMillis() + remainingMillis, show),
                alarmIntent(ctx),
            )
        } catch (_: Exception) { }
    }

    private fun cancelTimeUpAlarm() {
        val ctx = appContext ?: return
        try { (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmIntent(ctx)) } catch (_: Exception) { }
    }

    /** Called by [MeetingTimeUpReceiver] when the alarm fires. */
    fun onTimeUpAlarm(context: Context) {
        appContext = context.applicationContext
        attach(context)
        if (!timeUpAlerted) { timeUpAlerted = true; persist(); vibrateTimeUp() }
    }

    /** Strong, long pattern at max amplitude: buzz-buzz-long. */
    private fun vibrateTimeUp() {
        val ctx = appContext ?: return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION") ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val timings = longArrayOf(0, 700, 150, 700, 150, 1100)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amps = intArrayOf(0, 255, 0, 255, 0, 255)
                val effect = VibrationEffect.createWaveform(timings, amps, -1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                }
            } else {
                @Suppress("DEPRECATION") vibrator.vibrate(timings, -1)
            }
        } catch (_: Exception) { }
    }

    fun setChairmanMode(on: Boolean) {
        if (!on) reset()
        _state.update { it.copy(chairmanMode = on) }
        persist()
    }

    /** Remembers which meeting page the running chairman session belongs to. */
    fun bindMeeting(page: String, epochDay: Long) {
        val st = _state.value
        if (st.page == page && st.epochDay == epochDay) return
        _state.update { it.copy(page = page, epochDay = epochDay) }
        persist()
    }

    /** Starts a fresh timer for a part ([minutes]) or the free timer (null). */
    fun start(label: String, minutes: Int?) {
        tickJob?.cancel()
        bankedMillis = 0L
        timeUpAlerted = false
        cancelTimeUpAlarm()
        startedAt = now()
        if (minutes != null) scheduleTimeUpAlarm(minutes * 60_000L)
        _state.update { it.copy(label = label, durationMinutes = minutes, running = true, elapsedSeconds = 0) }
        persist()
        tick()
    }

    fun pause() {
        if (!_state.value.running) return
        tickJob?.cancel()
        cancelTimeUpAlarm()
        bankedMillis += now() - startedAt
        _state.update { it.copy(running = false, elapsedSeconds = (bankedMillis / 1000).toInt()) }
        persist()
    }

    fun resume() {
        val s = _state.value
        if (s.running || !s.active) return
        startedAt = now()
        if (s.isCountdown) scheduleTimeUpAlarm(s.totalSeconds * 1000L - bankedMillis)
        _state.update { it.copy(running = true) }
        persist()
        tick()
    }

    /** Play/pause button: resumes, pauses, or starts the free timer when nothing is picked. */
    fun playPause() {
        val s = _state.value
        when {
            !s.active -> start(FREE_LABEL, null)
            s.running -> pause()
            else -> resume()
        }
    }

    fun reset() {
        tickJob?.cancel()
        bankedMillis = 0L
        timeUpAlerted = false
        cancelTimeUpAlarm()
        _state.update { it.copy(label = "", durationMinutes = null, running = false, elapsedSeconds = 0) }
        persist()
    }

    /** Leaving the meeting screen: timer off and chairman mode off. */
    fun stopAll() {
        reset()
        _state.update { it.copy(chairmanMode = false, page = "", epochDay = 0L) }
        persist()
    }

    private fun tick() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val ms = bankedMillis + (now() - startedAt)
                _state.update { it.copy(elapsedSeconds = (ms / 1000).toInt()) }
                val st = _state.value
                if (st.isCountdown && !timeUpAlerted && st.elapsedSeconds >= st.totalSeconds) {
                    timeUpAlerted = true
                    persist()
                    vibrateTimeUp()
                }
                delay(1000 - ms % 1000) // wake right on the next whole second
            }
        }
    }
}
