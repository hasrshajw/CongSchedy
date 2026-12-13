package com.harsha.schedy.services

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import com.harsha.schedy.MainActivity
import com.harsha.schedy.Page
import com.harsha.schedy.PageActivity
import com.harsha.schedy.R
import com.harsha.schedy.ui.meetings.MeetingTimer
import com.harsha.schedy.ui.theme.DarkColorScheme
import com.harsha.schedy.ui.theme.LightColorScheme
import com.harsha.schedy.ui.theme.ThemeModeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Floating bubble shown over other apps while chairman mode is on.
 *
 *  • Idle            → round app icon only.
 *  • Timer running   → pill with the time next to the icon (red in overtime), shown over other apps
 *                      (e.g. while reading in JW Library) AND inside Schedy on every screen except
 *                      the meeting page, which has its own timer bar. It replaces the in-app timer pill.
 *  • Tap             → timer showing: open the running meeting page (not Home or another screen);
 *                      idle bubble: switch between Schedy and JW Library.
 *  • Long-press      → pause / resume the timer (haptic confirmation; also a TalkBack action, as is reset).
 *  • Drag            → move (kept on screen); glides to the nearest screen edge, the time always faces inward.
 *  • Idle            → fades to a quiet 60 % after a few seconds, wakes on touch. Stays fully visible when the
 *                      part is ending (last 2 min) or in overtime, where the outline pulses softly.
 *  • Reduced motion  → with system animations off, no pulse, glide or fade is animated.
 *
 * Reads [MeetingTimer.state] directly (same process), so no broadcasts are needed.
 * Needs the "Display over other apps" permission (checked by the caller before starting).
 */
class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: LinearLayout
    private lateinit var timerText: TextView
    private lateinit var bubbleIcon: ImageView
    private lateinit var iconContainer: FrameLayout
    private lateinit var ring: WavyRingView
    private lateinit var pillBackground: GradientDrawable
    private lateinit var wlParams: WindowManager.LayoutParams

    private val handler = Handler(Looper.getMainLooper())
    private var snapAnim: ValueAnimator? = null
    private var alphaAnim: ObjectAnimator? = null
    private var pulseAnim: ValueAnimator? = null
    private var pulseColor = Color.TRANSPARENT
    private var dimJob: Job? = null

    /** Ending / overtime: the bubble must stay fully visible, so it never dims. */
    private var urgent = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var screenWidth = 0
    private var screenHeight = 0

    /** true → pill on the right half: [ time | icon ];  false → [ icon | time ]. */
    private var isOnRightSide = true

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                createNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else 0,
            )
        } catch (e: Exception) {
            // Not allowed to start in the foreground right now (e.g. app already in the background).
            stopSelf()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        MeetingTimer.attach(this)   // restores a timer that was running if the process was recreated
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupFloatingView()

        scope.launch {
            MeetingTimer.state.collect { render(it) }
        }
        // The meeting page opening / closing, or Schedy moving to the front / back, changes whether the
        // time is shown without the timer state changing (e.g. while paused), so look again regularly.
        scope.launch {
            snapshotFlow { PageActivity.hasTimedMeeting }.collect { render(MeetingTimer.state.value) }
        }
        scope.launch {
            while (isActive) {
                delay(500)
                render(MeetingTimer.state.value)
            }
        }
        running = true
    }

    // ───────────────────────────── Visual state ─────────────────────────────

    /** The app's own Material 3 colours (light / dark, as chosen in Settings), as ARGB ints. */
    private class Palette(
        val container: Int,
        val track: Int,
        val onSurface: Int,
        val onSurfaceVariant: Int,
        val primary: Int,
        val tertiary: Int,
        val error: Int,
        val outline: Int,
        /** "Ending soon" amber, readable on the container in both themes. */
        val warning: Int,
    )

    private fun palette(): Palette {
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val c = if (ThemeModeRepository.mode.isDark(systemDark)) DarkColorScheme else LightColorScheme
        return Palette(
            container = c.surfaceContainerHigh.toArgb(),
            track = c.surfaceContainerHighest.toArgb(),
            onSurface = c.onSurface.toArgb(),
            onSurfaceVariant = c.onSurfaceVariant.toArgb(),
            primary = c.primary.toArgb(),
            tertiary = c.tertiary.toArgb(),
            error = c.error.toArgb(),
            outline = c.outline.toArgb(),
            warning = Color.parseColor(if (ThemeModeRepository.mode.isDark(systemDark)) "#FDD663" else "#9A5B00"),
        )
    }

    private var lastStatus = ""

    private fun render(s: MeetingTimer.State) {
        if (!::floatingView.isInitialized) return
        // Shown while a timer is picked (running or paused): over other apps, and inside Schedy except on the
        // meeting page itself (it has its own timer bar there).
        val show = s.chairmanMode && s.active && !(PageActivity.hasTimedMeeting && isSchedyInForeground())
        val p = palette()
        // Same state colours as the meeting page's timer bar and the in-app pill:
        // OVERTIME error · FREE tertiary · TIMING / PAUSED primary · READY outline.
        // Last two minutes of a part longer than three minutes: a calm heads-up before it runs out.
        val ending = s.isCountdown && s.running && !s.isOverrun && s.totalSeconds > 180 && s.displaySeconds <= 120
        val accent = when {
            s.isOverrun -> p.error
            ending -> p.warning
            s.isFree -> p.tertiary
            s.active -> p.primary
            else -> p.outline
        }
        pillBackground.setColor(p.container)
        if (show) {
            val status = when {
                s.isOverrun -> "OVERTIME"
                ending -> "ENDING"
                s.isFree -> if (s.running) "FREE" else "PAUSED"
                s.active -> if (s.running) "TIMING" else "PAUSED"
                else -> "READY"
            }
            // Small coloured status line over a large time (the same hierarchy as the in-app pill).
            val time = (if (s.isOverrun) "+" else "") + s.displayTime
            val text = SpannableStringBuilder().apply {
                append(status)
                setSpan(RelativeSizeSpan(0.48f), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(accent), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                append('\n')
                val start = length
                append(time)
                setSpan(
                    ForegroundColorSpan(if (s.isOverrun) p.error else if (s.running) p.onSurface else p.onSurfaceVariant),
                    start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            timerText.text = text
            if (status != lastStatus) {
                lastStatus = status
                // Only when the state changes, so a screen reader is not interrupted every second.
                floatingView.contentDescription = "Meeting timer, ${status.lowercase()}. Tap to open the meeting. Long-press to pause or resume."
                if (status == "ENDING") floatingView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            // Stays fully visible while it needs attention.
            val nowUrgent = ending || s.isOverrun
            if (nowUrgent != urgent) { urgent = nowUrgent; wake() }
            // A thin outline in the state colour, like the in-app pill; overtime breathes gently instead.
            if (s.isOverrun) {
                if (animationsEnabled()) setPulse(true, accent)
                else pillBackground.setStroke(dp(2), (accent and 0x00FFFFFF) or (0xCC shl 24))
            } else {
                setPulse(false, accent)
                pillBackground.setStroke(dp(1), (accent and 0x00FFFFFF) or 0x59000000)
            }
            // Expressive wavy ring around the logo: fills with the part's progress (full for the free timer).
            ring.update(
                progress = if (s.isFree || s.isOverrun) 1f else s.progress,
                color = accent,
                running = s.running,
                track = p.track,
            )
            if (timerText.visibility != View.VISIBLE) {
                timerText.visibility = View.VISIBLE
                setExpanded(true)
                applyLayoutOrder()
                // Gentle pop-in
                if (animationsEnabled()) {
                    floatingView.scaleX = 0.85f; floatingView.scaleY = 0.85f
                    floatingView.animate().scaleX(1f).scaleY(1f).setDuration(320)
                        .setInterpolator(OvershootInterpolator(1.6f)).start()
                }
            }
        } else if (timerText.visibility != View.GONE) {
            timerText.visibility = View.GONE
            setExpanded(false)
            setPulse(false, Color.TRANSPARENT)
            if (urgent) { urgent = false; wake() }
            floatingView.setPadding(0, 0, 0, 0)
            pillBackground.setStroke(0, Color.TRANSPARENT)
            floatingView.contentDescription = "Meeting bubble. Tap to switch between Schedy and JW Library."
            lastStatus = ""
        }
    }

    /** Expanded: logo shrinks inside a wavy progress ring. Idle: logo fills the whole circle. */
    private fun setExpanded(expanded: Boolean) {
        val container = if (expanded) dp(56) else dp(48)
        val logo = if (expanded) dp(42) else dp(48)
        iconContainer.layoutParams = LinearLayout.LayoutParams(container, container)
        bubbleIcon.layoutParams = FrameLayout.LayoutParams(logo, logo, Gravity.CENTER)
        ring.visibility = if (expanded) View.VISIBLE else View.GONE
        if (!expanded) ring.update(0f, Color.TRANSPARENT, false)
        iconContainer.requestLayout()
    }

    /** Icon always sits at the screen edge; the time faces the centre. */
    private fun applyLayoutOrder() {
        floatingView.removeAllViews()
        val lp = timerText.layoutParams as LinearLayout.LayoutParams
        if (isOnRightSide) {
            lp.marginEnd = dp(12); lp.marginStart = 0
            floatingView.addView(timerText)
            floatingView.addView(iconContainer)
            floatingView.setPadding(dp(20), dp(4), dp(4), dp(4))
        } else {
            lp.marginStart = dp(12); lp.marginEnd = 0
            floatingView.addView(iconContainer)
            floatingView.addView(timerText)
            floatingView.setPadding(dp(4), dp(4), dp(20), dp(4))
        }
    }

    // ───────────────────────────── View ─────────────────────────────

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingView() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            screenWidth = bounds.width()
            screenHeight = bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(metrics)
            screenWidth = metrics.widthPixels
            screenHeight = metrics.heightPixels
        }

        // App font (Lexend), falling back to the system bold.
        val font: Typeface = try {
            ResourcesCompat.getFont(this, R.font.lexend_bold) ?: Typeface.DEFAULT_BOLD
        } catch (e: Exception) {
            Typeface.DEFAULT_BOLD
        }

        timerText = TextView(this).apply {
            text = "00:00"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = font
            letterSpacing = 0f
            includeFontPadding = false
            setLineSpacing(0f, 0.92f)
            minWidth = dp(72)
            fontFeatureSettings = "\"tnum\" on"
            setTextColor(Color.WHITE)
            visibility = View.GONE
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).also { it.marginEnd = dp(12) }
        }

        val iconSize = dp(48)   // 48dp: Material's minimum touch target
        val containerSize = iconSize

        bubbleIcon = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        iconContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(containerSize, containerSize)
            addView(bubbleIcon, FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER))
            ring = WavyRingView(this@FloatingBubbleService).apply { visibility = View.GONE }
            addView(ring, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }

        floatingView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            pillBackground = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(100).toFloat()   // stadium
                setColor(palette().container)
            }
            background = pillBackground
            elevation = dp(6).toFloat()
            contentDescription = "Meeting bubble. Tap to switch between Schedy and JW Library."
            setPadding(0, 0, 0, 0)
            addView(timerText)
            addView(iconContainer)
        }
        setCircularIcon(iconSize)
        ViewCompat.addAccessibilityAction(floatingView, "Pause or resume timer") { _, _ ->
            MeetingTimer.playPause(); true
        }
        ViewCompat.addAccessibilityAction(floatingView, "Reset timer") { _, _ ->
            MeetingTimer.reset(); true
        }
        wake()

        // The pill's width changes when it expands/collapses, but its x position doesn't, so a
        // collapsed circle would be left floating where the pill's inner edge was. Re-snap to the
        // screen edge whenever the width changes.
        floatingView.addOnLayoutChangeListener { v, l, _, r, _, ol, _, or, _ ->
            if (r - l != or - ol && ::wlParams.isInitialized && v.isAttachedToWindow) {
                v.post { snapToEdge() }
            }
        }

        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else WindowManager.LayoutParams.TYPE_PHONE

        // Starts at the right edge, 58 % down (thumb zone); x is fixed once the pill is measured.
        wlParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenWidth
            y = (screenHeight * 0.58f).toInt()
        }
        windowManager.addView(floatingView, wlParams)

        floatingView.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or_: Int, ob: Int) {
                if (v.width > 0) {
                    wlParams.x = screenWidth - v.width
                    windowManager.updateViewLayout(floatingView, wlParams)
                    v.removeOnLayoutChangeListener(this)
                }
            }
        })

        floatingView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var isClick = false
            private var longPressed = false

            /** Long-press on a running or paused timer: pause / resume, with a firm haptic. */
            private val longPress = Runnable {
                if (isClick && timerText.visibility == View.VISIBLE && MeetingTimer.state.value.active) {
                    longPressed = true
                    floatingView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    MeetingTimer.playPause()
                }
            }

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        snapAnim?.cancel()
                        initialX = wlParams.x
                        initialY = wlParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isClick = true
                        longPressed = false
                        wake()
                        handler.postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                        floatingView.animate().scaleX(0.92f).scaleY(0.92f).setDuration(120).start()
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (abs(dx) > 10 || abs(dy) > 10) {
                            isClick = false
                            handler.removeCallbacks(longPress)
                        }
                        if (!isClick) {
                            wlParams.x = initialX + dx
                            // Keep the bubble reachable: it can't be dragged off the top or bottom.
                            wlParams.y = (initialY + dy).coerceIn(0, (screenHeight - floatingView.height).coerceAtLeast(0))
                            windowManager.updateViewLayout(floatingView, wlParams)
                        }
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        handler.removeCallbacks(longPress)
                        floatingView.animate().scaleX(1f).scaleY(1f).setDuration(220)
                            .setInterpolator(OvershootInterpolator(2f)).start()
                        wake()
                    }
                    MotionEvent.ACTION_UP -> {
                        handler.removeCallbacks(longPress)
                        floatingView.animate().scaleX(1f).scaleY(1f).setDuration(220)
                            .setInterpolator(OvershootInterpolator(2f)).start()
                        if (longPressed) {
                            // Already handled by the long-press.
                        } else if (isClick) {
                            floatingView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            onBubbleTap()
                        } else {
                            val newRightSide = wlParams.x + floatingView.width / 2 >= screenWidth / 2
                            if (newRightSide != isOnRightSide) {
                                isOnRightSide = newRightSide
                                if (timerText.visibility == View.VISIBLE) applyLayoutOrder()
                            }
                            animateX(if (isOnRightSide) screenWidth - floatingView.width else 0)
                        }
                        wake()
                    }
                }
                return true
            }
        })
    }

    private fun snapToEdge() {
        if (!::wlParams.isInitialized || !floatingView.isAttachedToWindow) return
        snapAnim?.cancel()
        val x = if (isOnRightSide) screenWidth - floatingView.width else 0
        if (wlParams.x != x) {
            wlParams.x = x
            try { windowManager.updateViewLayout(floatingView, wlParams) } catch (_: Exception) { }
        }
    }

    private fun setCircularIcon(size: Int) {
        val drawable = ContextCompat.getDrawable(this, R.mipmap.ic_launcher_round)
            ?: ContextCompat.getDrawable(this, R.mipmap.ic_launcher)
            ?: return
        try {
            val icon = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(Canvas(icon))

            val round = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(round)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(icon, 0f, 0f, paint)
            bubbleIcon.setImageBitmap(round)
        } catch (e: Exception) {
            bubbleIcon.setImageDrawable(drawable)
        }
    }

    // ───────────────────────────── Motion ─────────────────────────────

    /** Respect the system "remove animations" setting. */
    private fun animationsEnabled(): Boolean =
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

    /** Glides to the screen edge instead of jumping. */
    private fun animateX(target: Int) {
        snapAnim?.cancel()
        if (!animationsEnabled() || wlParams.x == target) {
            wlParams.x = target
            try { windowManager.updateViewLayout(floatingView, wlParams) } catch (_: Exception) { }
            return
        }
        snapAnim = ValueAnimator.ofInt(wlParams.x, target).apply {
            duration = 260
            interpolator = DecelerateInterpolator(2.2f)
            addUpdateListener {
                wlParams.x = it.animatedValue as Int
                try { windowManager.updateViewLayout(floatingView, wlParams) } catch (_: Exception) { }
            }
            start()
        }
    }

    private fun fadeTo(alpha: Float, ms: Long) {
        alphaAnim?.cancel()
        if (!animationsEnabled()) { floatingView.alpha = alpha; return }
        alphaAnim = ObjectAnimator.ofFloat(floatingView, View.ALPHA, alpha).setDuration(ms).also { it.start() }
    }

    /** Full opacity now; quiet again after a few idle seconds, unless the timer needs attention. */
    private fun wake() {
        dimJob?.cancel()
        if (!::floatingView.isInitialized) return
        fadeTo(1f, 150)
        if (urgent) return
        dimJob = scope.launch {
            delay(IDLE_DIM_MS)
            fadeTo(IDLE_ALPHA, 400)
        }
    }

    /** Overtime: the outline breathes between soft and strong instead of blinking. */
    private fun setPulse(on: Boolean, color: Int) {
        if (!on) {
            pulseAnim?.cancel()
            pulseAnim = null
            return
        }
        pulseColor = color
        if (pulseAnim?.isRunning == true) return
        pulseAnim = ValueAnimator.ofInt(0x40, 0xF0).apply {
            duration = 900
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener {
                pillBackground.setStroke(dp(2), (pulseColor and 0x00FFFFFF) or ((it.animatedValue as Int) shl 24))
            }
            start()
        }
    }

    // ───────────────────────────── Helpers ─────────────────────────────

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun isSchedyInForeground(): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return am.runningAppProcesses?.any {
            it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                it.processName == packageName
        } ?: false
    }

    /**
     * Brings the chairman back to the running meeting:
     *  • the meeting page is still open (Schedy was only sent to the background) → that same page is
     *    shown again, nothing is re-created;
     *  • it was closed (Home, Settings, ...) → the session's own meeting page is opened for the same date;
     *  • no session page known → the main screen.
     */
    private fun openMeeting() {
        val s = MeetingTimer.state.value
        val page = Page.entries.firstOrNull { it.name == s.page }
        val intent = when {
            PageActivity.hasTimedMeeting ->
                Intent(this, PageActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            page != null ->
                PageActivity.intentFor(this, page, s.epochDay).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            else ->
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        try { startActivity(intent) } catch (_: Exception) { }
    }

    /** JW Library's launch intent. Needs the <queries> entry in the manifest (package visibility, Android 11+). */
    private fun jwLibraryIntent(): Intent? {
        packageManager.getLaunchIntentForPackage(JW_LIBRARY)?.let { return it }
        val probe = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(JW_LIBRARY)
        val info = try {
            packageManager.queryIntentActivities(probe, 0).firstOrNull()?.activityInfo
        } catch (_: Exception) { null } ?: return null
        return Intent(probe).setClassName(info.packageName, info.name)
    }

    private fun openJwLibrary() {
        val jw = jwLibraryIntent()?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        if (jw == null) {
            Toast.makeText(this, "JW Library not found", Toast.LENGTH_SHORT).show()
            return
        }
        try { startActivity(jw) } catch (_: Exception) {
            Toast.makeText(this, "Could not open JW Library", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Tap. Timer showing (expanded) → the running meeting page, wherever the chairman is.
     * Idle bubble → switch: Schedy in front → JW Library; otherwise back to Schedy's meeting.
     */
    private fun onBubbleTap() {
        when {
            timerText.visibility == View.VISIBLE -> openMeeting()
            isSchedyInForeground() -> openJwLibrary()
            else -> openMeeting()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Meeting bubble", NotificationManager.IMPORTANCE_LOW),
            )
        }
    }

    private fun createNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Chairman mode")
            .setContentText("Tap the bubble to switch between Schedy and JW Library")
            .setSmallIcon(R.drawable.logo)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        snapAnim?.cancel(); alphaAnim?.cancel(); pulseAnim?.cancel()
        scope.cancel()
        if (::floatingView.isInitialized) {
            try { windowManager.removeView(floatingView) } catch (_: Exception) { }
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "meeting_bubble"
        private const val NOTIFICATION_ID = 4107
        private const val JW_LIBRARY = "org.jw.jwlibrary.mobile"
        private const val IDLE_DIM_MS = 3_000L
        private const val IDLE_ALPHA = 0.6f


        /** True while the bubble is on screen. Observable, so the in-app timer pill can step aside for it. */
        var running by mutableStateOf(false)
            private set

        fun canShow(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

        fun start(context: Context) {
            if (!canShow(context)) return
            try {
                ContextCompat.startForegroundService(context, Intent(context, FloatingBubbleService::class.java))
            } catch (_: Exception) { }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingBubbleService::class.java))
        }
    }
}

/**
 * Material 3 Expressive "wavy" circular progress for the bubble (the View-system twin of
 * CircularWavyProgressIndicator used on the Bible download screen): a muted track plus a wavy,
 * round-capped arc that fills clockwise from the top. The wave drifts while the timer runs.
 */
private class WavyRingView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private val stroke = 3f * density
    private val amplitude = 1.6f * density
    private val waves = 8

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = stroke; color = Color.parseColor("#33FFFFFF")
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private var progress = 0f
    private var phase = 0f

    private val animator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 2200
        repeatCount = ValueAnimator.INFINITE
        interpolator = android.view.animation.LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }

    fun update(progress: Float, color: Int, running: Boolean, track: Int = Color.TRANSPARENT) {
        this.progress = progress.coerceIn(0f, 1f)
        trackPaint.color = track
        arcPaint.color = color
        arcPaint.alpha = if (running) 255 else 140
        if (running && visibility == VISIBLE) { if (!animator.isStarted) animator.start() }
        else animator.cancel()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - stroke / 2f - amplitude
        canvas.drawCircle(cx, cy, r, trackPaint)
        if (progress <= 0f) return

        val sweep = 360f * progress
        path.reset()
        val steps = maxOf(2, (sweep / 2f).toInt())
        for (i in 0..steps) {
            val deg = -90f + sweep * i / steps
            val rad = Math.toRadians(deg.toDouble())
            val wave = amplitude * sin(waves * (rad + Math.PI / 2) + phase)
            val rr = r + wave.toFloat()
            val x = cx + rr * cos(rad).toFloat()
            val y = cy + rr * sin(rad).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (progress >= 1f) path.close()
        canvas.drawPath(path, arcPaint)
    }
}
