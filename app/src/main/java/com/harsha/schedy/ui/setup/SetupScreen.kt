/**
 * Ministry Assistant — Setup Wizard (Material 3 Expressive)
 *
 * 5 focused steps:  Welcome  →  Notifications  →  Bible download  →  Monthly goal  →  Google sign-in
 *
 * Motion comes from ui/theme/Motion.kt (spatial / effects springs, MotionTransitions,
 * revealOnEnter, pressScale), shapes from MaterialShapes + AppShapes, type from Lexend Typography.
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.harsha.schedy.ui.setup

import com.harsha.schedy.ui.components.openAppNotificationSettings
import com.harsha.schedy.ui.theme.AppShapes
import com.harsha.schedy.ui.theme.AppTokens
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import com.harsha.schedy.ui.components.ExpressiveSlider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.harsha.schedy.R
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.harsha.schedy.ui.components.ExpressiveBackButton
import com.harsha.schedy.ui.theme.Motion
import com.harsha.schedy.ui.theme.MotionTransitions
import com.harsha.schedy.ui.theme.StudyDeepGreen
import com.harsha.schedy.ui.theme.StudyDeepGreenDarkMode
import com.harsha.schedy.ui.theme.StudyEmerald
import com.harsha.schedy.ui.theme.StudyGreenTrack
import com.harsha.schedy.ui.theme.pressScale
import com.harsha.schedy.ui.theme.revealOnEnter
import com.harsha.schedy.notifications.AppNotifications
import com.harsha.schedy.data.AccountRepository
import com.harsha.schedy.data.BackupKind
import com.harsha.schedy.data.BackupRepository
import com.harsha.schedy.data.ExistingBackup
import com.harsha.schedy.ui.settings.restartApp
import com.harsha.schedy.data.BackupTask
import com.harsha.schedy.data.DriveBackup
import com.harsha.schedy.data.SetupRepository
import com.harsha.schedy.telemetry.CrashReporter
import com.harsha.schedy.ui.components.startDriveSignIn
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.harsha.schedy.ui.legal.PrivacyScreen
import com.harsha.schedy.ui.legal.TermsScreen
import com.harsha.schedy.scripture.BibleData
import com.harsha.schedy.scripture.BibleDownloads
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// ── Persistence ─────────────────────────────────────────────────────────────

// ── Constants ───────────────────────────────────────────────────────────────

private const val STEP_WELCOME = 0
private const val STEP_NOTIFICATIONS = 1
private const val STEP_BIBLE = 2
private const val STEP_GOAL = 3
private const val STEP_LOGIN = 4
private const val STEP_COUNT = 5

private const val GOAL_MIN = 1
private const val GOAL_MAX = 300
private val GoalPresets = listOf(10 to "Light", 15 to "Easy", 30 to "Steady", 50 to "Focused", 70 to "Driven", 100 to "All in")

// ── Wavy ring path ──────────────────────────────────────────────────────────

private fun buildWavyRingPath(
    cx: Float,
    cy: Float,
    radius: Float,
    amplitude: Float,
    ripples: Int,
    phase: Float = 0f,
    startAngleDeg: Float = 0f,
    sweepAngleDeg: Float = 360f,
    isClosed: Boolean = true,
): Path {
    val path = Path()
    val steps = (sweepAngleDeg * 1.5f).toInt().coerceAtLeast(30)
    val degToRad = (Math.PI / 180.0).toFloat()
    val startRad = startAngleDeg * degToRad
    val sweepRad = sweepAngleDeg * degToRad
    for (i in 0..steps) {
        val fraction = i.toFloat() / steps
        val theta = startRad + fraction * sweepRad
        val r = radius + amplitude * kotlin.math.sin(ripples * theta + phase)
        val x = cx + r * kotlin.math.cos(theta)
        val y = cy + r * kotlin.math.sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (isClosed) path.close()
    return path
}

// ── Wizard ──────────────────────────────────────────────────────────────────

@Composable
fun SetupWizardScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    /** Called with the chosen monthly hours right before [onFinished]. Also saved to [SetupRepository]. */
    onGoalChosen: (hours: Int) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

    var currentStep by rememberSaveable { mutableIntStateOf(STEP_WELCOME) }
    var monthlyGoal by rememberSaveable { mutableIntStateOf(SetupRepository.monthlyGoalHours) }
    // True from the tap on "Start using the app" until the wizard hands over to Home (blocks double taps).
    var finishing by remember { mutableStateOf(false) }
    // null | "terms" | "privacy" — full-screen legal pages opened from the welcome checkbox links
    var legalOverlay by rememberSaveable { mutableStateOf<String?>(null) }

    // areNotificationsEnabled() covers BOTH the runtime permission and the system switch.
    var notificationsOn by remember { mutableStateOf(AppNotifications.areEnabled(context)) }
    // Set once the user has tapped "Don't allow"; from then on the switch opens system settings.
    var notificationsBlocked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { AppNotifications.ensureChannel(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsOn = AppNotifications.areEnabled(context)
                if (notificationsOn) notificationsBlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsOn = AppNotifications.areEnabled(context)
        notificationsBlocked = !granted
    }

    fun openNotificationSettings() {
        openAppNotificationSettings(context)
    }

    BackHandler(enabled = currentStep > STEP_WELCOME && !finishing) { currentStep-- }
    BackHandler(enabled = finishing) { /* ignore back while handing over to Home */ }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Decorative living rings, only on the welcome step.
        AnimatedVisibility(
            visible = currentStep == STEP_WELCOME,
            enter = fadeIn(Motion.effectsSlow),
            exit = fadeOut(Motion.effectsDefault),
        ) {
            WelcomeRings(Modifier.fillMaxSize())
        }

        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            SetupTopBar(step = currentStep, hidden = finishing, onBack = { currentStep-- })

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) MotionTransitions.push() else MotionTransitions.pop()
                },
                label = "SetupStep",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
            ) { step ->
                when (step) {
                    STEP_WELCOME -> WelcomeStep(
                        onGetStarted = { currentStep = STEP_NOTIFICATIONS },
                        onOpenTerms = { legalOverlay = "terms" },
                        onOpenPrivacy = { legalOverlay = "privacy" },
                    )

                    STEP_NOTIFICATIONS -> NotificationsStep(
                        notificationsOn = notificationsOn,
                        notificationsBlocked = notificationsBlocked,
                        onToggle = {
                            // Granted -> the user wants it off; blocked / pre-Android 13 -> only the
                            // system settings can change it. Otherwise show the permission dialog.
                            if (notificationsOn || notificationsBlocked ||
                                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                            ) {
                                openNotificationSettings()
                            } else {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onContinue = { currentStep = STEP_BIBLE },
                    )

                    STEP_BIBLE -> BibleStep(
                        onContinue = { currentStep = STEP_GOAL },
                    )

                    STEP_GOAL -> GoalStep(
                        goal = monthlyGoal,
                        onGoalChange = { v ->
                            val next = v.coerceIn(GOAL_MIN, GOAL_MAX)
                            if (next != monthlyGoal) {
                                monthlyGoal = next
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onContinue = { currentStep = STEP_LOGIN },
                    )

                    STEP_LOGIN -> LoginStep(
                        finishing = finishing,
                        onFinish = {
                            if (!finishing) {
                                finishing = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                SetupRepository.setMonthlyGoal(context, monthlyGoal)
                                onGoalChosen(monthlyGoal)
                                // MainActivity cross-fades the wizard into Home (short tween, no spring).
                                onFinished()
                            }
                        },
                    )
                }
            }
        }

        // Legal overlay (Terms / Privacy) opened from the welcome checkbox links
        if (legalOverlay != null) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                when (legalOverlay) {
                    "terms" -> TermsScreen(onBack = { legalOverlay = null })
                    "privacy" -> PrivacyScreen(onBack = { legalOverlay = null })
                }
            }
        }
    }
}

// ── Top bar + step indicator ────────────────────────────────────────────────

@Composable
private fun SetupTopBar(step: Int, hidden: Boolean, onBack: () -> Unit) {
    val barAlpha by animateFloatAsState(
        if (hidden) 0f else 1f, Motion.effectsDefault, label = "topBarAlpha"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(64.dp)
            // 4dp like TopAppBar, so the back button sits exactly where it does on every other screen.
            .padding(horizontal = 4.dp)
            .graphicsLayer { alpha = barAlpha }
    ) {
        AnimatedVisibility(
            visible = step > STEP_WELCOME,
            modifier = Modifier.align(Alignment.CenterStart),
            enter = scaleIn(Motion.spatialFast) + fadeIn(Motion.effectsDefault),
            exit = scaleOut(Motion.spatialFast) + fadeOut(Motion.effectsFast),
        ) {
            ExpressiveBackButton(onClick = onBack)
        }
        StepIndicator(step, Modifier.align(Alignment.Center))
    }
}

@Composable
private fun StepIndicator(step: Int, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(STEP_COUNT) { i ->
            val width by animateDpAsState(
                if (i == step) 36.dp else 10.dp,
                Motion.spatialDefaultDp,
                label = "dotWidth$i"
            )
            val color by animateColorAsState(
                when {
                    i == step -> primary
                    i < step -> primary.copy(alpha = 0.5f)
                    else -> inactive
                },
                Motion.effectsDefault(),
                label = "dotColor$i"
            )
            Box(
                Modifier
                    .height(10.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// ── Welcome ─────────────────────────────────────────────────────────────────

@Composable
private fun WelcomeRings(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val bounce = remember { Animatable(0f) }
    val infinite = rememberInfiniteTransition(label = "rings")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "ringPhase"
    )
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)

    Canvas(
        modifier.pointerInput(Unit) {
            detectTapGestures {
                scope.launch {
                    bounce.animateTo(1f, Motion.spatialFast())
                    bounce.animateTo(
                        0f,
                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
                    )
                }
            }
        }
    ) {
        val baseWidth = 390f
        val scale = if (size.width > size.height) size.height / baseWidth else size.width / baseWidth
        val b = bounce.value
        val bounceOffset = 45f * scale * b

        val topRing = buildWavyRingPath(
            cx = size.width - (65f * scale),
            cy = (106f * scale) - bounceOffset,
            radius = 160f * scale,
            amplitude = (8f + 3f * b) * scale,
            ripples = 12,
            phase = phase,
        )
        val bottomRing = buildWavyRingPath(
            cx = 139f * scale,
            cy = size.height - (215f * scale) + bounceOffset,
            radius = 276f * scale,
            amplitude = (12f + 4f * b) * scale,
            ripples = 14,
            phase = -phase,
            startAngleDeg = 180f,
            sweepAngleDeg = 180f,
            isClosed = false,
        )
        val stroke = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
        drawPath(topRing, ringColor, style = stroke)
        drawPath(bottomRing, ringColor, style = stroke)
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit,
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
) {
    // Legally required acceptance — default checked so the user can continue immediately,
    // but they can uncheck; Get started stays disabled until accepted again.
    var acceptedLegal by rememberSaveable { mutableStateOf(true) }
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = screenHeight),
                verticalArrangement = Arrangement.Bottom
            ) {
                Spacer(Modifier.height(24.dp))

                HeroBadge(painterResource(R.drawable.logo), Modifier.revealOnEnter(0))
                Spacer(Modifier.height(24.dp))

                Text(
                    "Hi there",
                    style = typography.titleLargeEmphasized,
                    color = colors.primary,
                    modifier = Modifier.revealOnEnter(1)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    buildAnnotatedString {
                        append("Welcome to\n")
                        withStyle(SpanStyle(color = colors.primary)) {
                            append("Ministry Assistant")
                        }
                    },
                    style = typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 44.sp
                    ),
                    color = colors.onBackground,
                    modifier = Modifier.revealOnEnter(2)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Track field service, study notes, return visits and the daily text — all offline.",
                    style = typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.revealOnEnter(3)
                )

                Spacer(Modifier.height(24.dp))

                // Required legal acceptance — compact, smaller type (default ticked)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .revealOnEnter(4)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Checkbox(
                            checked = acceptedLegal,
                            onCheckedChange = { acceptedLegal = it },
                            modifier = Modifier.size(40.dp),
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.primary,
                                uncheckedColor = colors.outline
                            )
                        )
                        val linkColor = colors.primary
                        val annotated = buildAnnotatedString {
                            append("I agree to the ")
                            pushStringAnnotation(tag = "terms", annotation = "terms")
                            withStyle(
                                SpanStyle(
                                    color = linkColor,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) { append("Terms") }
                            pop()
                            append(" & ")
                            pushStringAnnotation(tag = "privacy", annotation = "privacy")
                            withStyle(
                                SpanStyle(
                                    color = linkColor,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) { append("Privacy Policy") }
                            pop()
                            append(".")
                        }
                        ClickableText(
                            text = annotated,
                            style = typography.bodySmall.copy(
                                color = colors.onSurfaceVariant,
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier.weight(1f),
                            onClick = { offset ->
                                annotated.getStringAnnotations(start = offset, end = offset)
                                    .firstOrNull()?.let { ann ->
                                        when (ann.tag) {
                                            "terms" -> onOpenTerms()
                                            "privacy" -> onOpenPrivacy()
                                        }
                                    }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                BigCtaButton(
                    "Get started",
                    onClick = onGetStarted,
                    modifier = Modifier.revealOnEnter(5),
                    enabled = acceptedLegal
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ── Notifications ───────────────────────────────────────────────────────────

@Composable
private fun NotificationsStep(
    notificationsOn: Boolean,
    notificationsBlocked: Boolean,
    onToggle: () -> Unit,
    onContinue: () -> Unit,
) {
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(notificationsOn) {
        if (notificationsOn) {
            listOf(18f, -16f, 12f, -8f, 0f).forEach {
                wiggle.animateTo(it, spring(dampingRatio = 0.5f, stiffness = 700f))
            }
        }
    }

    StepScaffold(ctaLabel = "Continue", onCta = onContinue) {
        Spacer(Modifier.height(8.dp))
        HeroBadge(
            icon = Icons.Default.Notifications,
            iconRotation = { wiggle.value },
            modifier = Modifier.revealOnEnter(0)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Stay on top of",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.revealOnEnter(1)
        )
        Text(
            "your visits",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.revealOnEnter(2)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "A gentle nudge at the right moment. Nothing else.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.revealOnEnter(3)
        )

        // ── Master switch ──
        Spacer(Modifier.height(24.dp))
        SetupSwitchRow(
            icon = Icons.Default.Notifications,
            title = if (notificationsOn) "Notifications on" else "Turn on notifications",
            description = if (notificationsOn) "You can change this any time in Settings"
            else "Allow Ministry Assistant to send reminders",
            checked = notificationsOn,
            onClick = onToggle,
            modifier = Modifier.revealOnEnter(4)
        )
        AnimatedVisibility(
            visible = notificationsBlocked && !notificationsOn,
            enter = fadeIn(Motion.effectsDefault) + expandVertically(Motion.spatialDefault<IntSize>()),
            exit = fadeOut(Motion.effectsFast) + shrinkVertically(Motion.spatialDefault<IntSize>()),
        ) {
            Text(
                "Notifications are blocked for this app. Tap the switch to open system settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp)
            )
        }
        // ── What you'll get: one connected group (below the switch), outer corners round, inner corners tight ──
        Spacer(Modifier.height(16.dp))
        val outer = 28.dp
        val inner = 6.dp
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            NotificationFeatureRow(
                icon = Icons.Default.Person,
                title = "Return visits",
                description = "Reminded on the day someone is due",
                enabled = notificationsOn,
                shape = RoundedCornerShape(outer, outer, inner, inner),
                modifier = Modifier.revealOnEnter(5)
            )
            NotificationFeatureRow(
                icon = Icons.Outlined.Book,
                title = "Daily text",
                description = "A morning prompt to read today's text",
                enabled = notificationsOn,
                shape = RoundedCornerShape(inner),
                modifier = Modifier.revealOnEnter(6)
            )
            NotificationFeatureRow(
                icon = Icons.Outlined.Timer,
                title = "Monthly goal",
                description = "Progress updates as you log hours",
                enabled = notificationsOn,
                shape = RoundedCornerShape(inner, inner, outer, outer),
                modifier = Modifier.revealOnEnter(7)
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

/** One line of the "what you'll get" group. The icon well and check fill in when notifications are on. */
@Composable
private fun NotificationFeatureRow(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val well by animateColorAsState(
        if (enabled) scheme.primaryContainer else scheme.surfaceContainerHighest,
        Motion.effectsDefault(), label = "featureWell"
    )
    val tint by animateColorAsState(
        if (enabled) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        Motion.effectsDefault(), label = "featureTint"
    )
    Surface(
        shape = shape,
        color = scheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = well,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(
                visible = enabled,
                enter = scaleIn(Motion.spatialFast) + fadeIn(Motion.effectsFast),
                exit = scaleOut(Motion.spatialFast) + fadeOut(Motion.effectsFast),
            ) {
                Icon(Icons.Default.Check, null, tint = scheme.primary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

// ── Bible download ──────────────────────────────────────────────────────────

/**
 * Optional step: start downloading a Bible. The work lives in [BibleDownloads] (process scoped, with a
 * foreground service), so it keeps running while the user moves on through the wizard.
 */
@Composable
private fun BibleStep(onContinue: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val dataVersion = BibleData.version
    val imported = remember(dataVersion) { BibleData.importedBibles }
    val catalog = BibleDownloads.catalog

    val anyStarted = catalog.any { src ->
        BibleDownloads.states[src.id] != null || imported.any { it.name == src.language }
    }

    StepScaffold(
        ctaLabel = if (anyStarted) "Continue" else "Skip for now",
        onCta = onContinue
    ) {
        Spacer(Modifier.height(8.dp))
        HeroBadge(icon = Icons.Default.Download, modifier = Modifier.revealOnEnter(0))
        Spacer(Modifier.height(24.dp))
        Text(
            "Download your",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.revealOnEnter(1)
        )
        Text(
            "Bible",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.revealOnEnter(2)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Read scriptures offline, right inside the app. The daily text downloads with it. You can add more Bibles later in Settings.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.revealOnEnter(3)
        )

        Spacer(Modifier.height(24.dp))
        val outer = 28.dp
        val inner = 6.dp
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            catalog.forEachIndexed { index, source ->
                val shape = when {
                    catalog.size == 1 -> RoundedCornerShape(outer)
                    index == 0 -> RoundedCornerShape(outer, outer, inner, inner)
                    index == catalog.lastIndex -> RoundedCornerShape(inner, inner, outer, outer)
                    else -> RoundedCornerShape(inner)
                }
                BibleSourceRow(
                    source = source,
                    imported = imported.any { it.name == source.language },
                    state = BibleDownloads.states[source.id],
                    shape = shape,
                    onStart = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        BibleDownloads.start(context, source)
                    },
                    modifier = Modifier.revealOnEnter(4 + index)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Downloads keep going in the background, so you can carry on with setup.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .revealOnEnter(6)
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BibleSourceRow(
    source: BibleDownloads.Source,
    imported: Boolean,
    state: BibleDownloads.State?,
    shape: Shape,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val done = imported && state == null
    val well by animateColorAsState(
        if (done) scheme.primaryContainer else scheme.surfaceContainerHighest,
        Motion.effectsDefault(), label = "bibleWell"
    )
    val tint by animateColorAsState(
        if (done) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        Motion.effectsDefault(), label = "bibleTint"
    )

    val subtitle = when {
        state is BibleDownloads.State.Downloading ->
            if (state.progress >= 0f) "Downloading… ${(state.progress * 100).toInt()}%" else "Downloading…"
        state is BibleDownloads.State.Importing -> "Importing…"
        state is BibleDownloads.State.Failed -> state.message
        done -> "Ready to read"
        else -> source.subtitle
    }

    Surface(shape = shape, color = scheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = well,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Book, null, tint = tint, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    buildString {
                        append(source.language)
                        source.nativeName?.let { append(" · ").append(it) }
                    },
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state is BibleDownloads.State.Failed) scheme.error else scheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            when {
                state is BibleDownloads.State.Downloading && state.progress >= 0f ->
                    CircularWavyProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.size(28.dp)
                    )
                state is BibleDownloads.State.Downloading || state is BibleDownloads.State.Importing ->
                    LoadingIndicator(modifier = Modifier.size(28.dp))
                state is BibleDownloads.State.Failed ->
                    FilledTonalButton(onClick = onStart, contentPadding = PaddingValues(horizontal = 14.dp), shapes = ButtonDefaults.shapes()) {
                        Text("Retry")
                    }
                done -> Icon(Icons.Default.Check, null, tint = scheme.primary, modifier = Modifier.size(24.dp))
                else -> FilledTonalButton(onClick = onStart, contentPadding = PaddingValues(horizontal = 14.dp), shapes = ButtonDefaults.shapes()) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Get")
                }
            }
        }
    }
}

// ── Monthly goal ────────────────────────────────────────────────────────────

/**
 * Fits any screen WITHOUT scrolling: the ring is the flexible element. Its size is whatever is left
 * after the fixed rows (title, hint, stepper, presets), clamped to 96..230dp. On very short screens
 * the hint text is dropped and the preset cards get slightly shorter.
 */
@Composable
private fun GoalStep(
    goal: Int,
    onGoalChange: (Int) -> Unit,
    onContinue: () -> Unit,
) {
    StepScaffold(ctaLabel = "Continue", onCta = onContinue, scrollable = false) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val h = maxHeight
            val showHint = h >= 520.dp
            val presetH = if (h >= 480.dp) 68.dp else 56.dp
            // title 80 + gaps/rows 132 + presets (2 cards + gap) + optional hint 48
            val fixed = 212.dp + presetH * 2 + (if (showHint) 48.dp else 0.dp)
            val ringSize = (h - fixed).coerceIn(96.dp, 230.dp)

            Column(Modifier.fillMaxSize()) {
                Text(
                    buildAnnotatedString {
                        append("Your monthly\n")
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("preaching goal") }
                    },
                    style = MaterialTheme.typography.headlineLargeEmphasized.copy(lineHeight = 40.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.revealOnEnter(0)
                )
                if (showHint) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Hours you'd like to aim for each month. You can change it later.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.revealOnEnter(1)
                    )
                }

                Spacer(Modifier.height(12.dp))
                GoalRing(
                    goal = goal,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(ringSize)
                        .revealOnEnter(2)
                )

                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = perDayLabel(goal),
                    transitionSpec = { fadeIn(Motion.effectsDefault) togetherWith fadeOut(Motion.effectsFast) },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .revealOnEnter(3),
                    label = "perDay"
                ) { label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .revealOnEnter(4),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StepperButton(Icons.Default.Remove, "Decrease goal") { onGoalChange(goal - 1) }
                    ExpressiveSlider(
                        value = goal.toFloat().coerceIn(5f, 150f),
                        onValueChange = { onGoalChange(it.roundToInt()) },
                        valueRange = 5f..150f,
                        modifier = Modifier.weight(1f)
                    )
                    StepperButton(Icons.Default.Add, "Increase goal") { onGoalChange(goal + 1) }
                }

                Spacer(Modifier.height(12.dp))
                GoalPresetGrid(
                    goal = goal,
                    onGoalChange = onGoalChange,
                    cardHeight = presetH,
                    modifier = Modifier.revealOnEnter(5)
                )
            }
        }
    }
}

private fun perDayLabel(goal: Int): String {
    val minutes = goal * 2 // goal hours / 30 days, in minutes
    val h = minutes / 60
    val m = minutes % 60
    val text = when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
    return "About $text a day"
}

@Composable
private fun GoalRing(goal: Int, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(
        targetValue = (goal / 100f).coerceIn(0.03f, 1f),
        animationSpec = Motion.spatialSlow,
        label = "goalFraction"
    )
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val arc = MaterialTheme.colorScheme.primary

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val ringSize = maxWidth
        val numberStyle = when {
            ringSize >= 180.dp -> MaterialTheme.typography.displayLarge
            ringSize >= 140.dp -> MaterialTheme.typography.displayMedium
            else -> MaterialTheme.typography.displaySmall
        }
        val strokeDp = (ringSize.value * 0.09f).coerceIn(10f, 20f).dp
        Canvas(Modifier.fillMaxSize()) {
            val strokeW = strokeDp.toPx()
            val inset = strokeW / 2
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(strokeW))
            drawArc(
                arc, -90f, 360f * fraction.coerceIn(0f, 1f), false,
                Offset(inset, inset), arcSize,
                style = Stroke(strokeW, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                targetState = goal,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically(Motion.spatialDefault<IntOffset>()) { if (up) it else -it } +
                        fadeIn(Motion.effectsDefault)) togetherWith
                        (slideOutVertically(Motion.spatialDefault<IntOffset>()) { if (up) -it else it } +
                            fadeOut(Motion.effectsFast))
                },
                label = "goalNumber"
            ) { value ->
                Text(
                    "$value",
                    style = numberStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                "hours / month",
                style = if (ringSize >= 140.dp) MaterialTheme.typography.labelLarge
                else MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    FilledTonalIconButton(
        onClick = onClick,
        interactionSource = src,
        modifier = Modifier
            .size(48.dp)
            .pressScale(src, 0.9f),
        shapes = IconButtonDefaults.shapes(),
    ) {
        Icon(icon, contentDescription = description)
    }
}

/** Quick picks: a 3 x 2 grid of cards. The selected card grows rounder and fills with the container color. */
@Composable
private fun GoalPresetGrid(
    goal: Int,
    onGoalChange: (Int) -> Unit,
    cardHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GoalPresets.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (hours, label) ->
                    GoalPresetCard(
                        hours = hours,
                        label = label,
                        selected = goal == hours,
                        height = cardHeight,
                        modifier = Modifier.weight(1f)
                    ) { onGoalChange(hours) }
                }
            }
        }
    }
}

@Composable
private fun GoalPresetCard(
    hours: Int,
    label: String,
    selected: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val radius by animateDpAsState(if (selected) 30.dp else 16.dp, Motion.spatialDefaultDp, label = "presetRadius")
    val container by animateColorAsState(
        if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
        Motion.effectsDefault(), label = "presetContainer"
    )
    val content by animateColorAsState(
        if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        Motion.effectsDefault(), label = "presetContent"
    )
    val src = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = src,
        shape = RoundedCornerShape(radius),
        color = container,
        contentColor = content,
        modifier = modifier
            .height(height)
            .pressScale(src, 0.94f)
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$hours", style = MaterialTheme.typography.titleLargeEmphasized)
                Text(
                    "h",
                    Modifier.padding(start = 2.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.labelMediumEmphasized
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.7f)
            )
        }
    }
}

// ── Shared UI pieces ────────────────────────────────────────────────────────

/**
 * Standard step layout: content on top, big CTA pinned at the bottom.
 * [scrollable] = false for steps that must always fit on screen (they size themselves from their
 * available height instead).
 */
@Composable
private fun StepScaffold(
    ctaLabel: String,
    onCta: () -> Unit,
    scrollable: Boolean = true,
    ctaEnabled: Boolean = true,
    ctaIcon: ImageVector = Icons.AutoMirrored.Filled.ArrowForward,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(if (scrollable) Modifier.verticalScroll(scroll) else Modifier),
            content = content
        )
        Box(Modifier.revealOnEnter(7)) {
            BigCtaButton(ctaLabel, onCta, enabled = ctaEnabled, icon = ctaIcon)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Slowly rotating cookie badge with a logo painter on top. */
@Composable
private fun HeroBadge(
    painter: Painter,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "hero")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "heroRotation"
    )
    val container = MaterialTheme.colorScheme.primaryContainer
    Box(modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(container)
        )
        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.medium)
        )
    }
}

/** Slowly rotating cookie badge with an icon on top. */
@Composable
private fun HeroBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconRotation: () -> Float = { 0f },
) {
    val infinite = rememberInfiniteTransition(label = "hero")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "heroRotation"
    )
    val container = MaterialTheme.colorScheme.primaryContainer
    Box(modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(container)
        )
        Icon(
            icon, null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer { rotationZ = iconRotation() }
        )
    }
}

@Composable
private fun BigCtaButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector = Icons.AutoMirrored.Filled.ArrowForward,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val cookieRotation by animateFloatAsState(
        if (pressed) 45f else 0f, Motion.spatialFast, label = "ctaCookie"
    )
    val arrowShift by animateDpAsState(
        if (pressed) 4.dp else 0.dp, Motion.spatialFastDp, label = "ctaArrow"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = src,
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .pressScale(src, 0.97f, enabled),
        shapes = ButtonDefaults.shapes(
            shape = RoundedCornerShape(44.dp),
            pressedShape = AppShapes.large
        ),
        contentPadding = PaddingValues(start = 32.dp, end = 14.dp)
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLargeEmphasized
        )
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = cookieRotation }
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(
                        if (enabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )
            )
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer { translationX = arrowShift.toPx() }
            )
        }
    }
}

@Composable
private fun SetupSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        Motion.effectsDefault(), label = "rowContainer"
    )
    val content by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurface,
        Motion.effectsDefault(), label = "rowContent"
    )
    val radius by animateDpAsState(if (checked) 32.dp else 20.dp, Motion.spatialDefaultDp, label = "rowRadius")
    val src = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = src,
        shape = RoundedCornerShape(radius),
        color = container,
        contentColor = content,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(src, 0.97f)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon, null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.75f)
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = { onClick() },
                thumbContent = {
                    Icon(
                        if (checked) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            )
        }
    }
}

// ── Google sign-in (final step) ─────────────────────────────────────────────

/**
 * Last step. Google is the only way in: "Start using the app" stays disabled until the Google
 * account is connected. It reuses the Drive sign-in used by Backup, so the same account also
 * keeps the user's backups in their own hidden Drive app folder.
 */
@Composable
private fun LoginStep(
    finishing: Boolean,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme

    val connected = BackupRepository.prefs.driveConnected
    val email = BackupRepository.prefs.driveAccount
    val connecting = BackupRepository.driveConnecting
    val error = (BackupRepository.task as? BackupTask.Failed)?.message

    // An earlier Google session on this device counts as already signed in.
    LaunchedEffect(Unit) { BackupRepository.refreshDriveSession(context) }

    // Once signed in, look for a backup from a previous install / device and offer to restore it.
    var checkedForBackup by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var existing by remember { mutableStateOf<ExistingBackup?>(null) }
    var showRestorePrompt by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(connected) {
        if (connected && !checkedForBackup) {
            checking = true
            existing = BackupRepository.findExistingBackup(context)
            checkedForBackup = true
            showRestorePrompt = existing != null
            checking = false
        }
    }
    val restoreTask = BackupRepository.task.takeIf {
        (it is BackupTask.Running && it.kind == BackupKind.Restore) ||
            (it is BackupTask.Done && it.kind == BackupKind.Restore) ||
            (it is BackupTask.Failed && it.kind == BackupKind.Restore)
    }
    // The dialog can outlive a rotation (saved flag) while `existing` is re-found on demand.
    LaunchedEffect(showRestorePrompt) {
        if (showRestorePrompt && existing == null) existing = BackupRepository.findExistingBackup(context)
    }
    if (showRestorePrompt || restoreTask != null) {
        RestoreBackupDialog(
            backup = existing,
            task = restoreTask,
            onRestore = { existing?.let { BackupRepository.restoreExisting(context, it) } },
            onSkip = {
                showRestorePrompt = false
                BackupRepository.dismissTask()
            },
            onRestart = { restartApp(context) },
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                .getResult(ApiException::class.java)
            if (account != null && DriveBackup.hasAppDataScope(account)) {
                BackupRepository.onDriveConnected(account.email, account.photoUrl?.toString())
                AccountRepository.onGoogleSignedIn(context, account)
            } else {
                BackupRepository.onDriveConnectFailed("Google permission was not granted. Try again and allow access.")
            }
        } catch (e: ApiException) {
            // 12501 = the user closed the sign-in sheet: not an error.
            if (e.statusCode != 12501) CrashReporter.record("SetupLogin", e, "Google Sign-In failed (${e.statusCode})")
            BackupRepository.onDriveConnectFailed(
                if (e.statusCode == 12501) null else (e.message ?: "Google Sign-In failed (${e.statusCode})")
            )
        } catch (e: Exception) {
            CrashReporter.record("SetupLogin", e)
            BackupRepository.onDriveConnectFailed(e.message ?: "Google Sign-In failed")
        }
    }

    StepScaffold(
        ctaLabel = "Start using the app",
        onCta = onFinish,
        scrollable = false,
        ctaEnabled = connected && !finishing && !checking && !showRestorePrompt && restoreTask == null,
        ctaIcon = Icons.Default.Check,
    ) {
        Text(
            buildAnnotatedString {
                append("Sign in with\n")
                withStyle(SpanStyle(color = colors.primary)) { append("Google") }
            },
            style = MaterialTheme.typography.headlineLargeEmphasized.copy(lineHeight = 40.sp),
            color = colors.onBackground,
            modifier = Modifier.revealOnEnter(0)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "A Google account is required. It keeps your data backed up privately in your own Google Drive.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            modifier = Modifier.revealOnEnter(1)
        )

        Spacer(Modifier.weight(1f))

        Column(
            Modifier.fillMaxWidth().revealOnEnter(2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (connected) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(colors.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Check, null, tint = colors.onPrimary)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Signed in", style = MaterialTheme.typography.titleMediumEmphasized, color = colors.onPrimaryContainer)
                            if (!email.isNullOrBlank()) {
                                Text(email, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        startDriveSignIn(context, launcher)
                    },
                    enabled = !connecting,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                    modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight),
                ) {
                    if (connecting) {
                        LoadingIndicator(Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Connecting…")
                    } else {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Google")
                    }
                }
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * "We found a backup" prompt shown right after Google sign-in during first-time setup.
 * Restore pulls everything back and then asks for an app restart; Start fresh keeps setup going.
 */
@Composable
private fun RestoreBackupDialog(
    backup: ExistingBackup?,
    task: BackupTask?,
    onRestore: () -> Unit,
    onSkip: () -> Unit,
    onRestart: () -> Unit,
) {
    val context = LocalContext.current
    when (task) {
        is BackupTask.Running -> AlertDialog(
            onDismissRequest = {}, // can't be dismissed while files are being replaced
            title = { Text("Restoring your backup…") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    LoadingIndicator(Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        task.steps.getOrNull(task.stepIndex) ?: "Restoring",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {},
        )

        is BackupTask.Done -> AlertDialog(
            onDismissRequest = {}, // the restart is required to load the restored data
            title = { Text("Backup restored") },
            text = { Text("Your data is back. Restart the app to finish.") },
            confirmButton = { TextButton(onClick = onRestart) { Text("Restart app") } },
        )

        is BackupTask.Failed -> AlertDialog(
            onDismissRequest = onSkip,
            title = { Text("Couldn’t restore") },
            text = { Text(task.message) },
            confirmButton = {
                TextButton(onClick = onRestore, enabled = backup != null) { Text("Try again") }
            },
            dismissButton = { TextButton(onClick = onSkip) { Text("Start fresh") } },
        )

        else -> {
            val b = backup ?: return
            val whenText = if (b.timeMillis > 0L) {
                android.text.format.DateUtils.formatDateTime(
                    context, b.timeMillis,
                    android.text.format.DateUtils.FORMAT_SHOW_DATE or
                        android.text.format.DateUtils.FORMAT_SHOW_YEAR or
                        android.text.format.DateUtils.FORMAT_SHOW_TIME,
                )
            } else "an earlier date"
            val size = android.text.format.Formatter.formatShortFileSize(context, b.sizeBytes)
            AlertDialog(
                onDismissRequest = {}, // make the choice explicit
                title = { Text("Backup found") },
                text = {
                    Text(
                        "We found a backup in ${b.source.label} from $whenText ($size).\n\n" +
                            "Restore it to bring back your notes, people, hours and settings? " +
                            "If you start fresh, your next backup will replace it."
                    )
                },
                confirmButton = { TextButton(onClick = onRestore) { Text("Restore") } },
                dismissButton = { TextButton(onClick = onSkip) { Text("Start fresh") } },
            )
        }
    }
}
