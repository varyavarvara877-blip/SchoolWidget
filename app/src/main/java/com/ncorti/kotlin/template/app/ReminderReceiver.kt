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
        val prefs = context.getSharedPreferences("school_prefs", Context.MODE_PRIVATE)
        val isLesson = intent.getBooleanExtra("is_lesson", false)
        val status = prefs.getString("school_status", "normal") ?: "normal"
        if (isLesson && status != "normal") return

        val msg = intent.getStringExtra("msg") ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val chId = "school_reminders_v2"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(chId, "Напоминания", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, chId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
        val notif = builder.setContentTitle("School Widget")
            .setContentText(msg)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()

        nm.notify((System.currentTimeMillis() % 10000).toInt(), notif)
    }

    companion object {
        fun schedule2MinBefore(
            context: Context,
            title: String,
            startTime: String,
            dayIndex: Int,
            isLesson: Boolean,
            place: String = ""
        ) {
            val parts = startTime.trim().split(":")
            if (parts.size != 2) return
            val h = parts[0].toIntOrNull() ?: return
            val m = parts[1].toIntOrNull() ?: return

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -2)

                if (dayIndex in 0..6) {
                    val targetCalDay = when (dayIndex) {
                        0 -> Calendar.MONDAY
                        1 -> Calendar.TUESDAY
                        2 -> Calendar.WEDNESDAY
                        3 -> Calendar.THURSDAY
                        4 -> Calendar.FRIDAY
                        5 -> Calendar.SATURDAY
                        else -> Calendar.SUNDAY
                    }
                    set(Calendar.DAY_OF_WEEK, targetCalDay)
                    if (timeInMillis <= System.currentTimeMillis()) {
                        add(Calendar.WEEK_OF_YEAR, 1)
                    }
                }
            }
            if (cal.timeInMillis <= System.currentTimeMillis()) return

            val text = when {
                isLesson -> "До начала урока «$title» осталось 2 минуты"
                place.isNotEmpty() -> "До начала «$title» ($place) осталось 2 минуты"
                else -> "До начала «$title» осталось 2 минуты"
            }

            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("msg", text)
                putExtra("is_lesson", isLesson)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                (title + startTime + dayIndex).hashCode(),
                intent,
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
