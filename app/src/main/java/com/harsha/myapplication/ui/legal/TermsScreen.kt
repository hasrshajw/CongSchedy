@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.legal

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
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
import com.harsha.myapplication.ui.theme.revealOnEnter
import com.harsha.myapplication.ui.components.ExpressiveBackButton
import com.harsha.myapplication.ui.components.StudyTopBar

private val ScreenMargin = AppTokens.ScreenMargin
private val SectionGap = AppTokens.SectionGap

private data class TermsSection(
    val id: Int,
    val title: String,
    val content: String
)

private val termsSections = listOf(
    TermsSection(
        1,
        "1. Acceptance of Terms",
        "By downloading, installing, or using Ministry Assistant (\"the App\"), you agree to these Terms and Conditions. If you do not agree, do not use the App. Continued use after changes means you accept the updated terms."
    ),
    TermsSection(
        2,
        "2. Nature of the App",
        "Ministry Assistant is an independent, unofficial personal productivity tool for organising Bible study, field service notes, return visits, hours, meetings, and related records. It is not affiliated with, endorsed by, or sponsored by any religious organisation, publisher, or official body."
    ),
    TermsSection(
        3,
        "3. Licence to use",
        "We grant you a personal, non-exclusive, non-transferable, revocable licence to use the App on devices you own or control, solely for personal study and ministry organisation. You may not reverse-engineer, redistribute, or use the App for commercial services without written permission."
    ),
    TermsSection(
        4,
        "4. Your content and data ownership",
        "Notes, folders, people records, visit logs, hours, meeting settings, imported Bible files, images, and other content you create or import remain yours. The App does not claim ownership of your data. You are responsible for backing up important information (including optional Google Drive app-data backups)."
    ),
    TermsSection(
        5,
        "5. Scripture and third-party content",
        "Bible texts, publications, and other materials you import (for example .jwpub files) remain subject to the copyright and licence terms of their respective rights holders. You are solely responsible for ensuring you have the right to import and use that material on your device. The App does not supply official scripture publications."
    ),
    TermsSection(
        6,
        "6. Features and offline design",
        "Core features (notes with scripture detection, people directory, daily text, hours goals, meetings, local Bible reader) are designed to work offline with data stored on your device. Optional features may require network access and your consent (for example Google Drive backup to the app-data folder, crash diagnostics, or push messaging). Availability of optional services may change."
    ),
    TermsSection(
        7,
        "7. Acceptable use",
        "You agree not to misuse the App, attempt to interfere with its operation, or use it in any way that violates applicable law. You must not use the App to store or process content that is illegal or that you are not entitled to hold."
    ),
    TermsSection(
        8,
        "8. Disclaimer of warranties",
        "The App is provided \"AS IS\" and \"AS AVAILABLE\" without warranties of any kind, express or implied, including merchantability, fitness for a particular purpose, or non-infringement. We do not warrant that the App will be uninterrupted, error-free, or that scripture detection or other automated features will always be accurate."
    ),
    TermsSection(
        9,
        "9. Limitation of liability",
        "To the fullest extent permitted by law, the developers of Ministry Assistant shall not be liable for any indirect, incidental, special, consequential, or punitive damages, or any loss of data, profits, or goodwill, arising from your use of (or inability to use) the App. Your sole remedy for dissatisfaction is to stop using the App and, if you wish, delete its local data."
    ),
    TermsSection(
        10,
        "10. Changes and contact",
        "We may update these Terms from time to time. Material changes will be reflected in the App (for example an updated \"Last updated\" date). If you have questions about these Terms, use the contact options in the About section of the App."
    )
)

@Composable
fun TermsScreen(
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedSectionId by rememberSaveable { mutableStateOf<Int?>(null) }
    var hasAccepted by rememberSaveable { mutableStateOf(true) }

    val filteredSections = remember(searchQuery) {
        if (searchQuery.isBlank()) termsSections
        else termsSections.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.content.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            StudyTopBar(
                title = "Terms & Conditions",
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
                shape = AppShapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = colors.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .revealOnEnter(index = 0, playOnceKey = "terms-header")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = AppShapes.medium,
                        color = colors.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Article,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Legal Agreement", style = typography.titleMedium)
                        Text(
                            "Last updated: December 2026 • Ministry Assistant",
                            style = typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    if (hasAccepted) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Accepted",
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(SectionGap))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search terms & conditions...") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .revealOnEnter(index = 1, playOnceKey = "terms-search")
            )

            Spacer(Modifier.height(SectionGap))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.revealOnEnter(index = 2, playOnceKey = "terms-list")
            ) {
                if (filteredSections.isEmpty()) {
                    Text(
                        "No matching sections found.",
                        style = typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                } else {
                    filteredSections.forEach { section ->
                        val isExpanded = expandedSectionId == section.id || searchQuery.isNotBlank()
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
            }

            Spacer(Modifier.height(SectionGap))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .revealOnEnter(index = 3, playOnceKey = "terms-actions"),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }

                Button(
                    onClick = { hasAccepted = true },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasAccepted) colors.secondaryContainer else colors.primary,
                        contentColor = if (hasAccepted) colors.onSecondaryContainer else colors.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasAccepted) "Accepted" else "Accept Terms")
                }
            }
        }
    }
}
