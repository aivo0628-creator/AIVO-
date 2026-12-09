package com.aivo.app.developer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder

class AivoTaskProgressService : Service() {
    private var paused = false
    private var progressPercent: Int? = null
    private var progressMessage = WAITING_MESSAGE

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "AIVO background task status", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                paused = false
                progressPercent = null
                progressMessage = WAITING_MESSAGE
                startForeground(NOTIFICATION_ID, buildNotification())
                TaskServiceState.running = true
                TaskServiceState.paused = false
            }
            ACTION_PAUSE -> {
                if (TaskServiceState.running) {
                    paused = true
                    TaskServiceState.paused = true
                    progressMessage = "Status updates paused by the user."
                    updateNotification()
                }
            }
            ACTION_RESUME -> {
                if (TaskServiceState.running) {
                    paused = false
                    TaskServiceState.paused = false
                    progressMessage = WAITING_MESSAGE
                    updateNotification()
                }
            }
            ACTION_PROGRESS -> {
                if (TaskServiceState.running && !paused) {
                    val percent = intent.getIntExtra(EXTRA_PERCENT, -1)
                    val message = intent.getStringExtra(EXTRA_MESSAGE).orEmpty().take(180)
                    if (percent in 0..100 && message.isNotBlank()) {
                        progressPercent = percent
                        progressMessage = message
                        updateNotification()
                    }
                }
            }
            ACTION_STOP -> {
                TaskServiceState.running = false
                TaskServiceState.paused = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        TaskServiceState.running = false
        TaskServiceState.paused = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun updateNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val pauseOrResume = if (paused) ACTION_RESUME else ACTION_PAUSE
        val pauseLabel = if (paused) "Resume updates" else "Pause updates"
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("AIVO background status")
            .setContentText(progressMessage)
            .setStyle(Notification.BigTextStyle().bigText(progressMessage))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progressPercent ?: 0, progressPercent == null)
            .addAction(Notification.Action.Builder(null, pauseLabel, servicePendingIntent(pauseOrResume, 10)).build())
            .addAction(Notification.Action.Builder(null, "Stop", servicePendingIntent(ACTION_STOP, 11)).build())
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, AivoTaskProgressService::class.java).setAction(action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getService(this, requestCode, intent, flags)
    }

    companion object {
        const val ACTION_START = "com.aivo.app.developer.START_STATUS"
        const val ACTION_PAUSE = "com.aivo.app.developer.PAUSE_STATUS"
        const val ACTION_RESUME = "com.aivo.app.developer.RESUME_STATUS"
        const val ACTION_STOP = "com.aivo.app.developer.STOP_STATUS"
        const val ACTION_PROGRESS = "com.aivo.app.developer.PROGRESS_STATUS"
        const val EXTRA_PERCENT = "progress_percent"
        const val EXTRA_MESSAGE = "progress_message"
        const val CHANNEL_ID = "aivo_background_status"
        const val NOTIFICATION_ID = 1501
        private const val WAITING_MESSAGE = "Waiting for a paired AIVO PC agent. No remote task is running."
    }
}

object TaskServiceState {
    @Volatile var running: Boolean = false
    @Volatile var paused: Boolean = false
}
