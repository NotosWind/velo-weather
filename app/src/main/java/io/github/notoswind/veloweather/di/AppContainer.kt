package io.github.notoswind.veloweather.di

import android.content.Context
import io.github.notoswind.veloweather.data.local.AppDatabase
import io.github.notoswind.veloweather.data.photo.PhotoStorage
import io.github.notoswind.veloweather.data.remote.Network
import io.github.notoswind.veloweather.data.repository.CityRepository
import io.github.notoswind.veloweather.data.repository.ScheduleRepository
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.data.repository.WeatherRepository
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.notifications.MorningForecastScheduler

/** Создаёт зависимости приложения. Живёт столько же, сколько сам процесс. */
class AppContainer(context: Context) {

    private val database by lazy { AppDatabase.create(context) }
    private val network by lazy { Network() }

    val photoStorage by lazy { PhotoStorage(context) }
    val settingsRepository by lazy { SettingsRepository(context) }
    val cityRepository by lazy {
        CityRepository(
            database.cityDao(), database.weatherDao(), network.geocodingApi, settingsRepository
        )
    }
    val scheduleRepository by lazy { ScheduleRepository(database.workScheduleDao()) }
    val weatherRepository by lazy { WeatherRepository(database.weatherDao(), network.forecastApi) }
    val transportRepository by lazy {
        TransportRepository(context, database.transportDao(), photoStorage, settingsRepository)
    }
    val morningForecastScheduler by lazy {
        MorningForecastScheduler(context, settingsRepository)
    }
}
