package io.github.notoswind.veloweather.ui.forecast

import android.animation.ValueAnimator
import android.view.View
import androidx.viewpager2.widget.ViewPager2
import io.github.notoswind.veloweather.R
import kotlin.math.abs

/**
 * Переход между днями прогноза: страницы поворачиваются, как листы на кольцах,
 * а температура едет чуть быстрее карточки.
 */
class DayPageTransformer : ViewPager2.PageTransformer {

    /** [position]: 0 — страница по центру, −1 — ушла влево, 1 — ушла вправо. */
    override fun transformPage(page: View, position: Float) {
        val offset = if (ValueAnimator.areAnimatorsEnabled()) position.coerceIn(-1f, 1f) else 0f
        page.cameraDistance = CAMERA_DISTANCE * page.resources.displayMetrics.density
        page.pivotX = if (offset < 0) page.width.toFloat() else 0f
        page.pivotY = page.height / 2f
        page.rotationY = MAX_ROTATION * offset
        page.alpha = 1 - FADE * abs(offset)
        page.findViewById<View>(R.id.dayTemperature)?.translationX = page.width * PARALLAX * offset
    }

    private companion object {
        const val CAMERA_DISTANCE = 12_000f
        const val MAX_ROTATION = 35f
        const val FADE = 0.5f
        const val PARALLAX = 0.35f
    }
}
