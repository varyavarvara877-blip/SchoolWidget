package com.ncorti.kotlin.template.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121212"))
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        val title = TextView(this).apply {
            text = "Настройка School Widget"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 32)
        }

        fun createInput(hintText: String, key: String, defaultVal: String): EditText {
            return EditText(this).apply {
                hint = hintText
                setText(prefs.getString(key, defaultVal))
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                setBackgroundColor(Color.parseColor("#252525"))
                setPadding(32, 28, 32, 28)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 24) }
                layoutParams = params
            }
        }

        val etCurrSubj = createInput("Текущий урок", "current_subj", "Геометрия")
        val etCurrTime = createInput("Время урока", "current_time", "09:55 — 10:40")
        val etTimeLeft = createInput("Обратный отсчет", "time_left", "ОСТАЛОСЬ 30 мин")
        val etNextSubj = createInput("Следующий урок", "next_subj", "Русский язык")
        val etNextTime = createInput("Время следующего", "next_time", "11:00 — 11:45")

        val saveBtn = Button(this).apply {
            text = "Обновить виджет"
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                prefs.edit()
                    .putString("current_subj", etCurrSubj.text.toString())
                    .putString("current_time", etCurrTime.text.toString())
                    .putString("time_left", etTimeLeft.text.toString())
                    .putString("next_subj", etNextSubj.text.toString())
                    .putString("next_time", etNextTime.text.toString())
                    .apply()

                val intent = Intent(this@MainActivity, SchoolWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    val ids = AppWidgetManager.getInstance(application)
                        .getAppWidgetIds(ComponentName(application, SchoolWidgetProvider::class.java))
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                sendBroadcast(intent)
                Toast.makeText(this@MainActivity, "Виджет обновлён!", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(etCurrSubj)
        layout.addView(etCurrTime)
        layout.addView(etTimeLeft)
        layout.addView(etNextSubj)
        layout.addView(etNextTime)
        layout.addView(saveBtn)
        scroll.addView(layout)

        setContentView(scroll)
    }
}
