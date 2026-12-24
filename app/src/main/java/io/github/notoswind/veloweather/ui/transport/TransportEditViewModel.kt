package io.github.notoswind.veloweather.ui.transport

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.ui.common.EditViewModel
import kotlinx.coroutines.launch

class TransportEditViewModel(
    state: SavedStateHandle,
    private val repository: TransportRepository,
    settingsRepository: SettingsRepository,
) : EditViewModel<Transport>(state) {

    val windUnit = settingsRepository.settings.value.windUnit

    fun save(
        category: TransportCategory,
        model: String,
        description: String,
        conditions: RideConditions,
    ) {
        viewModelScope.launch {
            repository.save(
                Transport(
                    id = itemId,
                    category = category,
                    model = model,
                    description = description,
                    photoFileName = original()?.photoFileName,
                    conditions = conditions,
                )
            )
            finish()
        }
    }

    override suspend fun load(id: Long) = repository.getById(id)

    override suspend fun remove(item: Transport) = repository.delete(item)
}
