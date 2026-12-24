package io.github.notoswind.veloweather.ui.common

import android.content.Context
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.WindUnit
import io.github.notoswind.veloweather.domain.hectopascalsToMmHg
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/** Тексты приложения только на русском, поэтому числа и даты форматируем так же на любом телефоне. */
val APP_LOCALE: Locale = Locale.forLanguageTag("ru")

private const val MINUTES_IN_HOUR = 60

/** 90 → «01:30». */
fun formatMinutes(minutes: Int): String =
    String.format(APP_LOCALE, "%02d:%02d", minutes / MINUTES_IN_HOUR, minutes % MINUTES_IN_HOUR)

fun formatDecimal(value: Double): String =
    DecimalFormat("0.#", DecimalFormatSymbols(APP_LOCALE)).format(value)

/** 5 → «+5°», −3 → «−3°», 0 → «0°». */
fun formatTemperature(value: Double): String {
    val rounded = value.roundToInt()
    val sign = when {
        rounded > 0 -> "+"
        rounded < 0 -> "−"
        else -> ""
    }
    return "$sign${rounded.absoluteValue}°"
}

/** Собирает строки с единицами измерения из ресурсов. */
class WeatherFormatter(private val context: Context, private val windUnit: WindUnit) {

    fun wind(metersPerSecond: Double): String = context.getString(
        when (windUnit) {
            WindUnit.METERS_PER_SECOND -> R.string.format_wind_ms
            WindUnit.KILOMETERS_PER_HOUR -> R.string.format_wind_kmh
        },
        windUnit.fromMetersPerSecond(metersPerSecond).roundToInt().toString(),
    )

    fun pressure(hectopascals: Double): String =
        context.getString(R.string.format_pressure, hectopascalsToMmHg(hectopascals).roundToInt())

    fun precipitation(type: PrecipitationType, amount: Double): String =
        if (type == PrecipitationType.NONE) {
            context.getString(R.string.precipitation_none)
        } else {
            context.getString(
                R.string.format_precipitation, context.getString(type.label), formatDecimal(amount)
            )
        }

    fun conditions(conditions: RideConditions): String = listOf(
        context.getString(
            R.string.format_min_temperature,
            formatTemperature(conditions.minTemperature.toDouble()),
        ),
        context.getString(R.string.format_max_wind, wind(conditions.maxWindSpeed.toDouble())),
        if (conditions.maxPrecipitation == 0.0) {
            context.getString(R.string.conditions_no_precipitation)
        } else {
            context.getString(
                R.string.format_max_precipitation, formatDecimal(conditions.maxPrecipitation)
            )
        },
        context.getString(
            if (conditions.snowAllowed) R.string.conditions_snow_ok else R.string.conditions_no_snow
        ),
    ).joinToString()
}

/** «Пн, Вт, Пт» или «Каждый день». */
fun Context.formatWorkDays(days: Set<DayOfWeek>): String =
    if (days.size == DayOfWeek.entries.size) {
        getString(R.string.schedule_every_day)
    } else {
        days.sorted().joinToString { it.shortName() }
    }

fun DayOfWeek.shortName(): String =
    getDisplayName(TextStyle.SHORT_STANDALONE, APP_LOCALE).replaceFirstChar(Char::titlecase)

fun Context.formatShift(schedule: WorkSchedule): String = getString(
    R.string.format_time_range,
    formatMinutes(schedule.startMinutes),
    formatMinutes(schedule.endMinutes),
)

private const val COORDINATE_FORMAT = "%.2f, %.2f"

/** Координата для поля ввода: без округления и с точкой. */
fun formatCoordinate(value: Double): String = value.toBigDecimal().toPlainString()

fun formatCoordinates(latitude: Double, longitude: Double): String =
    String.format(Locale.ROOT, COORDINATE_FORMAT, latitude, longitude)
