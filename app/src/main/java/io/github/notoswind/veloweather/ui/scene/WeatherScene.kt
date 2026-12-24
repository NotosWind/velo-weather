package io.github.notoswind.veloweather.ui.scene

import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.domain.RideAdvice
import io.github.notoswind.veloweather.domain.RideVerdict
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon
import kotlin.math.sin

/** Что рисует [WeatherSceneView]. */
data class WeatherScene(
    val condition: WeatherCondition,
    val isDay: Boolean,
    /** Ветер вдоль экрана, м/с. Больше нуля — дует вправо. */
    val wind: Float,
    /** Осадки, мм/ч. */
    val precipitation: Float,
    /** null, если курьера рисовать не нужно. */
    val rider: Rider? = null,
) {
    /** Курьер едет, если погода позволяет, и стоит, если лучше переждать. */
    data class Rider(val category: TransportCategory, val isMoving: Boolean)

    companion object {
        private val DAY_HOURS = 7..20

        fun of(weather: Weather, hour: Int, advice: RideAdvice?) = WeatherScene(
            condition = weather.condition,
            isDay = isDay(weather.icon, hour),
            wind = windAlongScreen(weather.windSpeed, weather.windDirection),
            precipitation = weather.precipitation.toFloat(),
            rider = advice?.options?.firstOrNull()?.let {
                Rider(it.transport.category, isMoving = it.verdict != RideVerdict.BAD)
            },
        )

        /** У ясной погоды время суток видно по значку, у остальной судим по часам. */
        private fun isDay(icon: WeatherIcon, hour: Int): Boolean = when (icon) {
            WeatherIcon.CLEAR_DAY, WeatherIcon.PARTLY_CLOUDY_DAY -> true
            WeatherIcon.CLEAR_NIGHT, WeatherIcon.PARTLY_CLOUDY_NIGHT -> false
            else -> hour in DAY_HOURS
        }

        /** Направление хранит, откуда дует ветер, поэтому знак меняется. Запад считаем слева. */
        fun windAlongScreen(speed: Double, direction: Int): Float =
            (-sin(Math.toRadians(direction.toDouble())) * speed).toFloat()
    }
}
