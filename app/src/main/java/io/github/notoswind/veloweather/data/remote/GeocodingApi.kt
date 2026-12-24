package io.github.notoswind.veloweather.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** Поиск городов Open-Meteo: https://open-meteo.com/en/docs/geocoding-api */
interface GeocodingApi {

    @GET("v1/search?language=ru&count=10")
    suspend fun search(@Query("name") name: String): GeocodingResponse

    companion object {
        const val BASE_URL = "https://geocoding-api.open-meteo.com/"
    }
}

/** Если ничего не нашлось, поля results в ответе нет совсем. */
@Serializable
data class GeocodingResponse(val results: List<PlaceDto> = emptyList())

@Serializable
data class PlaceDto(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String? = null,
    val country: String? = null,
    val admin1: String? = null,
)
