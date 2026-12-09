package com.aivo.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object AivoReminderScheduler {
    fun schedule(context: Context, reminder: AivoReminder) {
        if (reminder.isCompleted) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            reminder.dueAtEpochMillis,
            pendingIntent(context, reminder)
        )
    }

    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context, reminderId))
    }

    private fun pendingIntent(context: Context, reminder: AivoReminder): PendingIntent =
        pendingIntent(context, reminder.id)

    private fun pendingIntent(context: Context, reminderId: String): PendingIntent {
        val intent = Intent(context, AivoReminderReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_REMINDER_ID, reminderId)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(context, reminderId.hashCode(), intent, flags)
    }

    const val ACTION_FIRE = "com.aivo.app.reminders.FIRE"
    const val ACTION_RESTORE = "com.aivo.app.reminders.RESTORE"
    const val EXTRA_REMINDER_ID = "reminder_id"
}
