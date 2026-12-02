@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.legal

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.ui.theme.AppShapes
import com.harsha.myapplication.ui.theme.AppTokens
import com.harsha.myapplication.ui.theme.ShapeLargeIncreased
import com.harsha.myapplication.ui.theme.revealOnEnter
import com.harsha.myapplication.ui.components.ExpressiveBackButton
import com.harsha.myapplication.ui.components.StudyTopBar

private val ScreenMargin = AppTokens.ScreenMargin
private val SectionGap = AppTokens.SectionGap

private data class PrivacySection(
    val id: Int,
    val title: String,
    val content: String
)

private val privacySections = listOf(
    PrivacySection(
        1,
        "1. Overview & core commitment",
        "Ministry Assistant is built local-first. Your notes, scripture references, people directory, visit logs, hours, meeting settings, and imported Bibles are stored on your device by default. We do not sell your data. We do not build advertising profiles from your study content."
    ),
    PrivacySection(
        2,
        "2. Information stored on your device",
        "The App stores: study notes and attachments, folders and categories, people records and visit history, monthly hours and goals, daily text content you download, meeting day/time preferences, appearance and notification preferences, optional app lock (PIN / biometric) settings, and any Bible publications you import. This data stays in the App's private storage unless you export it or enable a backup you control."
    ),
    PrivacySection(
        3,
        "3. Optional Google Drive backup",
        "If you choose to connect Google Drive, the App can upload a backup snapshot into Google's appDataFolder space (hidden from your normal Drive file list and accessible only to this App with the drive.appdata scope). Sign-in and backup are user-initiated. You can disconnect and delete backups from within the App or via your Google account settings."
    ),
    PrivacySection(
        4,
        "4. Notifications and device permissions",
        "With your permission, the App may schedule local reminders (return visits, daily text, meeting times, monthly goal prompts) using the system AlarmManager and notification channels. Notification permission is optional. The App does not require continuous location access for its core features."
    ),
    PrivacySection(
        5,
        "5. Optional diagnostics and Firebase services",
        "If you enable anonymous crash reporting, limited diagnostic information (device model, OS version, stack traces) may be sent via Firebase Crashlytics to help fix bugs. Firebase Analytics or Remote Config, if active, are used only for product stability and configuration—not for selling personal profiles. Push messaging (FCM), if used, delivers operational notifications you opted into. You can turn crash reporting off in Privacy controls where provided."
    ),
    PrivacySection(
        6,
        "6. Security features",
        "Optional app lock (PIN and/or biometric) protects opening the App on your device. Biometric data is processed by the Android system and is never sent to our servers. Standard Android sandboxing isolates App data from other apps."
    ),
    PrivacySection(
        7,
        "7. Third-party content you import",
        "Bible files and other publications you import are stored locally under your control. The App does not upload those files to our servers. Copyright and licence rules of the original publishers still apply to that material."
    ),
    PrivacySection(
        8,
        "8. Your rights and controls",
        "You own your data. You may export notes and records where the App provides export, clear local App data, revoke Google Drive access, disable notifications, and uninstall the App at any time. Clearing App data or uninstalling removes local storage on that device (cloud backups you created remain until you delete them)."
    ),
    PrivacySection(
        9,
        "9. Children and age",
        "The App is intended for general personal organisation. If you are a parent or guardian, supervise use by minors and ensure any personal notes or contacts they store are appropriate."
    ),
    PrivacySection(
        10,
        "10. Changes and contact",
        "We may update this Privacy Policy as features evolve. The in-App version shows the current effective date. For privacy questions, use the contact options in the About section of the App."
    )
)

@Composable
fun PrivacyScreen(
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    var crashReportingEnabled by rememberSaveable { mutableStateOf(false) }
    var expandedSectionId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var exportSuccessMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Privacy Policy",
                navigationIcon = {
                    ExpressiveBackButton(onClick = onBack)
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
                .padding(horizontal = ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp)
        ) {
            Card(
                shape = ShapeLargeIncreased,
                colors = CardDefaults.cardColors(
                    containerColor = colors.tertiaryContainer,
                    contentColor = colors.onTertiaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .revealOnEnter(index = 0, playOnceKey = "privacy-hero")
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.tertiary,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = colors.onTertiary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Local-first by design",
                            style = typography.titleLarge,
                            color = colors.onTertiaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Notes, people, hours and Bibles stay on your phone. Optional Drive backup and diagnostics only run when you choose them.",
                            style = typography.bodyMedium,
                            color = colors.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(SectionGap))

            Column(Modifier.revealOnEnter(index = 1, playOnceKey = "privacy-pillars")) {
                SectionHeader("Privacy highlights")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrivacyPillarCard(
                        title = "On-device",
                        subtitle = "Local storage",
                        icon = Icons.Outlined.Lock,
                        modifier = Modifier.weight(1f)
                    )
                    PrivacyPillarCard(
                        title = "No ads",
                        subtitle = "No trackers sold",
                        icon = Icons.Outlined.Security,
                        modifier = Modifier.weight(1f)
                    )
                    PrivacyPillarCard(
                        title = "You control",
                        subtitle = "Export & delete",
                        icon = Icons.Outlined.FolderZip,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(SectionGap))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.revealOnEnter(index = 2, playOnceKey = "privacy-sections")
            ) {
                SectionHeader("Policy details")
                Spacer(Modifier.height(4.dp))

                privacySections.forEach { section ->
                    val isExpanded = expandedSectionId == section.id
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = colors.surfaceContainerLow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .clickable {
                                    expandedSectionId = if (isExpanded) null else section.id
                                }
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = section.title,
                                    style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    tint = colors.onSurfaceVariant
                                )
                            }

                            if (isExpanded) {
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = section.content,
                                    style = typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(SectionGap))

            Column(Modifier.revealOnEnter(index = 3, playOnceKey = "privacy-controls")) {
                SectionHeader("Data controls & diagnostics")
                Spacer(Modifier.height(8.dp))

                Card(
                    shape = AppShapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Anonymous crash reporting", style = typography.bodyLarge)
                                Text(
                                    "Send crash logs to help us fix bugs. No study notes or contacts included.",
                                    style = typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = crashReportingEnabled,
                                onCheckedChange = { crashReportingEnabled = it },
                                thumbContent = {
                                    Icon(
                                        if (crashReportingEnabled) Icons.Default.Check else Icons.Default.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        }

                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

                        Button(
                            onClick = {
                                exportSuccessMessage = "Export started — check Downloads when complete."
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Export personal data")
                        }

                        exportSuccessMessage?.let { msg ->
                            Text(
                                msg,
                                style = typography.bodySmall,
                                color = colors.primary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(SectionGap))

            OutlinedButton(
                onClick = { showDeleteDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.error
                ),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    brush = androidx.compose.ui.graphics.SolidColor(colors.error.copy(alpha = 0.5f))
                ),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .revealOnEnter(index = 4, playOnceKey = "privacy-purge")
            ) {
                Icon(
                    Icons.Default.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Clear all local app data", style = typography.labelLarge)
            }
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Clear all app data?") },
                text = {
                    Text("This permanently removes local notes, people, hours, and preferences on this device. Optional Drive backups are not deleted until you remove them separately.")
                },
                confirmButton = {
                    TextButton(onClick = { showDeleteDialog = false }, shapes = ButtonDefaults.shapes()) {
                        Text("Delete everything", color = colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }, shapes = ButtonDefaults.shapes()) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun PrivacyPillarCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(title, style = typography.labelLarge, color = colors.onSurface)
            Text(subtitle, style = typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp)
    )
}
