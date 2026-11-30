@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.PersonRecord
import com.harsha.myapplication.ui.people.daysFromToday
import com.harsha.myapplication.ui.people.visitTimeMinutes
import com.harsha.myapplication.ui.theme.Motion
import com.harsha.myapplication.ui.theme.revealOnEnter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What the Home bottom sheet should say when nothing is due today or in the next 2 days.
 *
 * "Empty" is not one situation, and each one needs a different message:
 *  - [NoPeople]: a brand-new user. Teach what the sheet is for and offer the first action.
 *  - [AllClear]: everything is on track. Reassure, and peek at the next visit so it is not a dead end.
 *  - [Overdue]: nothing is due soon, but earlier visits slipped. Never say "all caught up" here.
 */
internal sealed interface HomeSheetEmpty {
    data object NoPeople : HomeSheetEmpty
    data class AllClear(val upNext: PersonRecord?) : HomeSheetEmpty
    data class Overdue(val count: Int, val mostOverdue: PersonRecord) : HomeSheetEmpty
}

/** The one visit worth surfacing under the empty state, with the section title to show above it. */
internal val HomeSheetEmpty.spotlight: PersonRecord?
    get() = when (this) {
        HomeSheetEmpty.NoPeople -> null
        is HomeSheetEmpty.AllClear -> upNext
        is HomeSheetEmpty.Overdue -> mostOverdue
    }

internal val HomeSheetEmpty.spotlightTitle: String
    get() = if (this is HomeSheetEmpty.Overdue) "Overdue" else "Up next"

/** Pure decision logic. Only call when Today and Upcoming are both empty. */
internal fun homeSheetEmpty(people: List<PersonRecord>): HomeSheetEmpty {
    if (people.isEmpty()) return HomeSheetEmpty.NoPeople

    // Inactive people and records without a date have no due date and are ignored.
    val dated = people.mapNotNull { record -> daysFromToday(record)?.let { record to it } }
    val byDayThenTime = compareBy<Pair<PersonRecord, Int>>({ it.second }, { visitTimeMinutes(it.first) })

    val overdue = dated.filter { it.second < 0 }.sortedWith(byDayThenTime)
    if (overdue.isNotEmpty()) return HomeSheetEmpty.Overdue(overdue.size, overdue.first().first)

    val next = dated.filter { it.second > 2 }.minWithOrNull(byDayThenTime)?.first
    return HomeSheetEmpty.AllClear(next)
}

/**
 * Expressive empty state for the Home bottom sheet: a layered pair of M3 shapes that spring in,
 * a short headline + supporting line, and a primary action only when there is something to start.
 */
@Composable
internal fun HomeSheetEmptyState(
    state: HomeSheetEmpty,
    onAddPerson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    val title: String
    val body: String
    when (state) {
        HomeSheetEmpty.NoPeople -> {
            title = "No visits to plan yet"
            body = "Add a return visit or Bible study and it will show up here when a visit is due."
        }
        is HomeSheetEmpty.AllClear -> {
            title = "You're all caught up"
            body = "Nothing is due today or in the next 2 days."
        }
        is HomeSheetEmpty.Overdue -> {
            title = "Nothing due soon"
            body = if (state.count == 1) {
                "Nothing is due in the next 2 days, but 1 visit is overdue."
            } else {
                "Nothing is due in the next 2 days, but ${state.count} visits are overdue."
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp, top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyBadge(state)

        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier.revealOnEnter(index = 1),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                title,
                style = typography.titleLargeEmphasized,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                body,
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp),
            )
        }

        // Only the first-run state has a "next step"; the others are informational.
        if (state is HomeSheetEmpty.NoPeople) {
            Spacer(Modifier.height(24.dp))
            val height = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = onAddPerson,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.contentPaddingFor(height),
                modifier = Modifier
                    .heightIn(min = height)
                    .revealOnEnter(index = 2),
            ) {
                Icon(
                    Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
                )
                Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
                Text("Add person", style = ButtonDefaults.textStyleFor(height))
            }
        }
    }
}

// ── Layered expressive badge ────────────────────────────────────────────────

private data class BadgeSpec(
    val icon: ImageVector,
    val accentIcon: ImageVector,
    val accentContainer: Color,
    val onAccentContainer: Color,
)

/**
 * A large Cookie9Sided tile (the same shape the Notes and People empty states use, so the
 * app reads as one family) with a smaller Cookie6Sided "status" tile tucked into its corner.
 * The big shape springs in first, the status tile follows ~140ms later.
 */
@Composable
private fun EmptyBadge(state: HomeSheetEmpty) {
    val colors = MaterialTheme.colorScheme
    val spec = when (state) {
        HomeSheetEmpty.NoPeople -> BadgeSpec(
            Icons.Default.Groups, Icons.Default.Add,
            colors.secondaryContainer, colors.onSecondaryContainer,
        )
        is HomeSheetEmpty.AllClear -> BadgeSpec(
            Icons.Default.EventAvailable, Icons.Default.Check,
            colors.tertiaryContainer, colors.onTertiaryContainer,
        )
        is HomeSheetEmpty.Overdue -> BadgeSpec(
            Icons.Default.Schedule, Icons.Default.PriorityHigh,
            colors.errorContainer, colors.onErrorContainer,
        )
    }

    // Re-run the entrance whenever the situation changes (e.g. first person added, overdue cleared).
    val variantKey = state::class
    val mainPop = remember(variantKey) { Animatable(0.6f) }
    val accentPop = remember(variantKey) { Animatable(0f) }
    LaunchedEffect(variantKey) {
        launch { mainPop.animateTo(1f, Motion.spatialDefault) }
        delay(140)
        accentPop.animateTo(1f, Motion.spatialFast)
    }

    Box(Modifier.size(120.dp)) {
        Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = colors.primaryContainer,
            modifier = Modifier
                .size(96.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    val s = mainPop.value
                    scaleX = s
                    scaleY = s
                    alpha = ((s - 0.6f) / 0.4f).coerceIn(0f, 1f)
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    spec.icon,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        Surface(
            shape = MaterialShapes.Cookie6Sided.toShape(),
            color = spec.accentContainer,
            // Sheet-coloured ring so the status tile reads as cut out of the big shape.
            border = BorderStroke(3.dp, colors.surfaceContainerLowest),
            modifier = Modifier
                .size(44.dp)
                .align(Alignment.BottomEnd)
                .graphicsLayer {
                    val s = accentPop.value
                    scaleX = s
                    scaleY = s
                    alpha = s.coerceIn(0f, 1f)
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    spec.accentIcon,
                    contentDescription = null,
                    tint = spec.onAccentContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
