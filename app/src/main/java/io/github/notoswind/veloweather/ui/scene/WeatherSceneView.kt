package io.github.notoswind.veloweather.ui.scene

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View

/**
 * Живая картинка погоды: солнце, облака, дождь, снег, туман или гроза и курьер на дороге.
 *
 * Кадры рисуются, только пока картинка видна. Если в системе отключены анимации,
 * показывается неподвижная картинка.
 */
class WeatherSceneView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val dp = resources.displayMetrics.density
    private val skyPainter = SkyPainter(dp)
    private val precipitationPainter = PrecipitationPainter(dp)
    private val riderPainter = RiderPainter(dp)
    private val startedAt = SystemClock.uptimeMillis()
    private var isOnScreen = false

    var scene: WeatherScene? = null
        set(value) {
            if (field == value) return
            field = value
            value?.let { skyPainter.setColors(it, height) }
            invalidate()
        }

    init {
        // Всё, что нарисовано, повторяет текст рядом.
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        scene?.let { skyPainter.setColors(it, h) }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        isOnScreen = isVisible
        if (isVisible) invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scene = scene ?: return
        val isAnimated = ValueAnimator.areAnimatorsEnabled()
        val time = if (isAnimated) {
            (SystemClock.uptimeMillis() - startedAt) / MILLIS_IN_SECOND
        } else {
            STILL_FRAME_TIME
        }
        val w = width.toFloat()
        val h = height.toFloat()
        skyPainter.draw(canvas, w, h, time, scene)
        riderPainter.draw(canvas, w, h, time, scene)
        precipitationPainter.draw(canvas, w, h, time, scene)
        if (isAnimated && isOnScreen) postInvalidateOnAnimation()
    }

    private companion object {
        const val MILLIS_IN_SECOND = 1000f

        /** Момент, в который все части картинки хорошо видны. */
        const val STILL_FRAME_TIME = 1.2f
    }
}
