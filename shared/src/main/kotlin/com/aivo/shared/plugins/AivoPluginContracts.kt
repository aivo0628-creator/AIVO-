package com.aivo.shared.plugins

import com.aivo.shared.storage.SecretAlias
import java.net.URI

enum class AivoPluginAuthenticationMethod {
    NONE,
    OAUTH2_PKCE,
    API_KEY
}

enum class AivoPluginActionRisk {
    READ_ONLY,
    EXTERNAL_SIDE_EFFECT
}

data class AivoPluginDescriptor(
    val pluginId: String,
    val displayName: String,
    val publisher: String,
    val description: String,
    val baseUrl: String,
    val authenticationMethod: AivoPluginAuthenticationMethod,
    val requestedScopes: Set<String>
) {
    init {
        require(PLUGIN_ID.matches(pluginId)) { "Plugin ID must be a reverse-domain identifier." }
        require(displayName.isNotBlank() && displayName.length <= 80) { "Plugin display name must contain 1–80 characters." }
        require(publisher.isNotBlank() && publisher.length <= 100) { "Plugin publisher must contain 1–100 characters." }
        require(description.isNotBlank() && description.length <= 1_000) { "Plugin description must contain 1–1,000 characters." }
        val uri = runCatching { URI(baseUrl) }.getOrNull()
        require(uri != null && uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() && uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Plugin base URL must be HTTPS with a host and no embedded credentials, query, or fragment."
        }
        require(requestedScopes.size <= MAX_SCOPES && requestedScopes.all { SCOPE.matches(it) }) {
            "Plugin scopes must be unique, valid, and limited to 20 entries."
        }
        require(authenticationMethod != AivoPluginAuthenticationMethod.NONE || requestedScopes.isEmpty()) {
            "Unauthenticated plugins cannot request account scopes."
        }
    }

    companion object {
        private val PLUGIN_ID = Regex("^[a-z][a-z0-9]*(\\.[a-z][a-z0-9-]*){1,4}$")
        private val SCOPE = Regex("^[a-z][a-z0-9:._-]{0,63}$")
        const val MAX_SCOPES = 20
    }
}

/**
 * Safe connection metadata only. Access tokens, refresh tokens, API keys, and
 * authorization codes must never be stored in this model or a plugin registry.
 */
data class AivoPluginInstallation(
    val accountId: String,
    val pluginId: String,
    val enabled: Boolean = false,
    val grantedScopes: Set<String> = emptySet(),
    val credentialAlias: SecretAlias? = null,
    val connectedAtEpochMillis: Long
) {
    init {
        require(accountId.isNotBlank() && accountId.length <= 128) { "Plugin account ID is invalid." }
        require(pluginId.isNotBlank() && pluginId.length <= 128) { "Plugin ID is invalid." }
        require(grantedScopes.size <= AivoPluginDescriptor.MAX_SCOPES) { "Too many granted plugin scopes." }
        require(connectedAtEpochMillis > 0) { "Plugin connection timestamp is invalid." }
    }
}

data class AivoPluginConsent(
    val accountId: String,
    val pluginId: String,
    val approvedScopes: Set<String>,
    val confirmedByUser: Boolean,
    val approvedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long
) {
    init {
        require(accountId.isNotBlank() && accountId.length <= 128) { "Consent account ID is invalid." }
        require(pluginId.isNotBlank() && pluginId.length <= 128) { "Consent plugin ID is invalid." }
        require(approvedScopes.size <= AivoPluginDescriptor.MAX_SCOPES) { "Too many approved plugin scopes." }
        require(approvedAtEpochMillis > 0 && expiresAtEpochMillis > approvedAtEpochMillis) {
            "Plugin consent expiry must be later than approval."
        }
    }
}

data class AivoPluginAction(
    val actionId: String,
    val relativePath: String,
    val requiredScopes: Set<String>,
    val risk: AivoPluginActionRisk
) {
    init {
        require(actionId.matches(Regex("^[a-z][a-z0-9._-]{0,63}$"))) { "Plugin action ID is invalid." }
        require(relativePath.isNotBlank() && relativePath.length <= 256 &&
            !relativePath.startsWith("/") && !relativePath.startsWith("\\") &&
            !relativePath.contains("..") && !relativePath.contains("://")) {
            "Plugin action path must be a safe relative path."
        }
        require(requiredScopes.size <= AivoPluginDescriptor.MAX_SCOPES &&
            requiredScopes.all { it.matches(Regex("^[a-z][a-z0-9:._-]{0,63}$")) }) {
            "Plugin action scopes are invalid."
        }
    }
}

interface AivoPluginRegistry {
    fun list(accountId: String, limit: Int = 100): List<AivoPluginInstallation>
    fun find(accountId: String, pluginId: String): AivoPluginInstallation?
    fun save(installation: AivoPluginInstallation)
    fun remove(accountId: String, pluginId: String)
}

object AivoPluginPolicy {
    fun canEnable(
        descriptor: AivoPluginDescriptor,
        installation: AivoPluginInstallation,
        consent: AivoPluginConsent?,
        nowEpochMillis: Long
    ): Boolean {
        if (installation.accountId.isBlank() || installation.pluginId != descriptor.pluginId) return false
        if (!installation.grantedScopes.all { it in descriptor.requestedScopes }) return false
        if (descriptor.authenticationMethod == AivoPluginAuthenticationMethod.NONE) {
            if (installation.credentialAlias != null || installation.grantedScopes.isNotEmpty()) return false
        } else if (installation.credentialAlias == null) {
            return false
        }
        if (descriptor.requestedScopes.isEmpty()) return consent == null ||
            (consent.accountId == installation.accountId && consent.pluginId == descriptor.pluginId &&
                consent.confirmedByUser && nowEpochMillis in consent.approvedAtEpochMillis until consent.expiresAtEpochMillis)
        return consent != null &&
            consent.accountId == installation.accountId &&
            consent.pluginId == descriptor.pluginId &&
            consent.confirmedByUser &&
            nowEpochMillis in consent.approvedAtEpochMillis until consent.expiresAtEpochMillis &&
            consent.approvedScopes.containsAll(installation.grantedScopes) &&
            installation.grantedScopes.containsAll(consent.approvedScopes)
    }

    fun canExecute(
        installation: AivoPluginInstallation,
        action: AivoPluginAction,
        userConfirmedSideEffect: Boolean
    ): Boolean {
        if (!installation.enabled) return false
        if (!installation.grantedScopes.containsAll(action.requiredScopes)) return false
        return action.risk == AivoPluginActionRisk.READ_ONLY || userConfirmedSideEffect
    }
}
