package io.github.notoswind.veloweather.ui.transport

import androidx.lifecycle.ViewModel
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository

class TransportListViewModel(
    repository: TransportRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val transports = repository.transports
    val settings = settingsRepository.settings
}
