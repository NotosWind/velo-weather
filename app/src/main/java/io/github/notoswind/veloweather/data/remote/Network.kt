package io.github.notoswind.veloweather.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Создаёт клиенты сетевых интерфейсов. */
class Network {

    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    val forecastApi: ForecastApi = retrofit(ForecastApi.BASE_URL).create(ForecastApi::class.java)
    val geocodingApi: GeocodingApi = retrofit(GeocodingApi.BASE_URL).create(GeocodingApi::class.java)

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private companion object {
        const val TIMEOUT_SECONDS = 15L
    }
}
