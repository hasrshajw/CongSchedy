package com.harsha.myapplication.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.util.Locale

/** Languages the daily text is available in. Each one is backed by its own data file. */
enum class DailyTextLanguage(val displayName: String) {
    English("English"),
    Telugu("తెలుగు"),
}

/** A scripture quoted in the commentary (the "^ (Ref) text" blocks at the end of each entry). */
data class CitedScripture(val reference: String, val text: String)

/** One day's text, split into the parts the screens show. */
data class DailyTextEntry(
    val date: LocalDate,
    /** Reference of the theme scripture, e.g. "1 Cor. 14:20". */
    val scripture: String,
    /** The theme scripture itself. */
    val scriptureText: String,
    /** The commentary without the source line and without the cited scriptures. */
    val commentary: String,
    /** Where the commentary comes from, e.g. "w24.04 2 ¶1, 3". Null when the entry has none. */
    val source: String?,
    val cited: List<CitedScripture>,
)

/**
 * Single place the app reads the daily text from.
 *
 * The text itself lives in [DailyTextDataEn] (English) and [DailyTextDataTe] (Telugu). To update
 * the app, replace those two files; nothing else needs to change. A day that is missing from the
 * selected file returns null, and the screens show "not available" for it.
 */
object DailyTextRepository {
    private const val PREFS_NAME = "daily_text_prefs"
    private const val KEY_LANGUAGE = "language"

    /** Language shown on Home and in the Daily Text screen. Read inside composition. */
    var language by mutableStateOf(DailyTextLanguage.English)
        private set

    fun init(context: Context) {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, null)
        language = DailyTextLanguage.entries.firstOrNull { it.name == saved }
            // First launch: follow the phone's language.
            ?: if (Locale.getDefault().language == "te") DailyTextLanguage.Telugu else DailyTextLanguage.English
    }

    fun setLanguage(context: Context, value: DailyTextLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, value.name).apply()
        language = value
    }

    /** The entry for [date] in [language], or null when that day is not in the data file. */
    fun entryFor(date: LocalDate, language: DailyTextLanguage = this.language): DailyTextEntry? =
        when (language) {
            DailyTextLanguage.English -> DailyTextData.getByDate(date)
                ?.let { parse(date, it.scripture, it.scriptureText, it.commentary) }
            DailyTextLanguage.Telugu -> DailyTextDataTe.getByDate(date)
                ?.let { parse(date, it.scripture, it.scriptureText, it.commentary) }
        }

    /**
     * The most recent entry on or before [date] (looking back up to [maxDays]), for days the data
     * file does not cover yet. Callers must tell the reader it is not that day's text.
     */
    fun latestEntryBefore(
        date: LocalDate,
        language: DailyTextLanguage = this.language,
        maxDays: Int = 400,
    ): DailyTextEntry? {
        for (back in 0..maxDays) {
            entryFor(date.minusDays(back.toLong()), language)?.let { return it }
        }
        return null
    }

    // A raw commentary looks like:
    //   "<body> ( Ref ) <body>.​— Ref . w24.04 2 ¶1, 3 ^ (Ref) quoted text ^ (Ref) quoted text"
    private const val CITED_MARKER = " ^ ("
    private val SourceTag = Regex("""\s(w\d{2}\.\d{2}\s[^^]*)$""")

    private fun parse(date: LocalDate, scripture: String, scriptureText: String, raw: String): DailyTextEntry {
        val parts = raw.split(CITED_MARKER)
        val main = parts.first().trim()
        val sourceMatch = SourceTag.find(main)
        val commentary = if (sourceMatch != null) main.substring(0, sourceMatch.range.first).trim() else main
        val cited = parts.drop(1).mapNotNull { piece ->
            val close = piece.indexOf(')')
            if (close <= 0) null
            else CitedScripture(piece.substring(0, close).trim(), piece.substring(close + 1).trim())
        }
        return DailyTextEntry(
            date = date,
            scripture = scripture,
            scriptureText = scriptureText,
            commentary = commentary,
            source = sourceMatch?.groupValues?.get(1)?.trim(),
            cited = cited,
        )
    }
}
