package io.github.notoswind.veloweather.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Прогноз погоды Open-Meteo: https://open-meteo.com/en/docs */
interface ForecastApi {

    @GET("v1/forecast?timeformat=unixtime&wind_speed_unit=ms&current=$CURRENT_FIELDS&hourly=$HOURLY_FIELDS")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("timezone") timeZone: String,
        @Query("forecast_days") days: Int,
    ): ForecastResponse

    companion object {
        const val BASE_URL = "https://api.open-meteo.com/"

        private const val CURRENT_FIELDS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,is_day,precipitation,rain," +
                "showers,snowfall,weather_code,surface_pressure,wind_speed_10m," +
                "wind_direction_10m,wind_gusts_10m"
        private const val HOURLY_FIELDS = "$CURRENT_FIELDS,precipitation_probability"
    }
}

@Serializable
data class ForecastResponse(
    val current: CurrentDto,
    val hourly: HourlyDto,
)

@Serializable
data class CurrentDto(
    val time: Long,
    /** За сколько секунд посчитаны осадки. */
    val interval: Int,
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("apparent_temperature") val feelsLike: Double,
    @SerialName("relative_humidity_2m") val humidity: Int,
    @SerialName("is_day") val isDay: Int,
    val precipitation: Double,
    val rain: Double,
    val showers: Double,
    val snowfall: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("surface_pressure") val pressure: Double,
    @SerialName("wind_speed_10m") val windSpeed: Double,
    @SerialName("wind_direction_10m") val windDirection: Int,
    @SerialName("wind_gusts_10m") val windGusts: Double? = null,
)

/** Каждый список — один показатель, индекс — номер часа. В конце прогноза бывают пропуски. */
@Serializable
data class HourlyDto(
    val time: List<Long>,
    @SerialName("temperature_2m") val temperature: List<Double?>,
    @SerialName("apparent_temperature") val feelsLike: List<Double?>,
    @SerialName("relative_humidity_2m") val humidity: List<Int?>,
    @SerialName("is_day") val isDay: List<Int?>,
    val precipitation: List<Double?>,
    val rain: List<Double?>,
    val showers: List<Double?>,
    val snowfall: List<Double?>,
    @SerialName("weather_code") val weatherCode: List<Int?>,
    @SerialName("surface_pressure") val pressure: List<Double?>,
    @SerialName("wind_speed_10m") val windSpeed: List<Double?>,
    @SerialName("wind_direction_10m") val windDirection: List<Int?>,
    @SerialName("wind_gusts_10m") val windGusts: List<Double?>,
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?>,
)
