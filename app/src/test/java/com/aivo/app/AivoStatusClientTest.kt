package com.aivo.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

class AivoStatusClientTest {
    @Test
    fun blankBaseUrlReportsBackendNotConfigured() {
        assertEquals(
            "Backend not configured. Set AIVO_API_BASE_URL to an HTTPS service URL.",
            AivoStatusClient.fetch("", allowLoopbackHttpForDevelopment = false)
        )
    }

    @Test
    fun remoteHttpEndpointIsRejected() {
        assertEquals(
            "Backend connection failed. Check the configured HTTPS endpoint.",
            AivoStatusClient.fetch("http://api.example.com", allowLoopbackHttpForDevelopment = true)
        )
    }

    @Test
    fun embeddedCredentialsAreRejected() {
        assertEquals(
            "Backend connection failed. Check the configured HTTPS endpoint.",
            AivoStatusClient.fetch("https://user:secret@example.com", allowLoopbackHttpForDevelopment = false)
        )
    }

    @Test
    fun queryParametersAreRejectedFromBaseUrl() {
        assertEquals(
            "Backend connection failed. Check the configured HTTPS endpoint.",
            AivoStatusClient.fetch("https://api.example.com?token=secret", allowLoopbackHttpForDevelopment = false)
        )
    }

    @Test
    fun loopbackDevelopmentRequestUsesExpectedReadOnlyPathWithoutCredentials() {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 3_000
            val capturedRequest = AtomicReference<List<String>>(emptyList())
            val worker = thread(start = true, isDaemon = true) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    capturedRequest.set(lines)
                    socket.getOutputStream().write(
                        "HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                            .toByteArray()
                    )
                }
            }

            val result = AivoStatusClient.fetch(
                "http://127.0.0.1:${server.localPort}",
                allowLoopbackHttpForDevelopment = true
            )
            worker.join(3_000)

            assertFalse(worker.isAlive)
            assertEquals("Backend unavailable (HTTP 503).", result)
            assertTrue(capturedRequest.get().first().startsWith("GET /api/v1/status HTTP/1.1"))
            assertFalse(capturedRequest.get().any { it.startsWith("Authorization:", ignoreCase = true) })
        }
    }
}
