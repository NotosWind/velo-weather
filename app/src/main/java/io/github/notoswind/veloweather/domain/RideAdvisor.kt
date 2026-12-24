package io.github.notoswind.veloweather.domain

import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.local.entity.Weather

/** Насколько транспорт подходит к погоде. Порядок важен: от лучшего к худшему. */
enum class RideVerdict { GOOD, CAUTION, BAD }

/** Причина, по которой транспорт подходит не полностью. */
enum class RideReason { COLD, WIND, GUSTS, PRECIPITATION, SNOW, ICE, THUNDERSTORM }

/** Самые тяжёлые условия за выбранные часы. */
data class RideSummary(
    val minTemperature: Double,
    val maxTemperature: Double,
    val maxWindSpeed: Double,
    val maxWindGusts: Double?,
    /** Самые сильные осадки, мм/ч */
    val maxPrecipitation: Double,
    /** Сумма осадков за все часы, мм */
    val totalPrecipitation: Double,
    val precipitationType: PrecipitationType,
    val hasIceRisk: Boolean,
    val hasThunderstorm: Boolean,
    val condition: WeatherCondition,
)

data class TransportAdvice(
    val transport: Transport,
    val verdict: RideVerdict,
    val reasons: List<RideReason>,
)

/** [options] отсортированы от самого подходящего транспорта к самому неподходящему. */
data class RideAdvice(val summary: RideSummary, val options: List<TransportAdvice>)

/** Сравнивает погоду с условиями, при которых рекомендован каждый транспорт. */
object RideAdvisor {

    /** Доля от предела, после которой уже стоит предупредить. */
    private const val CAUTION_SHARE = 0.8

    /** Запас по температуре, при котором стоит предупредить, °C. */
    private const val CAUTION_DEGREES = 2.0

    /** Во сколько раз порывы могут превышать предел для ровного ветра. */
    private const val GUST_FACTOR = 1.3

    /** При такой и более низкой температуре мокрая дорога может замёрзнуть, °C. */
    private const val ICE_TEMPERATURE = 0.5

    /** Сколько часов должна длиться погода, чтобы описать ею весь отрезок. */
    private const val LASTING_HOURS = 3

    /** Возвращает null, если на эти часы нет прогноза. */
    fun advise(hours: List<Weather>, transports: List<Transport>): RideAdvice? {
        val summary = summarize(hours) ?: return null
        val options = transports
            .map { evaluate(it, summary) }
            .sortedWith(
                compareBy<TransportAdvice> { it.verdict }
                    .thenBy { it.reasons.size }
                    .thenByDescending { margin(it.transport.conditions, summary) }
            )
        return RideAdvice(summary, options)
    }

    fun summarize(hours: List<Weather>): RideSummary? {
        if (hours.isEmpty()) return null
        return RideSummary(
            minTemperature = hours.minOf { it.temperature },
            maxTemperature = hours.maxOf { it.temperature },
            maxWindSpeed = hours.maxOf { it.windSpeed },
            maxWindGusts = hours.mapNotNull { it.windGusts }.maxOrNull(),
            maxPrecipitation = hours.maxOf { it.precipitation },
            totalPrecipitation = hours.sumOf { it.precipitation },
            precipitationType = combinedPrecipitation(hours),
            hasIceRisk = hours.any(::isIcy),
            hasThunderstorm = hours.any { it.condition == WeatherCondition.THUNDERSTORM },
            condition = prevailingCondition(hours),
        )
    }

    private fun evaluate(transport: Transport, summary: RideSummary): TransportAdvice {
        val limits = transport.conditions
        val stop = mutableListOf<RideReason>()
        val warn = mutableListOf<RideReason>()

        when {
            summary.minTemperature < limits.minTemperature -> stop += RideReason.COLD
            summary.minTemperature < limits.minTemperature + CAUTION_DEGREES -> warn += RideReason.COLD
        }
        when {
            summary.maxWindSpeed > limits.maxWindSpeed -> stop += RideReason.WIND
            summary.maxWindSpeed > limits.maxWindSpeed * CAUTION_SHARE -> warn += RideReason.WIND
            (summary.maxWindGusts ?: 0.0) > limits.maxWindSpeed * GUST_FACTOR -> warn += RideReason.GUSTS
        }
        val hasSnow = summary.precipitationType == PrecipitationType.SNOW ||
            summary.precipitationType == PrecipitationType.MIXED
        when {
            hasSnow && !limits.snowAllowed -> stop += RideReason.SNOW
            summary.maxPrecipitation > limits.maxPrecipitation -> stop += RideReason.PRECIPITATION
            summary.maxPrecipitation > 0 &&
                summary.maxPrecipitation > limits.maxPrecipitation * CAUTION_SHARE ->
                warn += RideReason.PRECIPITATION
        }
        if (summary.hasIceRisk) {
            // На маленьких колёсах лёд опаснее всего.
            val target = if (transport.category == TransportCategory.PMD) stop else warn
            target += RideReason.ICE
        }
        if (summary.hasThunderstorm) warn += RideReason.THUNDERSTORM

        val verdict = when {
            stop.isNotEmpty() -> RideVerdict.BAD
            warn.isNotEmpty() -> RideVerdict.CAUTION
            else -> RideVerdict.GOOD
        }
        return TransportAdvice(transport, verdict, stop + warn)
    }

    /** Наименьший запас до предела. Чем он больше, тем спокойнее поездка. */
    private fun margin(limits: RideConditions, summary: RideSummary): Double {
        val temperature = (summary.minTemperature - limits.minTemperature) / 10
        val wind = 1 - summary.maxWindSpeed / limits.maxWindSpeed
        val precipitation = if (limits.maxPrecipitation == 0.0) {
            -summary.maxPrecipitation
        } else {
            1 - summary.maxPrecipitation / limits.maxPrecipitation
        }
        return minOf(temperature, wind, precipitation)
    }

    private fun combinedPrecipitation(hours: List<Weather>): PrecipitationType {
        val types = hours.mapTo(mutableSetOf()) { it.precipitationType } - PrecipitationType.NONE
        return when (types.size) {
            0 -> PrecipitationType.NONE
            1 -> types.single()
            else -> PrecipitationType.MIXED
        }
    }

    private fun isIcy(hour: Weather): Boolean {
        val isWet = hour.precipitationType == PrecipitationType.RAIN ||
            hour.precipitationType == PrecipitationType.MIXED
        return hour.condition == WeatherCondition.FREEZING_RAIN ||
            (isWet && hour.temperature <= ICE_TEMPERATURE)
    }

    /** Самая тяжёлая погода, которая держится хотя бы несколько часов, иначе самая частая. */
    private fun prevailingCondition(hours: List<Weather>): WeatherCondition {
        val counts = hours.groupingBy { it.condition }.eachCount()
        return counts.filterValues { it >= LASTING_HOURS }.keys.maxOrNull()
            ?: counts.maxBy { it.value }.key
    }
}
