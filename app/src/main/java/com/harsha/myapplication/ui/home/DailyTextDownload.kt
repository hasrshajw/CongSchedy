@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.harsha.myapplication.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.harsha.myapplication.data.DailyLang
import com.harsha.myapplication.data.DailyTextRepository
import com.harsha.myapplication.scripture.BibleData
import com.harsha.myapplication.scripture.BibleDownloads
import com.harsha.myapplication.ui.theme.Motion
import com.harsha.myapplication.ui.theme.AppTokens

private val CardRadius = AppTokens.GroupOuter

/**
 * Shown in place of the daily text when the language has not been downloaded yet.
 *
 * The daily text comes with the Bible, so the button downloads the Bible and the daily text
 * together. If the Bible is already on the device only the daily text is fetched. While it runs the
 * card shows Material 3 Expressive loading: a spinning cookie tile, a wavy progress ring with the
 * percentage and a wavy progress line. When it finishes the repository publishes the data and Home
 * swaps this card for the daily text row on its own.
 *
 * Progress lives in [BibleDownloads] (process scoped, foreground service), so it survives leaving
 * Home and coming back.
 */
@Composable
internal fun DailyTextDownloadCard(
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val catalog = BibleDownloads.catalog

    DailyTextRepository.init(context)
    val loading = BibleData.isLoading || DailyTextRepository.isLoading

    // Placeholder while saved data is still being read, so there is no "download" flash on launch.
    if (loading) {
        Box(
            modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(CardRadius))
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            LoadingIndicator(modifier = Modifier.size(48.dp))
        }
        return
    }

    val bibleVersion = BibleData.version
    val importedNames = remember(bibleVersion) { BibleData.importedBibles.map { it.name } }

    // Start on the language that is most useful: a Bible already installed, else the selected language.
    val defaultId = remember(importedNames) {
        catalog.firstOrNull { src ->
            val lang = DailyLang.entries.firstOrNull { it.code == src.id }
            src.language in importedNames && lang != null && !DailyTextRepository.hasData(lang)
        }?.id ?: DailyTextRepository.language.code
    }
    var selectedId by rememberSaveable(defaultId) { mutableStateOf(defaultId) }

    // A download that is already running (started here, in Setup or in Settings) takes over the card.
    val running = catalog.firstOrNull { src ->
        val st = BibleDownloads.states[src.id]
        st is BibleDownloads.State.Downloading || st is BibleDownloads.State.Importing
    }
    val source = running ?: catalog.firstOrNull { it.id == selectedId } ?: catalog.first()
    val state = BibleDownloads.states[source.id]
    val hasBible = source.language in importedNames

    val downloading = state is BibleDownloads.State.Downloading
    val importing = state is BibleDownloads.State.Importing
    val failed = state is BibleDownloads.State.Failed
    val busy = downloading || importing
    val rawProgress = (state as? BibleDownloads.State.Downloading)?.progress ?: -1f
    val determinate = downloading && rawProgress >= 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(250, easing = LinearEasing),
        label = "dailyDlProgress",
    )
    val percent = (progress * 100).toInt()

    val spin by rememberInfiniteTransition(label = "dailyDlSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Restart),
        label = "dailyDlSpinAngle",
    )

    val languageName = source.nativeName ?: source.language
    val title = when {
        busy -> if (hasBible) "Downloading daily text" else "Downloading $languageName Bible"
        failed -> "Download failed"
        else -> "Get the daily text"
    }
    val subtitle = when {
        downloading -> if (determinate) "$percent% · daily text comes with it" else "Starting…"
        importing -> if (hasBible) "Almost there…" else "Importing and adding the daily text…"
        failed -> (state as BibleDownloads.State.Failed).message
        hasBible -> "Download the $languageName daily text to read it offline."
        else -> "Download the $languageName Bible. The daily text comes with it."
    }

    val start = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        BibleDownloads.start(context, source)
    }

    Column(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(CardRadius))
            .background(scheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Cookie tile that spins while the download runs.
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = if (failed) scheme.errorContainer else scheme.secondaryContainer,
                modifier = Modifier
                    .size(44.dp)
                    .rotate(if (busy) spin else 0f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Book,
                        contentDescription = null,
                        tint = if (failed) scheme.onErrorContainer else scheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = typography.titleMediumEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = typography.bodySmall,
                    color = if (failed) scheme.error else scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Expressive progress ring (percentage) or loading indicator.
            if (busy) {
                Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) {
                    if (determinate) {
                        CircularWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(44.dp),
                            trackColor = scheme.secondaryContainer,
                        )
                        Text(
                            "$percent",
                            style = typography.labelSmallEmphasized,
                            color = scheme.onSurface,
                        )
                    } else {
                        LoadingIndicator(modifier = Modifier.size(44.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = busy,
            transitionSpec = {
                (fadeIn(Motion.effectsDefault) + scaleIn(Motion.spatialFast, initialScale = 0.92f)) togetherWith
                    (fadeOut(Motion.effectsFast) + scaleOut(Motion.spatialFast, targetScale = 0.92f))
            },
            label = "dailyDlControls",
        ) { isBusy ->
            if (isBusy) {
                // Expressive wavy line: determinate while downloading, indeterminate otherwise.
                val bar = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                if (determinate) {
                    LinearWavyProgressIndicator(progress = { progress }, modifier = bar)
                } else {
                    LinearWavyProgressIndicator(modifier = bar)
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Which language to download (only the languages that have a Bible to download).
                    DailyLang.entries.forEach { l ->
                        if (catalog.any { it.id == l.code }) {
                            FilterChip(
                                selected = l.code == source.id,
                                onClick = { selectedId = l.code },
                                label = { Text(l.label) },
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = start,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (failed) "Retry" else "Download")
                    }
                }
            }
        }
    }
}
