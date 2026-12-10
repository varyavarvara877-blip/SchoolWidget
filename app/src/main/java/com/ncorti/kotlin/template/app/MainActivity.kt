package com.ncorti.kotlin.template.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private var selDay = 0
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        fun box(c: String) = GradientDrawable().apply { setColor(Color.parseColor(c)); cornerRadius = 22f }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#0F1115")); setPadding(32, 48, 32, 24)
        }
        val boxArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        val pLessons = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, -1) }
        val pPlans = PlansHelper.buildPlansPage(this) { sync() }
        boxArea.addView(pLessons); boxArea.addView(pPlans)

        val dRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 6f }
        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun drawLessons() {
            listBox.removeAllViews()
            val arr = try { JSONArray(prefs.getString("lessons_day_$selDay", "[]")) } catch (_: Exception) { JSONArray() }
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val r = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = box("#1A1D24"); setPadding(20, 16, 16, 16)
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 0) }
                }
                r.addView(TextView(this).apply {
                    text = "${o.getString("name")} (${o.getString("start")}-${o.getString("end")})"
                    setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                })
                r.addView(Button(this).apply {
                    text = "✕"; setTextColor(Color.RED); setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener {
                        val na = JSONArray()
                        for (j in 0 until arr.length()) if (j != i) na.put(arr.getJSONObject(j))
                        prefs.edit().putString("lessons_day_$selDay", na.toString()).apply()
                        sync(); drawLessons()
                    }
                })
                listBox.addView(r)
            }
        }

        days.forEachIndexed { idx, d ->
            dRow.addView(Button(this).apply {
                text = d; isAllCaps = false; setTextColor(Color.WHITE); background = box("#1A1D24")
                layoutParams = LinearLayout.LayoutParams(0, 90, 1f).apply { setMargins(3, 0, 3, 12) }
                setOnClickListener { selDay = idx; drawLessons() }
            })
        }

        fun inp(h: String) = EditText(this).apply {
            hint = h; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = box("#252932"); setPadding(24, 18, 24, 18)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 10) }
        }
        val etSubj = inp("Предмет (Алгебра)")
        val etSt = inp("Начало (08:30)")
        val etEn = inp("Конец (09:15)")
        val bAdd = Button(this).apply {
            text = "+ Добавить урок"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#3B82F6")
            setOnClickListener {
                val arr = try { JSONArray(prefs.getString("lessons_day_$selDay", "[]")) } catch (_: Exception) { JSONArray() }
                arr.put(JSONObject().apply { put("name", etSubj.text.toString()); put("start", etSt.text.toString()); put("end", etEn.text.toString()) })
                prefs.edit().putString("lessons_day_$selDay", arr.toString()).apply()
                etSubj.setText(""); sync(); drawLessons()
            }
        }

        val sc = ScrollView(this).apply { addView(listBox) }
        listOf(dRow, etSubj, etSt, etEn, bAdd, sc).forEach { pLessons.addView(it) }

        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 2f }
        val bL = Button(this).apply {
            text = "📚 Уроки"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#3B82F6")
            layoutParams = LinearLayout.LayoutParams(0, 100, 1f).apply { setMargins(0, 8, 4, 0) }
            setOnClickListener { pLessons.visibility = View.VISIBLE; pPlans.visibility = View.GONE }
        }
        val bP = Button(this).apply {
            text = "✨ Планы"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#8B5CF6")
            layoutParams = LinearLayout.LayoutParams(0, 100, 1f).apply { setMargins(4, 8, 0, 0) }
            setOnClickListener { pLessons.visibility = View.GONE; pPlans.visibility = View.VISIBLE }
        }
        nav.addView(bL); nav.addView(bP)
        root.addView(boxArea); root.addView(nav)
        setContentView(root)
        pPlans.visibility = View.GONE
        drawLessons()
    }

    private fun sync() {
        val m = AppWidgetManager.getInstance(this)
        val ids = m.getAppWidgetIds(ComponentName(this, SchoolWidgetProvider::class.java))
        SchoolWidgetProvider.updateAllWidgets(this, m, ids)
    }
}
