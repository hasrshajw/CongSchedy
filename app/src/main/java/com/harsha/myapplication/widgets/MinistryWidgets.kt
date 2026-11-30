package com.harsha.myapplication.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.harsha.myapplication.MainActivity
import com.harsha.myapplication.R
import com.harsha.myapplication.data.DailyTextRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

/**
 * Shared helpers for Ministry Assistant home-screen widgets.
 * Styled to match in-app components (Home daily-text card + Extended FABs).
 */
internal object WidgetNav {
    const val EXTRA_ROUTE = "route"
    const val ACTION = "WIDGET_CLICK"

    fun pendingOpen(context: Context, requestCode: Int, route: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION
            putExtra(EXTRA_ROUTE, route)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/** Schedules a one-shot alarm for the next local midnight to refresh the daily-text widget. */
internal object DailyTextWidgetScheduler {
    private const val RC_MIDNIGHT = 91001
    const val ACTION_MIDNIGHT = "com.harsha.myapplication.widgets.DAILY_TEXT_MIDNIGHT"

    fun scheduleNextMidnight(context: Context) {
        val app = context.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            app,
            RC_MIDNIGHT,
            Intent(app, DailyTextWidgetProvider::class.java).setAction(ACTION_MIDNIGHT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5)
            set(Calendar.MILLISECOND, 0)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC, cal.timeInMillis, pi)
            } else {
                @Suppress("DEPRECATION")
                am.set(AlarmManager.RTC, cal.timeInMillis, pi)
            }
        } catch (_: SecurityException) {
            // Exact alarms may be restricted; widget will still refresh on next onUpdate / app open.
        }
    }
}

// ───────────────────────────── Daily Text ─────────────────────────────

class DailyTextWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
        DailyTextWidgetScheduler.scheduleNextMidnight(context)
    }

    override fun onEnabled(context: Context) {
        DailyTextWidgetScheduler.scheduleNextMidnight(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == DailyTextWidgetScheduler.ACTION_MIDNIGHT) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, DailyTextWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateAll(context, mgr, ids)
            }
            DailyTextWidgetScheduler.scheduleNextMidnight(context)
        }
    }

    private fun updateAll(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        // Widget process may not have the in-memory map yet — load filesDir/daily_text/*.json now.
        DailyTextRepository.ensureLoaded(context)
        val today = LocalDate.now()
        val entry = DailyTextRepository.entry(today) ?: run {
            val anchor = DailyTextRepository.anchorDate(today)
            anchor?.let { DailyTextRepository.entry(it) }
        }
        // Match Home DayShape: "Monday, November 30"
        val dateStr = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))
        val quote: String
        val ref: String
        if (entry == null) {
            quote = "Open the app to load today’s text"
            ref = ""
        } else {
            val text = entry.scriptureText.trim()
            quote = if (text.isBlank()) {
                "“Today’s text”"
            } else {
                val preview = text.take(110).let { if (text.length > 110) "$it…" else it }
                "“$preview”"
            }
            ref = entry.scripture.ifBlank { "" }
        }

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_daily_text).apply {
                setTextViewText(R.id.widget_date, dateStr)
                setTextViewText(R.id.widget_quote, quote)
                setTextViewText(R.id.widget_ref, ref)
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 200 + id, "daily_text"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

// ───────────────────────────── Quick Notes (New note FAB) ─────────────────────────────

class QuickNotesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_notes).apply {
                setTextViewText(R.id.widget_title, "New note")
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 300 + id, "notes"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

// ───────────────────────────── Add Person (Add person FAB) ─────────────────────────────

class AddVisitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_add_visit).apply {
                setTextViewText(R.id.widget_title, "Add person")
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 400 + id, "add_visit"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
