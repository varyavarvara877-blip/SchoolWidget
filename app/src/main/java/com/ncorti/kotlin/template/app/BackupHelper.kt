package com.ncorti.kotlin.template.app

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

object BackupHelper {
    fun copyAll(context: Context) {
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val all = JSONObject()
        for (d in 0..5) all.put("d$d", prefs.getString("lessons_day_$d", "[]"))
        all.put("ev", prefs.getString("custom_events", "[]"))
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("schedule", all.toString()))
        Toast.makeText(context, "Расписание скопировано!", Toast.LENGTH_SHORT).show()
    }

    fun pasteAll(context: Context, onDone: () -> Unit) {
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val txt = cb.primaryClip?.getItemAt(0)?.text?.toString() ?: return
        try {
            val all = JSONObject(txt)
            val ed = prefs.edit()
            for (d in 0..5) if (all.has("d$d")) ed.putString("lessons_day_$d", all.getString("d$d"))
            if (all.has("ev")) ed.putString("custom_events", all.getString("ev"))
            ed.apply()
            onDone()
            Toast.makeText(context, "Расписание восстановлено!", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "В буфере нет расписания", Toast.LENGTH_SHORT).show()
        }
    }

    fun syncAll(context: Context) {
        val m = AppWidgetManager.getInstance(context)
        val ids = m.getAppWidgetIds(ComponentName(context, SchoolWidgetProvider::class.java))
        SchoolWidgetProvider.updateAllWidgets(context, m, ids)
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        try {
            val arr = JSONArray(prefs.getString("custom_events", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val dList = o.optString("days").split(",").mapNotNull { it.toIntOrNull() }
                for (dIdx in dList) {
                    ReminderReceiver.schedule2MinBefore(
                        context, o.optString("title"), o.optString("start"), dIdx, false, o.optString("place")
                    )
                }
            }
        } catch (_: Exception) {}
    }
}
