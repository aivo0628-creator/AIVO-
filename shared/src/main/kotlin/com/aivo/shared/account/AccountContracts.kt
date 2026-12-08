package com.aivo.shared.account

/**
 * Identity providers supported by the AIVO account-linking contract.
 * Listing a provider here does not imply that its OAuth credentials are configured.
 */
enum class IdentityProvider {
    GOOGLE,
    APPLE,
    EMAIL,
    GITHUB,
    MICROSOFT,
    LOCAL_OFFLINE
}

enum class AccountStatus {
    SIGNED_OUT,
    SIGNED_IN,
    OFFLINE_LOCAL
}

data class LinkedIdentity(
    val provider: IdentityProvider,
    val providerSubject: String,
    val displayLabel: String,
    val linkedAtEpochMillis: Long
) {
    init {
        require(provider != IdentityProvider.LOCAL_OFFLINE) {
            "Local offline profiles are not external linked identities."
        }
        require(providerSubject.isNotBlank()) { "Provider subject must not be blank." }
        require(displayLabel.isNotBlank()) { "Identity display label must not be blank." }
        require(linkedAtEpochMillis >= 0) { "Identity link timestamp must not be negative." }
    }
}

/**
 * Safe account metadata only. Access/refresh tokens must stay in platform SecureStorage
 * and must never be added to this model or serialized into profile/history exports.
 */
data class AivoAccountProfile(
    val accountId: String,
    val displayName: String,
    val emailAddress: String?,
    val status: AccountStatus,
    val linkedIdentities: List<LinkedIdentity> = emptyList()
) {
    init {
        require(accountId.isNotBlank()) { "Account ID must not be blank." }
        require(displayName.isNotBlank()) { "Display name must not be blank." }
        require(emailAddress == null || EMAIL_PATTERN.matches(emailAddress)) {
            "Email address is invalid."
        }
        require(linkedIdentities.map { it.provider }.distinct().size == linkedIdentities.size) {
            "An account cannot link the same provider more than once."
        }
        require(status != AccountStatus.OFFLINE_LOCAL ||
            linkedIdentities.isEmpty()) {
            "Offline local profiles cannot claim externally linked identities."
        }
    }

    companion object {
        private val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}

enum class AuthenticationFailure {
    CANCELLED,
    NETWORK_UNAVAILABLE,
    PROVIDER_UNAVAILABLE,
    INVALID_CREDENTIALS,
    TOKEN_REJECTED,
    ACCOUNT_LINK_CONFLICT,
    VERIFICATION_REQUIRED,
    UNKNOWN
}

data class AuthenticationResult(
    val account: AivoAccountProfile? = null,
    val failure: AuthenticationFailure? = null,
    val userMessage: String
) {
    init {
        require((account == null) xor (failure == null)) {
            "Authentication result must contain either an account or a failure."
        }
        require(userMessage.isNotBlank()) { "A user-facing result message is required." }
    }

    val isSuccess: Boolean get() = account != null
}
