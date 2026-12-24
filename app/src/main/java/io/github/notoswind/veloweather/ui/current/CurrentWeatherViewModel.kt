package io.github.notoswind.veloweather.ui.current

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import io.github.notoswind.veloweather.data.remote.LoadError
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.data.repository.RefreshState
import io.github.notoswind.veloweather.data.repository.ScheduleRepository
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.data.repository.WeatherRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.domain.RideAdvice
import io.github.notoswind.veloweather.domain.RideAdvisor
import io.github.notoswind.veloweather.domain.RideWindow
import io.github.notoswind.veloweather.domain.ShiftPlanner
import io.github.notoswind.veloweather.domain.WindUnit
import io.github.notoswind.veloweather.ui.common.everyMinute
import io.github.notoswind.veloweather.ui.common.localTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

sealed interface CurrentWeatherState {
    data object Loading : CurrentWeatherState

    /** Город ещё не выбран. */
    data object NoCity : CurrentWeatherState

    /** Загрузить не удалось, и сохранённых данных нет. */
    data class Failed(val error: LoadError) : CurrentWeatherState

    data class Content(
        val city: City,
        val weather: Weather,
        val hours: List<Weather>,
        val window: RideWindow,
        /** null, если сохранённый прогноз уже не покрывает нужные часы. */
        val advice: RideAdvice?,
        val windUnit: WindUnit,
        val now: LocalDateTime,
        val isRefreshing: Boolean,
        /** Ошибка последней загрузки: данные на экране могли устареть. */
        val error: LoadError?,
    ) : CurrentWeatherState {
        val zone: ZoneId get() = ZoneId.of(city.timeZone)
    }
}

class CurrentWeatherViewModel(
    private val cityRepository: CityRepository,
    private val weatherRepository: WeatherRepository,
    transportRepository: TransportRepository,
    scheduleRepository: ScheduleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private data class Forecast(
        val current: Weather?,
        val hourly: List<Weather>,
        val refresh: RefreshState,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<CurrentWeatherState> = cityRepository.selectedCity
        .flatMapLatest { city ->
            if (city == null) {
                flowOf(CurrentWeatherState.NoCity)
            } else {
                combine(
                    observeForecast(city),
                    transportRepository.transports,
                    scheduleRepository.schedules,
                    settingsRepository.settings,
                    everyMinute(),
                ) { forecast, transports, schedules, settings, _ ->
                    buildState(city, forecast, transports, schedules, settings.windUnit)
                }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            CurrentWeatherState.Loading,
        )

    init {
        viewModelScope.launch {
            cityRepository.selectedCity.distinctUntilChanged().collectLatest { city ->
                if (city != null) weatherRepository.refreshIfStale(city)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { cityRepository.getSelectedCity()?.let { weatherRepository.refresh(it) } }
    }

    fun refreshIfStale() {
        viewModelScope.launch {
            cityRepository.getSelectedCity()?.let { weatherRepository.refreshIfStale(it) }
        }
    }

    private fun observeForecast(city: City): Flow<Forecast> = combine(
        weatherRepository.observeCurrent(city.id),
        weatherRepository.observeHourly(city.id),
        weatherRepository.refreshState,
        ::Forecast,
    )

    private fun buildState(
        city: City,
        forecast: Forecast,
        transports: List<Transport>,
        schedules: List<WorkSchedule>,
        windUnit: WindUnit,
    ): CurrentWeatherState {
        val error = (forecast.refresh as? RefreshState.Failed)?.error
        val weather = forecast.current
            ?: return error?.let { CurrentWeatherState.Failed(it) } ?: CurrentWeatherState.Loading

        val zone = ZoneId.of(city.timeZone)
        val now = LocalDateTime.now(zone)
        val window = ShiftPlanner.nextWindow(now, schedules, WeatherRepository.FORECAST_DAYS)
        val upcoming = forecast.hourly.filter { it.localTime(zone).plusHours(1) > now }
        return CurrentWeatherState.Content(
            city = city,
            weather = weather,
            hours = upcoming.take(STRIP_HOURS),
            window = window,
            advice = RideAdvisor.advise(
                upcoming.filter { window.contains(it.localTime(zone)) }, transports
            ),
            windUnit = windUnit,
            now = now,
            isRefreshing = forecast.refresh == RefreshState.Loading,
            error = error,
        )
    }

    private companion object {
        const val STRIP_HOURS = 24
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
