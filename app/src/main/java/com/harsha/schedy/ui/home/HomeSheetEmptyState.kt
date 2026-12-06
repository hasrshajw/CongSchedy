@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.schedy.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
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
import com.harsha.schedy.data.PersonRecord
import com.harsha.schedy.ui.people.daysFromToday
import com.harsha.schedy.ui.people.visitTimeMinutes
import com.harsha.schedy.ui.theme.Motion
import com.harsha.schedy.ui.theme.AppTokens
import com.harsha.schedy.ui.theme.revealOnEnter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What the Home bottom sheet shows when there is nothing overdue, due today, or due in the next 2 days
 * (those three have their own sections, so this only appears when all of them are empty):
 *  - [NoPeople]: the user has not added any return visit or Bible study yet. First-run screen.
 *  - [AllClear]: the user has people and everything is on track. Reassure, and peek at the next visit.
 */
internal sealed interface HomeSheetEmpty {
    data object NoPeople : HomeSheetEmpty
    data class AllClear(val upNext: PersonRecord?) : HomeSheetEmpty
}

/** The one visit worth surfacing under the empty state, with the section title to show above it. */
internal val HomeSheetEmpty.spotlight: PersonRecord?
    get() = when (this) {
        HomeSheetEmpty.NoPeople -> null
        is HomeSheetEmpty.AllClear -> upNext
    }

internal val HomeSheetEmpty.spotlightTitle: String
    get() = "Up next"

/** Pure decision logic. Only call when Overdue, Today and Upcoming are all empty. */
internal fun homeSheetEmpty(people: List<PersonRecord>): HomeSheetEmpty {
    if (people.isEmpty()) return HomeSheetEmpty.NoPeople

    // Inactive people and records without a date have no due date and are ignored.
    val dated = people.mapNotNull { record -> daysFromToday(record)?.let { record to it } }
    val byDayThenTime = compareBy<Pair<PersonRecord, Int>>({ it.second }, { visitTimeMinutes(it.first) })

    val next = dated.filter { it.second > 2 }.minWithOrNull(byDayThenTime)?.first
    return HomeSheetEmpty.AllClear(next)
}

/**
 * Expressive empty state for the Home bottom sheet: a layered pair of M3 shapes that spring in,
 * and a short headline + supporting line. No button of its own: Home already has the Person action up top.
 */
@Composable
internal fun HomeSheetEmptyState(
    state: HomeSheetEmpty,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    val title: String
    val body: String
    when (state) {
        HomeSheetEmpty.NoPeople -> {
            title = "No visits to plan yet"
            body = "Tap Person above to add a return visit or Bible study. It will show up here when a visit is due."
        }
        is HomeSheetEmpty.AllClear -> {
            title = "You're all caught up"
            body = "Nothing is overdue or due in the next 2 days."
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp, top = AppTokens.SectionGap - 4.dp),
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
    val blue = homeTone(HomeToneKind.Blue)
    val yellow = homeTone(HomeToneKind.Yellow)
    val green = homeTone(HomeToneKind.Green)
    val spec = when (state) {
        HomeSheetEmpty.NoPeople -> BadgeSpec(
            Icons.Default.Groups, Icons.Default.Add,
            yellow.container, yellow.onContainer,
        )
        is HomeSheetEmpty.AllClear -> BadgeSpec(
            Icons.Default.EventAvailable, Icons.Default.Check,
            green.container, green.onContainer,
        )
    }

    // Re-run the entrance whenever the situation changes (e.g. the first person is added).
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
            color = blue.container,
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
                    tint = blue.onContainer,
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
