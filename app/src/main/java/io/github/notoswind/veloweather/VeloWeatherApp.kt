package io.github.notoswind.veloweather

import android.app.Application
import io.github.notoswind.veloweather.di.AppContainer
import io.github.notoswind.veloweather.notifications.MorningForecastNotifier
import io.github.notoswind.veloweather.ui.common.applyThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VeloWeatherApp : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        applyThemeMode(container.settingsRepository.settings.value.themeMode)
        MorningForecastNotifier(this).createChannel()
        container.morningForecastScheduler.update()
        applicationScope.launch {
            container.transportRepository.addDefaultsOnce()
            container.transportRepository.deleteUnusedPhotos()
        }
    }
}
