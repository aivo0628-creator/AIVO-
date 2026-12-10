package com.aivo.shared.plugins

import com.aivo.shared.storage.SecretAlias
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoPluginContractsTest {
    private fun descriptor(
        method: AivoPluginAuthenticationMethod = AivoPluginAuthenticationMethod.OAUTH2_PKCE,
        scopes: Set<String> = setOf("profile.read", "calendar.read")
    ) = AivoPluginDescriptor(
        pluginId = "com.example.calendar",
        displayName = "Example Calendar",
        publisher = "Example Inc.",
        description = "Read calendar events from an approved external service.",
        baseUrl = "https://api.example.com/v1",
        authenticationMethod = method,
        requestedScopes = scopes
    )

    private fun installation(
        scopes: Set<String> = setOf("profile.read"),
        alias: SecretAlias? = SecretAlias.from("plugin.example.calendar")
    ) = AivoPluginInstallation(
        accountId = "account-1",
        pluginId = "com.example.calendar",
        enabled = false,
        grantedScopes = scopes,
        credentialAlias = alias,
        connectedAtEpochMillis = 1_000L
    )

    @Test
    fun pluginRequiresHttpsAndRejectsEmbeddedCredentialsOrUnsafeUrls() {
        assertTrue(runCatching { descriptor() }.isSuccess)
        assertFalse(runCatching { descriptor().copy(baseUrl = "http://api.example.com") }.isSuccess)
        assertFalse(runCatching { descriptor().copy(baseUrl = "https://user:pass@api.example.com") }.isSuccess)
        assertFalse(runCatching { descriptor().copy(baseUrl = "https://api.example.com/path?token=x") }.isSuccess)
    }

    @Test
    fun standardDottedOAuthScopesAreAcceptedButMalformedScopesAreRejected() {
        assertTrue(runCatching { descriptor(scopes = setOf("profile.read", "calendar.events:write")) }.isSuccess)
        assertFalse(runCatching { descriptor(scopes = setOf("Profile.Read")) }.isSuccess)
        assertFalse(runCatching { descriptor(scopes = setOf("scope with spaces")) }.isSuccess)
    }

    @Test
    fun installationIsDisabledByDefaultAndCredentialsAreReferencesOnly() {
        val value = installation()
        assertFalse(value.enabled)
        assertTrue(value.credentialAlias?.value == "plugin.example.calendar")
    }

    @Test
    fun enablingRequiresExactAccountPluginScopeConsentAndValidExpiry() {
        val value = installation()
        val consent = AivoPluginConsent(
            accountId = "account-1",
            pluginId = "com.example.calendar",
            approvedScopes = setOf("profile.read"),
            confirmedByUser = true,
            approvedAtEpochMillis = 1_500L,
            expiresAtEpochMillis = 5_000L
        )
        assertTrue(AivoPluginPolicy.canEnable(descriptor(), value, consent, 2_000L))
        assertFalse(AivoPluginPolicy.canEnable(descriptor(), value, consent, 5_000L))
        assertFalse(AivoPluginPolicy.canEnable(descriptor(), value.copy(accountId = "account-2"), consent, 2_000L))
        assertFalse(AivoPluginPolicy.canEnable(descriptor(), value, consent.copy(confirmedByUser = false), 2_000L))
        assertFalse(AivoPluginPolicy.canEnable(descriptor(), value, consent.copy(approvedScopes = setOf("calendar.read")), 2_000L))
    }

    @Test
    fun authenticatedPluginCannotEnableWithoutSecureCredentialAlias() {
        val value = installation(alias = null)
        val consent = AivoPluginConsent("account-1", "com.example.calendar", setOf("profile.read"), true, 1_500L, 5_000L)
        assertFalse(AivoPluginPolicy.canEnable(descriptor(), value, consent, 2_000L))
    }

    @Test
    fun unauthenticatedPluginCannotRequestScopesOrStoreCredential() {
        assertFalse(runCatching { descriptor(AivoPluginAuthenticationMethod.NONE, setOf("profile.read")) }.isSuccess)
        val noAuth = descriptor(AivoPluginAuthenticationMethod.NONE, emptySet())
        val value = installation(scopes = emptySet(), alias = null)
        assertTrue(AivoPluginPolicy.canEnable(noAuth, value, null, 2_000L))
    }

    @Test
    fun externalSideEffectsRequirePerActionConfirmation() {
        val enabled = installation().copy(enabled = true)
        val read = AivoPluginAction("list-events", "events/list", setOf("profile.read"), AivoPluginActionRisk.READ_ONLY)
        val write = AivoPluginAction("create-event", "events/create", setOf("profile.read"), AivoPluginActionRisk.EXTERNAL_SIDE_EFFECT)
        assertTrue(AivoPluginPolicy.canExecute(enabled, read, false))
        assertFalse(AivoPluginPolicy.canExecute(enabled, write, false))
        assertTrue(AivoPluginPolicy.canExecute(enabled, write, true))
        assertFalse(AivoPluginPolicy.canExecute(enabled.copy(enabled = false), read, true))
    }

    @Test
    fun actionAcceptsDottedScopesAndRejectsMalformedScopeNames() {
        assertTrue(runCatching {
            AivoPluginAction("read-events", "events/list", setOf("calendar.events:read"), AivoPluginActionRisk.READ_ONLY)
        }.isSuccess)
        assertFalse(runCatching {
            AivoPluginAction("read-events", "events/list", setOf("Calendar.Read"), AivoPluginActionRisk.READ_ONLY)
        }.isSuccess)
    }

    @Test
    fun actionRejectsTraversalAndAbsoluteUrls() {
        assertFalse(runCatching {
            AivoPluginAction("read", "../secrets", emptySet(), AivoPluginActionRisk.READ_ONLY)
        }.isSuccess)
        assertFalse(runCatching {
            AivoPluginAction("read", "https://evil.example", emptySet(), AivoPluginActionRisk.READ_ONLY)
        }.isSuccess)
    }
}
