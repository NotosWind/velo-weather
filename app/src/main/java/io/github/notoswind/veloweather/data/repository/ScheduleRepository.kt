package io.github.notoswind.veloweather.data.repository

import io.github.notoswind.veloweather.data.local.dao.WorkScheduleDao
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import kotlinx.coroutines.flow.Flow

/** Рабочие смены курьера. */
class ScheduleRepository(private val scheduleDao: WorkScheduleDao) {

    val schedules: Flow<List<WorkSchedule>> = scheduleDao.observeAll()

    suspend fun getById(id: Long): WorkSchedule? = scheduleDao.getById(id)

    suspend fun save(schedule: WorkSchedule) {
        if (schedule.id == 0L) scheduleDao.insert(schedule) else scheduleDao.update(schedule)
    }

    suspend fun delete(schedule: WorkSchedule) = scheduleDao.delete(schedule)
}
