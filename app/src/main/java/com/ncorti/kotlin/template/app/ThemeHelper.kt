package com.ncorti.kotlin.template.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

object ThemeHelper {
    fun buildThemePage(context: Context, onSync: () -> Unit): LinearLayout {
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        fun box(bg: String) = GradientDrawable().apply { setColor(Color.parseColor(bg)); cornerRadius = 24f }

        val page = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -1)
        }
        val scroll = ScrollView(context)
        val inner = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        val title = TextView(context).apply {
            text = "🎨 Стиль «Жидкое стекло»"
            textSize = 20f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 16)
        }
        inner.addView(title)

        val themes = listOf(
            Triple("Вязаный бежевый (под обои)", "3D3226", "FFF8EE"),
            Triple("Тёмное стекло", "181A20", "FFFFFF"),
            Triple("Светлое ледяное стекло", "E8EEF5", "1A1D24"),
            Triple("Нежно-розовый кварц", "4A2535", "FFEBF2"),
            Triple("Лавандовый туман", "2E254A", "F3EBFF")
        )

        themes.forEach { (name, bgHex, txtHex) ->
            inner.addView(Button(context).apply {
                text = name
                isAllCaps = false
                textSize = 14f
                setTextColor(Color.parseColor("#$txtHex"))
                background = box("#$bgHex")
                setPadding(24, 26, 24, 26)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 12) }
                setOnClickListener {
                    prefs.edit().putString("theme_bg", bgHex).putString("theme_txt", txtHex).apply()
                    onSync()
                    Toast.makeText(context, "Тема: $name", Toast.LENGTH_SHORT).show()
                }
            })
        }

        val alphaLbl = TextView(context).apply {
            text = "Прозрачность стекла:"
            setTextColor(Color.WHITE); textSize = 15f; setPadding(0, 16, 0, 8)
        }
        val alphaSeek = SeekBar(context).apply {
            max = 230
            progress = prefs.getInt("theme_alpha", 136)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        prefs.edit().putInt("theme_alpha", p.coerceAtLeast(30)).apply()
                        onSync()
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }

        val radLbl = TextView(context).apply {
            text = "Скругление углов виджета:"
            setTextColor(Color.WHITE); textSize = 15f; setPadding(0, 20, 0, 8)
        }
        val radSeek = SeekBar(context).apply {
            max = 80
            progress = prefs.getInt("theme_radius", 48)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        prefs.edit().putInt("theme_radius", p).apply()
                        onSync()
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }

        inner.addView(alphaLbl); inner.addView(alphaSeek)
        inner.addView(radLbl); inner.addView(radSeek)
        scroll.addView(inner)
        page.addView(scroll)
        return page
    }
}
