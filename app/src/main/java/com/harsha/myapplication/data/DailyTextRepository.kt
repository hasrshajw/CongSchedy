package com.harsha.myapplication.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class DailyLang(val code: String, val label: String, val locale: Locale) {
    Telugu("te", "తెలుగు", Locale("te")),
    English("en", "English", Locale.ENGLISH),
}

/** One day's entry, read from DailyTextDataEn.kt / DailyTextDataTe.kt. */
data class DailyEntry(
    val date: LocalDate,
    val scripture: String,
    val scriptureText: String,
    val commentary: String,
)

/**
 * Single access point for the daily text. Everything shown comes from the two data files; replace
 * those files and the app follows. If a file does not cover today, the latest available day on or
 * before today is used (or the first available day if today is before the file starts).
 */
object DailyTextRepository {
    private const val FILE = "daily_text_prefs"
    private const val KEY_LANG = "lang"
    private const val BEFORE = 1L
    private const val AFTER = 6L

    var language by mutableStateOf(DailyLang.Telugu)
        private set

    private var store: android.content.SharedPreferences? = null

    fun init(context: Context) {
        if (store != null) return
        val sp = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        store = sp
        language = DailyLang.entries.firstOrNull { it.code == sp.getString(KEY_LANG, null) } ?: DailyLang.Telugu
    }

    fun selectLanguage(lang: DailyLang) {
        language = lang
        store?.edit()?.putString(KEY_LANG, lang.code)?.apply()
    }

    fun entry(date: LocalDate, lang: DailyLang = language): DailyEntry? = when (lang) {
        DailyLang.English -> DailyTextData.getByDate(date)?.let { DailyEntry(date, it.scripture, it.scriptureText, it.commentary) }
        DailyLang.Telugu -> DailyTextDataTe.getByDate(date)?.let { DailyEntry(date, it.scripture, it.scriptureText, it.commentary) }
    }

    /** Every date either file has an entry for, ascending. Probes a bounded range (cheap map lookups). */
    private val availableDates: List<LocalDate> by lazy {
        val start = LocalDate.of(2020, 1, 1)
        (0L..3000L).map { start.plusDays(it) }
            .filter { DailyTextData.getByDate(it) != null || DailyTextDataTe.getByDate(it) != null }
    }

    /** The day treated as "today": today if covered, else the nearest covered day on/before it. */
    fun anchorDate(today: LocalDate = LocalDate.now()): LocalDate? {
        val dates = availableDates
        if (dates.isEmpty()) return null
        return dates.lastOrNull { !it.isAfter(today) } ?: dates.first()
    }

    /** Days shown on Home: yesterday..+6 around the anchor, only those present in the selected language. */
    fun window(lang: DailyLang = language, today: LocalDate = LocalDate.now()): List<DailyEntry> {
        val anchor = anchorDate(today) ?: return emptyList()
        return (-BEFORE..AFTER).mapNotNull { entry(anchor.plusDays(it), lang) }
    }

    fun isLive(today: LocalDate = LocalDate.now()) = anchorDate(today) == today

    fun weekdayLabel(d: LocalDate, lang: DailyLang): String =
        d.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", lang.locale))

    fun shortLabel(d: LocalDate, lang: DailyLang): String =
        d.format(DateTimeFormatter.ofPattern("d MMM", lang.locale))
}
