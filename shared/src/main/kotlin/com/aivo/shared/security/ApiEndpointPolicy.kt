package com.aivo.shared.security

import java.net.URI
import java.net.URISyntaxException

/**
 * Validates service base URLs before a platform adapter creates a network client.
 * Remote endpoints must use HTTPS. Clear-text HTTP is allowed only for explicit
 * local development against loopback addresses.
 */
object ApiEndpointPolicy {
    fun validateBaseUrl(
        value: String,
        allowLoopbackHttpForDevelopment: Boolean = false
    ): URI {
        require(value.isNotBlank()) { "API base URL must not be blank." }

        val uri = try {
            URI(value.trim()).normalize()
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

        if (scheme == "http") {
            val host = uri.host.lowercase().removePrefix("[").removeSuffix("]")
            val loopback = host == "localhost" || host == "127.0.0.1" || host == "::1"
            require(allowLoopbackHttpForDevelopment && loopback) {
                "Clear-text HTTP is allowed only for explicitly enabled loopback development."
            }
        }

        return uri
    }
}
