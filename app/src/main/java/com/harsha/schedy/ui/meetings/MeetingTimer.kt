package com.harsha.schedy.ui.meetings

import android.os.SystemClock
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

    private fun now() = SystemClock.elapsedRealtime()

    fun setChairmanMode(on: Boolean) {
        if (!on) reset()
        _state.update { it.copy(chairmanMode = on) }
    }

    /** Starts a fresh timer for a part ([minutes]) or the free timer (null). */
    fun start(label: String, minutes: Int?) {
        tickJob?.cancel()
        bankedMillis = 0L
        startedAt = now()
        _state.update { it.copy(label = label, durationMinutes = minutes, running = true, elapsedSeconds = 0) }
        tick()
    }

    fun pause() {
        if (!_state.value.running) return
        tickJob?.cancel()
        bankedMillis += now() - startedAt
        _state.update { it.copy(running = false, elapsedSeconds = (bankedMillis / 1000).toInt()) }
    }

    fun resume() {
        val s = _state.value
        if (s.running || !s.active) return
        startedAt = now()
        _state.update { it.copy(running = true) }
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
        _state.update { it.copy(label = "", durationMinutes = null, running = false, elapsedSeconds = 0) }
    }

    /** Leaving the meeting screen: timer off and chairman mode off. */
    fun stopAll() {
        reset()
        _state.update { it.copy(chairmanMode = false) }
    }

    private fun tick() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val ms = bankedMillis + (now() - startedAt)
                _state.update { it.copy(elapsedSeconds = (ms / 1000).toInt()) }
                delay(1000 - ms % 1000) // wake right on the next whole second
            }
        }
    }
}
