package com.ncorti.kotlin.template.app

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.regex.Pattern

class BankNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val extras = sbn?.notification?.extras ?: return
        val text = (extras.getCharSequence("android.text")?.toString() ?: "") + " " +
                (extras.getCharSequence("android.bigText")?.toString() ?: "")

        val lower = text.lowercase()
        if (lower.contains("баланс") || lower.contains("доступно") || lower.contains("остаток")) {
            val matcher = Pattern.compile("(?:баланс|доступно|остаток)[:\\s]*([0-9\\s.,]+)\\s*(?:₽|руб|rur)?", Pattern.CASE_INSENSITIVE).matcher(text)
            if (matcher.find()) {
                val balance = matcher.group(1)?.trim() ?: return
                val prefs = getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
                prefs.edit().putString("card_balance", "$balance ₽").apply()

                val manager = AppWidgetManager.getInstance(this)
                val ids = manager.getAppWidgetIds(ComponentName(this, SchoolWidgetProvider::class.java))
                SchoolWidgetProvider.updateAllWidgets(this, manager, ids)
            }
        }
    }
}
