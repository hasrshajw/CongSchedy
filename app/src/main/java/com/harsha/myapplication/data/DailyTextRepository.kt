package com.harsha.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.harsha.myapplication.telemetry.CrashReporter
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.TreeMap

private const val STORAGE = "https://jihtqbzrqymdkypicajz.supabase.co/storage/v1/object/public/jw%20test"

/** [code] matches the id of the Bible in BibleDownloads.catalog ("te", "en"); [url] is its daily text file. */
enum class DailyLang(val code: String, val label: String, val locale: Locale, val url: String) {
    Telugu("te", "తెలుగు", Locale("te"), "$STORAGE/daily_text_2026_te.json"),
    English("en", "English", Locale.ENGLISH, "$STORAGE/daily_text_2026.json"),
}

/** One day's entry, read from the downloaded daily text file. */
data class DailyEntry(
    val date: LocalDate,
    val scripture: String,
    val scriptureText: String,
    val commentary: String,
)

/**
 * Single access point for the daily text.
 *
 * The daily text is NOT bundled with the app. It is downloaded together with the Bible (see
 * BibleDownloads) as one JSON file per language and stored in `filesDir/daily_text/<code>.json`.
 * Until a language has been downloaded, [hasData] is false and Home shows a download card.
 *
 * If a file does not cover today, the latest available day on or before today is used (or the
 * first available day if today is before the file starts).
 */
object DailyTextRepository {
    private const val TAG = "DailyText"
    private const val FILE = "daily_text_prefs"
    private const val KEY_LANG = "lang"
    private const val DIR_NAME = "daily_text"
    private const val BEFORE = 1L
    private const val AFTER = 6L

    var language by mutableStateOf(DailyLang.Telugu)
        private set

    /** Bumped whenever downloaded data is loaded, added or removed. Read it inside composition. */
    var version by mutableIntStateOf(0)
        private set

    /**
     * True until the saved files have been read after launch (so the UI avoids a "download" flash).
     * Starts true and is only ever written by the background loader, never during composition,
     * so it cannot get stuck.
     */
    var isLoading by mutableStateOf(true)
        private set

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, t -> CrashReporter.record(TAG, t, "Unhandled error in daily text") }
    )
    private val lock = Any()

    @Volatile private var data: Map<DailyLang, TreeMap<LocalDate, DailyEntry>> = emptyMap()
    private var store: SharedPreferences? = null
    private var appContext: Context? = null
    private var started = false

    // ------------------------------------------------------------------ lifecycle

    /**
     * Cheap: returns immediately; the saved files are parsed on a background thread.
     * Call from MainActivity.onCreate (outside composition); later calls are no-ops.
     */
    fun init(context: Context) {
        synchronized(lock) {
            if (started) return
            started = true
            val app = context.applicationContext
            appContext = app
            val sp = app.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            store = sp
            language = DailyLang.entries.firstOrNull { it.code == sp.getString(KEY_LANG, null) } ?: DailyLang.Telugu
        }
        scope.launch { loadFromDisk() }
    }

    fun selectLanguage(lang: DailyLang) {
        language = lang
        store?.edit()?.putString(KEY_LANG, lang.code)?.apply()
    }

    private fun dir(app: Context): File = File(app.filesDir, DIR_NAME).apply { mkdirs() }

    private fun loadFromDisk() {
        try {
            val app = appContext ?: return
            val folder = dir(app)
            val loaded = HashMap<DailyLang, TreeMap<LocalDate, DailyEntry>>()
            for (lang in DailyLang.entries) {
                val f = File(folder, "${lang.code}.json")
                if (!f.exists()) continue
                try {
                    val parsed = parse(f.readText(Charsets.UTF_8))
                    if (parsed.isNotEmpty()) loaded[lang] = parsed
                } catch (e: Exception) {
                    // A corrupt file must never break Home: drop it so it can be downloaded again.
                    CrashReporter.record(TAG, e, "Could not read daily text for ${lang.code}")
                    f.delete()
                }
            }
            synchronized(lock) {
                data = loaded + data        // anything downloaded in the meantime wins
                ensureLanguageHasData()
                version++
            }
        } finally {
            isLoading = false
        }
    }


    /**
     * Blocking: ensures [data] is populated from disk before returning.
     * Safe to call from a widget [AppWidgetProvider] on the main thread for small JSON files.
     * No-ops if data is already in memory.
     */
    fun ensureLoaded(context: Context) {
        init(context)
        synchronized(lock) {
            if (data.isNotEmpty()) return
        }
        // If init already kicked off a background load that has not finished, do it now
        // on this thread so the caller can read entries immediately.
        loadFromDisk()
    }

    /** If the selected language has no data but another one does, show that one (not persisted). */
    private fun ensureLanguageHasData() {
        if (data[language].isNullOrEmpty()) {
            DailyLang.entries.firstOrNull { !data[it].isNullOrEmpty() }?.let { language = it }
        }
    }

    // ------------------------------------------------------------------ download / remove

    fun hasData(lang: DailyLang): Boolean = !data[lang].isNullOrEmpty()

    /**
     * Downloads the daily text for [lang], validates it and stores it. Blocking: call from a
     * background thread. Throws on any failure (the old file, if any, is left untouched).
     */
    fun downloadAndStore(context: Context, lang: DailyLang) {
        init(context)
        val app = context.applicationContext
        val folder = dir(app)
        val tmp = File(folder, "${lang.code}.json.tmp")
        try {
            val conn = URL(lang.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.instanceFollowRedirects = true
            try {
                val code = conn.responseCode
                if (code !in 200..299) throw IOException("Server returned $code")
                conn.inputStream.use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
            } finally {
                conn.disconnect()
            }

            val parsed = parse(tmp.readText(Charsets.UTF_8))
            if (parsed.isEmpty()) throw IOException("The daily text file is empty")

            val dest = File(folder, "${lang.code}.json")
            if (!tmp.renameTo(dest)) tmp.copyTo(dest, overwrite = true)
            publish(lang, parsed)
        } finally {
            tmp.delete()
        }
    }

    private fun publish(lang: DailyLang, parsed: TreeMap<LocalDate, DailyEntry>) {
        synchronized(lock) {
            val hadDataForSelected = !data[language].isNullOrEmpty()
            data = data + (lang to parsed)
            // First daily text on this device: show it straight away, whichever language it is.
            if (!hadDataForSelected) selectLanguage(lang)
            version++
        }
    }

    /** Called when a Bible is deleted: its daily text goes with it (the Bible name is the language name). */
    fun removeForBible(context: Context, bibleName: String) {
        val lang = DailyLang.entries.firstOrNull { it.name.equals(bibleName, ignoreCase = true) } ?: return
        init(context)
        synchronized(lock) {
            data = data - lang
            ensureLanguageHasData()
            version++
        }
        val app = context.applicationContext
        scope.launch { File(dir(app), "${lang.code}.json").delete() }
    }

    /** Accepts `[ {...}, ... ]` (the published format) or an object wrapping that array. */
    private fun parse(raw: String): TreeMap<LocalDate, DailyEntry> {
        val text = raw.removePrefix("\uFEFF").trim()
        val arr: JSONArray = if (text.startsWith("{")) {
            val obj = JSONObject(text)
            obj.keys().asSequence().mapNotNull { obj.optJSONArray(it) }.firstOrNull() ?: JSONArray()
        } else {
            JSONArray(text)
        }
        val out = TreeMap<LocalDate, DailyEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = try {
                LocalDate.parse(o.optString("date"))
            } catch (e: DateTimeParseException) {
                continue
            }
            out[date] = DailyEntry(
                date = date,
                scripture = o.optString("scripture"),
                scriptureText = o.optString("scriptureText"),
                commentary = o.optString("commentary"),
            )
        }
        return out
    }

    // ------------------------------------------------------------------ reading

    fun entry(date: LocalDate, lang: DailyLang = language): DailyEntry? = data[lang]?.get(date)

    /** The day treated as "today": today if covered, else the nearest covered day on/before it. */
    fun anchorDate(today: LocalDate = LocalDate.now(), lang: DailyLang = language): LocalDate? {
        val map = data[lang]
        if (map.isNullOrEmpty()) return null
        return map.floorKey(today) ?: map.firstKey()
    }

    /** Days shown on Home: yesterday..+6 around the anchor, only those present in the language. */
    fun window(lang: DailyLang = language, today: LocalDate = LocalDate.now()): List<DailyEntry> {
        val anchor = anchorDate(today, lang) ?: return emptyList()
        return (-BEFORE..AFTER).mapNotNull { entry(anchor.plusDays(it), lang) }
    }

    fun isLive(today: LocalDate = LocalDate.now()) = anchorDate(today) == today

    fun weekdayLabel(d: LocalDate, lang: DailyLang): String =
        d.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", lang.locale))

    fun shortLabel(d: LocalDate, lang: DailyLang): String =
        d.format(DateTimeFormatter.ofPattern("d MMM", lang.locale))
}
