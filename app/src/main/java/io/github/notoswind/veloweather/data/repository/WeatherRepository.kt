package io.github.notoswind.veloweather.data.repository

import android.database.sqlite.SQLiteConstraintException
import io.github.notoswind.veloweather.data.local.dao.WeatherDao
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import io.github.notoswind.veloweather.data.remote.ForecastApi
import io.github.notoswind.veloweather.data.remote.LoadError
import io.github.notoswind.veloweather.data.remote.toLoadError
import io.github.notoswind.veloweather.data.remote.toWeather
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant

/** Состояние загрузки прогноза из сети. */
sealed interface RefreshState {
    data object Idle : RefreshState
    data object Loading : RefreshState
    data class Failed(val error: LoadError) : RefreshState
}

/**
 * Погода из сети и журнал замеров.
 *
 * Экраны читают погоду только из базы, поэтому последний прогноз виден и без интернета.
 */
class WeatherRepository(
    private val weatherDao: WeatherDao,
    private val forecastApi: ForecastApi,
) {
    private val refreshMutex = Mutex()
    private val _refreshState = MutableStateFlow<RefreshState>(RefreshState.Idle)
    val refreshState: StateFlow<RefreshState> = _refreshState.asStateFlow()

    fun observeCurrent(cityId: Long): Flow<Weather?> = weatherDao.observeCurrent(cityId)

    fun observeHourly(cityId: Long): Flow<List<Weather>> = weatherDao.observeHourly(cityId)

    /** Загружает прогноз и кладёт его в базу. Возвращает ошибку или null, если всё получилось. */
    suspend fun refresh(city: City): LoadError? = refreshMutex.withLock { load(city) }

    /** То же, что [refresh], но ничего не делает, пока данные свежие. */
    suspend fun refreshIfStale(city: City) = refreshMutex.withLock {
        val loadedAt = weatherDao.observeCurrent(city.id).first()?.timestamp
        val age = loadedAt?.let { Duration.between(Instant.ofEpochSecond(it), Instant.now()) }
        if (age == null || age > MAX_AGE || age.isNegative) load(city)
    }

    private suspend fun load(city: City): LoadError? {
        _refreshState.value = RefreshState.Loading
        var result: RefreshState = RefreshState.Idle
        try {
            val response = forecastApi.getForecast(
                city.latitude, city.longitude, city.timeZone, LOADED_DAYS
            )
            weatherDao.replaceForecast(city.id, response.toWeather(city.id))
        } catch (_: SQLiteConstraintException) {
            // Город удалили, пока шла загрузка: прогноз больше не нужен.
        } catch (e: Exception) {
            result = RefreshState.Failed(e.toLoadError() ?: throw e)
        } finally {
            _refreshState.value = result
        }
        return (result as? RefreshState.Failed)?.error
    }

    /** Замеры, которые курьер записал сам, новые сверху. */
    fun observeJournal(cityId: Long): Flow<List<Weather>> =
        weatherDao.observeBySource(cityId, WeatherSource.MANUAL)

    suspend fun getById(id: Long): Weather? = weatherDao.getById(id)

    suspend fun save(weather: Weather) {
        if (weather.id == 0L) weatherDao.insert(weather) else weatherDao.update(weather)
    }

    suspend fun delete(weather: Weather) = weatherDao.delete(weather)

    companion object {
        /** Сколько дней показывает приложение. */
        const val FORECAST_DAYS = 5

        /** Загружаем на день больше, чтобы хватило на ночную смену в последний день. */
        private const val LOADED_DAYS = FORECAST_DAYS + 1

        /** Сервер обновляет текущую погоду раз в 15 минут, чаще спрашивать незачем. */
        private val MAX_AGE: Duration = Duration.ofMinutes(20)
    }
}
