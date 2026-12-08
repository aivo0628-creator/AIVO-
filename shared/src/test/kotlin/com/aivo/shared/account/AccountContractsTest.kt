package com.aivo.shared.account

import org.junit.Assert.*
import org.junit.Test

class AccountContractsTest {
    @Test
    fun allowsMultipleDistinctExternalProviders() {
        val profile = AivoAccountProfile(
            accountId = "acct-1",
            displayName = "AIVO User",
            emailAddress = "user@example.com",
            status = AccountStatus.SIGNED_IN,
            linkedIdentities = listOf(
                LinkedIdentity(IdentityProvider.GOOGLE, "google-subject", "Google", 10),
                LinkedIdentity(IdentityProvider.GITHUB, "github-subject", "GitHub", 20)
            )
        )
        assertEquals(2, profile.linkedIdentities.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateProviderLinks() {
        AivoAccountProfile(
            "acct-1", "AIVO User", null, AccountStatus.SIGNED_IN,
            listOf(
                LinkedIdentity(IdentityProvider.GOOGLE, "sub-1", "Google", 1),
                LinkedIdentity(IdentityProvider.GOOGLE, "sub-2", "Google", 2)
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun offlineProfileCannotClaimExternalIdentity() {
        AivoAccountProfile(
            "local-1", "Local User", null, AccountStatus.OFFLINE_LOCAL,
            listOf(LinkedIdentity(IdentityProvider.GOOGLE, "sub", "Google", 1))
        )
    }

    @Test
    fun authResultRequiresExactlyOneOutcome() {
        val result = AuthenticationResult(
            failure = AuthenticationFailure.NETWORK_UNAVAILABLE,
            userMessage = "Network unavailable. Try again when connected."
        )
        assertFalse(result.isSuccess)
        assertEquals(AuthenticationFailure.NETWORK_UNAVAILABLE, result.failure)
    }
}
