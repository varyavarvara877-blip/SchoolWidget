package com.ncorti.kotlin.template.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class SchoolWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val currentSubj = prefs.getString("current_subj", "Геометрия") ?: "Геометрия"
        val currentTime = prefs.getString("current_time", "09:55 — 10:40") ?: "09:55 — 10:40"
        val timeLeft = prefs.getString("time_left", "ОСТАЛОСЬ 30 мин") ?: "ОСТАЛОСЬ 30 мин"
        val nextSubj = prefs.getString("next_subj", "Русский язык") ?: "Русский язык"
        val nextTime = prefs.getString("next_time", "11:00 — 11:45") ?: "11:00 — 11:45"

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.school_widget)
            views.setTextViewText(R.id.tv_current_subject, currentSubj)
            views.setTextViewText(R.id.tv_current_time, currentTime)
            views.setTextViewText(R.id.tv_time_left, timeLeft)
            views.setTextViewText(R.id.tv_right_now, currentSubj)
            views.setTextViewText(R.id.tv_next_subject, nextSubj)
            views.setTextViewText(R.id.tv_next_time, nextTime)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
