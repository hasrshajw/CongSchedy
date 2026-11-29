package com.harsha.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

/** The two weekly meetings. [id] is stored in alarm intents, so never renumber. */
enum class MeetingSlot(val id: Int, val label: String) {
    Midweek(0, "Midweek meeting"),
    Sunday(1, "Sunday meeting"),
}

/** One scheduled meeting: [dayOfWeek] is a [Calendar] constant, [minutes] is minutes since midnight. */
data class Meeting(val slot: MeetingSlot, val dayOfWeek: Int, val minutes: Int)

/**
 * What the user set up on the Meetings screen.
 * The Sunday meeting is always on Sunday, so only its time is stored.
 */
data class MeetingPrefs(
    val midweekEnabled: Boolean = false,
    val midweekDay: Int = Calendar.WEDNESDAY,
    val midweekMinutes: Int = 19 * 60,
    val sundayEnabled: Boolean = false,
    val sundayMinutes: Int = 10 * 60,
    /** Notes folder that opens from the meeting-day card and from meeting notifications. */
    val folder: String = MeetingRepository.DEFAULT_FOLDER,
    /** The user tapped "Not now" on the Home setup card. */
    val promptDismissed: Boolean = false,
) {
    val isConfigured: Boolean get() = midweekEnabled || sundayEnabled

    fun meetingFor(slot: MeetingSlot): Meeting? = when (slot) {
        MeetingSlot.Midweek -> if (midweekEnabled) Meeting(slot, midweekDay, midweekMinutes) else null
        MeetingSlot.Sunday -> if (sundayEnabled) Meeting(slot, Calendar.SUNDAY, sundayMinutes) else null
    }

    val meetings: List<Meeting> get() = MeetingSlot.values().mapNotNull { meetingFor(it) }
}

/**
 * Single source of truth for the meeting schedule (same pattern as [NotificationPrefsRepository]).
 * Call [init] before use; it is safe to call many times. [prefs] is Compose state.
 * [onChanged] is set by MainActivity to re-register the meeting alarms after every change.
 */
object MeetingRepository {
    const val DEFAULT_FOLDER = "Meetings"

    private const val FILE = "meeting_prefs"
    private const val K_MW_ON = "midweek_on"
    private const val K_MW_DAY = "midweek_day"
    private const val K_MW_AT = "midweek_at"
    private const val K_SU_ON = "sunday_on"
    private const val K_SU_AT = "sunday_at"
    private const val K_FOLDER = "folder"
    private const val K_DISMISSED = "prompt_dismissed"

    private var store: SharedPreferences? = null

    var prefs by mutableStateOf(MeetingPrefs())
        private set

    var onChanged: ((MeetingPrefs) -> Unit)? = null

    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        val sp = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val d = MeetingPrefs()
        prefs = MeetingPrefs(
            midweekEnabled = sp.getBoolean(K_MW_ON, d.midweekEnabled),
            midweekDay = sp.getInt(K_MW_DAY, d.midweekDay).coerceIn(Calendar.SUNDAY, Calendar.SATURDAY),
            midweekMinutes = sp.getInt(K_MW_AT, d.midweekMinutes).coerceIn(0, 1439),
            sundayEnabled = sp.getBoolean(K_SU_ON, d.sundayEnabled),
            sundayMinutes = sp.getInt(K_SU_AT, d.sundayMinutes).coerceIn(0, 1439),
            folder = sp.getString(K_FOLDER, null)?.takeIf { it.isNotBlank() } ?: d.folder,
            promptDismissed = sp.getBoolean(K_DISMISSED, d.promptDismissed),
        )
        store = sp
    }

    fun update(transform: (MeetingPrefs) -> MeetingPrefs) {
        val next = transform(prefs)
        if (next == prefs) return
        val scheduleChanged = next.meetings != prefs.meetings
        prefs = next
        store?.edit()
            ?.putBoolean(K_MW_ON, next.midweekEnabled)
            ?.putInt(K_MW_DAY, next.midweekDay)
            ?.putInt(K_MW_AT, next.midweekMinutes)
            ?.putBoolean(K_SU_ON, next.sundayEnabled)
            ?.putInt(K_SU_AT, next.sundayMinutes)
            ?.putString(K_FOLDER, next.folder)
            ?.putBoolean(K_DISMISSED, next.promptDismissed)
            ?.apply()
        if (scheduleChanged) onChanged?.invoke(next)
    }
}
