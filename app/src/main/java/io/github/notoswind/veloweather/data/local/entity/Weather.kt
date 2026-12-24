package io.github.notoswind.veloweather.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon

/** Откуда взялась запись о погоде. */
enum class WeatherSource {
    /** Текущая погода из сети. */
    CURRENT,

    /** Почасовой прогноз из сети. */
    HOURLY,

    /** Замер, который курьер записал сам. */
    MANUAL,
}

/** Погода в городе на один момент времени. */
@Entity(
    tableName = "weather",
    foreignKeys = [
        ForeignKey(
            entity = City::class,
            parentColumns = ["id"],
            childColumns = ["cityId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("cityId", "source", "timestamp")],
)
data class Weather(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cityId: Long,
    val source: WeatherSource,
    /** Секунды с начала эпохи Unix. */
    val timestamp: Long,
    /** °C */
    val temperature: Double,
    /** °C */
    val feelsLike: Double,
    /** м/с */
    val windSpeed: Double,
    /** м/с, если источник их сообщает */
    val windGusts: Double? = null,
    /** Градусы: откуда дует ветер, 0 — север. */
    val windDirection: Int,
    val precipitationType: PrecipitationType,
    /** мм за час */
    val precipitation: Double,
    /** Вероятность осадков в процентах, если известна. */
    val precipitationProbability: Int? = null,
    /** % */
    val humidity: Int,
    /** гПа */
    val pressure: Double,
    val icon: WeatherIcon,
    val condition: WeatherCondition,
)
