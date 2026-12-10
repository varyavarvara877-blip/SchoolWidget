package com.ncorti.kotlin.template.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val msg = intent.getStringExtra("msg") ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val chId = "school_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(chId, "Напоминания об уроках", NotificationManager.IMPORTANCE_HIGH)
            nm.createNotificationChannel(ch)
        }

        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, chId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }.setContentTitle("School Widget")
            .setContentText(msg)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()

        nm.notify((System.currentTimeMillis() % 10000).toInt(), notif)
    }

    companion object {
        fun schedule2MinBefore(context: Context, title: String, startTime: String, isLesson: Boolean, place: String = "") {
            val parts = startTime.trim().split(":")
            if (parts.size != 2) return
            val h = parts[0].toIntOrNull() ?: return
            val m = parts[1].toIntOrNull() ?: return

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                add(Calendar.MINUTE, -2)
            }
            if (cal.timeInMillis <= System.currentTimeMillis()) return

            val text = when {
                isLesson -> "До начала урока «$title» осталось 2 минуты"
                place.isNotEmpty() -> "До начала «$title» ($place) осталось 2 минуты"
                else -> "До начала «$title» осталось 2 минуты"
            }

            val intent = Intent(context, ReminderReceiver::class.java).apply { putExtra("msg", text) }
            val reqCode = (title + startTime).hashCode()
            val pi = PendingIntent.getBroadcast(
                context, reqCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } catch (_: Exception) {
                am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        }
    }
}
