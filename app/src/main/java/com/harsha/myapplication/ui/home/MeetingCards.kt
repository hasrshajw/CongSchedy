@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.harsha.myapplication.ui.theme.AppTokens
import com.harsha.myapplication.ui.theme.pressScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.Meeting


/**
 * Exact replica of the "Blocked by Android" card (NotificationProblemCard) in the primary colours:
 * 28dp corners, 16/12/14/14 padding, 44dp Cookie6Sided tile with a 22dp icon, 14dp gaps, title +
 * small message, trailing action. The setup prompt and the meeting-day card both use it, so they match.
 */
@Composable
private fun MeetingProblemStyleCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    action: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val body: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = AppTokens.ScreenMargin, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = colors.primary,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = typography.titleSmallEmphasized)
                Text(
                    message,
                    style = typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            action()
        }
    }
    val shape = RoundedCornerShape(AppTokens.GroupOuter)
    val interaction = remember { MutableInteractionSource() }
    val m = modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.pressScale(interaction, pressedScale = 0.98f) else Modifier)
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer, interactionSource = interaction, modifier = m, content = body)
    } else {
        Surface(shape = shape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer, modifier = m, content = body)
    }
}

/** One-time prompt on Home until meetings are set up. */
@Composable
internal fun MeetingSetupCard(
    onSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    MeetingProblemStyleCard(
        title = "Set up meetings",
        message = "Get a reminder before each meeting",
        modifier = modifier,
    ) {
        FilledTonalButton(
            onClick = onSetup,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) { Text("Setup", style = MaterialTheme.typography.labelLargeEmphasized) }
    }
}

/** Shown only on a meeting day. Same card as the setup prompt; tapping opens today's meeting note. */
@Composable
internal fun MeetingDayCard(
    meetings: List<Meeting>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    MeetingProblemStyleCard(
        title = "Meeting today",
        message = "Tap to open your meeting notes",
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
