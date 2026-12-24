package io.github.notoswind.veloweather.data.remote

import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon

private const val SECONDS_IN_HOUR = 3600.0

/** Превращает ответ сервера в записи базы: одну текущую и по одной на каждый час. */
fun ForecastResponse.toWeather(cityId: Long): List<Weather> =
    listOf(current.toWeather(cityId)) + hourly.toWeather(cityId)

private fun CurrentDto.toWeather(cityId: Long): Weather {
    val condition = conditionOf(weatherCode)
    return Weather(
        cityId = cityId,
        source = WeatherSource.CURRENT,
        timestamp = time,
        temperature = temperature,
        feelsLike = feelsLike,
        windSpeed = windSpeed,
        windGusts = windGusts,
        windDirection = windDirection,
        precipitationType = precipitationTypeOf(precipitation, rain + showers, snowfall),
        // Сервер отдаёт осадки за короткий интервал, а в базе они хранятся в мм за час.
        precipitation = precipitation * SECONDS_IN_HOUR / interval,
        humidity = humidity,
        pressure = pressure,
        icon = WeatherIcon.of(condition, isDay == 1),
        condition = condition,
    )
}

/** Часы, для которых сервер не прислал основные показатели, пропускаются. */
private fun HourlyDto.toWeather(cityId: Long): List<Weather> = time.indices.mapNotNull { i ->
    val temperature = temperature.getOrNull(i) ?: return@mapNotNull null
    val windSpeed = windSpeed.getOrNull(i) ?: return@mapNotNull null
    val condition = conditionOf(weatherCode.getOrNull(i) ?: return@mapNotNull null)
    val amount = precipitation.getOrNull(i) ?: 0.0
    val rainAmount = (rain.getOrNull(i) ?: 0.0) + (showers.getOrNull(i) ?: 0.0)
    Weather(
        cityId = cityId,
        source = WeatherSource.HOURLY,
        timestamp = time[i],
        temperature = temperature,
        feelsLike = feelsLike.getOrNull(i) ?: temperature,
        windSpeed = windSpeed,
        windGusts = windGusts.getOrNull(i),
        windDirection = windDirection.getOrNull(i) ?: 0,
        precipitationType = precipitationTypeOf(amount, rainAmount, snowfall.getOrNull(i) ?: 0.0),
        precipitation = amount,
        precipitationProbability = precipitationProbability.getOrNull(i),
        humidity = humidity.getOrNull(i) ?: 0,
        pressure = pressure.getOrNull(i) ?: 0.0,
        icon = WeatherIcon.of(condition, isDay.getOrNull(i) == 1),
        condition = condition,
    )
}

private fun precipitationTypeOf(total: Double, rain: Double, snow: Double) = when {
    total <= 0.0 -> PrecipitationType.NONE
    rain > 0 && snow > 0 -> PrecipitationType.MIXED
    snow > 0 -> PrecipitationType.SNOW
    else -> PrecipitationType.RAIN
}

/** Коды погоды ВМО (WMO 4677), которые использует Open-Meteo. */
internal fun conditionOf(code: Int): WeatherCondition = when (code) {
    0, 1 -> WeatherCondition.CLEAR
    2 -> WeatherCondition.PARTLY_CLOUDY
    45, 48 -> WeatherCondition.FOG
    51, 53, 55 -> WeatherCondition.DRIZZLE
    56, 57, 66, 67 -> WeatherCondition.FREEZING_RAIN
    61, 63, 65, 80, 81, 82 -> WeatherCondition.RAIN
    71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
    95, 96, 99 -> WeatherCondition.THUNDERSTORM
    else -> WeatherCondition.CLOUDY
}
