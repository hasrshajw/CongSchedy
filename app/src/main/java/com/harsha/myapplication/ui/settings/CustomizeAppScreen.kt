@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.harsha.myapplication.ui.meetings.MeetingTimingCards
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.harsha.myapplication.data.FeedbackRepository
import com.harsha.myapplication.data.HomeCard
import com.harsha.myapplication.data.HomeLayout
import com.harsha.myapplication.data.HomeLayoutRepository
import com.harsha.myapplication.data.HomeStart
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.theme.Motion
import com.harsha.myapplication.ui.theme.AppTokens
import com.harsha.myapplication.ui.theme.pressScale as themePressScale
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import com.harsha.myapplication.ui.theme.revealOnEnter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ───────────────────────────── Tokens (same family as Settings / Notifications) ─────────────────────────────
private val CsScreenMargin = AppTokens.ScreenMargin
private val CsSectionGap = AppTokens.SectionGap
private val CsGroupGap = AppTokens.GroupGap
private val CsGroupOuter = AppTokens.GroupOuter
private val CsGroupInner = AppTokens.GroupInner
private val CsPressedCorner = AppTokens.PressedCorner

/** Every reorderable row has this exact height, so slots can be computed without measuring. */
private val CsRowHeight = 76.dp

// ───────────────────────────── Home cards ─────────────────────────────

private data class HomeCardMeta(val icon: ImageVector, val title: String, val subtitle: String)

private fun HomeCard.meta(): HomeCardMeta = when (this) {
    HomeCard.DailyText -> HomeCardMeta(Icons.Outlined.Book, "Daily text", "Today's scripture")
    HomeCard.Ministry -> HomeCardMeta(Icons.Outlined.Schedule, "Ministry card", "Monthly hours and goal")
    HomeCard.Notes -> HomeCardMeta(Icons.AutoMirrored.Outlined.Notes, "Notes card", "Your pinned study note")
}

// ───────────────────────────── Screen ─────────────────────────────

@Composable
fun CustomizeAppScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val feedback = rememberAppFeedback()

    // Live prefs from the repository (Compose state → recomposes on change).
    val prefs = FeedbackRepository.prefs
    val soundEffectsEnabled = prefs.soundEffectsEnabled
    val hapticLevel = prefs.hapticLevel

    val layout = HomeLayoutRepository.layout

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Customize App",
                navigationIcon = {
                    StudyBarIconButton(
                        onClick = {
                            feedback.click()
                            onBack()
                        },
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                },
            )
        },
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CsScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp)
        ) {
            // ── Meetings ──
            Column(Modifier.revealOnEnter(index = 0, playOnceKey = "custom-meetings")) {
                CsSectionHeader("Meetings")
                CsSectionCaption("Tap a meeting to set its date and time")
                Spacer(Modifier.height(8.dp))
                MeetingTimingCards()
            }

            Spacer(Modifier.height(CsSectionGap))

            // ── Home screen cards ──
            Column(Modifier.revealOnEnter(index = 1, playOnceKey = "custom-home")) {
                CsSectionHeader("Home screen")
                CsSectionCaption("Drag the handle to reorder. Home follows this order. At least one card stays on.")
                Spacer(Modifier.height(8.dp))
                // Reorder rows + "Open on" form ONE connected group (2dp gaps, outer corners only at the ends).
                Column(verticalArrangement = Arrangement.spacedBy(CsGroupGap)) {
                    HomeCardsReorderList(layout)
                    StartCardPicker(layout)
                }
            }

            Spacer(Modifier.height(CsSectionGap))

            // ── Sound & feedback ──
            Column(Modifier.revealOnEnter(index = 2, playOnceKey = "custom-sound")) {
                CsSectionHeader("Sound & feedback")
                CsSectionCaption("Sounds and vibration when you tap")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(CsGroupGap)) {
                    CsSwitchRow(
                        first = true,
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = "UI sound effects",
                        subtitle = "Subtle sounds on taps and button presses",
                        checked = soundEffectsEnabled,
                        onCheckedChange = {
                            FeedbackRepository.setSoundEffectsEnabled(it)
                            // Preview the new setting immediately.
                            if (it) feedback.click()
                        }
                    )
                    HapticCard(
                        level = hapticLevel,
                        onSelect = { level ->
                            FeedbackRepository.setHapticLevel(level)
                            // Preview the chosen level.
                            when (level) {
                                1 -> feedback.tick()
                                2 -> feedback.confirm()
                                else -> Unit
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CsSectionCaption(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp)
    )
}

/** Connected Material 3 toggle-button group (same control as Theme mode in Appearance). */
@Composable
private fun CsChoiceGroup(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        labels.forEachIndexed { index, label ->
            ToggleButton(
                checked = index == selectedIndex,
                onCheckedChange = { onSelect(index) },
                modifier = Modifier.weight(1f),
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
            ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

// ───────────────────────────── Reorderable Home cards ─────────────────────────────

/**
 * The three Home cards as one grouped list. Each row has a switch (show / hide) and a drag handle.
 *
 * Rows are stacked in a fixed-height Box and positioned by translation, one slot per row. While a row
 * is dragged the others spring into the slot they would take; on release the new order is saved to
 * [HomeLayoutRepository] and the dragged row settles into its slot.
 */
@Composable
private fun HomeCardsReorderList(layout: HomeLayout) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val feedback = rememberAppFeedback()
    val scope = rememberCoroutineScope()

    val stepPx = with(density) { (CsRowHeight + CsGroupGap).toPx() }
    val order = layout.order
    val lastIndex = order.lastIndex
    val onlyOneVisible = layout.visibleCards.size == 1

    var draggedCard by remember { mutableStateOf<HomeCard?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var lastTarget by remember { mutableIntStateOf(-1) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    val draggedIndex = draggedCard?.let { order.indexOf(it) } ?: -1
    val targetIndex = if (draggedIndex >= 0) {
        (draggedIndex + (dragY / stepPx).roundToInt()).coerceIn(0, lastIndex)
    } else -1

    Box(
        Modifier
            .fillMaxWidth()
            .height(CsRowHeight * order.size + CsGroupGap * (order.size - 1))
    ) {
        order.forEachIndexed { index, card ->
            key(card) {
                val indexState by rememberUpdatedState(index)
                val isDragged = card == draggedCard
                val visible = layout.isVisible(card)

                // The slot this row currently occupies (differs from `index` while another row is dragged).
                val displayIndex = when {
                    isDragged -> targetIndex
                    draggedIndex < 0 -> index
                    index in (draggedIndex + 1)..targetIndex -> index - 1
                    index in targetIndex..(draggedIndex - 1) -> index + 1
                    else -> index
                }
                val slotY by animateFloatAsState(
                    targetValue = displayIndex * stepPx,
                    animationSpec = Motion.spatialFast,
                    label = "slotY"
                )

                HomeCardRow(
                    meta = card.meta(),
                    first = displayIndex == 0,
                    last = false,   // the "Open on" card follows, so the group continues
                    lifted = isDragged,
                    checked = visible,
                    switchEnabled = !(visible && onlyOneVisible),
                    onCheckedChange = {
                        feedback.select()
                        HomeLayoutRepository.setVisible(card, it)
                    },
                    onDragStart = {
                        settleJob?.cancel()
                        settleJob = null
                        dragY = 0f
                        draggedCard = card
                        lastTarget = indexState
                        feedback.heavy()
                    },
                    onDrag = { dy ->
                        dragY += dy
                        val t = (indexState + (dragY / stepPx).roundToInt()).coerceIn(0, lastIndex)
                        if (t != lastTarget) {
                            lastTarget = t
                            feedback.tick()
                        }
                    },
                    onDragEnd = {
                        val from = indexState
                        val to = (from + (dragY / stepPx).roundToInt()).coerceIn(0, lastIndex)
                        // Keep the row exactly where it is on screen, then ease it into its slot.
                        val residual = dragY - (to - from) * stepPx
                        if (to != from) {
                            HomeLayoutRepository.move(from, to)
                            feedback.confirm()
                        }
                        dragY = residual
                        settleJob?.cancel()
                        settleJob = scope.launch {
                            Animatable(residual).animateTo(0f, Motion.spatialFast) { dragY = value }
                            draggedCard = null
                        }
                    },
                    onMoveBy = { delta ->
                        val to = (indexState + delta).coerceIn(0, lastIndex)
                        if (to != indexState) {
                            HomeLayoutRepository.move(indexState, to)
                            feedback.tick()
                        }
                    },
                    modifier = Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) indexState * stepPx + dragY else slotY
                        }
                )
            }
        }
    }
}

@Composable
private fun HomeCardRow(
    meta: HomeCardMeta,
    first: Boolean,
    last: Boolean,
    lifted: Boolean,
    checked: Boolean,
    switchEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveBy: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(
        if (lifted || pressed) CsPressedCorner else if (first) CsGroupOuter else CsGroupInner,
        spec, label = "rowTop"
    )
    val bottom by animateDpAsState(
        if (lifted || pressed) CsPressedCorner else if (last) CsGroupOuter else CsGroupInner,
        spec, label = "rowBottom"
    )
    val shape = RoundedCornerShape(
        topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom
    )
    val liftScale by animateFloatAsState(
        if (lifted) 1.03f else 1f, Motion.spatialFast, label = "rowLiftScale"
    )
    val elevation by animateDpAsState(
        if (lifted) 10.dp else 0.dp, spec, label = "rowElevation"
    )
    val container by animateColorAsState(
        if (lifted) colors.surfaceContainerHigh else colors.surfaceContainerLow,
        Motion.effectsDefault(), label = "rowContainer"
    )
    val well by animateColorAsState(
        if (checked) colors.primaryContainer else colors.surfaceContainerHighest,
        Motion.effectsDefault(), label = "rowWell"
    )
    val tint by animateColorAsState(
        if (checked) colors.onPrimaryContainer else colors.onSurfaceVariant,
        Motion.effectsDefault(), label = "rowTint"
    )

    val dragStartState by rememberUpdatedState(onDragStart)
    val dragState by rememberUpdatedState(onDrag)
    val dragEndState by rememberUpdatedState(onDragEnd)

    Surface(
        onClick = { if (switchEnabled) onCheckedChange(!checked) },
        interactionSource = interaction,
        shape = shape,
        color = container,
        shadowElevation = elevation,
        modifier = modifier
            .fillMaxWidth()
            .height(CsRowHeight)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
            }
    ) {
        ListItem(
            headlineContent = {
                Text(
                    meta.title,
                    style = typography.bodyLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            supportingContent = {
                Text(
                    if (checked) meta.subtitle else "Hidden from Home",
                    style = typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingContent = {
                Surface(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    color = well,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(meta.icon, null, tint = tint, modifier = Modifier.size(24.dp))
                    }
                }
            },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Switch(
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        enabled = switchEnabled,
                        thumbContent = {
                            Icon(
                                if (checked) Icons.Default.Check else Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        }
                    )
                    // Drag handle. Screen-reader users get Move up / Move down instead.
                    Box(
                        Modifier
                            .size(44.dp)
                            .semantics {
                                contentDescription = "Reorder ${meta.title}"
                                customActions = listOf(
                                    CustomAccessibilityAction("Move up") { onMoveBy(-1); true },
                                    CustomAccessibilityAction("Move down") { onMoveBy(1); true },
                                )
                            }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { dragStartState() },
                                    onDragEnd = { dragEndState() },
                                    onDragCancel = { dragEndState() },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragState(amount.y)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.DragHandle,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = colors.onSurface,
                supportingColor = colors.onSurfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ───────────────────────────── Start card ─────────────────────────────

/** Chooses which Home card the app opens on (first / center / last of the visible cards). */
@Composable
private fun StartCardPicker(layout: HomeLayout) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val feedback = rememberAppFeedback()
    val target = layout.visibleCards.getOrNull(layout.startIndex())
    val options = HomeStart.values()

    Surface(
        shape = RoundedCornerShape(
            topStart = CsGroupInner, topEnd = CsGroupInner,
            bottomStart = CsGroupOuter, bottomEnd = CsGroupOuter
        ),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Open on", style = typography.bodyLargeEmphasized, color = colors.onSurface)
                Text(
                    if (target != null) "Home starts on the ${target.meta().title.lowercase()}"
                    else "Choose which card Home starts on",
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            CsChoiceGroup(
                labels = options.map { it.label },
                selectedIndex = options.indexOf(layout.start),
                onSelect = { index ->
                    feedback.select()
                    HomeLayoutRepository.setStart(options[index])
                }
            )
        }
    }
}

// ───────────────────────────── Sound & feedback ─────────────────────────────

@Composable
private fun CsSwitchRow(
    first: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(
        if (pressed) CsPressedCorner else if (first) CsGroupOuter else CsGroupInner,
        spec, label = "switchTop"
    )
    val bottom by animateDpAsState(
        if (pressed) CsPressedCorner else CsGroupInner,
        spec, label = "switchBottom"
    )
    val well by animateColorAsState(
        if (checked) colors.primaryContainer else colors.surfaceContainerHighest,
        Motion.effectsDefault(), label = "switchWell"
    )
    val tint by animateColorAsState(
        if (checked) colors.onPrimaryContainer else colors.onSurfaceVariant,
        Motion.effectsDefault(), label = "switchTint"
    )

    Surface(
        onClick = { onCheckedChange(!checked) },
        interactionSource = interaction,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
        color = colors.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .themePressScale(interaction, pressedScale = 0.98f)
    ) {
        ListItem(
            headlineContent = { Text(title, style = typography.bodyLargeEmphasized, maxLines = 1) },
            supportingContent = { Text(subtitle, style = typography.bodyMedium, maxLines = 2) },
            leadingContent = {
                Surface(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    color = well,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
                    }
                }
            },
            trailingContent = {
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    thumbContent = {
                        Icon(
                            if (checked) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                )
            },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = colors.onSurface,
                supportingColor = colors.onSurfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HapticCard(level: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val well by animateColorAsState(
        if (level > 0) colors.primaryContainer else colors.surfaceContainerHighest,
        Motion.effectsDefault(), label = "hapticWell"
    )
    val tint by animateColorAsState(
        if (level > 0) colors.onPrimaryContainer else colors.onSurfaceVariant,
        Motion.effectsDefault(), label = "hapticTint"
    )
    Surface(
        shape = RoundedCornerShape(
            topStart = CsGroupInner, topEnd = CsGroupInner,
            bottomStart = CsGroupOuter, bottomEnd = CsGroupOuter
        ),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    color = well,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Vibration, null, tint = tint, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Haptic feedback", style = typography.bodyLargeEmphasized, color = colors.onSurface)
                    Text(
                        "How strongly the app vibrates when you interact",
                        style = typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            CsChoiceGroup(
                labels = listOf("Off", "Subtle", "Expressive"),
                selectedIndex = level,
                onSelect = onSelect
            )
        }
    }
}
