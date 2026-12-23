package com.aivo.shared.security

import java.net.URI
import java.net.URISyntaxException

/**
 * Validates service base URLs before a platform adapter creates a network client.
 * Remote endpoints must use HTTPS. Clear-text HTTP is allowed only for explicit
 * local development against loopback addresses.
 */
object ApiEndpointPolicy {
    private const val MAX_BASE_URL_LENGTH = 2048

    fun validateBaseUrl(
        value: String,
        allowLoopbackHttpForDevelopment: Boolean = false
    ): URI {
        require(value.isNotBlank()) { "API base URL must not be blank." }
        require(value.length <= MAX_BASE_URL_LENGTH) {
            "API base URL must not exceed $MAX_BASE_URL_LENGTH characters."
        }

        val uri = try {
            URI(value.trim())
        } catch (error: URISyntaxException) {
            throw IllegalArgumentException("API base URL is not a valid URI.", error)
        }

        val scheme = uri.scheme?.lowercase()
        require(scheme == "https" || scheme == "http") {
            "API base URL must use HTTPS."
        }
        require(uri.host != null) { "API base URL must include a valid host." }
        require(uri.port == -1 || uri.port in 1..65535) {
            "API base URL port must be between 1 and 65535."
        }
        require(uri.rawAuthority?.endsWith(":") != true) {
            "API base URL must not contain an empty port."
        }
        require(uri.userInfo == null) { "API base URL must not contain embedded credentials." }
        require(uri.query == null && uri.fragment == null) {
            "API base URL must not contain a query or fragment."
        }
        require(hasUnambiguousPath(uri.rawPath.orEmpty())) {
            "API base URL path must not contain encoded separators or dot segments."
        }

        if (scheme == "http") {
            val host = uri.host.lowercase().removePrefix("[").removeSuffix("]")
            val loopback = host == "localhost" || host == "127.0.0.1" || host == "::1"
            require(allowLoopbackHttpForDevelopment && loopback) {
                "Clear-text HTTP is allowed only for explicitly enabled loopback development."
            }
        }

        return uri
    }

    private fun hasUnambiguousPath(rawPath: String): Boolean {
        if (rawPath.contains('\\') || ENCODED_SEPARATOR.containsMatchIn(rawPath) || ENCODED_PERCENT.containsMatchIn(rawPath)) return false
        val decodedDots = ENCODED_DOT.replace(rawPath) { "." }
        return decodedDots.split('/').none { it == "." || it == ".." }
    }

    private val ENCODED_DOT = Regex("%2e", RegexOption.IGNORE_CASE)
    private val ENCODED_SEPARATOR = Regex("%(?:2f|5c)", RegexOption.IGNORE_CASE)
    // Reject double-encoding so downstream components cannot reveal traversal after another decode.
    private val ENCODED_PERCENT = Regex("%25", RegexOption.IGNORE_CASE)
}
