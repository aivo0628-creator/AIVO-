package com.aivo.app

import android.os.Bundle
import android.app.KeyguardManager
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aivo.app.chat.EncryptedLocalChatCard
import com.aivo.app.device.AndroidDeviceControlsCard
import com.aivo.app.documents.AivoDocumentLibraryCard
import com.aivo.app.knowledge.AivoKnowledgeLibraryCard
import com.aivo.app.notifications.NotificationAccessCard
import com.aivo.app.reminders.AivoRemindersCard
import com.aivo.app.weather.AivoWeatherCard
import com.aivo.app.navigation.AivoNavigationCard
import com.aivo.app.video.AivoVideoStudioCard
import com.aivo.app.photo.AivoPhotoIntakeCard
import com.aivo.app.health.AivoHealthConnectCard
import com.aivo.app.cleaner.AivoCleanerCard
import com.aivo.app.developer.AivoBackgroundTaskStatusCard
import com.aivo.app.settings.AivoSettingsCard
import com.aivo.app.settings.AivoSettingsPreferences
import com.aivo.app.security.AivoSecurityLockGate
import com.aivo.app.security.AivoSecurityAuditCard
import com.aivo.app.security.AivoSecurityAuditLog
import com.aivo.app.security.AivoSecurityEventType
import com.aivo.app.backup.AivoBackupCard
import com.aivo.app.recovery.AivoSelfHealingCard
import com.aivo.app.notifications.AivoNotificationRepository
import com.aivo.shared.security.MicrophoneConsent
import com.aivo.shared.security.MicrophoneState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PREFS_NAME = "aivo_preferences"
private const val PREF_LANGUAGE = "language"
private const val PREF_PERSONA = "persona"
private const val PREF_THEME = "theme"

class MainActivity : FragmentActivity() {
    private var appLockEnabled by mutableStateOf(false)
    private var appUnlocked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        appLockEnabled = AivoSettingsPreferences.appLockEnabled(this)
        appUnlocked = !appLockEnabled
        setContent {
            AivoApp(
                initialLanguage = preferences.getString(PREF_LANGUAGE, "en") ?: "en",
                initialPersona = preferences.getString(PREF_PERSONA, "male") ?: "male",
                initialTheme = preferences.getString(PREF_THEME, "dark") ?: "dark",
                initialReminderNotificationsEnabled = preferences.getBoolean(AivoSettingsPreferences.REMINDER_NOTIFICATIONS, true),
                initialMessagingNotificationsEnabled = preferences.getBoolean(AivoSettingsPreferences.MESSAGING_NOTIFICATIONS, true),
                initialLockScreenUpdatesEnabled = preferences.getBoolean(AivoSettingsPreferences.LOCK_SCREEN_UPDATES, false),
                appLockEnabled = appLockEnabled,
                appUnlocked = appUnlocked,
                onAppLockChanged = { enabled ->
                    if (enabled) {
                        val deviceSecure = (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure
                        val biometricReady = BiometricManager.from(this)
                            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
                        if (!deviceSecure && !biometricReady) {
                            Toast.makeText(this, "Set a device PIN or enroll biometrics before enabling AIVO app lock.", Toast.LENGTH_LONG).show()
                        } else {
                            appLockEnabled = true
                            appUnlocked = false
                            AivoSettingsPreferences.writeBoolean(this, AivoSettingsPreferences.APP_LOCK_ENABLED, true)
                            AivoSecurityAuditLog.recordAsync(this, AivoSecurityEventType.APP_LOCK_ENABLED)
                        }
                    } else {
                        appLockEnabled = false
                        appUnlocked = true
                        AivoSettingsPreferences.writeBoolean(this, AivoSettingsPreferences.APP_LOCK_ENABLED, false)
                        AivoSecurityAuditLog.recordAsync(this, AivoSecurityEventType.APP_LOCK_DISABLED)
                    }
                },
                onAppUnlocked = { appUnlocked = true },
                savePreference = { key, value -> preferences.edit().putString(key, value).apply() },
                saveBooleanPreference = { key, value -> AivoSettingsPreferences.writeBoolean(this, key, value) }
            )
        }
    }

    override fun onStop() {
        if (appLockEnabled) appUnlocked = false
        super.onStop()
    }
}

@Composable
private fun AivoApp(
    initialLanguage: String,
    initialPersona: String,
    initialTheme: String,
    initialReminderNotificationsEnabled: Boolean,
    initialMessagingNotificationsEnabled: Boolean,
    initialLockScreenUpdatesEnabled: Boolean,
    appLockEnabled: Boolean,
    appUnlocked: Boolean,
    onAppLockChanged: (Boolean) -> Unit,
    onAppUnlocked: () -> Unit,
    savePreference: (String, String) -> Unit,
    saveBooleanPreference: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val microphoneConsent = remember { MicrophoneConsent.newSession() }
    var language by remember { mutableStateOf(initialLanguage.takeIf { it in listOf("en", "ur", "hi") } ?: "en") }
    var persona by remember { mutableStateOf(initialPersona.takeIf { it in listOf("male", "female") } ?: "male") }
    var theme by remember { mutableStateOf(initialTheme.takeIf { it in listOf("dark", "light") } ?: "dark") }
    var reminderNotificationsEnabled by remember { mutableStateOf(initialReminderNotificationsEnabled) }
    var messagingNotificationsEnabled by remember { mutableStateOf(initialMessagingNotificationsEnabled) }
    var lockScreenUpdatesEnabled by remember { mutableStateOf(initialLockScreenUpdatesEnabled) }
    var backendStatus by remember { mutableStateOf("Checking configured AIVO backend…") }

    LaunchedEffect(BuildConfig.AIVO_API_BASE_URL) {
        backendStatus = withContext(Dispatchers.IO) {
            AivoStatusClient.fetch(
                configuredBaseUrl = BuildConfig.AIVO_API_BASE_URL,
                allowLoopbackHttpForDevelopment = BuildConfig.DEBUG
            )
        }
    }

    val isUrdu = language == "ur"
    val isDark = theme == "dark"
    val title = when (language) {
        "ur" -> "ایک AI۔ ہر کام۔"
        "hi" -> "एक AI। हर काम।"
        else -> "One AI. Every Task."
    }
    val onboardingTitle = when (language) {
        "ur" -> "AIVO میں خوش آمدید"
        "hi" -> "AIVO में आपका स्वागत है"
        else -> "Welcome to AIVO"
    }
    val onboardingBody = when (language) {
        "ur" -> "اپنی زبان اور ظاہری شکل منتخب کریں۔ مائیکروفون آپ کی واضح اجازت تک بند رہے گا۔"
        "hi" -> "अपनी भाषा और रूप चुनें। आपकी स्पष्ट अनुमति तक माइक्रोफ़ोन बंद रहेगा।"
        else -> "Choose your language and appearance. The microphone stays off until you explicitly enable it."
    }
    val languageLabel = when (language) { "ur" -> "زبان"; "hi" -> "भाषा"; else -> "Language" }
    val personaLabel = when (language) { "ur" -> "AI کردار"; "hi" -> "AI व्यक्तित्व"; else -> "AI persona" }
    val themeLabel = when (language) { "ur" -> "تھیم"; "hi" -> "थीम"; else -> "Theme" }
    val privacyLabel = when (language) {
        "ur" -> "رازداری اور اجازتیں"
        "hi" -> "गोपनीयता और अनुमतियाँ"
        else -> "Privacy and permissions"
    }
    val privacyBody = when (language) {
        "ur" -> "مائیکروفون ڈیفالٹ طور پر بند ہے۔ یہ ایپ پس منظر میں خاموشی سے نہیں سنتی۔"
        "hi" -> "माइक्रोफ़ोन डिफ़ॉल्ट रूप से बंद है। ऐप पृष्ठभूमि में चुपचाप नहीं सुनता।"
        else -> "Microphone is OFF by default. This app does not silently listen in the background."
    }
    val pairingLabel = when (language) {
        "ur" -> "فون سے PC کنکشن"
        "hi" -> "फ़ोन से PC कनेक्शन"
        else -> "Phone-to-PC pairing"
    }
    val pairingBody = when (language) {
        "ur" -> "PC ایجنٹ کی جوڑی بنانے کی سہولت ابھی دستیاب نہیں۔"
        "hi" -> "PC एजेंट पेयरिंग अभी उपलब्ध नहीं है।"
        else -> "Pairing with the AIVO PC agent is not available in this foundation build."
    }

    MaterialTheme(colorScheme = if (isDark) darkColorScheme(
        primary = Color(0xFF52D8FF),
        background = Color(0xFF071426),
        surface = Color(0xFF0B2037)
    ) else lightColorScheme(
        primary = Color(0xFF006B8F),
        background = Color(0xFFF3F8FC),
        surface = Color.White
    )) {
        CompositionLocalProviderLayout(isUrdu = isUrdu) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("AIVO", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(onboardingTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(onboardingBody, style = MaterialTheme.typography.bodyMedium)

                    PreferenceCard(languageLabel) {
                        ChoiceRow(listOf("English" to "en", "اردو" to "ur", "हिन्दी" to "hi"), language) {
                            language = it
                            savePreference(PREF_LANGUAGE, it)
                        }
                    }
                    PreferenceCard(personaLabel) {
                        ChoiceRow(listOf("Male" to "male", "Female" to "female"), persona) {
                            persona = it
                            savePreference(PREF_PERSONA, it)
                        }
                    }
                    PreferenceCard(themeLabel) {
                        ChoiceRow(listOf("Dark" to "dark", "Light" to "light"), theme) {
                            theme = it
                            savePreference(PREF_THEME, it)
                        }
                    }
                    PreferenceCard(privacyLabel) {
                        Text(privacyBody, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (microphoneConsent.state == MicrophoneState.OFF) "MIC OFF" else "LISTENING",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PreferenceCard(pairingLabel) {
                        Text(pairingBody, style = MaterialTheme.typography.bodyMedium)
                    }
                    AivoSettingsCard(
                        reminderNotificationsEnabled = reminderNotificationsEnabled,
                        messagingNotificationsEnabled = messagingNotificationsEnabled,
                        lockScreenUpdatesEnabled = lockScreenUpdatesEnabled,
                        appLockEnabled = appLockEnabled,
                        onAppLockChanged = onAppLockChanged,
                        onSettingChanged = { key, value ->
                            when (key) {
                                AivoSettingsPreferences.REMINDER_NOTIFICATIONS -> reminderNotificationsEnabled = value
                                AivoSettingsPreferences.MESSAGING_NOTIFICATIONS -> {
                                    messagingNotificationsEnabled = value
                                    if (!value) AivoNotificationRepository.clearAll()
                                }
                                AivoSettingsPreferences.LOCK_SCREEN_UPDATES -> lockScreenUpdatesEnabled = value
                            }
                            saveBooleanPreference(key, value)
                        }
                    )
                    AivoRemindersCard()
                    AivoWeatherCard()
                    AivoNavigationCard()
                    AivoVideoStudioCard()
                    AivoPhotoIntakeCard(language = language)
                    AivoDocumentLibraryCard(language = language)
                    AivoKnowledgeLibraryCard(language = language)
                    AivoHealthConnectCard()
                    AivoCleanerCard()
                    AivoBackgroundTaskStatusCard(enabled = lockScreenUpdatesEnabled)
                    PreferenceCard("AIVO service status") {
                        Text(backendStatus, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Persona preference: $persona", style = MaterialTheme.typography.bodySmall)
                    Text("Chat, voice, and AI provider features are not connected yet.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun CompositionLocalProviderLayout(isUrdu: Boolean, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content
    )
}

@Composable
private fun PreferenceCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ChoiceRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (label, value) ->
            Button(onClick = { onSelect(value) }, enabled = selected != value) {
                Text(label)
            }
        }
    }
}
