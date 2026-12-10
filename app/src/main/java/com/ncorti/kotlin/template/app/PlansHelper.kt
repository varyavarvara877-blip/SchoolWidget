package com.ncorti.kotlin.template.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

object PlansHelper {
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun buildPlansPage(context: Context, onSync: () -> Unit): LinearLayout {
        val page = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -1)
        }
        val scroll = ScrollView(context)
        val inner = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)

        fun box(bg: String) = GradientDrawable().apply { setColor(Color.parseColor(bg)); cornerRadius = 24f }
        fun inp(h: String) = EditText(context).apply {
            hint = h; textSize = 14f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = box("#252932"); setPadding(24, 18, 24, 18)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 12) }
        }

        val etBal = inp("Баланс карты (1 450 ₽)").apply { setText(prefs.getString("card_balance", "")) }
        val bSave = Button(context).apply {
            text = "Сохранить баланс"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#10B981")
            setOnClickListener {
                prefs.edit().putString("card_balance", etBal.text.toString()).apply()
                onSync(); Toast.makeText(context, "Готово", Toast.LENGTH_SHORT).show()
            }
        }
        val bPush = Button(context).apply {
            text = "Авто из пушей банка"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#374151")
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 20) }
            setOnClickListener { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }

        var type = "vocal"
        val repDays = mutableSetOf<Int>()
        val etTitle = inp("Название (Вокал / Театралка / Встреча)")
        val etStart = inp("Начало (16:00)")
        val etEnd = inp("Конец (17:30)")
        val etDate = inp("Дата (ДД.ММ) или выбери дни ниже")
        val etWalk = inp("Минут пешком / до остановки (5)")
        val etBus = inp("Автобус туда и домой (т55)")
        val etTimes = inp("Рейсы автобуса (15:35, 15:50, 17:40)")
        val etPlace = inp("Место / Маршрут (Актовый зал или Метро)")
        val etTravel = inp("Минут в пути (20)")

        val rowTypes = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 3f }
        listOf("vocal" to "🎤 Вокал", "theater" to "🎭 Театр", "meeting" to "👯 Встреча").forEach { (k, t) ->
            rowTypes.addView(Button(context).apply {
                text = t; isAllCaps = false; setTextColor(Color.WHITE); background = box("#8B5CF6")
                layoutParams = LinearLayout.LayoutParams(0, 90, 1f).apply { setMargins(4, 0, 4, 12) }
                setOnClickListener { type = k; Toast.makeText(context, "Выбрано: $t", Toast.LENGTH_SHORT).show() }
            })
        }

        val rowDays = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 7f }
        days.forEachIndexed { i, d ->
            rowDays.addView(Button(context).apply {
                text = d; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = box("#252932")
                layoutParams = LinearLayout.LayoutParams(0, 80, 1f).apply { setMargins(2, 0, 2, 12) }
                setOnClickListener {
                    if (repDays.contains(i)) { repDays.remove(i); background = box("#252932") }
                    else { repDays.add(i); background = box("#8B5CF6") }
                }
            })
        }

        val listBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        fun draw() {
            listBox.removeAllViews()
            val arr = try { JSONArray(prefs.getString("custom_events", "[]")) } catch (_: Exception) { JSONArray() }
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = box("#1A1D24"); setPadding(20, 16, 16, 16)
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 0) }
                }
                row.addView(TextView(context).apply {
                    text = "${o.optString("title")} (${o.optString("start")}-${o.optString("end")})"
                    setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                row.addView(Button(context).apply {
                    text = "✕"; setTextColor(Color.RED); setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener {
                        val na = JSONArray()
                        for (j in 0 until arr.length()) if (j != i) na.put(arr.getJSONObject(j))
                        prefs.edit().putString("custom_events", na.toString()).apply()
                        onSync(); draw()
                    }
                })
                listBox.addView(row)
            }
        }

        val bAdd = Button(context).apply {
            text = "+ Сохранить план"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#8B5CF6")
            setOnClickListener {
                val obj = JSONObject().apply {
                    put("type", type); put("title", etTitle.text.toString()); put("start", etStart.text.toString())
                    put("end", etEnd.text.toString()); put("days", repDays.joinToString(",")); put("date", etDate.text.toString())
                    put("walk_min", etWalk.text.toString().ifEmpty { "5" }); put("bus_to", etBus.text.toString().ifEmpty { "т55" })
                    put("bus_times", etTimes.text.toString()); put("bus_home", etBus.text.toString().ifEmpty { "т55" })
                    put("place", etPlace.text.toString().ifEmpty { "Актовый зал" }); put("route", etPlace.text.toString())
                    put("travel_min", etTravel.text.toString().ifEmpty { "15" })
                }
                val arr = try { JSONArray(prefs.getString("custom_events", "[]")) } catch (_: Exception) { JSONArray() }
                arr.put(obj); prefs.edit().putString("custom_events", arr.toString()).apply()
                onSync(); draw(); Toast.makeText(context, "Сохранено!", Toast.LENGTH_SHORT).show()
            }
        }

        listOf(etBal, bSave, bPush, rowTypes, etTitle, etStart, etEnd, rowDays, etDate, etWalk, etBus, etTimes, etPlace, etTravel, bAdd, listBox)
            .forEach { inner.addView(it) }
        scroll.addView(inner); page.addView(scroll); draw()
        return page
    }
}
