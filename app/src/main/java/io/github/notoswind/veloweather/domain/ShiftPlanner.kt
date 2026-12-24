package io.github.notoswind.veloweather.domain

import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Отрезок времени [start; end). */
data class TimeRange(val start: LocalDateTime, val end: LocalDateTime) {

    /** Попадает ли в отрезок хотя бы часть часа, который начинается в [hour]. */
    fun overlapsHour(hour: LocalDateTime): Boolean = hour < end && hour.plusHours(1) > start
}

/** Время, на которое нужен совет по транспорту. */
data class RideWindow(val kind: Kind, val ranges: List<TimeRange>) {

    enum class Kind {
        /** Рабочие смены из расписания. */
        SHIFT,

        /** Смен в этот день нет, берём дневные часы. */
        DAYTIME,

        /** Смен впереди нет, берём ближайшие часы. */
        NEXT_HOURS,
    }

    val start: LocalDateTime get() = ranges.first().start

    fun contains(hour: LocalDateTime): Boolean = ranges.any { it.overlapsHour(hour) }
}

/** Определяет по расписанию, на какие часы смотреть в прогнозе. */
object ShiftPlanner {

    private const val DAY_START_HOUR = 8
    private const val DAY_END_HOUR = 22
    private const val NEXT_HOURS = 12L

    /** Смены, которые начинаются в день [date]. Ночная смена заканчивается на следующий день. */
    fun shiftsOn(date: LocalDate, schedules: List<WorkSchedule>): List<TimeRange> = schedules
        .filter { date.dayOfWeek in it.workDays }
        .map { schedule ->
            val midnight = date.atStartOfDay()
            val start = midnight.plusMinutes(schedule.startMinutes.toLong())
            val end = midnight.plusMinutes(schedule.endMinutes.toLong())
            TimeRange(start, if (end > start) end else end.plusDays(1))
        }
        .sortedBy { it.start }

    /** Окно для страницы прогноза на день [date]. */
    fun windowOn(date: LocalDate, schedules: List<WorkSchedule>): RideWindow {
        val shifts = shiftsOn(date, schedules)
        if (shifts.isNotEmpty()) return RideWindow(RideWindow.Kind.SHIFT, shifts)
        val daytime = TimeRange(date.atTime(DAY_START_HOUR, 0), date.atTime(DAY_END_HOUR, 0))
        return RideWindow(RideWindow.Kind.DAYTIME, listOf(daytime))
    }

    /**
     * Ближайшая смена, которая ещё не закончилась. Прошедшие часы из неё исключаются.
     * Если на [daysAhead] дней вперёд смен нет, возвращает ближайшие 12 часов.
     */
    fun nextWindow(
        now: LocalDateTime,
        schedules: List<WorkSchedule>,
        daysAhead: Int,
    ): RideWindow {
        // Начинаем со вчера: ночная смена могла начаться до полуночи.
        for (offset in -1L until daysAhead) {
            val shifts = shiftsOn(now.toLocalDate().plusDays(offset), schedules)
                .filter { it.end > now }
                .map { it.copy(start = maxOf(it.start, now)) }
            if (shifts.isNotEmpty()) return RideWindow(RideWindow.Kind.SHIFT, shifts)
        }
        val end = now.truncatedTo(ChronoUnit.HOURS).plus(Duration.ofHours(NEXT_HOURS))
        return RideWindow(RideWindow.Kind.NEXT_HOURS, listOf(TimeRange(now, end)))
    }
}
