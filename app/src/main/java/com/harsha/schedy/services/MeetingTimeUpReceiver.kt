package com.harsha.schedy.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.harsha.schedy.ui.meetings.MeetingTimer

/** Fired by the system alarm clock exactly when a part's countdown reaches zero. */
class MeetingTimeUpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MeetingTimer.onTimeUpAlarm(context)
    }
}
