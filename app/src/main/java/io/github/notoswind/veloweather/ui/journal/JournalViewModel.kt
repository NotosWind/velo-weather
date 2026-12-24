package io.github.notoswind.veloweather.ui.journal

import androidx.lifecycle.ViewModel
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.data.repository.WeatherRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.domain.WindUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** [city] равен null, если город ещё не выбран. */
data class JournalState(
    val city: City?,
    val records: List<Weather>,
    val windUnit: WindUnit,
)

class JournalViewModel(
    cityRepository: CityRepository,
    weatherRepository: WeatherRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: Flow<JournalState> = cityRepository.selectedCity.flatMapLatest { city ->
        val records = city?.let { weatherRepository.observeJournal(it.id) } ?: flowOf(emptyList())
        combine(records, settingsRepository.settings) { list, settings ->
            JournalState(city, list, settings.windUnit)
        }
    }
}
