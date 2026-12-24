package io.github.notoswind.veloweather.domain

/** Состояние погоды: ясно, дождь и так далее. */
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    THUNDERSTORM,
}

/** Тип осадков. */
enum class PrecipitationType { NONE, RAIN, SNOW, MIXED }
