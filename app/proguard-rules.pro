# Keep reflection-based JSON models used by encrypted stores and backup/restore.
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
-keep class com.aivo.shared.** { *; }
-keep class com.aivo.app.reminders.** { *; }
-keep class com.aivo.app.chat.** { *; }
-keep class com.aivo.app.video.** { *; }
-keep class com.aivo.app.backup.** { *; }
-keep class com.aivo.app.security.AivoSecurityAuditEvent { *; }
-keep class com.aivo.app.recovery.AivoRecoveryEvent { *; }

# Preserve generic signatures for Gson TypeToken-based parsing.
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
