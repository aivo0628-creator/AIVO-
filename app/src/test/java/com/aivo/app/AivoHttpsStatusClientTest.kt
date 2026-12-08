package com.aivo.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.TrustManagerFactory
import kotlin.concurrent.thread

class AivoHttpsStatusClientTest {
    @Test
    fun readsPublicStatusOverTlsWithoutSendingCredentials() {
        val keyStorePath = System.getenv("AIVO_TEST_KEYSTORE_PATH")
        val keyStorePassword = System.getenv("AIVO_TEST_KEYSTORE_PASSWORD")
        val trustStorePath = System.getenv("AIVO_TEST_TRUSTSTORE_PATH")
        val trustStorePassword = System.getenv("AIVO_TEST_TRUSTSTORE_PASSWORD")
        assumeTrue(
            !keyStorePath.isNullOrBlank()
                && !keyStorePassword.isNullOrBlank()
                && !trustStorePath.isNullOrBlank()
                && !trustStorePassword.isNullOrBlank()
        )

        val password = keyStorePassword!!.toCharArray()
        val trustPassword = trustStorePassword!!.toCharArray()
        val keyStore = KeyStore.getInstance("PKCS12").apply {
            java.io.FileInputStream(keyStorePath).use { load(it, password) }
        }

        val keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(keyStore, password)
        }
        val trustStore = KeyStore.getInstance("PKCS12").apply {
            java.io.FileInputStream(trustStorePath).use { load(it, trustPassword) }
        }
        val trustManagers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
            init(trustStore)
        }

        val serverContext = SSLContext.getInstance("TLS").apply {
            init(keyManagers.keyManagers, null, null)
        }
        val clientContext = SSLContext.getInstance("TLS").apply {
            init(null, trustManagers.trustManagers, null)
        }

        val previousSocketFactory = HttpsURLConnection.getDefaultSSLSocketFactory()
        val previousHostnameVerifier = HttpsURLConnection.getDefaultHostnameVerifier()
        val server = serverContext.serverSocketFactory.createServerSocket(
            0,
            1,
            InetAddress.getByName("127.0.0.1")
        ) as SSLServerSocket
        server.soTimeout = 5_000

        val capturedRequest = AtomicReference<List<String>>(emptyList())
        val workerError = AtomicReference<String?>(null)
        val worker = thread(start = true, isDaemon = true) {
            try {
                server.accept().use { socket ->
                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
                val lines = mutableListOf<String>()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    lines += line
                }
                capturedRequest.set(lines)

                val body = """{"product":"AIVO","tagline":"One AI. Every Task.","apiVersion":"v1","capabilities":{"assistantRuntime":"not_configured","authentication":"not_configured","microphone":"client_consent_required"}}"""
                val bodyBytes = body.toByteArray(Charsets.UTF_8)
                val headers = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${bodyBytes.size}\r\nConnection: close\r\n\r\n"
                socket.outputStream.write(headers.toByteArray(Charsets.US_ASCII))
                socket.outputStream.write(bodyBytes)
                    socket.outputStream.flush()
                }
            } catch (error: Throwable) {
                workerError.set("${error.javaClass.simpleName}: ${error.message}")
            }
        }

        try {
            HttpsURLConnection.setDefaultSSLSocketFactory(clientContext.socketFactory)
            HttpsURLConnection.setDefaultHostnameVerifier { hostname, _ -> hostname == "127.0.0.1" }

            val result = AivoStatusClient.fetch(
                "https://127.0.0.1:${server.localPort}",
                allowLoopbackHttpForDevelopment = false
            )
            worker.join(5_000)
            println("AIVO_HTTPS_TEST result=$result workerError=${workerError.get()} request=${capturedRequest.get()}")

            assertFalse(worker.isAlive)
            assertEquals(
                "TLS diagnostic: result=${result}; workerError=${workerError.get()}; request=${capturedRequest.get()}",
                "Backend connected. Assistant: not_configured. Authentication: not_configured.",
                result
            )
            assertTrue(capturedRequest.get().first().startsWith("GET /api/v1/status HTTP/1.1"))
            assertFalse(capturedRequest.get().any { it.startsWith("Authorization:", ignoreCase = true) })
        } finally {
            HttpsURLConnection.setDefaultSSLSocketFactory(previousSocketFactory)
            HttpsURLConnection.setDefaultHostnameVerifier(previousHostnameVerifier)
            server.close()
        }
    }
}
