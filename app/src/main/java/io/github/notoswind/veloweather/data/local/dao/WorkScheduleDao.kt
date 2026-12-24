package io.github.notoswind.veloweather.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkScheduleDao {

    @Query("SELECT * FROM work_schedules ORDER BY startMinutes, id")
    fun observeAll(): Flow<List<WorkSchedule>>

    @Query("SELECT * FROM work_schedules WHERE id = :id")
    suspend fun getById(id: Long): WorkSchedule?

    @Insert
    suspend fun insert(schedule: WorkSchedule): Long

    @Update
    suspend fun update(schedule: WorkSchedule)

    @Delete
    suspend fun delete(schedule: WorkSchedule)
}
