package io.github.notoswind.veloweather.ui.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.data.repository.WeatherRepository
import io.github.notoswind.veloweather.ui.common.EditViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class JournalEditViewModel(
    state: SavedStateHandle,
    private val weatherRepository: WeatherRepository,
    private val cityRepository: CityRepository,
) : EditViewModel<Weather>(state) {

    // Дата и время выбираются в диалогах, поэтому хранятся здесь, а не в полях ввода.
    val epochDay = state.getStateFlow(KEY_DAY, LocalDate.now().toEpochDay())
    val minutes = state.getStateFlow(KEY_MINUTES, LocalTime.now().toSecondOfDay() / SECONDS_IN_MINUTE)

    fun setDate(date: LocalDate) {
        state[KEY_DAY] = date.toEpochDay()
    }

    fun setMinutes(minutes: Int) {
        state[KEY_MINUTES] = minutes
    }

    /** Ставит дату и время записи по часам города. Без записи берёт текущий момент. */
    suspend fun initDateTime(weather: Weather?) {
        val zone = cityZone(weather)
        val moment = weather
            ?.let { Instant.ofEpochSecond(it.timestamp).atZone(zone) }
            ?: ZonedDateTime.now(zone)
        setDate(moment.toLocalDate())
        setMinutes(moment.toLocalTime().toSecondOfDay() / SECONDS_IN_MINUTE)
    }

    /** [build] получает id записи, id города и метку времени и возвращает заполненный замер. */
    fun save(build: (id: Long, cityId: Long, timestamp: Long) -> Weather) {
        viewModelScope.launch {
            val original = original()
            val cityId = original?.cityId ?: cityRepository.getSelectedCity()?.id ?: return@launch
            val timestamp = LocalDate.ofEpochDay(epochDay.value)
                .atTime(LocalTime.ofSecondOfDay(minutes.value * SECONDS_IN_MINUTE.toLong()))
                .atZone(cityZone(original))
                .toEpochSecond()
            weatherRepository.save(build(itemId, cityId, timestamp))
            finish()
        }
    }

    private suspend fun cityZone(weather: Weather?): ZoneId {
        val city = weather?.let { cityRepository.getById(it.cityId) } ?: cityRepository.getSelectedCity()
        return city?.let { ZoneId.of(it.timeZone) } ?: ZoneId.systemDefault()
    }

    override suspend fun load(id: Long) = weatherRepository.getById(id)

    override suspend fun remove(item: Weather) = weatherRepository.delete(item)

    private companion object {
        const val KEY_DAY = "day"
        const val KEY_MINUTES = "minutes"
        const val SECONDS_IN_MINUTE = 60
    }
}
