package com.harsha.myapplication.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
    val today = LocalDate.now()
    return remember(language, today) { buildDailyItems(today, language) }
}

internal fun buildDailyItems(today: LocalDate, language: DailyTextLanguage): List<DailyItem> {
    // English month/weekday names on purpose: HomeScreen matches today by this exact format.
    val weekdayFormat = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
    val shortFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    return DaysAround.map { offset ->
        val date = today.plusDays(offset.toLong())
        val entry = DailyTextRepository.entryFor(date, language)
        DailyItem(
            weekday = weekdayFormat.format(date),
            shortDate = shortFormat.format(date),
            title = entry?.scripture.orEmpty(),
            // "verse"—reference: the card splits this at the last dash.
            body = if (entry != null) "\u201C${entry.scriptureText}\u201D\u2014${entry.scripture}"
            else unavailableText(language),
            date = date,
        )
    }
}

internal fun unavailableText(language: DailyTextLanguage): String = when (language) {
    DailyTextLanguage.English -> "Daily text for this date isn\u2019t available yet."
    DailyTextLanguage.Telugu -> "ఈ తేదీకి దినవచనం ఇంకా అందుబాటులో లేదు."
}
