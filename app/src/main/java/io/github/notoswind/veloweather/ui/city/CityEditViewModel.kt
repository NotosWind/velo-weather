package io.github.notoswind.veloweather.ui.city

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.ui.common.EditViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CityEditViewModel(
    state: SavedStateHandle,
    private val repository: CityRepository,
) : EditViewModel<City>(state) {

    private val _isDuplicate = MutableStateFlow(false)

    /** true, если на введённых координатах уже есть другой город. */
    val isDuplicate = _isDuplicate.asStateFlow()

    fun save(name: String, latitude: Double, longitude: Double, timeZone: String) {
        viewModelScope.launch {
            val city = City(itemId, name, latitude, longitude, timeZone)
            if (isNew) {
                repository.addAndSelect(city)
                finish()
            } else if (repository.update(city)) {
                finish()
            } else {
                _isDuplicate.value = true
            }
        }
    }

    fun onDuplicateShown() {
        _isDuplicate.value = false
    }

    override suspend fun load(id: Long) = repository.getById(id)

    override suspend fun remove(item: City) = repository.delete(item)
}
