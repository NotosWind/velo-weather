package io.github.notoswind.veloweather.ui.forecast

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
import io.github.notoswind.veloweather.domain.RideSummary
import io.github.notoswind.veloweather.domain.RideWindow
import io.github.notoswind.veloweather.domain.ShiftPlanner
import io.github.notoswind.veloweather.domain.WindUnit
import io.github.notoswind.veloweather.ui.common.localTime
import io.github.notoswind.veloweather.ui.scene.WeatherScene
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** Прогноз на один день. */
data class DayForecast(
    val date: LocalDate,
    val zone: ZoneId,
    /** Погода за весь день. */
    val summary: RideSummary,
    val hours: List<Weather>,
    val window: RideWindow,
    val advice: RideAdvice?,
    val windUnit: WindUnit,
) {
    /** Самый сильный ветер дня в проекции на экран: от него зависит наклон осадков. */
    val windAlongScreen: Float
        get() = hours.maxBy { it.windSpeed }
            .let { WeatherScene.windAlongScreen(it.windSpeed, it.windDirection) }
}

sealed interface ForecastState {
    data object Loading : ForecastState
    data object NoCity : ForecastState
    data class Failed(val error: LoadError) : ForecastState
    data class Content(val days: List<DayForecast>) : ForecastState
}

class ForecastViewModel(
    private val cityRepository: CityRepository,
    private val weatherRepository: WeatherRepository,
    transportRepository: TransportRepository,
    scheduleRepository: ScheduleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ForecastState> = cityRepository.selectedCity
        .flatMapLatest { city ->
            if (city == null) {
                flowOf(ForecastState.NoCity)
            } else {
                combine(
                    weatherRepository.observeHourly(city.id),
                    weatherRepository.refreshState,
                    transportRepository.transports,
                    scheduleRepository.schedules,
                    settingsRepository.settings,
                ) { hourly, refresh, transports, schedules, settings ->
                    val days = buildDays(city, hourly, transports, schedules, settings.windUnit)
                    when {
                        days.isNotEmpty() -> ForecastState.Content(days)
                        refresh is RefreshState.Failed -> ForecastState.Failed(refresh.error)
                        else -> ForecastState.Loading
                    }
                }
            }
        }
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ForecastState.Loading
        )

    fun refresh() {
        viewModelScope.launch { cityRepository.getSelectedCity()?.let { weatherRepository.refresh(it) } }
    }

    fun refreshIfStale() {
        viewModelScope.launch {
            cityRepository.getSelectedCity()?.let { weatherRepository.refreshIfStale(it) }
        }
    }

    private fun buildDays(
        city: City,
        hourly: List<Weather>,
        transports: List<Transport>,
        schedules: List<WorkSchedule>,
        windUnit: WindUnit,
    ): List<DayForecast> {
        val zone = ZoneId.of(city.timeZone)
        val today = LocalDate.now(zone)
        val byDate = hourly.groupBy { it.localTime(zone).toLocalDate() }
        return (0L until WeatherRepository.FORECAST_DAYS).mapNotNull { offset ->
            val date = today.plusDays(offset)
            val hours = byDate[date] ?: return@mapNotNull null
            val summary = RideAdvisor.summarize(hours) ?: return@mapNotNull null
            val window = ShiftPlanner.windowOn(date, schedules)
            // Ночная смена захватывает часы следующего дня, поэтому ищем по всему прогнозу.
            val rideHours = hourly.filter { window.contains(it.localTime(zone)) }
            DayForecast(
                date = date,
                zone = zone,
                summary = summary,
                hours = hours,
                window = window,
                advice = RideAdvisor.advise(rideHours, transports),
                windUnit = windUnit,
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
