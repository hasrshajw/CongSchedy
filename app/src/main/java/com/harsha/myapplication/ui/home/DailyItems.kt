package com.harsha.myapplication.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.harsha.myapplication.DailyItem
import com.harsha.myapplication.data.DailyTextLanguage
import com.harsha.myapplication.data.DailyTextRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Days shown on Home: yesterday, today and the next six. Today is always at index 1. */
private val DaysAround = -1..6

/**
 * Home / Daily Text items, built from the daily text data files (see [DailyTextRepository]).
 * Rebuilds when the language changes or the date rolls over.
 */
@Composable
fun rememberDailyItems(): List<DailyItem> {
    val language = DailyTextRepository.language
    var today by remember { mutableStateOf(LocalDate.now()) }
    // Re-read the date every time the app returns to the foreground, so the row rolls over at
    // midnight even when the app was left open (previously it kept yesterday's "today").
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose {}
    }
    return remember(language, today) { buildDailyItems(today, language) }
}

internal fun buildDailyItems(today: LocalDate, language: DailyTextLanguage): List<DailyItem> {
    // English month/weekday names on purpose: HomeScreen matches today by this exact format.
    val weekdayFormat = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
    val shortFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    return DaysAround.map { offset ->
        val date = today.plusDays(offset.toLong())
        val exact = DailyTextRepository.entryFor(date, language)
        // Not in the data file: show the latest day that is, with its date on the reference line.
        val fallback = if (exact == null) DailyTextRepository.latestEntryBefore(date, language) else null
        val entry = exact ?: fallback
        DailyItem(
            weekday = weekdayFormat.format(date),
            shortDate = shortFormat.format(date),
            title = entry?.scripture.orEmpty(),
            // "verse"\u2014reference: the card splits this at the last dash.
            body = when {
                exact != null -> "\u201C${exact.scriptureText}\u201D\u2014${exact.scripture}"
                fallback != null ->
                    "\u201C${fallback.scriptureText}\u201D\u2014${fallback.scripture} \u00B7 ${shortFormat.format(fallback.date)}"
                else -> unavailableText(language)
            },
            date = date,
        )
    }
}

internal fun unavailableText(language: DailyTextLanguage): String = when (language) {
    DailyTextLanguage.English -> "Daily text for this date isn\u2019t available yet."
    DailyTextLanguage.Telugu -> "ఈ తేదీకి దినవచనం ఇంకా అందుబాటులో లేదు."
}
