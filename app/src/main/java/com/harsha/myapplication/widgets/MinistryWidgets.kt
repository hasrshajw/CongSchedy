package com.harsha.myapplication.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.harsha.myapplication.MainActivity
import com.harsha.myapplication.R
import com.harsha.myapplication.data.DailyTextRepository
import com.harsha.myapplication.data.HoursRepository
import com.harsha.myapplication.data.SetupRepository
import java.time.LocalDate
import java.util.Calendar

/**
 * Shared helpers for all Ministry Assistant home-screen widgets.
 * Each widget is a simple RemoteViews tile that opens the right route in [MainActivity].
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

// ───────────────────────────── Monthly Progress ─────────────────────────────

class MonthlyProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        HoursRepository.init(context)
        SetupRepository.init(context)
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val minutes = HoursRepository.minutesInMonth(year, month)
        val hours = minutes / 60.0
        val goal = SetupRepository.monthlyGoalHours.coerceAtLeast(0)
        val hoursStr = if (hours == hours.toInt().toDouble()) hours.toInt().toString() else "%.1f".format(hours)
        val progress = if (goal > 0) ((hours / goal) * 100).toInt().coerceIn(0, 100) else 0
        val body = if (goal > 0) "$hoursStr / $goal h · $progress%" else "$hoursStr h this month"

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_monthly_progress).apply {
                setTextViewText(R.id.widget_title, "Monthly progress")
                setTextViewText(R.id.widget_body, body)
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 100 + id, "monthly_progress"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

// ───────────────────────────── Daily Text ─────────────────────────────

class DailyTextWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        DailyTextRepository.init(context)
        val today = LocalDate.now()
        val entry = DailyTextRepository.entry(today) ?: run {
            val anchor = DailyTextRepository.anchorDate(today)
            anchor?.let { DailyTextRepository.entry(it) }
        }
        val title = "Daily text"
        val body = when {
            entry == null -> "Open the app to load today’s text"
            else -> {
                val ref = entry.scripture.ifBlank { "Today’s text" }
                val preview = entry.scriptureText.take(80).let { if (entry.scriptureText.length > 80) "$it…" else it }
                if (preview.isBlank()) ref else "$ref\n$preview"
            }
        }

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_daily_text).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_body, body)
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 200 + id, "daily_text"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

// ───────────────────────────── Quick Notes ─────────────────────────────

class QuickNotesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_notes).apply {
                setTextViewText(R.id.widget_title, "Quick notes")
                setTextViewText(R.id.widget_body, "Tap to open notes")
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 300 + id, "notes"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

// ───────────────────────────── Add Person / Visit ─────────────────────────────

class AddVisitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_add_visit).apply {
                setTextViewText(R.id.widget_title, "Add person / visit")
                setTextViewText(R.id.widget_body, "Log a return visit or study")
                setOnClickPendingIntent(R.id.widget_root, WidgetNav.pendingOpen(context, 400 + id, "add_visit"))
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
