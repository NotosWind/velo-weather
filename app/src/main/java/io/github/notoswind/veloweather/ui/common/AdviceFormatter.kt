package io.github.notoswind.veloweather.ui.common

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.RideAdvice
import io.github.notoswind.veloweather.domain.RideReason
import io.github.notoswind.veloweather.domain.RideSummary
import io.github.notoswind.veloweather.domain.RideVerdict
import io.github.notoswind.veloweather.domain.RideWindow
import io.github.notoswind.veloweather.domain.TransportAdvice
import io.github.notoswind.veloweather.domain.TransportCategory
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Превращает совет по транспорту в текст для экранов и уведомления. */
class AdviceFormatter(
    private val context: Context,
    private val formatter: WeatherFormatter,
) {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", APP_LOCALE)

    /** Главная мысль: на чём ехать. */
    fun headline(advice: RideAdvice): String {
        val best = advice.options.firstOrNull()
            ?: return context.getString(R.string.advice_no_transport)
        val allGood = advice.options.size > 1 && advice.options.all { it.verdict == RideVerdict.GOOD }
        return when {
            allGood -> context.getString(R.string.advice_any)
            best.verdict == RideVerdict.GOOD ->
                context.getString(R.string.advice_best, best.transport.model)
            best.verdict == RideVerdict.CAUTION ->
                context.getString(R.string.advice_careful, best.transport.model)
            else -> context.getString(R.string.advice_wait)
        }
    }

    /** «СИМ сегодня лучше заменить: дождь до 1,2 мм/ч» или null, если менять ничего не нужно. */
    fun replacement(advice: RideAdvice): String? {
        val best = advice.options.firstOrNull() ?: return null
        val pmd = advice.options.firstOrNull { it.transport.category == TransportCategory.PMD }
        val needsReplacement = pmd != null && pmd.verdict == RideVerdict.BAD &&
            best.verdict != RideVerdict.BAD && best.transport.category != TransportCategory.PMD
        if (!needsReplacement) return null
        return context.getString(
            R.string.advice_replace_pmd, best.transport.model, reasons(pmd, advice.summary)
        )
    }

    /** «Дождь, +3…+6°, ветер до 7 м/с». */
    fun summary(summary: RideSummary): String = context.getString(
        R.string.advice_summary,
        context.getString(summary.condition.label),
        temperatureRange(summary),
        formatter.wind(summary.maxWindSpeed),
    )

    fun temperatureRange(summary: RideSummary): String {
        val min = formatTemperature(summary.minTemperature)
        val max = formatTemperature(summary.maxTemperature)
        return if (min == max) min else context.getString(R.string.format_temperature_range, min, max)
    }

    fun reasons(option: TransportAdvice, summary: RideSummary): String =
        option.reasons.joinToString { reason(it, summary) }

    private fun reason(reason: RideReason, summary: RideSummary): String = when (reason) {
        RideReason.COLD ->
            context.getString(R.string.reason_cold, formatTemperature(summary.minTemperature))
        RideReason.WIND -> context.getString(R.string.reason_wind, formatter.wind(summary.maxWindSpeed))
        RideReason.GUSTS -> context.getString(
            R.string.reason_gusts, formatter.wind(summary.maxWindGusts ?: summary.maxWindSpeed)
        )
        RideReason.PRECIPITATION -> context.getString(
            R.string.reason_precipitation,
            context.getString(precipitationName(summary)).lowercase(APP_LOCALE),
            formatDecimal(summary.maxPrecipitation),
        )
        RideReason.SNOW -> context.getString(R.string.reason_snow)
        RideReason.ICE -> context.getString(R.string.reason_ice)
        RideReason.THUNDERSTORM -> context.getString(R.string.reason_thunderstorm)
    }

    private fun precipitationName(summary: RideSummary) =
        if (summary.precipitationType == PrecipitationType.NONE) {
            R.string.metric_precipitation
        } else {
            summary.precipitationType.label
        }

    /** Подпись к окну ближайшей смены: «Завтра, 09:00–18:00». */
    fun upcomingWindow(window: RideWindow, today: LocalDate): String =
        if (window.kind == RideWindow.Kind.NEXT_HOURS) {
            context.getString(R.string.window_next_hours)
        } else {
            context.getString(
                R.string.window_upcoming, dayName(window.start.toLocalDate(), today), ranges(window)
            )
        }

    /** Подпись к окну на странице дня: «Смена 09:00–18:00». */
    fun dayWindow(window: RideWindow): String = context.getString(
        if (window.kind == RideWindow.Kind.SHIFT) R.string.window_shift else R.string.window_day_off,
        ranges(window),
    )

    private fun ranges(window: RideWindow): String = window.ranges.joinToString {
        context.getString(
            R.string.format_time_range, it.start.format(timeFormat), it.end.format(timeFormat)
        )
    }

    private fun dayName(date: LocalDate, today: LocalDate): String = when (date) {
        today -> context.getString(R.string.day_today)
        today.plusDays(1) -> context.getString(R.string.day_tomorrow)
        else -> date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, APP_LOCALE)
            .replaceFirstChar(Char::titlecase)
    }
}

@get:StringRes
val RideVerdict.label: Int
    get() = when (this) {
        RideVerdict.GOOD -> R.string.verdict_good
        RideVerdict.CAUTION -> R.string.verdict_caution
        RideVerdict.BAD -> R.string.verdict_bad
    }

@get:ColorRes
val RideVerdict.color: Int
    get() = when (this) {
        RideVerdict.GOOD -> R.color.verdict_good
        RideVerdict.CAUTION -> R.color.verdict_caution
        RideVerdict.BAD -> R.color.verdict_bad
    }
