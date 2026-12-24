package io.github.notoswind.veloweather.ui.transport

import androidx.lifecycle.ViewModel
import io.github.notoswind.veloweather.data.photo.PhotoStorage
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import java.io.File

class TransportListViewModel(
    repository: TransportRepository,
    settingsRepository: SettingsRepository,
    private val photos: PhotoStorage,
) : ViewModel() {
    val transports = repository.transports
    val settings = settingsRepository.settings

    fun photoFile(name: String): File = photos.file(name)
}
