package com.ncorti.kotlin.template.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import org.json.JSONArray
import java.util.Calendar

class SchoolWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
            val cal = Calendar.getInstance()
            val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> -1
            }

            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val rawJson = if (dayOfWeek >= 0) prefs.getString("lessons_day_$dayOfWeek", "[]") else "[]"
            val lessons = mutableListOf<Triple<String, Int, Int>>()

            try {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.getString("name")
                    val start = parseTime(obj.getString("start"))
                    val end = parseTime(obj.getString("end"))
                    if (start >= 0 && end > start) {
                        lessons.add(Triple(name, start, end))
                    }
                }
            } catch (_: Exception) {}

            lessons.sortBy { it.second }

            var statusLabel = "РАСПИСАНИЕ"
            var currSubj = "Уроки закончились"
            var currTime = "Отдых"
            var timeLeft = "На сегодня всё"
            var rightNow = "Свободно"
            var nextSubj = "—"
            var nextTime = ""

            for (i in lessons.indices) {
                val (name, start, end) = lessons[i]
                if (nowMinutes in start until end) {
                    statusLabel = "ТЕКУЩИЙ УРОК"
                    currSubj = name
                    currTime = "${formatTime(start)} — ${formatTime(end)}"
                    timeLeft = "ОСТАЛОСЬ ${end - nowMinutes} мин"
                    rightNow = name
                    if (i + 1 < lessons.size) {
                        nextSubj = lessons[i + 1].first
                        nextTime = "${formatTime(lessons[i + 1].second)} — ${formatTime(lessons[i + 1].third)}"
                    } else {
                        nextSubj = "Домой!"
                    }
                    break
                } else if (nowMinutes < start) {
                    statusLabel = if (i == 0) "СКОРО ПЕРВЫЙ УРОК" else "ПЕРЕМЕНА"
                    currSubj = name
                    currTime = "${formatTime(start)} — ${formatTime(end)}"
                    timeLeft = "ЧЕРЕЗ ${start - nowMinutes} мин"
                    rightNow = if (i == 0) "Дома / В пути" else "Перемена"
                    nextSubj = name
                    nextTime = "${formatTime(start)} — ${formatTime(end)}"
                    break
                }
            }

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.school_widget)
                views.setTextViewText(R.id.tv_status_label, statusLabel)
                views.setTextViewText(R.id.tv_current_subject, currSubj)
                views.setTextViewText(R.id.tv_current_time, currTime)
                views.setTextViewText(R.id.tv_time_left, timeLeft)
                views.setTextViewText(R.id.tv_right_now, rightNow)
                views.setTextViewText(R.id.tv_next_subject, nextSubj)
                views.setTextViewText(R.id.tv_next_time, nextTime)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun parseTime(str: String): Int {
            val parts = str.trim().split(":")
            if (parts.size != 2) return -1
            val h = parts[0].toIntOrNull() ?: return -1
            val m = parts[1].toIntOrNull() ?: return -1
            return h * 60 + m
        }

        private fun formatTime(mins: Int): String {
            return String.format("%02d:%02d", mins / 60, mins % 60)
        }
    }
}
