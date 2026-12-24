package io.github.notoswind.veloweather.ui.transport

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.photo.PhotoStorage
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.ui.common.EditViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class TransportEditViewModel(
    state: SavedStateHandle,
    private val repository: TransportRepository,
    settingsRepository: SettingsRepository,
    private val photos: PhotoStorage,
) : EditViewModel<Transport>(state) {

    val windUnit = settingsRepository.settings.value.windUnit

    /** Имя файла с фотографией, выбранной в форме. */
    val photoFileName: StateFlow<String?> = state.getStateFlow(KEY_PHOTO, null)

    private val _photoFailed = MutableStateFlow(false)

    /** true, если выбранный файл не удалось прочитать. */
    val photoFailed: StateFlow<Boolean> = _photoFailed.asStateFlow()

    fun photoFile(name: String): File = photos.file(name)

    /** Адрес временного файла для камеры. Хранится в состоянии: пока открыта камера, процесс могут завершить. */
    fun createCameraUri(): Uri = photos.createCameraUri().also { state[KEY_CAMERA_URI] = it }

    fun onPhotoTaken() {
        state.get<Uri>(KEY_CAMERA_URI)?.let(::importPhoto)
    }

    fun importPhoto(uri: Uri) {
        viewModelScope.launch {
            val name = photos.import(uri)
            photos.clearCameraFiles()
            if (name == null) _photoFailed.value = true else setPhoto(name)
        }
    }

    fun setPhoto(name: String?) {
        state[KEY_PHOTO] = name
    }

    fun onPhotoFailureShown() {
        _photoFailed.value = false
    }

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
                    photoFileName = photoFileName.value,
                    conditions = conditions,
                )
            )
            finish()
        }
    }

    override suspend fun load(id: Long) = repository.getById(id)

    override suspend fun remove(item: Transport) = repository.delete(item)

    private companion object {
        const val KEY_PHOTO = "photo"
        const val KEY_CAMERA_URI = "camera_uri"
    }
}
