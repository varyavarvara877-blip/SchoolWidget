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
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAllWidgets(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
            val cal = Calendar.getInstance()
            val dayIndex = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0; Calendar.TUESDAY -> 1; Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3; Calendar.FRIDAY -> 4; Calendar.SATURDAY -> 5
                else -> 6
            }
            val todayDate = SimpleDateFormat("dd.MM", Locale.getDefault()).format(cal.time)
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            var statusMode = prefs.getString("school_status", "normal") ?: "normal"
            val skipDate = prefs.getString("skip_date", "") ?: ""
            if (statusMode == "skip1" && skipDate.isNotEmpty() && skipDate != todayDate) {
                statusMode = "normal"
                prefs.edit().putString("school_status", "normal").apply()
            }

            var statusLabel = "РАСПИСАНИЕ"
            var currSubj = "Свободно"
            var currTime = "Отдых"
            var timeLeft = "На сегодня всё"
            var rightNow = "Нет планов"
            var nextSubj = "—"
            var nextTime = ""
            var foundActive = false

            if (statusMode != "normal") {
                currSubj = when (statusMode) {
                    "skip1" -> "Пропуск (1 день)"
                    "sick" -> "Больничный"
                    else -> "Каникулы!"
                }
                currTime = "Уроки отключены"
                timeLeft = "Сегодня без школы"
                rightNow = currSubj
            } else if (dayIndex in 0..5) {
                val lessons = mutableListOf<Triple<String, Int, Int>>()
                try {
                    val arr = JSONArray(prefs.getString("lessons_day_$dayIndex", "[]"))
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val s = parseTime(o.getString("start"))
                        val e = parseTime(o.getString("end"))
                        if (s >= 0 && e > s) lessons.add(Triple(o.getString("name"), s, e))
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
                        } else nextSubj = "Далее — планы"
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
                val todayEvents = mutableListOf<JSONObject>()
                try {
                    val arr = JSONArray(prefs.getString("custom_events", "[]"))
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val rep = o.optString("days", "")
                        val dt = o.optString("date", "")
                        if ((rep.isNotEmpty() && rep.split(",").contains(dayIndex.toString())) || dt == todayDate) {
                            todayEvents.add(o)
                        }
                    }
                } catch (_: Exception) {}
                todayEvents.sortBy { parseTime(it.optString("start", "00:00")) }

                for (ev in todayEvents) {
                    val type = ev.optString("type", "vocal")
                    val title = ev.optString("title", "Событие")
                    val start = parseTime(ev.optString("start", "00:00"))
                    val end = parseTime(ev.optString("end", "23:59"))
                    val travelMin = ev.optString("travel_min", "15").toIntOrNull() ?: 15
                    val transport = ev.optString("transport", "bus")
                    val bus = ev.optString("bus_to", "т55")
                    val times = ev.optString("bus_times", "")
                    val place = ev.optString("place", "")
                    if (start < 0 || nowMinutes > end + 45) continue

                    currSubj = title
                    currTime = "${formatTime(start)} — ${formatTime(end)}"
                    val leaveTime = start - travelMin

                    if (nowMinutes < leaveTime) {
                        statusLabel = "СКОРО ВЫХОДИТЬ"
                        timeLeft = "ЧЕРЕЗ ${start - nowMinutes} мин"
                        rightNow = if (transport == "walk") "Пешком $travelMin мин" else "Автобус: $bus"
                        nextSubj = if (place.isNotEmpty()) place else "В пути $travelMin мин"
                        nextTime = "Выход в ${formatTime(leaveTime)}"
                    } else if (nowMinutes < start) {
                        val remTravel = start - nowMinutes
                        statusLabel = "ТЫ В ПУТИ"
                        timeLeft = if (transport == "walk") "Осталось идти $remTravel мин" else "Ехать осталось $remTravel мин"
                        val nb = findNextBus(times, nowMinutes)
                        rightNow = if (transport == "bus" && nb >= 0) "$bus через $nb мин" else "В пути: $remTravel мин"
                        nextSubj = if (place.isNotEmpty()) place else "Начало в ${formatTime(start)}"
                        nextTime = if (transport == "bus") "Сядьте на $bus" else "Идём пешком"
                    } else if (nowMinutes <= end) {
                        statusLabel = "ИДЁТ СЕЙЧАС"
                        timeLeft = "ОСТАЛОСЬ ${end - nowMinutes} мин"
                        rightNow = if (place.isNotEmpty()) place else title
                        val bal = prefs.getString("card_balance", "") ?: ""
                        nextSubj = if (type == "meeting" && bal.isNotEmpty()) "Карта: $bal" else "Домой на: $bus"
                        nextTime = "Конец в ${formatTime(end)}"
                    } else {
                        statusLabel = "ЗАНЯТИЕ ОКОНЧЕНО"
                        timeLeft = "Пора домой"
                        rightNow = if (transport == "bus") "Домой на: $bus" else "Пешком домой"
                        val nh = findNextBus(times, nowMinutes)
                        nextSubj = if (nh >= 0) "Приедет через $nh мин" else "Путь $travelMin мин"
                        nextTime = if (times.isNotEmpty()) "Рейсы: $times" else ""
                    }
                    break
                }
            }

            for (id in appWidgetIds) {
                val v = RemoteViews(context.packageName, R.layout.school_widget)
                v.setTextViewText(R.id.tv_status_label, statusLabel)
                v.setTextViewText(R.id.tv_current_subject, currSubj)
                v.setTextViewText(R.id.tv_current_time, currTime)
                v.setTextViewText(R.id.tv_time_left, timeLeft)
                v.setTextViewText(R.id.tv_right_now, rightNow)
                v.setTextViewText(R.id.tv_next_subject, nextSubj)
                v.setTextViewText(R.id.tv_next_time, nextTime)
                appWidgetManager.updateAppWidget(id, v)
            }
        }

        private fun findNextBus(timesStr: String, nowMin: Int): Int {
            if (timesStr.isBlank()) return -1
            return timesStr.split(",").mapNotNull {
                val t = parseTime(it.trim())
                if (t >= nowMin) t - nowMin else null
            }.minOrNull() ?: -1
        }

        private fun parseTime(str: String): Int {
            val p = str.trim().split(":")
            if (p.size != 2) return -1
            val h = p[0].toIntOrNull() ?: return -1
            val m = p[1].toIntOrNull() ?: return -1
            return h * 60 + m
        }

        private fun formatTime(mins: Int) = String.format("%02d:%02d", mins / 60, mins % 60)
    }
}
