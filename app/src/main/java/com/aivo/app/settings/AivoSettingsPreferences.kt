package com.aivo.app.settings

import android.content.Context

object AivoSettingsPreferences {
    const val PREFERENCES_NAME = "aivo_preferences"
    const val REMINDER_NOTIFICATIONS = "reminder_notifications_enabled"
    const val MESSAGING_NOTIFICATIONS = "messaging_notifications_enabled"
    const val LOCK_SCREEN_UPDATES = "lock_screen_updates_enabled"
    const val APP_LOCK_ENABLED = "app_lock_enabled"

    fun reminderNotificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).getBoolean(REMINDER_NOTIFICATIONS, true)

    fun messagingNotificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).getBoolean(MESSAGING_NOTIFICATIONS, true)

    fun lockScreenUpdatesEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).getBoolean(LOCK_SCREEN_UPDATES, false)

    fun appLockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).getBoolean(APP_LOCK_ENABLED, false)

    fun writeBoolean(context: Context, key: String, value: Boolean) {
        require(key in setOf(REMINDER_NOTIFICATIONS, MESSAGING_NOTIFICATIONS, LOCK_SCREEN_UPDATES, APP_LOCK_ENABLED)) {
            "Unsupported AIVO setting."
        }
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, value)
            .apply()
    }
}
