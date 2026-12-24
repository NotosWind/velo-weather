package io.github.notoswind.veloweather.ui.common

import androidx.annotation.IdRes
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import io.github.notoswind.veloweather.R

/** Открывает вложенный экран: новый выезжает справа, прежний уходит влево. */
fun Fragment.openScreen(@IdRes destination: Int, id: Long? = null) {
    val controller = findNavController()
    // Двойное нажатие не должно открыть экран дважды.
    if (controller.currentDestination?.id == destination) return
    controller.navigate(
        destination,
        id?.let { bundleOf(EditViewModel.ARG_ID to it) },
        navOptions {
            anim {
                enter = R.anim.screen_enter
                exit = R.anim.screen_exit
                popEnter = R.anim.screen_pop_enter
                popExit = R.anim.screen_pop_exit
            }
        },
    )
}
