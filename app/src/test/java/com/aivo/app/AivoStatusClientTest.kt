package com.aivo.app

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
