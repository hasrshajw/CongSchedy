@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.Meeting
import com.harsha.myapplication.ui.meetings.formatTime

private val CardMargin = 16.dp

private val CardCorner = 20.dp
private val TileSize = 44.dp
private val TileIcon = 22.dp

/** Shared compact layout for the setup prompt and the meeting-day card: same card, same icon tile, trailing action. */
@Composable
private fun MeetingRowCard(
    container: Color,
    content: Color,
    tile: Color,
    onTile: Color,
    tileShape: Shape,
    title: String,
    subtitle: String,
    caption: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    action: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val body: @Composable () -> Unit = {
        Row(
            Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(shape = tileShape, color = tile, modifier = Modifier.size(TileSize)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, tint = onTile, modifier = Modifier.size(TileIcon))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmallEmphasized)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.85f), maxLines = 1)
                if (caption != null) {
                    Text(caption, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.7f), maxLines = 1)
                }
            }
            action()
        }
    }
    val m = modifier.fillMaxWidth().padding(horizontal = CardMargin)
    if (onClick != null) {
        Surface(onClick = onClick, shape = RoundedCornerShape(CardCorner), color = container, contentColor = content, modifier = m, content = body)
    } else {
        Surface(shape = RoundedCornerShape(CardCorner), color = container, contentColor = content, modifier = m, content = body)
    }
}

/** One-time prompt on Home until meetings are set up. No close button: the setup screen has "Skip for now". */
@Composable
internal fun MeetingSetupCard(
    onSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    MeetingRowCard(
        container = colors.tertiaryContainer,
        content = colors.onTertiaryContainer,
        tile = colors.tertiary,
        onTile = colors.onTertiary,
        tileShape = MaterialShapes.Cookie6Sided.toShape(),
        title = "Set up meetings",
        subtitle = "Get a reminder before each meeting",
        caption = null,
        modifier = modifier,
    ) {
        Button(
            onClick = onSetup,
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
        ) { Text("Setup", style = MaterialTheme.typography.labelLargeEmphasized) }
    }
}

/** Shown only on a meeting day (same size as the setup prompt). Tapping it opens today's meeting note. */
@Composable
internal fun MeetingDayCard(
    meetings: List<Meeting>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    MeetingRowCard(
        container = colors.primaryContainer,
        content = colors.onPrimaryContainer,
        tile = colors.primary,
        onTile = colors.onPrimary,
        tileShape = MaterialShapes.Cookie9Sided.toShape(),
        title = "Meeting today",
        subtitle = meetings.joinToString("  ·  ") { "${it.slot.label} ${formatTime(it.minutes)}" },
        caption = "Tap to open your meeting notes",
        modifier = modifier,
        onClick = onClick,
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open meeting notes")
        }
    }
}
