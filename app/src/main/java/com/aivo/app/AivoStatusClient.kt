package com.aivo.app

import com.aivo.shared.security.ApiEndpointPolicy
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection

/**
 * Read-only public capability-status client.
 * The endpoint is injected at build time; no service or user credential is embedded.
 */
internal object AivoStatusClient {
    fun fetch(
        configuredBaseUrl: String,
        allowLoopbackHttpForDevelopment: Boolean
    ): String {
        if (configuredBaseUrl.isBlank()) {
            return "Backend not configured. Set AIVO_API_BASE_URL to an HTTPS service URL."
        }

        var connection: HttpURLConnection? = null
        return try {
            val baseUri = ApiEndpointPolicy.validateBaseUrl(
                configuredBaseUrl,
                allowLoopbackHttpForDevelopment
            )
            val endpoint = baseUri.resolve(
                baseUri.toString().trimEnd('/') + "/api/v1/status"
            )
            connection = endpoint.toURL().openConnection() as HttpURLConnection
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
                val contentType = connection.contentType?.substringBefore(';')?.trim()
                if (contentType != "application/json") {
                    return "Backend returned an unexpected response type."
                }
                val payload = readBoundedResponse(connection)
                val json = JSONObject(payload)
                val capabilities = json.optJSONObject("capabilities")
                val assistant = capabilities?.optString("assistantRuntime", "unknown") ?: "unknown"
                val authentication = capabilities?.optString("authentication", "unknown") ?: "unknown"
                "Backend connected. Assistant: $assistant. Authentication: $authentication."
            }
        } catch (_: Exception) {
            "Backend connection failed. Check the configured HTTPS endpoint."
        } finally {
            connection?.disconnect()
        }
    }

    private fun readBoundedResponse(connection: HttpURLConnection): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4_096)
        connection.inputStream.use { input ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_RESPONSE_BYTES) {
                    throw IOException("AIVO status response exceeded the configured size limit.")
                }
                output.write(buffer, 0, count)
            }
        }
        return String(output.toByteArray(), Charsets.UTF_8)
    }

    private const val MAX_RESPONSE_BYTES = 64 * 1024
}
