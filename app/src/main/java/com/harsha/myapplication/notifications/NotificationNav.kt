package com.harsha.myapplication.notifications

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Holds a person id from a notification tap until the UI opens their profile.
 * Set from [MainActivity] when a notification is clicked; consumed by [PeopleScreen].
 */
object NotificationNav {
    /** Non-null when a visit/before/after/overdue notification was tapped. */
    var pendingPersonId by mutableStateOf<String?>(null)
        private set

    /** Switch to People tab when this becomes true (driven by pendingPersonId). */
    var requestPeopleTab by mutableStateOf(false)
        private set

    fun openPerson(recordId: String) {
        if (recordId.isBlank()) return
        pendingPersonId = recordId
        requestPeopleTab = true
    }

    fun consumePersonId(): String? {
        val id = pendingPersonId
        pendingPersonId = null
        return id
    }

    fun peopleTabHandled() {
        requestPeopleTab = false
    }
}

/**
 * Holds "open the meeting notes" until the UI can act on it: a tap on a meeting notification or on the
 * meeting-day card on Home. MainActivity switches to the Notes tab; NotesScreen selects [pendingFolder].
 */
object MeetingNav {
    var pendingFolder by mutableStateOf<String?>(null)
        private set

    /** Bumped on every request, so tapping twice in a row still re-selects the folder. */
    var requestCount by mutableStateOf(0)
        private set

    fun open(folder: String?) {
        pendingFolder = folder?.takeIf { it.isNotBlank() } ?: com.harsha.myapplication.data.MeetingRepository.DEFAULT_FOLDER
        requestCount++
    }

    fun consumeFolder(): String? {
        val f = pendingFolder
        pendingFolder = null
        return f
    }
}


/**
 * Widget home-screen taps. Set from [MainActivity] when a widget is clicked;
 * consumed by [MainAppScaffold] / [PeopleScreen].
 */
object WidgetDeepLink {
    /** Bumped on every widget route so repeated taps still fire LaunchedEffect. */
    var requestCount by mutableStateOf(0)
        private set

    /** One of: daily_text, notes, add_visit */
    var pendingRoute by mutableStateOf<String?>(null)
        private set

    fun open(route: String) {
        if (route.isBlank()) return
        pendingRoute = route
        requestCount++
    }

    fun consumeRoute(): String? {
        val r = pendingRoute
        pendingRoute = null
        return r
    }
}
