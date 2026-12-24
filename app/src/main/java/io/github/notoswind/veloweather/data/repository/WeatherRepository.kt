package io.github.notoswind.veloweather.data.repository

import io.github.notoswind.veloweather.data.local.dao.WeatherDao
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import kotlinx.coroutines.flow.Flow

/** Записи о погоде. */
class WeatherRepository(private val weatherDao: WeatherDao) {

    /** Замеры, которые курьер записал сам, новые сверху. */
    fun observeJournal(cityId: Long): Flow<List<Weather>> =
        weatherDao.observeBySource(cityId, WeatherSource.MANUAL)

    suspend fun getById(id: Long): Weather? = weatherDao.getById(id)

    suspend fun save(weather: Weather) {
        if (weather.id == 0L) weatherDao.insert(weather) else weatherDao.update(weather)
    }

    suspend fun delete(weather: Weather) = weatherDao.delete(weather)
}
