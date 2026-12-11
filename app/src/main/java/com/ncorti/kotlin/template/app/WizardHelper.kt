package com.ncorti.kotlin.template.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object WizardHelper {
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun buildWizard(context: Context, onFinish: () -> Unit): Pair<LinearLayout, () -> Unit> {
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        fun box(bg: String) = GradientDrawable().apply { setColor(Color.parseColor(bg)); cornerRadius = 24f }
        fun inp(h: String) = EditText(context).apply {
            hint = h; textSize = 15f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = box("#252932"); setPadding(28, 22, 28, 22)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 12, 0, 16) }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, -1)
        }
        val header = TextView(context).apply {
            textSize = 20f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 16)
        }
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        val btnNext = Button(context).apply {
            text = "Продолжить →"; isAllCaps = false; textSize = 16f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); background = box("#8B5CF6"); setPadding(16, 24, 16, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        root.addView(header); root.addView(body); root.addView(btnNext)

        var step = 1
        var wDate = SimpleDateFormat("dd.MM", Locale.getDefault()).format(Calendar.getInstance().time)
        val wRepeat = mutableSetOf<Int>()
        var wType = "vocal"
        var wTrans = "bus"

        val etTitle = inp("Например: Вокал / Театралка / Встреча")
        val etStart = inp("Начало (16:00)")
        val etEnd = inp("Конец (17:30)")
        val etPlace = inp("Адрес (например: 9-я Парковая 45 или Актовый зал)")
        val etTravel = inp("Примерно минут в пути (15)")
        val etBus = inp("Автобусы (например: т55, 230)")
        val etTimes = inp("Время прибытия автобуса (15:35, 15:50, 17:40)")

        fun saveAndClose() {
            val obj = JSONObject().apply {
                put("type", wType); put("title", etTitle.text.toString().ifEmpty { "Событие" })
                put("start", etStart.text.toString().ifEmpty { "16:00" })
                put("end", etEnd.text.toString().ifEmpty { "17:30" })
                put("days", wRepeat.joinToString(",")); put("date", wDate)
                put("place", etPlace.text.toString().ifEmpty { "Студия" })
                put("travel_min", etTravel.text.toString().ifEmpty { "15" })
                put("transport", wTrans)
                put("bus_to", if (wTrans == "walk") "" else etBus.text.toString().ifEmpty { "т55" })
                put("bus_times", if (wTrans == "walk") "" else etTimes.text.toString())
            }
            val arr = try { JSONArray(prefs.getString("custom_events", "[]")) } catch (_: Exception) { JSONArray() }
            arr.put(obj); prefs.edit().putString("custom_events", arr.toString()).apply()
            root.visibility = View.GONE
            onFinish()
            Toast.makeText(context, "Событие сохранено!", Toast.LENGTH_SHORT).show()
        }

        fun showStep(s: Int) {
            step = s
            body.removeAllViews()
            btnNext.text = if (s == 8 || (s == 7 && wTrans == "walk")) "✓ Готово, сохранить" else "Продолжить →"

            when (s) {
                1 -> {
                    header.text = "Шаг 1/8: Выбери дату или дни недели"
                    val cal = CalendarView(context).apply {
                        setBackgroundColor(Color.WHITE)
                        setOnDateChangeListener { _, _, m, d -> wDate = String.format("%02d.%02d", d, m + 1) }
                    }
                    val lbl = TextView(context).apply {
                        text = "Или повторять каждую неделю:"; setTextColor(Color.LTGRAY); setPadding(0, 14, 0, 8)
                    }
                    val dRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 7f }
                    days.forEachIndexed { idx, name ->
                        dRow.addView(Button(context).apply {
                            text = name; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
                            setPadding(4, 18, 4, 18)
                            background = box(if (wRepeat.contains(idx)) "#8B5CF6" else "#252932")
                            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(2, 0, 2, 0) }
                            setOnClickListener {
                                if (wRepeat.contains(idx)) { wRepeat.remove(idx); background = box("#252932") }
                                else { wRepeat.add(idx); background = box("#8B5CF6") }
                            }
                        })
                    }
                    body.addView(cal); body.addView(lbl); body.addView(dRow)
                }
                2 -> {
                    header.text = "Шаг 2/8: Режим события"
                    listOf("vocal" to "🎤 Вокал", "theater" to "🎭 Театралка", "meeting" to "👯 Встреча").forEach { (k, t) ->
                        body.addView(Button(context).apply {
                            text = t; textSize = 16f; isAllCaps = false; setTextColor(Color.WHITE)
                            setPadding(16, 24, 16, 24)
                            background = box(if (wType == k) "#8B5CF6" else "#1A1D24")
                            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 14) }
                            setOnClickListener { wType = k; showStep(2) }
                        })
                    }
                }
                3 -> { header.text = "Шаг 3/8: Название"; body.addView(etTitle) }
                4 -> { header.text = "Шаг 4/8: Время занятия"; body.addView(etStart); body.addView(etEnd) }
                5 -> { header.text = "Шаг 5/8: Точный адрес (для GPS-карты)"; body.addView(etPlace) }
                6 -> { header.text = "Шаг 6/8: Примерно минут в пути?"; body.addView(etTravel) }
                7 -> {
                    header.text = "Шаг 7/8: Способ передвижения"
                    listOf("walk" to "🚶 Пешком", "bus" to "🚌 Автобус").forEach { (k, t) ->
                        body.addView(Button(context).apply {
                            text = t; textSize = 16f; isAllCaps = false; setTextColor(Color.WHITE)
                            setPadding(16, 24, 16, 24)
                            background = box(if (wTrans == k) "#8B5CF6" else "#1A1D24")
                            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 14) }
                            setOnClickListener { wTrans = k; showStep(7) }
                        })
                    }
                }
                8 -> {
                    header.text = "Шаг 8/8: Какие автобусы нужны?"
                    body.addView(etBus); body.addView(etTimes)
                }
            }
        }

        btnNext.setOnClickListener {
            if (step == 7 && wTrans == "walk") {
                saveAndClose()
            } else if (step < 8) {
                showStep(step + 1)
            } else {
                saveAndClose()
            }
        }

        val startFn = {
            wRepeat.clear()
            root.visibility = View.VISIBLE
            showStep(1)
        }
        return Pair(root, startFn)
    }
}
