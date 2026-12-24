package io.github.notoswind.veloweather.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek

/** Рабочая смена, которая повторяется по дням недели. */
@Entity(tableName = "work_schedules")
data class WorkSchedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Имя курьера. */
    val userName: String,
    /** Начало смены, минуты от полуночи. */
    val startMinutes: Int,
    /** Конец смены, минуты от полуночи. Если он не позже начала, смена заканчивается на следующий день. */
    val endMinutes: Int,
    val workDays: Set<DayOfWeek>,
)
