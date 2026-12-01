@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.*
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.theme.pressScale as themePressScale
import com.harsha.myapplication.ui.theme.AppTokens
import com.harsha.myapplication.ui.theme.rememberAppFeedback
import com.harsha.myapplication.ui.theme.revealOnEnter
import com.harsha.myapplication.widgets.AddVisitWidgetProvider
import com.harsha.myapplication.widgets.DailyTextWidgetProvider
import com.harsha.myapplication.widgets.QuickNotesWidgetProvider

// Tokens aligned with Settings / NotificationSettings / ImportBible
private val ScreenMargin = AppTokens.ScreenMargin
private val SectionGap = AppTokens.SectionGap
private val GroupGap = AppTokens.GroupGap
private val GroupOuter = AppTokens.GroupOuter
private val GroupInner = AppTokens.GroupInner
private val PressedCorner = AppTokens.PressedCorner

private data class WidgetItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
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
                icon = Icons.Outlined.Book,
                title = "Daily text",
                subtitle = "Today’s scripture",
                providerClass = DailyTextWidgetProvider::class.java,
            ),
            WidgetItem(
                icon = Icons.AutoMirrored.Outlined.Notes,
                title = "Quick notes",
                subtitle = "Pinned note",
                providerClass = QuickNotesWidgetProvider::class.java,
            ),
            WidgetItem(
                icon = Icons.Outlined.PersonAdd,
                title = "Add person",
                subtitle = "Log a visit",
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
            Text(
                "Home screen",
                style = typography.labelLargeEmphasized,
                color = colors.primary,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .revealOnEnter(index = 0, playOnceKey = "widgets-label"),
            )
            Spacer(Modifier.height(8.dp))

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
        }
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

/** Requests the launcher to pin the given widget (API 26+). */
private fun requestPinWidget(context: android.content.Context, providerClass: Class<*>) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val mgr = AppWidgetManager.getInstance(context)
    if (!mgr.isRequestPinAppWidgetSupported) return
    val cn = ComponentName(context, providerClass)
    mgr.requestPinAppWidget(cn, null, null)
}
