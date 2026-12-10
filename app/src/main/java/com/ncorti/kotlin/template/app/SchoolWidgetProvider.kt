package com.ncorti.kotlin.template.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
            val dayIndex = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            val todayDate = SimpleDateFormat("dd.MM", Locale.getDefault()).format(cal.time)
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            var statusLabel = "РАСПИСАНИЕ"
            var currSubj = "Свободно"
            var currTime = "Отдых"
            var timeLeft = "На сегодня всё"
            var rightNow = "Нет планов"
            var nextSubj = "—"
            var nextTime = ""

            var foundActive = false

            if (dayIndex in 0..5) {
                val rawLessons = prefs.getString("lessons_day_$dayIndex", "[]")
                val lessons = mutableListOf<Triple<String, Int, Int>>()
                try {
                    val arr = JSONArray(rawLessons)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val s = parseTime(obj.getString("start"))
                        val e = parseTime(obj.getString("end"))
                        if (s >= 0 && e > s) lessons.add(Triple(obj.getString("name"), s, e))
                    }
                } catch (_: Exception) {}
                lessons.sortBy { it.second }

                for (i in lessons.indices) {
                    val (name, start, end) = lessons[i]
                    if (nowMinutes in start until end) {
                        foundActive = true
                        statusLabel = "ТЕКУЩИЙ УРОК"
                        currSubj = name
                        currTime = "${formatTime(start)} — ${formatTime(end)}"
                        timeLeft = "ОСТАЛОСЬ ${end - nowMinutes} мин"
                        rightNow = name
                        if (i + 1 < lessons.size) {
                            nextSubj = lessons[i + 1].first
                            nextTime = "${formatTime(lessons[i + 1].second)} — ${formatTime(lessons[i + 1].third)}"
                        } else {
                            nextSubj = "Далее — планы"
                        }
                        break
                    } else if (nowMinutes < start) {
                        foundActive = true
                        statusLabel = if (i == 0) "СКОРО УРОК" else "ПЕРЕМЕНА"
                        currSubj = name
                        currTime = "${formatTime(start)} — ${formatTime(end)}"
                        timeLeft = "ЧЕРЕЗ ${start - nowMinutes} мин"
                        rightNow = if (i == 0) "Дома / В пути" else "Перемена"
                        nextSubj = name
                        nextTime = "${formatTime(start)} — ${formatTime(end)}"
                        break
                    }
                }
            }

            if (!foundActive) {
                val rawEvents = prefs.getString("custom_events", "[]")
                val todayEvents = mutableListOf<JSONObject>()
                try {
                    val arr = JSONArray(rawEvents)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val repeatDays = obj.optString("days", "")
                        val eventDate = obj.optString("date", "")
                        val isToday = (repeatDays.isNotEmpty() && repeatDays.split(",").contains(dayIndex.toString())) ||
                                (eventDate == todayDate)
                        if (isToday) {
                            todayEvents.add(obj)
                        }
                    }
                } catch (_: Exception) {}

                todayEvents.sortBy { parseTime(it.optString("start", "00:00")) }

                for (ev in todayEvents) {
                    val type = ev.optString("type", "vocal")
                    val title = ev.optString("title", "Событие")
                    val start = parseTime(ev.optString("start", "00:00"))
                    val end = parseTime(ev.optString("end", "23:59"))
                    if (start < 0) continue

                    if (nowMinutes <= end + 45) {
                        currSubj = title
                        currTime = "${formatTime(start)} — ${formatTime(end)}"

                        if (nowMinutes < start) {
                            statusLabel = "СКОРО СОБЫТИЕ"
                            timeLeft = "ЧЕРЕЗ ${start - nowMinutes} мин"
                        } else if (nowMinutes <= end) {
                            statusLabel = "ИДЁТ СЕЙЧАС"
                            timeLeft = "ОСТАЛОСЬ ${end - nowMinutes} мин"
                        } else {
                            statusLabel = "ЗАНЯТИЕ ОКОНЧЕНО"
                            timeLeft = "Пора домой"
                        }

                        when (type) {
                            "vocal" -> {
                                val walkMin = ev.optString("walk_min", "5")
                                val busTo = ev.optString("bus_to", "т55")
                                val busTimes = ev.optString("bus_times", "")
                                val busHome = ev.optString("bus_home", "т55")

                                if (nowMinutes < start) {
                                    val nextBusMin = findNextBusMinutes(busTimes, nowMinutes)
                                    rightNow = if (nextBusMin >= 0) "$busTo через $nextBusMin мин" else "Автобус $busTo"
                                    nextSubj = "До остановки $walkMin мин"
                                    nextTime = if (busTimes.isNotEmpty()) "Рейсы: $busTimes" else ""
                                } else {
                                    rightNow = "Домой на: $busHome"
                                    val nextHomeMin = findNextBusMinutes(busTimes, nowMinutes)
                                    nextSubj = if (nextHomeMin >= 0) "Приедет через $nextHomeMin мин" else "Проверь расписание"
                                    nextTime = "До остановки $walkMin мин"
                                }
                            }
                            "theater" -> {
                                val walkMin = ev.optString("walk_min", "10")
                                val place = ev.optString("place", "Актовый зал")
                                rightNow = "Пешком $walkMin мин"
                                nextSubj = "Место: $place"
                                nextTime = "Не опаздывай!"
                            }
                            "meeting" -> {
                                val route = ev.optString("route", "На метро")
                                val travelMin = ev.optString("travel_min", "20")
                                val balance = prefs.getString("card_balance", "Не задан") ?: "Не задан"
                                rightNow = "$route ($travelMin мин)"
                                nextSubj = "Карта: $balance"
                                nextTime = "Баланс карты"
                            }
                        }
                        break
                    }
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

        private fun findNextBusMinutes(timesStr: String, nowMinutes: Int): Int {
            if (timesStr.isBlank()) return -1
            val list = timesStr.split(",").mapNotNull {
                val t = parseTime(it.trim())
                if (t >= nowMinutes) t - nowMinutes else null
            }
            return list.minOrNull() ?: -1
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
