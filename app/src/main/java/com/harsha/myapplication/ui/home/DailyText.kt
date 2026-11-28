@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
package com.harsha.myapplication.ui.home

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.DailyEntry
import com.harsha.myapplication.data.DailyLang
import com.harsha.myapplication.data.DailyTextRepository
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.components.appSharedBoundsOrNone
import com.harsha.myapplication.ui.theme.revealOnEnter

private val RadiusLarge = 28.dp

/** Daily text screen. Content comes from DailyTextData{En,Te}; swipe to move between days. */
@Composable
fun DailyTextScreen(
    initialIndex: Int = 0,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    DailyTextRepository.init(context)
    val colors = MaterialTheme.colorScheme
    val lang = DailyTextRepository.language
    val entries = remember(lang) { DailyTextRepository.window(lang) }
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0)),
        pageCount = { entries.size },
    )
    val current = entries.getOrNull(pagerState.currentPage)

    Scaffold(
        modifier = Modifier.appSharedBoundsOrNone(key = "daily-card", cornerRadius = RadiusLarge),
        topBar = {
            StudyTopBar(
                title = "Daily Text",
                subtitle = current?.let { DailyTextRepository.weekdayLabel(it.date, lang) },
                navigationIcon = {
                    StudyBarIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                },
                actions = {
                    StudyBarIconButton(
                        onClick = {
                            current?.let { e ->
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "“${e.scriptureText}” — ${e.scripture}\n\n${mainCommentary(e.commentary)}")
                                }
                                context.startActivity(Intent.createChooser(send, null))
                            }
                        },
                        icon = Icons.Default.Share,
                        contentDescription = "Share",
                    )
                },
            )
        },
        containerColor = colors.background,
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .revealOnEnter(index = 2)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DailyLang.entries.forEach { l ->
                    FilterChip(
                        selected = l == lang,
                        onClick = { DailyTextRepository.selectLanguage(l) },
                        label = { Text(l.label) },
                    )
                }
            }
            if (entries.isEmpty()) {
                Text(
                    "No daily text available.",
                    modifier = Modifier.padding(16.dp),
                    color = colors.onSurfaceVariant,
                )
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    DailyTextPage(entries[page])
                }
            }
        }
    }
}

@Composable
private fun DailyTextPage(e: DailyEntry) {
    val colors = MaterialTheme.colorScheme
    val (body, notes) = splitCommentary(e.commentary)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(
            "“${e.scriptureText.trim()}”",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            e.scripture.trim(),
            style = MaterialTheme.typography.titleMedium,
            color = colors.primary,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f,
            color = colors.onBackground,
        )
        if (notes.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            notes.forEach { n ->
                Text(
                    n,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

/** Data files append the quoted verses as "^ (Ref) text" after the commentary; separate them. */
private fun splitCommentary(raw: String): Pair<String, List<String>> {
    val parts = raw.split(" ^ ")
    val body = parts.first().trim()
    val notes = parts.drop(1).map { it.trim() }.filter { it.isNotEmpty() }
    return body to notes
}

private fun mainCommentary(raw: String) = splitCommentary(raw).first
