package io.github.notoswind.veloweather.ui.forecast

import android.view.View
import android.view.animation.OvershootInterpolator
import com.google.android.material.tabs.TabLayout
import io.github.notoswind.veloweather.R

/** Значок погоды на выбранной вкладке подпрыгивает и остаётся крупнее остальных. */
class DayTabAnimator : TabLayout.OnTabSelectedListener {

    override fun onTabSelected(tab: TabLayout.Tab) = scaleIcon(tab, SELECTED_SCALE)

    override fun onTabUnselected(tab: TabLayout.Tab) = scaleIcon(tab, 1f)

    override fun onTabReselected(tab: TabLayout.Tab) = Unit

    private fun scaleIcon(tab: TabLayout.Tab, scale: Float) {
        tab.customView?.findViewById<View>(R.id.dayIcon)
            ?.animate()
            ?.scaleX(scale)
            ?.scaleY(scale)
            ?.setInterpolator(OvershootInterpolator(TENSION))
            ?.setDuration(DURATION_MILLIS)
            ?.start()
    }

    private companion object {
        const val SELECTED_SCALE = 1.3f
        const val TENSION = 4f
        const val DURATION_MILLIS = 350L
    }
}
