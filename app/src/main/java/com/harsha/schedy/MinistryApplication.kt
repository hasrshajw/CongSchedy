package com.harsha.schedy

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.harsha.schedy.data.AccountRepository
import com.harsha.schedy.data.FieldServiceSyncRepository
import com.harsha.schedy.data.MembersSyncRepository
import com.harsha.schedy.data.MidweekSyncRepository
import com.harsha.schedy.data.SundaySyncRepository
import com.harsha.schedy.notifications.AppNotifications
import com.harsha.schedy.telemetry.CrashReporter
import java.util.concurrent.atomic.AtomicBoolean

class MinistryApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // Ensure Firebase is initialized (google-services plugin also auto-inits).
        FirebaseApp.initializeApp(this)

        // Crashlytics: enabled by default in release; keep collection on.
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true)

        // Every handled ("minor") error in the app is routed through this to Crashlytics non-fatals.
        CrashReporter.init(this)

        // Analytics is automatic once the dependency is present.
        FirebaseAnalytics.getInstance(this)

        // Remote Config: sensible defaults + fetch on startup.
        val remoteConfig = FirebaseRemoteConfig.getInstance()
        val configSettings = remoteConfigSettings {
            minimumFetchIntervalInSeconds = 3600 // 1 hour in production
        }
        remoteConfig.setConfigSettingsAsync(configSettings)
        remoteConfig.fetchAndActivate()
            .addOnFailureListener { CrashReporter.record("RemoteConfig", it, "fetchAndActivate failed") }

        // Push channel must exist before a push arrives while the app is closed (else "Miscellaneous" is used).
        AppNotifications.ensureChannel(this)

        // FCM: request token so the device is registered (token available via MessagingService).
        FirebaseMessaging.getInstance().token
            .addOnCompleteListener { task ->
                // Token is ready when successful; a failure means push messages won't arrive.
                task.exception?.let { CrashReporter.record("FCM", it, "Could not get FCM token") }
            }

        // Admin broadcasts (sent from the separate admin repo, schedyin/notification-test) are sent to this topic. Only this app subscribes to it, so
        // other apps in the same Firebase project (e.g. com.harsha.myapplication) never receive them.
        subscribeToBroadcastTopic()

        // Midweek, Sunday and Field Service schedules: show the saved copy at once, then 1 read per type to check
        // for changes (more only if something changed).
        MembersSyncRepository.init(this)
        MembersSyncRepository.syncInBackground()
        // Who is signed in and which member the admin linked them to (1 read when signed in; nothing otherwise).
        AccountRepository.init(this)
        AccountRepository.ensureSignedIn(this)
        listOf(MidweekSyncRepository, SundaySyncRepository, FieldServiceSyncRepository).forEach {
            it.init(this)
            it.syncInBackground()
        }
    }

    /**
     * Joins the broadcast topic. If that fails (typically: the phone is offline on this launch), it is
     * retried once as soon as a network is available, so the device still receives notifications that
     * were sent while it was offline (FCM stores them and delivers them once the device is registered).
     */
    private fun subscribeToBroadcastTopic() {
        FirebaseMessaging.getInstance().subscribeToTopic(ADMIN_BROADCAST_TOPIC)
            .addOnFailureListener {
                CrashReporter.record("FCM", it, "Could not subscribe to $ADMIN_BROADCAST_TOPIC")
                retrySubscribeWhenOnline()
            }
    }

    private val retryPending = AtomicBoolean(false)

    private fun retrySubscribeWhenOnline() {
        if (!retryPending.compareAndSet(false, true)) return   // one waiting callback is enough
        val cm = getSystemService(ConnectivityManager::class.java)
        if (cm == null) { retryPending.set(false); return }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                try { cm.unregisterNetworkCallback(this) } catch (_: Exception) { }
                retryPending.set(false)
                subscribeToBroadcastTopic()
            }
        }
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (e: Exception) {
            retryPending.set(false)
            CrashReporter.record("FCM", e, "Could not watch for the network to retry the topic subscription")
        }
    }

    private companion object {
        const val ADMIN_BROADCAST_TOPIC = "all_users"
    }
}
