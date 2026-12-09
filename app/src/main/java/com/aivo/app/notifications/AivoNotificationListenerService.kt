package com.aivo.app.notifications

import com.aivo.app.settings.AivoSettingsPreferences

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class AivoNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        AivoNotificationRepository.updateListenerConnection(true)
    }

    override fun onListenerDisconnected() {
        AivoNotificationRepository.updateListenerConnection(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!AivoSettingsPreferences.messagingNotificationsEnabled(this)) {
            AivoNotificationRepository.clearAll()
            return
        }
        if (sbn.packageName !in SUPPORTED_MESSAGING_PACKAGES) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(MAX_TITLE_LENGTH).orEmpty()
        val text = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString()?.take(MAX_TEXT_LENGTH).orEmpty()

        if (title.isBlank() && text.isBlank()) return

        AivoNotificationRepository.upsert(
            AivoNotificationEntry(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title,
                text = text,
                postedAtEpochMillis = sbn.postTime,
                contentIntent = sbn.notification.contentIntent
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        AivoNotificationRepository.remove(sbn.key)
    }

    override fun onDestroy() {
        AivoNotificationRepository.updateListenerConnection(false)
        super.onDestroy()
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 160
        const val MAX_TEXT_LENGTH = 2_000
        val SUPPORTED_MESSAGING_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.google.android.apps.messaging",
            "com.android.messaging",
            "com.samsung.android.messaging"
        )
    }
}
