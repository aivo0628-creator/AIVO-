package com.aivo.app.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

@Composable
fun AivoSecurityLockGate(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val latestOnUnlocked by rememberUpdatedState(onUnlocked)
    var status by remember { mutableStateOf("AIVO is locked. Verify with your biometric or Android device PIN.") }

    val credentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) latestOnUnlocked()
        else status = "Device authentication was cancelled or not completed."
    }

    val biometricPrompt = remember(activity) {
        activity?.let { host ->
            BiometricPrompt(
                host,
                ContextCompat.getMainExecutor(host),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        latestOnUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        status = errString.toString()
                    }

                    override fun onAuthenticationFailed() {
                        status = "Biometric not recognized. Try again or use the device PIN."
                    }
                }
            )
        }
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock AIVO")
            .setSubtitle("Verify your identity to open AIVO.")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Cancel")
            .build()
    }

    Card(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("AIVO is locked", style = MaterialTheme.typography.headlineSmall)
            Text("Your conversations and local workspace remain hidden until you unlock the app.", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = {
                val canAuthenticate = BiometricManager.from(context)
                    .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                if (canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS && biometricPrompt != null) {
                    biometricPrompt.authenticate(promptInfo)
                } else {
                    status = "Biometric authentication is unavailable. Use your Android device PIN/password."
                }
            }) { Text("Unlock with biometrics") }
            Button(onClick = {
                val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                if (!keyguard.isDeviceSecure) {
                    status = "Set a PIN, pattern, or password in Android Settings before using the app lock."
                } else {
                    val intent: Intent? = keyguard.createConfirmDeviceCredentialIntent(
                        "Unlock AIVO",
                        "Confirm your Android screen lock."
                    )
                    if (intent != null) credentialLauncher.launch(intent)
                    else status = "Android device credential confirmation is unavailable."
                }
            }) { Text("Unlock with device PIN") }
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}
