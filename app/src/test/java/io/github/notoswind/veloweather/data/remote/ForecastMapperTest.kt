package io.github.notoswind.veloweather.data.remote

import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastMapperTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `current weather is converted to millimeters per hour`() {
        val current = weather().single { it.source == WeatherSource.CURRENT }
        assertEquals(1.2, current.precipitation, 0.001)
        assertEquals(PrecipitationType.RAIN, current.precipitationType)
        assertEquals(WeatherIcon.RAIN, current.icon)
        assertEquals(7L, current.cityId)
    }

    @Test
    fun `hours without data are skipped`() {
        val hours = weather().filter { it.source == WeatherSource.HOURLY }
        assertEquals(listOf(1_798_059_600L, 1_798_063_200L), hours.map { it.timestamp })
    }

    @Test
    fun `rain together with snow is mixed precipitation`() {
        val second = weather().last()
        assertEquals(PrecipitationType.MIXED, second.precipitationType)
        assertEquals(40, second.precipitationProbability)
    }

    @Test
    fun `empty search response has no results`() {
        val response = json.decodeFromString<GeocodingResponse>("""{"generationtime_ms":0.05}""")
        assertTrue(response.results.isEmpty())
    }

    @Test
    fun `weather codes are grouped by condition`() {
        assertEquals(WeatherCondition.CLEAR, conditionOf(1))
        assertEquals(WeatherCondition.CLOUDY, conditionOf(3))
        assertEquals(WeatherCondition.FREEZING_RAIN, conditionOf(66))
        assertEquals(WeatherCondition.SNOW, conditionOf(86))
        assertEquals(WeatherCondition.THUNDERSTORM, conditionOf(95))
    }

    private fun weather() = json.decodeFromString<ForecastResponse>(RESPONSE).toWeather(cityId = 7)

    private companion object {
        /** Сокращённый ответ сервера: два полных часа и один без данных. */
        const val RESPONSE = """
        {
          "latitude": 52.95, "timezone": "Europe/Moscow",
          "current": {
            "time": 1798128900, "interval": 900, "temperature_2m": 0.6,
            "apparent_temperature": -2.9, "relative_humidity_2m": 95, "is_day": 0,
            "precipitation": 0.3, "rain": 0.3, "showers": 0.0, "snowfall": 0.0,
            "weather_code": 61, "surface_pressure": 1006.4, "wind_speed_10m": 2.62,
            "wind_direction_10m": 140, "wind_gusts_10m": 6.2
          },
          "hourly": {
            "time": [1798059600, 1798063200, 1798066800],
            "temperature_2m": [0.9, 0.5, null],
            "apparent_temperature": [-2.7, -3.0, null],
            "relative_humidity_2m": [94, 95, null],
            "is_day": [0, 0, 0],
            "precipitation": [0.0, 0.6, null],
            "rain": [0.0, 0.2, null],
            "showers": [0.0, 0.0, null],
            "snowfall": [0.0, 0.3, null],
            "weather_code": [3, 71, null],
            "surface_pressure": [1007.9, 1007.5, null],
            "wind_speed_10m": [2.86, 2.73, null],
            "wind_direction_10m": [155, 152, null],
            "wind_gusts_10m": [7.1, 6.8, null],
            "precipitation_probability": [5, 40, null]
          }
        }
        """
    }
}
