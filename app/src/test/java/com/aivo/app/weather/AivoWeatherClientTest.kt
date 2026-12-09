package com.aivo.app.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AivoWeatherClientTest {
    @Test
    fun parsesCurrentConditionsAndThreeDayForecast() {
        val payload = """{
          "current": {
            "temperature_2m": 21.5,
            "relative_humidity_2m": 62,
            "apparent_temperature": 22.1,
            "weather_code": 2
          },
          "daily": {
            "time": ["2026-12-09", "2026-12-10", "2026-12-11"],
            "temperature_2m_max": [24.0, 25.0, 23.0],
            "temperature_2m_min": [15.0, 16.0, 14.0]
          }
        }"""
        val result = AivoWeatherClient.parse(payload)
        assertEquals(21.5, result.temperatureCelsius, 0.0)
        assertEquals(22.1, result.apparentTemperatureCelsius, 0.0)
        assertEquals(62, result.humidityPercent)
        assertEquals(3, result.forecast.size)
        assertEquals("2026-12-09", result.forecast.first().date)
        assertEquals(15.0, result.forecast.first().minimumCelsius, 0.0)
        assertTrue(AivoWeatherClient.description(2).contains("partly cloudy"))
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsMissingCurrentConditions() {
        AivoWeatherClient.parse("""{"daily":{}}""")
    }
}
