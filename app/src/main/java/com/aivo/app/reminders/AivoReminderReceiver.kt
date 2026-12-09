package com.aivo.app.reminders

import android.content.Context
import android.content.Intent

class AivoReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        Thread {
            try {
                val store = AivoReminderStore(context)
                val reminders = store.load()
                when (intent?.action) {
                    AivoReminderScheduler.ACTION_RESTORE -> {
                        reminders.filter { !it.isCompleted && it.dueAtEpochMillis > System.currentTimeMillis() }
                            .forEach { AivoReminderScheduler.schedule(context, it) }
                    }
                    AivoReminderScheduler.ACTION_FIRE -> {
                        val id = intent.getStringExtra(AivoReminderScheduler.EXTRA_REMINDER_ID) ?: return@Thread
                        val reminder = reminders.firstOrNull { it.id == id && !it.isCompleted } ?: return@Thread
                        showNotification(context, reminder)
                        val interval = when (reminder.recurrence) {
                            "daily" -> DAY_MILLIS
                            "weekly" -> 7 * DAY_MILLIS
                            else -> 0L
                        }
                        if (interval > 0L) {
                            val next = reminder.copy(dueAtEpochMillis = System.currentTimeMillis() + interval)
                            store.save(reminders.map { if (it.id == id) next else it })
                            AivoReminderScheduler.schedule(context, next)
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep receiver failures contained; the app reports reminder storage errors in its UI.
            } finally {
                pending.finish()
            }
        }.start()
    }

    private fun showNotification(context: Context, reminder: AivoReminder) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.createNotificationChannel(
            android.app.NotificationChannel(CHANNEL_ID, "AIVO reminders", android.app.NotificationManager.IMPORTANCE_DEFAULT)
        )
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        val notification = android.app.Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.aivo.app.R.mipmap.ic_launcher)
            .setContentTitle("AIVO reminder")
            .setContentText(reminder.title)
            .setAutoCancel(true)
            .build()
        manager.notify(reminder.id.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "aivo_reminders"
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}
