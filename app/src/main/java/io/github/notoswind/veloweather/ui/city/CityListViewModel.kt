package io.github.notoswind.veloweather.ui.city

import androidx.lifecycle.ViewModel
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.ui.common.ListEntry
import io.github.notoswind.veloweather.ui.common.formatCoordinates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class CityListViewModel(
    private val repository: CityRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val entries: Flow<List<ListEntry>> =
        combine(repository.cities, settingsRepository.settings) { cities, settings ->
            cities.map { city ->
                ListEntry(
                    id = city.id,
                    icon = R.drawable.ic_place,
                    title = city.name,
                    subtitle = formatCoordinates(city.latitude, city.longitude),
                    isSelected = city.id == settings.selectedCityId,
                )
            }
        }

    fun select(cityId: Long) = repository.select(cityId)
}
