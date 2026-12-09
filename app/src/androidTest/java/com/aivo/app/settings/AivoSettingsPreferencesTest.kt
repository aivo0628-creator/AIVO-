package com.aivo.app.settings

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoSettingsPreferencesTest {
    @Test
    fun persistsNotificationAndLockScreenPreferencesWithSafeDefaults() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences(AivoSettingsPreferences.PREFERENCES_NAME, android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        assertTrue(AivoSettingsPreferences.reminderNotificationsEnabled(context))
        assertTrue(AivoSettingsPreferences.messagingNotificationsEnabled(context))
        assertFalse(AivoSettingsPreferences.lockScreenUpdatesEnabled(context))
        assertFalse(AivoSettingsPreferences.appLockEnabled(context))

        AivoSettingsPreferences.writeBoolean(context, AivoSettingsPreferences.REMINDER_NOTIFICATIONS, false)
        AivoSettingsPreferences.writeBoolean(context, AivoSettingsPreferences.MESSAGING_NOTIFICATIONS, false)
        AivoSettingsPreferences.writeBoolean(context, AivoSettingsPreferences.LOCK_SCREEN_UPDATES, true)
        AivoSettingsPreferences.writeBoolean(context, AivoSettingsPreferences.APP_LOCK_ENABLED, true)

        assertFalse(AivoSettingsPreferences.reminderNotificationsEnabled(context))
        assertFalse(AivoSettingsPreferences.messagingNotificationsEnabled(context))
        assertTrue(AivoSettingsPreferences.lockScreenUpdatesEnabled(context))
        assertTrue(AivoSettingsPreferences.appLockEnabled(context))
        prefs.edit().clear().commit()
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownPreferenceKeys() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AivoSettingsPreferences.writeBoolean(context, "untrusted_key", true)
    }
}
