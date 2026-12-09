package com.aivo.app.weather

import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AivoWeatherDay(val date: String, val minimumCelsius: Double, val maximumCelsius: Double)
data class AivoWeatherSnapshot(
    val temperatureCelsius: Double,
    val apparentTemperatureCelsius: Double,
    val humidityPercent: Int,
    val weatherCode: Int,
    val forecast: List<AivoWeatherDay>
)

internal object AivoWeatherClient {
    fun fetch(latitude: Double, longitude: Double): AivoWeatherSnapshot {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }
        val lat = String.format(Locale.ROOT, "%.5f", latitude)
        val lon = String.format(Locale.ROOT, "%.5f", longitude)
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=3")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AIVO-Android/0.1")
        }
        return try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw IllegalStateException("Weather service unavailable (HTTP $status).")
            if (connection.contentType?.substringBefore(';')?.trim() != "application/json") {
                throw IllegalStateException("Weather service returned an unexpected response.")
            }
            val payload = connection.inputStream.use { stream ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4_096)
                var total = 0
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_RESPONSE_BYTES) { "Weather response was too large." }
                    output.write(buffer, 0, count)
                }
                String(output.toByteArray(), Charsets.UTF_8)
            }
            parse(payload)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parse(payload: String): AivoWeatherSnapshot {
        val root = JsonParser.parseString(payload).asJsonObject
        val current = root.getAsJsonObject("current") ?: error("Weather response has no current conditions.")
        val daily = root.getAsJsonObject("daily") ?: error("Weather response has no forecast.")
        val dates = daily.getAsJsonArray("time") ?: error("Weather forecast dates are missing.")
        val highs = daily.getAsJsonArray("temperature_2m_max") ?: error("Weather forecast highs are missing.")
        val lows = daily.getAsJsonArray("temperature_2m_min") ?: error("Weather forecast lows are missing.")
        require(dates.size() == highs.size() && dates.size() == lows.size()) { "Weather forecast data is incomplete." }
        val days = (0 until dates.size()).map { index ->
            AivoWeatherDay(dates[index].asString, lows[index].asDouble, highs[index].asDouble)
        }
        return AivoWeatherSnapshot(
            current.get("temperature_2m").asDouble,
            current.get("apparent_temperature").asDouble,
            current.get("relative_humidity_2m").asInt,
            current.get("weather_code").asInt,
            days
        )
    }

    fun description(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Mainly clear / partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Conditions unavailable"
    }

    private const val MAX_RESPONSE_BYTES = 64 * 1024
}
