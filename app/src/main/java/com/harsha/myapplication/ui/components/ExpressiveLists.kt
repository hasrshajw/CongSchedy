@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.ui.theme.AppTokens
import com.harsha.myapplication.ui.theme.pressScale

/**
 * Shared Material 3 Expressive list primitives (Critical Consistency P2).
 *
 * Use these instead of re-implementing grouped lists / icon wells / empty states
 * so Settings, People, Notes, Backup, Profile, etc. stay visually identical.
 */

/** Position of a row inside a grouped list — drives outer vs inner corner radii. */
data class GroupPos(val first: Boolean, val last: Boolean) {
    companion object {
        fun of(index: Int, size: Int) = GroupPos(first = index == 0, last = index == size - 1)
    }
}

/** Section label above a grouped list (Settings-style). */
@Composable
fun ExpressiveSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMediumEmphasized,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 8.dp),
    )
}

/**
 * Stacks [items] with [AppTokens.GroupGap] and supplies each row a [GroupPos]
 * so corners morph correctly (large outer, tight inner joins).
 */
@Composable
fun <T> ExpressiveGroupedList(
    items: List<T>,
    modifier: Modifier = Modifier,
    row: @Composable (item: T, pos: GroupPos) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTokens.GroupGap),
    ) {
        items.forEachIndexed { index, item ->
            row(item, GroupPos.of(index, items.size))
        }
    }
}

/** Group shape whose corners spring to [AppTokens.PressedCorner] while pressed. */
@Composable
fun rememberGroupShape(pos: GroupPos, pressed: Boolean): Shape {
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(
        if (pressed) AppTokens.PressedCorner else if (pos.first) AppTokens.GroupOuter else AppTokens.GroupInner,
        spec,
        label = "groupTopCorner",
    )
    val bottom by animateDpAsState(
        if (pressed) AppTokens.PressedCorner else if (pos.last) AppTokens.GroupOuter else AppTokens.GroupInner,
        spec,
        label = "groupBottomCorner",
    )
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * Standard expressive leading icon well: MaterialShapes cookie on secondaryContainer.
 * Use on list rows, person cards, and settings tiles for a consistent family look.
 */
@Composable
fun ExpressiveIconWell(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = AppTokens.IconWellSize,
    iconSize: Dp = AppTokens.IconWellIconSize,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSecondaryContainer,
    shape: Shape = MaterialShapes.Cookie6Sided.toShape(),
) {
    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Expressive settings-style row: morphing group corners, press scale, cookie icon well.
 * Optional [selected] switches to secondaryContainer; optional chevron or custom [trailing].
 */
@Composable
fun ExpressiveListRow(
    pos: GroupPos,
    leadingIcon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    showChevron: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = rememberGroupShape(pos, pressed)

    val container by animateColorAsState(
        targetValue = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "expressiveRowContainer",
    )
    val content = if (selected) colors.onSecondaryContainer else colors.onSurface
    val secondary = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    title,
                    style = if (selected) typography.bodyLargeEmphasized else typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = subtitle?.let {
                {
                    Text(
                        it,
                        style = typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            leadingContent = {
                if (leading != null) leading()
                else ExpressiveIconWell(icon = leadingIcon)
            },
            trailingContent = {
                when {
                    trailing != null -> trailing()
                    showChevron -> Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                    )
                }
            },
            colors = ListItemDefaults.colors(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                headlineColor = content,
                supportingColor = secondary,
                trailingIconColor = secondary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Shared empty state used by People, Notes, and similar list screens.
 * Cookie-shaped icon well + emphasized title + supporting line.
 */
@Composable
fun AppEmptyState(
    title: String,
    supporting: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = colors.primaryContainer,
            modifier = Modifier.size(96.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = typography.titleMediumEmphasized,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            supporting,
            style = typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Selection ring with check that pops in — shared for Bible translation pickers, etc. */
@Composable
fun ExpressiveSelectionMark(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val fill by animateColorAsState(
        if (selected) colors.primary else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = motion.defaultEffectsSpec(),
        label = "markFill",
    )
    val ring by animateColorAsState(
        if (selected) colors.primary else colors.outline,
        animationSpec = motion.defaultEffectsSpec(),
        label = "markRing",
    )
    Surface(
        shape = CircleShape,
        color = fill,
        border = BorderStroke(2.dp, ring),
        modifier = Modifier.size(26.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedVisibility(
                visible = selected,
                enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
