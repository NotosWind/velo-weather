package io.github.notoswind.veloweather.data.repository

import io.github.notoswind.veloweather.data.local.dao.CityDao
import io.github.notoswind.veloweather.data.local.dao.WeatherDao
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.remote.GeocodingApi
import io.github.notoswind.veloweather.data.remote.PlaceDto
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Города и выбор текущего города. */
class CityRepository(
    private val cityDao: CityDao,
    private val weatherDao: WeatherDao,
    private val geocodingApi: GeocodingApi,
    private val settings: SettingsRepository,
) {
    val cities: Flow<List<City>> = cityDao.observeAll()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedCity: Flow<City?> = settings.settings
        .map { it.selectedCityId }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else cityDao.observeById(id) }

    /** Ищет города в сети. Ошибки сети пробрасывает. */
    suspend fun search(query: String): List<PlaceDto> = geocodingApi.search(query).results

    suspend fun getSelectedCity(): City? = selectedCity.first()

    suspend fun getById(id: Long): City? = cityDao.getById(id)

    /** Добавляет город и сразу выбирает его. Если такой уже есть, просто выбирает. */
    suspend fun addAndSelect(city: City) {
        val existing = cityDao.getByCoordinates(city.latitude, city.longitude)
        select(existing?.id ?: cityDao.insert(city))
    }

    /** Возвращает false, если на этих координатах уже есть другой город. */
    suspend fun update(city: City): Boolean {
        val existing = cityDao.getByCoordinates(city.latitude, city.longitude)
        if (existing != null && existing.id != city.id) return false
        val isMoved = existing == null
        cityDao.update(city)
        // Прогноз для старых координат больше не подходит.
        if (isMoved) weatherDao.deleteForecast(city.id)
        return true
    }

    /** Удаляет город. Если он был выбран, выбирает первый из оставшихся. */
    suspend fun delete(city: City) {
        cityDao.delete(city)
        if (settings.settings.value.selectedCityId == city.id) {
            settings.setSelectedCityId(cityDao.getFirst()?.id)
        }
    }

    fun select(cityId: Long) = settings.setSelectedCityId(cityId)
}
