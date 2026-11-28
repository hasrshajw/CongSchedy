@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.DailyItem
import com.harsha.myapplication.data.DailyTextEntry
import com.harsha.myapplication.data.DailyTextLanguage
import com.harsha.myapplication.data.DailyTextRepository
import com.harsha.myapplication.ui.components.StudyBarIconButton
import com.harsha.myapplication.ui.components.StudyTopBar
import com.harsha.myapplication.ui.components.appSharedBoundsOrNone
import com.harsha.myapplication.ui.theme.revealOnEnter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ScreenMargin = 16.dp
private val RadiusLarge = 28.dp

/** Picks the English or Telugu wording for a small UI string. */
private fun DailyTextLanguage.pick(en: String, te: String) =
    if (this == DailyTextLanguage.English) en else te

/**
 * Full daily text for one day: theme scripture, commentary, source and the scriptures it quotes.
 * Everything comes from the daily text data files through [DailyTextRepository].
 *
 * @param daily the days that can be paged through (same list Home shows).
 * @param initialIndex the day to open first.
 */
@Composable
fun DailyTextScreen(
    daily: List<DailyItem>,
    initialIndex: Int = 0,
    onBack: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val language = DailyTextRepository.language

    var index by rememberSaveable {
        mutableIntStateOf(initialIndex.coerceIn(0, (daily.size - 1).coerceAtLeast(0)))
    }
    val item = daily.getOrNull(index)
    val exact = remember(item?.date, language) {
        item?.date?.let { DailyTextRepository.entryFor(it, language) }
    }
    // The data file may not cover this day yet: fall back to the latest day it does cover.
    val fallback = remember(item?.date, language, exact) {
        if (exact == null) item?.date?.let { DailyTextRepository.latestEntryBefore(it, language) } else null
    }
    val entry = exact ?: fallback

    val scrollState = rememberScrollState()
    LaunchedEffect(index, language) { scrollState.scrollTo(0) }

    Scaffold(
        modifier = Modifier.appSharedBoundsOrNone(key = "daily-card", cornerRadius = RadiusLarge),
        topBar = {
            StudyTopBar(
                title = language.pick("Daily Text", "దినవచనం"),
                subtitle = item?.weekday,
                navigationIcon = {
                    StudyBarIconButton(
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                },
                actions = {
                    StudyBarIconButton(
                        onClick = { entry?.let { shareDailyText(context, item?.weekday, it) } },
                        icon = Icons.Default.Share,
                        contentDescription = "Share",
                    )
                    StudyBarIconButton(
                        onClick = { /* Bookmark */ },
                        icon = Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                    )
                },
            )
        },
        containerColor = colors.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .revealOnEnter(index = 2), // content fades/lifts in while the card is still opening
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = ScreenMargin, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LanguageSwitch(
                    selected = language,
                    onSelect = { DailyTextRepository.setLanguage(context, it) },
                )
                if (entry == null) {
                    UnavailableCard(language)
                } else {
                    if (fallback != null) FallbackNotice(language, fallback.date)
                    ThemeScriptureCard(entry)
                    CommentaryBlock(entry)
                    if (entry.cited.isNotEmpty()) CitedScriptures(entry, language)
                }
                Spacer(Modifier.height(8.dp))
            }
            DayNavigator(
                weekday = item?.weekday.orEmpty(),
                canGoBack = index > 0,
                canGoForward = index < daily.lastIndex,
                onPrevious = { index-- },
                onNext = { index++ },
            )
        }
    }
}

@Composable
private fun LanguageSwitch(selected: DailyTextLanguage, onSelect: (DailyTextLanguage) -> Unit) {
    val options = DailyTextLanguage.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                label = { Text(option.displayName) },
            )
        }
    }
}

@Composable
private fun ThemeScriptureCard(entry: DailyTextEntry) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.titleLargeEmphasized
    Surface(
        shape = RoundedCornerShape(RadiusLarge),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(
                entry.scripture,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimaryContainer.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "\u201C${entry.scriptureText}\u201D",
                style = style,
                lineHeight = style.fontSize * 1.5f,
            )
        }
    }
}

@Composable
private fun CommentaryBlock(entry: DailyTextEntry) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    Column(Modifier.padding(horizontal = 4.dp)) {
        Text(
            entry.commentary,
            style = style,
            lineHeight = style.fontSize * 1.7f, // generous: Telugu glyphs are tall
            color = colors.onSurface,
        )
        entry.source?.let { source ->
            Spacer(Modifier.height(12.dp))
            Text(
                source,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CitedScriptures(entry: DailyTextEntry, language: DailyTextLanguage) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            language.pick("Scriptures quoted", "ఉదహరించిన లేఖనాలు"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        entry.cited.forEach { cited ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        cited.reference,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    val body = MaterialTheme.typography.bodyMedium
                    Text(
                        cited.text,
                        style = body,
                        lineHeight = body.fontSize * 1.6f,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun FallbackNotice(language: DailyTextLanguage, shownDate: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val shown = remember(shownDate) {
        DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH).format(shownDate)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            language.pick(
                "This date isn\u2019t in the daily text data yet. Showing the latest available day: $shown.",
                "ఈ తేదీ దినవచనం డేటాలో ఇంకా లేదు. అందుబాటులో ఉన్న తాజా రోజు చూపిస్తున్నాం: $shown.",
            ),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun UnavailableCard(language: DailyTextLanguage) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(RadiusLarge),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            unavailableText(language),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
        )
    }
}

@Composable
private fun DayNavigator(
    weekday: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenMargin, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrevious, enabled = canGoBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
        }
        Text(
            weekday,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalIconButton(onClick = onNext, enabled = canGoForward) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
        }
    }
}

private fun shareDailyText(context: Context, weekday: String?, entry: DailyTextEntry) {
    val text = buildString {
        weekday?.let { appendLine(it) }
        appendLine("\u201C${entry.scriptureText}\u201D \u2014 ${entry.scripture}")
        appendLine()
        append(entry.commentary)
        entry.source?.let { append("\n\n").append(it) }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, null))
}
