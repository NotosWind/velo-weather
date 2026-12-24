package io.github.notoswind.veloweather.domain

/** Значок погоды. Для ясной и переменной погоды он зависит от времени суток. */
enum class WeatherIcon {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    THUNDERSTORM;

    companion object {
        fun of(condition: WeatherCondition, isDay: Boolean): WeatherIcon = when (condition) {
            WeatherCondition.CLEAR -> if (isDay) CLEAR_DAY else CLEAR_NIGHT
            WeatherCondition.PARTLY_CLOUDY -> if (isDay) PARTLY_CLOUDY_DAY else PARTLY_CLOUDY_NIGHT
            WeatherCondition.CLOUDY -> CLOUDY
            WeatherCondition.FOG -> FOG
            WeatherCondition.DRIZZLE -> DRIZZLE
            WeatherCondition.RAIN -> RAIN
            WeatherCondition.FREEZING_RAIN -> FREEZING_RAIN
            WeatherCondition.SNOW -> SNOW
            WeatherCondition.THUNDERSTORM -> THUNDERSTORM
        }
    }
}
