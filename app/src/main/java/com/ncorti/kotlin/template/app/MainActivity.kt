package com.ncorti.kotlin.template.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private var selectedDay = 0
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
    private lateinit var listContainer: LinearLayout
    private val dayButtons = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F1115"))
            setPadding(40, 56, 40, 40)
        }

        val header = TextView(this).apply {
            text = "Дневник и расписание"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }

        val subHeader = TextView(this).apply {
            text = "Виджет сам считает минуты до звонка"
            textSize = 13f
            setTextColor(Color.parseColor("#9AA0A6"))
            setPadding(0, 6, 0, 28)
        }

        val daysRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 6f
        }

        days.forEachIndexed { index, label ->
            val btn = Button(this).apply {
                text = label
                textSize = 13f
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(0, 110, 1f).apply {
                    setMargins(6, 0, 6, 0)
                }
                setOnClickListener {
                    selectedDay = index
                    updateDayTabs()
                    renderLessons()
                }
            }
            dayButtons.add(btn)
            daysRow.addView(btn)
        }

        val formCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A1D24"))
                cornerRadius = 36f
            }
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 28, 0, 24) }
        }

        fun styledInput(hintText: String): EditText {
            return EditText(this).apply {
                hint = hintText
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#7A808A"))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#252932"))
                    cornerRadius = 24f
                }
                setPadding(28, 22, 28, 22)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 16) }
            }
        }

        val etSubject = styledInput("Предмет (например: Алгебра)")
        val timeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 2f
        }
        val etStart = styledInput("Начало (08:30)").apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 8, 16)
            }
        }
        val etEnd = styledInput("Конец (09:15)").apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(8, 0, 0, 16)
            }
        }
        timeRow.addView(etStart)
        timeRow.addView(etEnd)

        val addBtn = Button(this).apply {
            text = "+ Добавить урок"
            isAllCaps = false
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#3B82F6"))
                cornerRadius = 24f
            }
            setOnClickListener {
                val name = etSubject.text.toString().trim()
                val start = etStart.text.toString().trim()
                val end = etEnd.text.toString().trim()
                if (name.isEmpty() || !start.contains(":") || !end.contains(":")) {
                    Toast.makeText(this@MainActivity, "Введи предмет и время ЧЧ:ММ", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                addLesson(name, start, end)
                etSubject.setText("")
                etStart.setText("")
                etEnd.setText("")
            }
        }

        formCard.addView(etSubject)
        formCard.addView(timeRow)
        formCard.addView(addBtn)

        val scroll = ScrollView(this)
        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(listContainer)

        root.addView(header)
        root.addView(subHeader)
        root.addView(daysRow)
        root.addView(formCard)
        root.addView(scroll)

        setContentView(root)
        updateDayTabs()
        renderLessons()
    }

    private fun updateDayTabs() {
        dayButtons.forEachIndexed { idx, btn ->
            val active = idx == selectedDay
            btn.setTextColor(if (active) Color.WHITE else Color.parseColor("#9AA0A6"))
            btn.background = GradientDrawable().apply {
                setColor(if (active) Color.parseColor("#3B82F6") else Color.parseColor("#1A1D24"))
                cornerRadius = 24f
            }
        }
    }

    private fun addLesson(name: String, start: String, end: String) {
        val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("lessons_day_$selectedDay", "[]"))
        arr.put(JSONObject().apply {
            put("name", name)
            put("start", start)
            put("end", end)
        })
        prefs.edit().putString("lessons_day_$selectedDay", arr.toString()).apply()
        syncWidget()
        renderLessons()
    }

    private fun renderLessons() {
        listContainer.removeAllViews()
        val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("lessons_day_$selectedDay", "[]"))

        if (arr.length() == 0) {
            val empty = TextView(this).apply {
                text = "На ${days[selectedDay]} уроков пока нет"
                setTextColor(Color.parseColor("#7A808A"))
                gravity = Gravity.CENTER
                setPadding(0, 32, 0, 0)
            }
            listContainer.addView(empty)
            return
        }

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1A1D24"))
                    cornerRadius = 28f
                }
                setPadding(32, 24, 24, 24)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 16) }
            }

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvName = TextView(this).apply {
                text = obj.getString("name")
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            }

            val tvTime = TextView(this).apply {
                text = "${obj.getString("start")} — ${obj.getString("end")}"
                textSize = 13f
                setTextColor(Color.parseColor("#9AA0A6"))
            }

            val delBtn = Button(this).apply {
                text = "✕"
                setTextColor(Color.parseColor("#EF4444"))
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val newArr = JSONArray()
                    for (j in 0 until arr.length()) {
                        if (j != i) newArr.put(arr.getJSONObject(j))
                    }
                    prefs.edit().putString("lessons_day_$selectedDay", newArr.toString()).apply()
                    syncWidget()
                    renderLessons()
                }
            }

            info.addView(tvName)
            info.addView(tvTime)
            card.addView(info)
            card.addView(delBtn)
            listContainer.addView(card)
        }
    }

    private fun syncWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, SchoolWidgetProvider::class.java))
        SchoolWidgetProvider.updateAllWidgets(this, manager, ids)
    }
}
