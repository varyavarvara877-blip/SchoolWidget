package com.ncorti.kotlin.template.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray

object PlansHelper {
    private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun buildPlansPage(context: Context, onSync: () -> Unit): LinearLayout {
        val page = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, -1)
        }
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        fun box(bg: String) = GradientDrawable().apply { setColor(Color.parseColor(bg)); cornerRadius = 24f }

        val mainBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(-1, -1)
        }
        val scroll = ScrollView(context).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        val inner = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        val etBal = EditText(context).apply {
            hint = "Баланс карты (1 450 ₽)"; textSize = 14f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            background = box("#252932"); setPadding(24, 18, 24, 18)
            setText(prefs.getString("card_balance", ""))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 10) }
        }
        val balRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 2f }
        balRow.addView(Button(context).apply {
            text = "💾 Баланс"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#10B981")
            layoutParams = LinearLayout.LayoutParams(0, 84, 1f).apply { setMargins(0, 0, 6, 16) }
            setOnClickListener {
                prefs.edit().putString("card_balance", etBal.text.toString()).apply()
                onSync(); Toast.makeText(context, "Баланс сохранён", Toast.LENGTH_SHORT).show()
            }
        })
        balRow.addView(Button(context).apply {
            text = "🔔 Авто из пушей"; isAllCaps = false; setTextColor(Color.WHITE); background = box("#374151")
            layoutParams = LinearLayout.LayoutParams(0, 84, 1f).apply { setMargins(6, 0, 0, 16) }
            setOnClickListener { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })

        val title = TextView(context).apply {
            text = "📅 Недельное расписание планов"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); setPadding(0, 4, 0, 12)
        }
        val listBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        fun drawList() {
            listBox.removeAllViews()
            val arr = try { JSONArray(prefs.getString("custom_events", "[]")) } catch (_: Exception) { JSONArray() }
            if (arr.length() == 0) {
                listBox.addView(TextView(context).apply {
                    text = "Пока нет планов. Нажми «+ Создать событие» ниже!"
                    setTextColor(Color.GRAY); setPadding(0, 20, 0, 20)
                })
                return
            }
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = box("#1A1D24"); setPadding(22, 16, 16, 16)
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 10) }
                }
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
                val dStr = o.optString("days", "")
                val whenTxt = if (dStr.isNotEmpty()) {
                    dStr.split(",").mapNotNull { it.toIntOrNull()?.let { idx -> days.getOrNull(idx) } }.joinToString(", ")
                } else o.optString("date", "")
                col.addView(TextView(context).apply {
                    text = "${o.optString("title")} • $whenTxt"; textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
                })
                col.addView(TextView(context).apply {
                    text = "${o.optString("start")}–${o.optString("end")} | ${o.optString("place")} (${o.optString("travel_min")} мин)"
                    textSize = 12f; setTextColor(Color.parseColor("#9AA0A6"))
                })
                card.addView(col)
                card.addView(Button(context).apply {
                    text = "✕"; setTextColor(Color.RED); setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener {
                        val na = JSONArray()
                        for (j in 0 until arr.length()) if (j != i) na.put(arr.getJSONObject(j))
                        prefs.edit().putString("custom_events", na.toString()).apply()
                        onSync(); drawList()
                    }
                })
                listBox.addView(card)
            }
        }

        val (wizardView, openWizard) = WizardHelper.buildWizard(context) {
            mainBox.visibility = View.VISIBLE
            onSync(); drawList()
        }

        val btnNew = Button(context).apply {
            text = "+ Создать событие"; isAllCaps = false; textSize = 15f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE); background = box("#8B5CF6")
            layoutParams = LinearLayout.LayoutParams(-1, 106).apply { setMargins(0, 10, 0, 0) }
            setOnClickListener { mainBox.visibility = View.GONE; openWizard() }
        }

        inner.addView(etBal); inner.addView(balRow); inner.addView(title); inner.addView(listBox)
        scroll.addView(inner)
        mainBox.addView(scroll); mainBox.addView(btnNew)
        page.addView(mainBox); page.addView(wizardView)
        drawList()
        return page
    }
}
