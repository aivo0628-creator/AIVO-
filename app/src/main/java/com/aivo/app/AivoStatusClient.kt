package com.aivo.app

import com.aivo.shared.security.ApiEndpointPolicy
import org.json.JSONObject
import java.net.HttpURLConnection

/**
 * Read-only public capability-status client.
 *
 * The service URL is injected at build time. This client never carries a
 * service bearer token or any user credential in the Android application.
 */
internal object AivoStatusClient {
    fun fetch(
        configuredBaseUrl: String,
        allowLoopbackHttpForDevelopment: Boolean
    ): String {
        if (configuredBaseUrl.isBlank()) {
            return "Backend not configured. Set AIVO_API_BASE_URL to an HTTPS service URL."
        }

        val baseUri = ApiEndpointPolicy.validateBaseUrl(
            configuredBaseUrl,
            allowLoopbackHttpForDevelopment
        )
        val endpoint = baseUri.resolve(
            baseUri.toString().trimEnd('/') + "/api/v1/status"
        )
        val connection = (endpoint.toURL().openConnection() as HttpURLConnection)
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Cache-Control", "no-store")

            val statusCode = connection.responseCode
            if (statusCode != HttpURLConnection.HTTP_OK) {
                "Backend unavailable (HTTP $statusCode)."
            } else {
                val payload = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(payload)
                val capabilities = json.optJSONObject("capabilities")
                val assistant = capabilities?.optString("assistantRuntime", "unknown") ?: "unknown"
                val authentication = capabilities?.optString("authentication", "unknown") ?: "unknown"
                "Backend connected. Assistant: $assistant. Authentication: $authentication."
            }
        } catch (_: Exception) {
            "Backend connection failed. Check the configured HTTPS endpoint."
        } finally {
            connection.disconnect()
        }
    }
}
