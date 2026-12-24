package io.github.notoswind.veloweather.ui.common

import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.notoswind.veloweather.VeloWeatherApp
import io.github.notoswind.veloweather.di.AppContainer

/** Создаёт ViewModel экрана и передаёт ей зависимости из [AppContainer]. */
inline fun <reified VM : ViewModel> Fragment.appViewModels(
    crossinline create: CreationExtras.(AppContainer) -> VM,
): Lazy<VM> = viewModels {
    viewModelFactory {
        initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) as VeloWeatherApp
            create(app.container)
        }
    }
}
