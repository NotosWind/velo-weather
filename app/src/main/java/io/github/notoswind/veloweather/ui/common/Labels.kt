package io.github.notoswind.veloweather.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon
import io.github.notoswind.veloweather.domain.WindDirection
import io.github.notoswind.veloweather.domain.WindUnit

// Подписи и значки для перечислений предметной области.

@get:StringRes
val WeatherCondition.label: Int
    get() = when (this) {
        WeatherCondition.CLEAR -> R.string.condition_clear
        WeatherCondition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
        WeatherCondition.CLOUDY -> R.string.condition_cloudy
        WeatherCondition.FOG -> R.string.condition_fog
        WeatherCondition.DRIZZLE -> R.string.condition_drizzle
        WeatherCondition.RAIN -> R.string.condition_rain
        WeatherCondition.FREEZING_RAIN -> R.string.condition_freezing_rain
        WeatherCondition.SNOW -> R.string.condition_snow
        WeatherCondition.THUNDERSTORM -> R.string.condition_thunderstorm
    }

@get:DrawableRes
val WeatherIcon.drawable: Int
    get() = when (this) {
        WeatherIcon.CLEAR_DAY -> R.drawable.ic_weather_clear_day
        WeatherIcon.CLEAR_NIGHT -> R.drawable.ic_weather_clear_night
        WeatherIcon.PARTLY_CLOUDY_DAY -> R.drawable.ic_weather_partly_day
        WeatherIcon.PARTLY_CLOUDY_NIGHT -> R.drawable.ic_weather_partly_night
        WeatherIcon.CLOUDY -> R.drawable.ic_weather_cloudy
        WeatherIcon.FOG -> R.drawable.ic_weather_fog
        WeatherIcon.DRIZZLE -> R.drawable.ic_weather_drizzle
        WeatherIcon.RAIN -> R.drawable.ic_weather_rain
        WeatherIcon.FREEZING_RAIN -> R.drawable.ic_weather_freezing_rain
        WeatherIcon.SNOW -> R.drawable.ic_weather_snow
        WeatherIcon.THUNDERSTORM -> R.drawable.ic_weather_thunderstorm
    }

@get:StringRes
val PrecipitationType.label: Int
    get() = when (this) {
        PrecipitationType.NONE -> R.string.precipitation_none
        PrecipitationType.RAIN -> R.string.precipitation_rain
        PrecipitationType.SNOW -> R.string.precipitation_snow
        PrecipitationType.MIXED -> R.string.precipitation_mixed
    }

@get:StringRes
val WindDirection.label: Int
    get() = when (this) {
        WindDirection.NORTH -> R.string.wind_north
        WindDirection.NORTH_EAST -> R.string.wind_north_east
        WindDirection.EAST -> R.string.wind_east
        WindDirection.SOUTH_EAST -> R.string.wind_south_east
        WindDirection.SOUTH -> R.string.wind_south
        WindDirection.SOUTH_WEST -> R.string.wind_south_west
        WindDirection.WEST -> R.string.wind_west
        WindDirection.NORTH_WEST -> R.string.wind_north_west
    }

@get:StringRes
val WindUnit.label: Int
    get() = when (this) {
        WindUnit.METERS_PER_SECOND -> R.string.wind_unit_ms
        WindUnit.KILOMETERS_PER_HOUR -> R.string.wind_unit_kmh
    }

@get:StringRes
val TransportCategory.label: Int
    get() = when (this) {
        TransportCategory.BICYCLE -> R.string.category_bicycle
        TransportCategory.E_BIKE -> R.string.category_ebike
        TransportCategory.PMD -> R.string.category_pmd
    }

@get:DrawableRes
val TransportCategory.icon: Int
    get() = when (this) {
        TransportCategory.BICYCLE -> R.drawable.ic_transport_bicycle
        TransportCategory.E_BIKE -> R.drawable.ic_transport_ebike
        TransportCategory.PMD -> R.drawable.ic_transport_pmd
    }
