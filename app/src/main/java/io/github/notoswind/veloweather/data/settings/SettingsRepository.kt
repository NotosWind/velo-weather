package io.github.notoswind.veloweather.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.notoswind.veloweather.domain.ThemeMode
import io.github.notoswind.veloweather.domain.WindUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Настройки пользователя одним неизменяемым снимком. */
data class UserSettings(
    val selectedCityId: Long?,
    val windUnit: WindUnit,
    val themeMode: ThemeMode,
    val morningForecast: MorningForecastSettings,
)

/** Настройки утреннего уведомления. */
data class MorningForecastSettings(
    val enabled: Boolean,
    /** Время показа, минуты от полуночи. */
    val timeMinutes: Int,
    /** Присылать только в дни, когда есть смена. */
    val workDaysOnly: Boolean,
)

/** Хранит настройки в SharedPreferences и сообщает об их изменении через [settings]. */
class SettingsRepository(context: Context) {

    private val preferences: SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    /** Добавлен ли в гараж транспорт по умолчанию. */
    var defaultTransportAdded: Boolean
        get() = preferences.getBoolean(KEY_DEFAULT_TRANSPORT_ADDED, false)
        set(value) = preferences.edit { putBoolean(KEY_DEFAULT_TRANSPORT_ADDED, value) }

    fun setSelectedCityId(id: Long?) = change {
        if (id == null) remove(KEY_SELECTED_CITY) else putLong(KEY_SELECTED_CITY, id)
    }

    fun setWindUnit(unit: WindUnit) = change { putString(KEY_WIND_UNIT, unit.name) }

    fun setThemeMode(mode: ThemeMode) = change { putString(KEY_THEME, mode.name) }

    fun setMorningForecastEnabled(enabled: Boolean) = change { putBoolean(KEY_MORNING_ENABLED, enabled) }

    fun setMorningForecastTime(minutes: Int) = change { putInt(KEY_MORNING_TIME, minutes) }

    fun setMorningForecastWorkDaysOnly(value: Boolean) =
        change { putBoolean(KEY_MORNING_WORK_DAYS_ONLY, value) }

    private fun change(block: SharedPreferences.Editor.() -> Unit) {
        preferences.edit(action = block)
        _settings.value = read()
    }

    private fun read() = UserSettings(
        selectedCityId = preferences.getLong(KEY_SELECTED_CITY, NO_ID).takeIf { it != NO_ID },
        windUnit = readEnum(KEY_WIND_UNIT, WindUnit.METERS_PER_SECOND),
        themeMode = readEnum(KEY_THEME, ThemeMode.SYSTEM),
        morningForecast = MorningForecastSettings(
            enabled = preferences.getBoolean(KEY_MORNING_ENABLED, false),
            timeMinutes = preferences.getInt(KEY_MORNING_TIME, DEFAULT_MORNING_TIME),
            workDaysOnly = preferences.getBoolean(KEY_MORNING_WORK_DAYS_ONLY, false),
        ),
    )

    private inline fun <reified T : Enum<T>> readEnum(key: String, default: T): T {
        val name = preferences.getString(key, null)
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private companion object {
        const val FILE_NAME = "settings"
        const val KEY_SELECTED_CITY = "selected_city_id"
        const val KEY_WIND_UNIT = "wind_unit"
        const val KEY_THEME = "theme_mode"
        const val KEY_DEFAULT_TRANSPORT_ADDED = "default_transport_added"
        const val KEY_MORNING_ENABLED = "morning_forecast_enabled"
        const val KEY_MORNING_TIME = "morning_forecast_time"
        const val KEY_MORNING_WORK_DAYS_ONLY = "morning_forecast_work_days_only"

        /** 7:00 */
        const val DEFAULT_MORNING_TIME = 7 * 60
        const val NO_ID = -1L
    }
}
