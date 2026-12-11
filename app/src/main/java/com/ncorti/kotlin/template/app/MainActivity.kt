package com.ncorti.kotlin.template.app

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private var selDay = 0
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        fun box(c: String) = GradientDrawable().apply { setColor(Color.parseColor(c)); cornerRadius = 20f }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#0F1115")); setPadding(32, 44, 32, 24)
        }
        val boxArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        val pLessons = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, -1) }
        val pPlans = PlansHelper.buildPlansPage(this) { sync() }
        boxArea.addView(pLessons); boxArea.addView(pPlans)

        val statusRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 4f }
        val modes = listOf("normal" to "🏫 Школа", "skip1" to "⏭ 1 день", "sick" to "🤒 Болею", "holiday" to "🌴 Отдых")
        val modeBtns = mutableMapOf<String, Button>()

        fun refreshModes() {
            val cur = prefs.getString("school_status", "normal") ?: "normal"
            modeBtns.forEach { (k, b) -> b.background = box(if (k == cur) "#10B981" else "#1A1D24") }
        }
        modes.forEach { (k, title) ->
            val b = Button(this).apply {
                text = title; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, 84, 1f).apply { setMargins(3, 0, 3, 10) }
                setOnClickListener {
                    val today = SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date())
                    prefs.edit().putString("school_status", k).putString("skip_date", today).apply()
                    refreshModes(); sync()
                    Toast.makeText(this@MainActivity, "Режим: $title", Toast.LENGTH_SHORT).show()
                }
            }
            modeBtns[k] = b; statusRow.addView(b)
        }
        refreshModes()

        val dRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 6f }
        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun drawLessons() {
            listBox.removeAllViews()
            val arr = try { JSONArray(prefs.getString("lessons_day_$selDay", "[]")) } catch (_: Exception) { JSONArray() }
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val r = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = box("#1A1D24"); setPadding(20, 14, 14, 14)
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
                layoutParams = LinearLayout.LayoutParams(0, 84, 1f).apply { setMargins(3, 0, 3, 10) }
                setOnClickListener { selDay = idx; drawLessons() }
            })
        }

        fun inp(h: String) = EditText(this).apply {
            hint = h; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = box("#252932"); setPadding(22, 16, 22, 16)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 8) }
        }
        val etSubj = inp("Предмет (Физика)")
        val etSt = inp("Начало (08:30)")
        val etEn = inp("Конец (09:15)")
        val bAdd = Button(this).apply {
            text = "+ Добавить урок"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#3B82F6")
            setOnClickListener {
                val name = etSubj.text.toString().trim()
                val st = etSt.text.toString().trim()
                val en = etEn.text.toString().trim()
                val arr = try { JSONArray(prefs.getString("lessons_day_$selDay", "[]")) } catch (_: Exception) { JSONArray() }
                arr.put(JSONObject().apply { put("name", name); put("start", st); put("end", en) })
                prefs.edit().putString("lessons_day_$selDay", arr.toString()).apply()
                ReminderReceiver.schedule2MinBefore(this@MainActivity, name, st, selDay, true, "")
                etSubj.setText(""); sync(); drawLessons()
            }
        }

        val backupRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 2f }
        backupRow.addView(Button(this).apply {
            text = "📋 Скопировать всё"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = box("#374151")
            layoutParams = LinearLayout.LayoutParams(0, 76, 1f).apply { setMargins(0, 8, 4, 4) }
            setOnClickListener { BackupHelper.copyAll(this@MainActivity) }
        })
        backupRow.addView(Button(this).apply {
            text = "📥 Вставить из буфера"; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = box("#374151")
            layoutParams = LinearLayout.LayoutParams(0, 76, 1f).apply { setMargins(4, 8, 0, 4) }
            setOnClickListener { BackupHelper.pasteAll(this@MainActivity) { sync(); drawLessons() } }
        })

        val sc = ScrollView(this).apply { addView(listBox) }
        listOf(statusRow, dRow, etSubj, etSt, etEn, bAdd, backupRow, sc).forEach { pLessons.addView(it) }

        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 2f }
        nav.addView(Button(this).apply {
            text = "📚 Уроки"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#3B82F6")
            layoutParams = LinearLayout.LayoutParams(0, 96, 1f).apply { setMargins(0, 8, 4, 0) }
            setOnClickListener { pLessons.visibility = View.VISIBLE; pPlans.visibility = View.GONE }
        })
        nav.addView(Button(this).apply {
            text = "✨ Планы"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#8B5CF6")
            layoutParams = LinearLayout.LayoutParams(0, 96, 1f).apply { setMargins(4, 8, 0, 0) }
            setOnClickListener { pLessons.visibility = View.GONE; pPlans.visibility = View.VISIBLE }
        })
        root.addView(boxArea); root.addView(nav)
        setContentView(root)
        pPlans.visibility = View.GONE
        drawLessons()
    }

    private fun sync() {
        val m = AppWidgetManager.getInstance(this)
        val ids = m.getAppWidgetIds(ComponentName(this, SchoolWidgetProvider::class.java))
        SchoolWidgetProvider.updateAllWidgets(this, m, ids)
        val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        try {
            val arr = JSONArray(prefs.getString("custom_events", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                o.optString("days", "").split(",").mapNotNull { it.toIntOrNull() }.forEach { dIdx ->
                    ReminderReceiver.schedule2MinBefore(
                        this, o.optString("title"), o.optString("start"), dIdx, false, o.optString("place", "")
                    )
                }
            }
        } catch (_: Exception) {}
    }
}
