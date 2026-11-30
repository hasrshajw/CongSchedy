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
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

/**
 * Shared helpers for all Ministry Assistant home-screen widgets.
 * Each widget is a RemoteViews tile styled like the in-app cards (deep green /
 * dark surface, emerald accent) and opens the right route in [MainActivity].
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
        val hoursStr = if (hours == hours.toInt().toDouble()) hours.toInt().toString() else "%.1f".format(Locale.US, hours)
        val progress = if (goal > 0) ((hours / goal) * 100).toInt().coerceIn(0, 100) else 0
        val monthLabel = SimpleDateFormat("MMM yyyy", Locale.ENGLISH).format(cal.time).uppercase(Locale.ENGLISH)
        val hoursLine = if (goal > 0) "$hoursStr / ${goal}h" else "$hoursStr h"
        val daysLeft = cal.getActualMaximum(Calendar.DAY_OF_MONTH) - cal.get(Calendar.DAY_OF_MONTH) + 1
        val remainingHours = (goal - hours).coerceAtLeast(0.0)
        val perDay = when {
            goal <= 0 || remainingHours <= 0 -> "Goal reached"
            daysLeft <= 0 -> "0h / day left"
            else -> "%.1fh / day left".format(Locale.US, remainingHours / daysLeft)
        }

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_monthly_progress).apply {
                setTextViewText(R.id.widget_percent, "$progress%")
                setTextViewText(R.id.widget_completed_label, "Completed")
                setTextViewText(R.id.widget_month, monthLabel)
                setTextViewText(R.id.widget_hours, hoursLine)
                setTextViewText(R.id.widget_per_day, perDay)
                setProgressBar(R.id.widget_progress, 100, progress, false)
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
        val dateFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
        val dateStr = today.format(dateFmt)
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
                val preview = text.take(90).let { if (text.length > 90) "$it…" else it }
                "“$preview”"
            }
            ref = entry.scripture.ifBlank { "Daily text" }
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

// ───────────────────────────── Quick Notes ─────────────────────────────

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

// ───────────────────────────── Add Person / Visit ─────────────────────────────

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
