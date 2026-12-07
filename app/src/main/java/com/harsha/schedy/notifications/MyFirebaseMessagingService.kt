package com.harsha.schedy.notifications

import com.harsha.schedy.telemetry.CrashReporter
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.harsha.schedy.MainActivity
import com.harsha.schedy.R

/**
 * Handles FCM messages when the app is in the foreground (and some background cases).
 * System tray handles most background notifications automatically when a notification payload is present.
 */
class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // TODO: send token to your backend if you need server-side targeting.
        CrashReporter.breadcrumb("FCM token refreshed")
    }

    /** FCM dropped some messages (too many were waiting, or they expired) while the device was offline. */
    override fun onDeletedMessages() {
        super.onDeletedMessages()
        CrashReporter.breadcrumb("FCM deleted pending messages (offline too long or too many queued)")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: ""

        if (body.isNotBlank() || message.notification != null) {
            try {
                showNotification(title, body, message.messageId)
            } catch (e: Throwable) {
                CrashReporter.record("FCMService", e, "Failed to show push notification")
            }
        }
    }

    private fun showNotification(title: String, body: String, messageId: String?) {
        val channelId = AppNotifications.FCM_CHANNEL_ID
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        AppNotifications.ensureChannel(this)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.logo)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        // Same FCM message id → same notification id, so a message delivered twice (e.g. after coming back
        // online) replaces itself instead of showing up twice.
        manager.notify(messageId?.hashCode() ?: System.currentTimeMillis().toInt(), notification)
    }
}
