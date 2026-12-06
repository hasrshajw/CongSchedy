package com.harsha.schedy.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Light / Dark / follow the phone. */
enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

/** Saved theme choice. Compose state, so changing it re-themes the whole app live. */
object ThemeModeRepository {
    private const val FILE = "theme_prefs"
    private const val KEY = "theme_mode"

    private var store: SharedPreferences? = null

    var mode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    /** Call once from MainActivity.onCreate, before the first frame, so there's no wrong-theme flash. */
    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        store = sp
        mode = ThemeMode.entries.firstOrNull { it.name == sp.getString(KEY, null) } ?: ThemeMode.SYSTEM
    }

    fun set(next: ThemeMode) {
        mode = next
        store?.edit()?.putString(KEY, next.name)?.apply()
    }
}
