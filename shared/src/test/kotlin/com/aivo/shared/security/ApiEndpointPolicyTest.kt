package com.aivo.shared.security

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiEndpointPolicyTest {
    @Test
    fun acceptsHttpsRemoteEndpoint() {
        val endpoint = ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1")
        assertEquals("https", endpoint.scheme)
        assertEquals("api.example.com", endpoint.host)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRemoteClearTextHttp() {
        ApiEndpointPolicy.validateBaseUrl("http://api.example.com")
    }

    @Test
    fun allowsLoopbackHttpOnlyWhenDevelopmentFlagIsExplicit() {
        val endpoint = ApiEndpointPolicy.validateBaseUrl(
            "http://127.0.0.1:8787",
            allowLoopbackHttpForDevelopment = true
        )
        assertEquals("127.0.0.1", endpoint.host)
    }

    @Test
    fun allowsIpv6LoopbackHttpOnlyWhenDevelopmentFlagIsExplicit() {
        val endpoint = ApiEndpointPolicy.validateBaseUrl(
            "http://[::1]:8787",
            allowLoopbackHttpForDevelopment = true
        )
        assertEquals(8787, endpoint.port)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLocalhostLookalikeForDevelopmentHttp() {
        ApiEndpointPolicy.validateBaseUrl(
            "http://localhost.example.com:8787",
            allowLoopbackHttpForDevelopment = true
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLoopbackHttpByDefault() {
        ApiEndpointPolicy.validateBaseUrl("http://localhost:8787")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmbeddedCredentials() {
        ApiEndpointPolicy.validateBaseUrl("https://user:password@api.example.com")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchemes() {
        ApiEndpointPolicy.validateBaseUrl("ftp://api.example.com")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPortZero() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com:0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPortAboveTcpRange() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com:65536")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyPortDelimiter() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com:")
    }

    @Test
    fun acceptsMaximumTcpPort() {
        assertEquals(65535, ApiEndpointPolicy.validateBaseUrl("https://api.example.com:65535").port)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsQueryAndFragmentInBaseUrl() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1?token=secret")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLiteralDotDotPathSegments() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1/../admin")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLiteralDotPathSegments() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1/./admin")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPercentEncodedDotDotPathSegments() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1/%2e%2e/admin")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEncodedPathSeparators() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1%2f..%2fadmin")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDoubleEncodedPathTraversal() {
        ApiEndpointPolicy.validateBaseUrl("https://api.example.com/v1/%252e%252e/admin")
    }

    @Test
    fun acceptsEndpointAtMaximumLength() {
        val prefix = "https://api.example.com/"
        val endpoint = prefix + "a".repeat(2048 - prefix.length)
        assertEquals(2048, ApiEndpointPolicy.validateBaseUrl(endpoint).toString().length)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEndpointLongerThanMaximumLength() {
        val prefix = "https://api.example.com/"
        val endpoint = prefix + "a".repeat(2049 - prefix.length)
        ApiEndpointPolicy.validateBaseUrl(endpoint)
    }
}
