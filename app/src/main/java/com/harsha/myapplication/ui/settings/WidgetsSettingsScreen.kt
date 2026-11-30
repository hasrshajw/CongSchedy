@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.*
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.theme.pressScale as themePressScale
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import com.harsha.myapplication.ui.theme.revealOnEnter
import com.harsha.myapplication.widgets.AddVisitWidgetProvider
import com.harsha.myapplication.widgets.DailyTextWidgetProvider
import com.harsha.myapplication.widgets.MonthlyProgressWidgetProvider
import com.harsha.myapplication.widgets.QuickNotesWidgetProvider

// Tokens aligned with Settings / Customize App
private val ScreenMargin = 16.dp
private val SectionGap = 24.dp
private val GroupGap = 2.dp
private val GroupOuter = 28.dp
private val GroupInner = 4.dp
private val PressedCorner = 20.dp

private data class WidgetItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val description: String,
    val providerClass: Class<*>,
)

@Composable
fun WidgetsSettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val feedback = rememberAppFeedback()
    val context = LocalContext.current

    val widgets = remember {
        listOf(
            WidgetItem(
                icon = Icons.Outlined.Schedule,
                title = "Monthly progress",
                subtitle = "Hours & goal",
                description = "Shows this month’s hours against your goal. Tap to open monthly progress.",
                providerClass = MonthlyProgressWidgetProvider::class.java,
            ),
            WidgetItem(
                icon = Icons.Outlined.Book,
                title = "Daily text",
                subtitle = "Today’s scripture",
                description = "Shows today’s daily text reference and a short preview. Tap to open the full text.",
                providerClass = DailyTextWidgetProvider::class.java,
            ),
            WidgetItem(
                icon = Icons.AutoMirrored.Outlined.Notes,
                title = "Quick notes",
                subtitle = "Pinned note",
                description = "A compact notes tile. Tap to open Notes and start writing quickly.",
                providerClass = QuickNotesWidgetProvider::class.java,
            ),
            WidgetItem(
                icon = Icons.Outlined.PersonAdd,
                title = "Add person / visit",
                subtitle = "Log a visit",
                description = "One-tap shortcut to add a person or log a return visit / study.",
                providerClass = AddVisitWidgetProvider::class.java,
            ),
        )
    }

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Widgets",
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp),
        ) {
            // Intro
            Column(Modifier.revealOnEnter(index = 0, playOnceKey = "widgets-intro")) {
                Text(
                    "Home screen widgets",
                    style = typography.labelLargeEmphasized,
                    color = colors.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Add these tiles to your home screen for quick access. Long-press a widget on the home screen to resize or remove it.",
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            Spacer(Modifier.height(SectionGap))

            // Widget list
            Column(
                Modifier.revealOnEnter(index = 1, playOnceKey = "widgets-list"),
                verticalArrangement = Arrangement.spacedBy(GroupGap),
            ) {
                widgets.forEachIndexed { index, item ->
                    WidgetRow(
                        item = item,
                        first = index == 0,
                        last = index == widgets.lastIndex,
                        onAdd = {
                            feedback.click()
                            requestPinWidget(context, item.providerClass)
                        },
                    )
                }
            }

            Spacer(Modifier.height(SectionGap))

            // How to add
            Column(Modifier.revealOnEnter(index = 2, playOnceKey = "widgets-howto")) {
                Text(
                    "How to add",
                    style = typography.labelLargeEmphasized,
                    color = colors.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(GroupOuter),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HowStep("1", "Long-press an empty area on your home screen")
                        HowStep("2", "Tap Widgets (or the widgets icon)")
                        HowStep("3", "Find Ministry Assistant and choose a tile")
                        HowStep("4", "Drag it onto the home screen")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Or use the Add button on each tile above — your launcher will place it if it supports pin requests.",
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(SectionGap))

            // Quick settings note
            Column(Modifier.revealOnEnter(index = 3, playOnceKey = "widgets-qs")) {
                Text(
                    "Quick menu",
                    style = typography.labelLargeEmphasized,
                    color = colors.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(GroupOuter),
                    color = colors.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        feedback.click()
                        // Open system quick-settings edit if possible; otherwise open settings
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                ) {
                    ListItem(
                        headlineContent = {
                            Text(
                                "Notification & quick tiles",
                                style = typography.bodyLargeEmphasized,
                            )
                        },
                        supportingContent = {
                            Text(
                                "Add action buttons from notifications, or pin a quick-settings tile for one-tap access to log a visit.",
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        },
                        leadingContent = {
                            Surface(
                                shape = MaterialShapes.Cookie6Sided.toShape(),
                                color = colors.primaryContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Widgets,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        },
                        trailingContent = {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}

@Composable
private fun HowStep(number: String, text: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = CircleShape,
            color = colors.primaryContainer,
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer)
            }
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
    }
}

@Composable
private fun WidgetRow(
    item: WidgetItem,
    first: Boolean,
    last: Boolean,
    onAdd: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(
        if (pressed) PressedCorner else if (first) GroupOuter else GroupInner,
        spec,
        label = "wTop",
    )
    val bottom by animateDpAsState(
        if (pressed) PressedCorner else if (last) GroupOuter else GroupInner,
        spec,
        label = "wBottom",
    )
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)

    Surface(
        onClick = onAdd,
        shape = shape,
        color = colors.surfaceContainerLow,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .themePressScale(interaction, pressedScale = 0.98f),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = colors.primaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(item.icon, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = typography.bodyLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    item.subtitle,
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.description,
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onAdd,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }
    }
}

/** Requests the launcher to pin the given widget (API 26+). Falls back to a no-op toast path. */
private fun requestPinWidget(context: android.content.Context, providerClass: Class<*>) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val mgr = AppWidgetManager.getInstance(context)
    if (!mgr.isRequestPinAppWidgetSupported) return
    val cn = ComponentName(context, providerClass)
    mgr.requestPinAppWidget(cn, null, null)
}
