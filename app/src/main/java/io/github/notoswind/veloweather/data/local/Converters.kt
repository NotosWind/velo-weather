package io.github.notoswind.veloweather.data.local

import androidx.room.TypeConverter
import java.time.DayOfWeek

/** Преобразования типов, которые Room не умеет хранить сам. Перечисления он сохраняет по имени. */
class Converters {

    @TypeConverter
    fun workDaysToString(days: Set<DayOfWeek>): String =
        days.sorted().joinToString(SEPARATOR) { it.value.toString() }

    @TypeConverter
    fun stringToWorkDays(value: String): Set<DayOfWeek> =
        value.split(SEPARATOR)
            .filter { it.isNotEmpty() }
            .mapTo(sortedSetOf()) { DayOfWeek.of(it.toInt()) }

    private companion object {
        const val SEPARATOR = ","
    }
}
