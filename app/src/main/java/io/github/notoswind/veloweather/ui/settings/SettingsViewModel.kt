package io.github.notoswind.veloweather.ui.settings

import androidx.lifecycle.ViewModel
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.data.repository.ScheduleRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.data.settings.UserSettings
import io.github.notoswind.veloweather.domain.ThemeMode
import io.github.notoswind.veloweather.domain.WindUnit
import io.github.notoswind.veloweather.notifications.MorningForecastScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class SettingsState(
    val settings: UserSettings,
    val cityName: String?,
    val scheduleCount: Int,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    cityRepository: CityRepository,
    scheduleRepository: ScheduleRepository,
    private val scheduler: MorningForecastScheduler,
) : ViewModel() {

    val state: Flow<SettingsState> = combine(
        settingsRepository.settings,
        cityRepository.selectedCity,
        scheduleRepository.schedules,
    ) { settings, city, schedules -> SettingsState(settings, city?.name, schedules.size) }

    val current: UserSettings get() = settingsRepository.settings.value

    fun setMorningForecastEnabled(enabled: Boolean) {
        settingsRepository.setMorningForecastEnabled(enabled)
        scheduler.update()
    }

    fun setMorningForecastTime(minutes: Int) {
        settingsRepository.setMorningForecastTime(minutes)
        scheduler.update()
    }

    fun setMorningForecastWorkDaysOnly(value: Boolean) =
        settingsRepository.setMorningForecastWorkDaysOnly(value)

    fun showMorningForecastNow() = scheduler.showNow()

    fun setWindUnit(unit: WindUnit) = settingsRepository.setWindUnit(unit)

    fun setThemeMode(mode: ThemeMode) = settingsRepository.setThemeMode(mode)
}
