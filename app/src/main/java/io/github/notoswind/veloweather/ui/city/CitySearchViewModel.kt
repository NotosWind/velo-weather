package io.github.notoswind.veloweather.ui.city

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.remote.LoadError
import io.github.notoswind.veloweather.data.remote.PlaceDto
import io.github.notoswind.veloweather.data.remote.toLoadError
import io.github.notoswind.veloweather.data.repository.CityRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

sealed interface CitySearchState {
    /** Запрос ещё слишком короткий. */
    data object Idle : CitySearchState
    data object Loading : CitySearchState
    data class Failed(val error: LoadError) : CitySearchState
    data class Found(val places: List<PlaceDto>) : CitySearchState
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class CitySearchViewModel(private val repository: CityRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val attempt = MutableStateFlow(0)
    private val _isFinished = MutableStateFlow(false)

    /** true, когда город добавлен и экран пора закрыть. */
    val isFinished = _isFinished.asStateFlow()

    /** Ждём паузу в наборе, чтобы не отправлять запрос на каждую букву. */
    val state = combine(query.debounce(TYPING_PAUSE_MILLIS).distinctUntilChanged(), attempt, ::Pair)
        .flatMapLatest { (text, _) -> search(text) }
        .stateIn(viewModelScope, SharingStarted.Lazily, CitySearchState.Idle)

    fun setQuery(text: String) {
        query.value = text.trim()
    }

    fun retry() {
        attempt.value++
    }

    fun add(place: PlaceDto) {
        viewModelScope.launch {
            repository.addAndSelect(
                City(
                    name = place.name,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    timeZone = place.timezone
                        ?.takeIf { it in ZoneId.getAvailableZoneIds() }
                        ?: ZoneId.systemDefault().id,
                )
            )
            _isFinished.value = true
        }
    }

    private fun search(text: String): Flow<CitySearchState> = flow {
        if (text.length < MIN_QUERY_LENGTH) {
            emit(CitySearchState.Idle)
            return@flow
        }
        emit(CitySearchState.Loading)
        val result = try {
            CitySearchState.Found(repository.search(text))
        } catch (e: Exception) {
            CitySearchState.Failed(e.toLoadError() ?: throw e)
        }
        emit(result)
    }

    private companion object {
        const val TYPING_PAUSE_MILLIS = 400L
        const val MIN_QUERY_LENGTH = 2
    }
}
