package com.aivo.app

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal class AivoResponseTooLargeException : IOException(
    "AIVO status response exceeded the configured size limit."
)

internal object AivoHttpResponseReader {
    fun readBounded(input: InputStream, maxBytes: Int): String {
        require(maxBytes > 0) { "Maximum response size must be positive." }
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4_096)
        input.use { stream ->
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                if (output.size() + count > maxBytes) {
                    throw AivoResponseTooLargeException()
                }
                output.write(buffer, 0, count)
            }
        }
        return String(output.toByteArray(), Charsets.UTF_8)
    }
}
