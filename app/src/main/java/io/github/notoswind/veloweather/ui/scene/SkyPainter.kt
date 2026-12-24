package io.github.notoswind.veloweather.ui.scene

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import io.github.notoswind.veloweather.domain.WeatherCondition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Рисует небо, солнце или луну, облака, туман и молнию. Все размеры — в пикселях. */
internal class SkyPainter(private val dp: Float) {

    private val sky = Paint()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val band = RectF()
    private val cloud = Path().apply {
        addRoundRect(-40f, -4f, 40f, 20f, 12f, 12f, Path.Direction.CW)
        addCircle(-18f, -6f, 16f, Path.Direction.CW)
        addCircle(8f, -14f, 22f, Path.Direction.CW)
        addCircle(28f, 2f, 13f, Path.Direction.CW)
    }
    private val crescent = Path().apply {
        addCircle(0f, 0f, MOON_RADIUS, Path.Direction.CW)
        op(
            Path().apply { addCircle(12f, -8f, MOON_RADIUS * 0.85f, Path.Direction.CW) },
            Path.Op.DIFFERENCE,
        )
    }
    private val bolt = Path().apply {
        moveTo(4f, 0f)
        lineTo(-10f, 26f)
        lineTo(0f, 26f)
        lineTo(-6f, 50f)
        lineTo(14f, 18f)
        lineTo(3f, 18f)
        lineTo(10f, 0f)
        close()
    }
    private val stars = Random(STAR_SEED).let { random ->
        List(STAR_COUNT) { Star(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }

    private class Star(val x: Float, val y: Float, val phase: Float)

    fun setColors(scene: WeatherScene, height: Int) {
        val (top, bottom) = skyColors(scene)
        sky.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), top, bottom, Shader.TileMode.CLAMP)
    }

    fun draw(canvas: Canvas, width: Float, height: Float, time: Float, scene: WeatherScene) {
        canvas.drawRect(0f, 0f, width, height, sky)
        val lightX = width - 76 * dp
        val lightY = 92 * dp
        when (scene.condition) {
            WeatherCondition.CLEAR, WeatherCondition.PARTLY_CLOUDY -> {
                if (scene.isDay) {
                    drawSun(canvas, lightX, lightY, time)
                } else {
                    drawStars(canvas, width, height, time)
                    drawMoon(canvas, lightX, lightY)
                }
                if (scene.condition == WeatherCondition.PARTLY_CLOUDY) {
                    drawFrontCloud(canvas, lightX - 14 * dp, lightY + 24 * dp, 1f, time, Color.WHITE)
                }
            }
            WeatherCondition.FOG -> {
                drawFrontCloud(canvas, lightX, lightY - 8 * dp, 1.2f, time, CLOUD_LIGHT)
                drawFog(canvas, width, height, time)
            }
            WeatherCondition.THUNDERSTORM -> {
                drawDriftingClouds(canvas, width, time, scene.wind)
                drawLightning(canvas, width, height, lightX, lightY, time)
                drawFrontCloud(canvas, lightX, lightY, 1.3f, time, CLOUD_DARK)
            }
            else -> {
                drawDriftingClouds(canvas, width, time, scene.wind)
                val color = if (scene.condition == WeatherCondition.RAIN) CLOUD_DARK else CLOUD_LIGHT
                drawFrontCloud(canvas, lightX, lightY, 1.3f, time, color)
            }
        }
    }

    private fun drawSun(canvas: Canvas, x: Float, y: Float, time: Float) {
        val radius = 28 * dp
        fill.color = SUN
        fill.alpha = 50
        canvas.drawCircle(x, y, radius * (1.7f + 0.08f * sin(time * 1.5f)), fill)
        fill.alpha = 255
        canvas.drawCircle(x, y, radius, fill)
        stroke.color = SUN
        stroke.strokeWidth = 4 * dp
        canvas.withRotation(time * SUN_DEGREES_PER_SECOND, x, y) {
            repeat(SUN_RAYS) { ray ->
                val angle = 2 * PI.toFloat() * ray / SUN_RAYS
                val inner = radius * 1.35f
                val outer = radius * (1.62f + 0.1f * sin(time * 2 + ray))
                drawLine(
                    x + cos(angle) * inner, y + sin(angle) * inner,
                    x + cos(angle) * outer, y + sin(angle) * outer,
                    stroke,
                )
            }
        }
    }

    private fun drawMoon(canvas: Canvas, x: Float, y: Float) {
        fill.color = MOON
        canvas.withTranslation(x, y) {
            scale(dp, dp)
            drawPath(crescent, fill)
        }
    }

    private fun drawStars(canvas: Canvas, width: Float, height: Float, time: Float) {
        fill.color = Color.WHITE
        stars.forEach { star ->
            val twinkle = 0.5f + 0.5f * sin(time * 2 + star.phase * 2 * PI.toFloat())
            fill.alpha = (70 + 150 * twinkle).toInt()
            canvas.drawCircle(star.x * width, star.y * height * 0.6f, (0.8f + star.phase) * dp, fill)
        }
        fill.alpha = 255
    }

    /** Главное облако плавно покачивается на месте. */
    private fun drawFrontCloud(
        canvas: Canvas, x: Float, y: Float, scale: Float, time: Float, @ColorInt color: Int,
    ) {
        fill.color = color
        fill.alpha = 235
        drawCloud(canvas, x + sin(time * 0.6f) * 5 * dp, y, scale)
        fill.alpha = 255
    }

    /** Дальние облака плывут по ветру и появляются с другой стороны. Они бледные, чтобы не мешать тексту. */
    private fun drawDriftingClouds(canvas: Canvas, width: Float, time: Float, wind: Float) {
        fill.color = Color.WHITE
        fill.alpha = 36
        val span = width + 160 * dp
        val direction = if (wind < 0) -1 else 1
        repeat(DRIFTING_CLOUDS) { index ->
            val speed = direction * (6 + 2 * abs(wind) + 3 * index) * dp
            val x = (span * index / DRIFTING_CLOUDS + speed * time).mod(span) - 80 * dp
            drawCloud(canvas, x, (50 + 54 * index) * dp, 1.5f - 0.25f * index)
        }
        fill.alpha = 255
    }

    private fun drawCloud(canvas: Canvas, x: Float, y: Float, scale: Float) =
        canvas.withTranslation(x, y) {
            scale(scale * dp, scale * dp)
            drawPath(cloud, fill)
        }

    private fun drawFog(canvas: Canvas, width: Float, height: Float, time: Float) {
        fill.color = Color.WHITE
        repeat(FOG_BANDS) { index ->
            fill.alpha = 18 + 7 * (index % 3)
            // Полосы разной длины медленно ходят навстречу друг другу.
            val length = width * (0.55f + 0.12f * (index % 3))
            val shift = sin(time * 0.35f + index * 1.3f) * 36 * dp
            val left = if (index % 2 == 0) shift - 48 * dp else width - length + shift + 48 * dp
            val top = height * (0.32f + 0.085f * index)
            band.set(left, top, left + length, top + 40 * dp)
            canvas.drawRoundRect(band, 20 * dp, 20 * dp, fill)
        }
        fill.alpha = 255
    }

    /** Одна мягкая вспышка раз в несколько секунд, без мерцания. */
    private fun drawLightning(
        canvas: Canvas, width: Float, height: Float, x: Float, y: Float, time: Float,
    ) {
        val sinceFlash = time.mod(LIGHTNING_PERIOD)
        if (sinceFlash > LIGHTNING_DURATION) return
        val strength = 1 - sinceFlash / LIGHTNING_DURATION
        fill.color = Color.WHITE
        fill.alpha = (50 * strength).toInt()
        canvas.drawRect(0f, 0f, width, height, fill)
        fill.color = SUN
        fill.alpha = (255 * strength).toInt()
        canvas.withTranslation(x, y + 20 * dp) {
            scale(1.3f * dp, 1.3f * dp)
            drawPath(bolt, fill)
        }
        fill.alpha = 255
    }

    /** Цвета неба достаточно тёмные, чтобы белый текст поверх них читался. */
    private fun skyColors(scene: WeatherScene): Pair<Int, Int> {
        val isClear = scene.condition == WeatherCondition.CLEAR ||
            scene.condition == WeatherCondition.PARTLY_CLOUDY
        if (isClear && !scene.isDay) return NIGHT_CLEAR
        val (top, bottom) = DAY_COLORS.getValue(scene.condition)
        return if (scene.isDay) top to bottom else darken(top) to darken(bottom)
    }

    private fun darken(@ColorInt color: Int) =
        ColorUtils.blendARGB(color, NIGHT_CLEAR.first, NIGHT_SHARE)

    private companion object {
        val NIGHT_CLEAR = 0xFF0B1533.toInt() to 0xFF24345E.toInt()
        val DAY_COLORS = mapOf(
            WeatherCondition.CLEAR to (0xFF155A96.toInt() to 0xFF2F7AB5.toInt()),
            WeatherCondition.PARTLY_CLOUDY to (0xFF2A6797.toInt() to 0xFF447A9F.toInt()),
            WeatherCondition.CLOUDY to (0xFF465A66.toInt() to 0xFF5F7480.toInt()),
            WeatherCondition.FOG to (0xFF55646A.toInt() to 0xFF6A797E.toInt()),
            WeatherCondition.DRIZZLE to (0xFF3C5866.toInt() to 0xFF557180.toInt()),
            WeatherCondition.RAIN to (0xFF2C4756.toInt() to 0xFF4A6675.toInt()),
            WeatherCondition.FREEZING_RAIN to (0xFF3A5268.toInt() to 0xFF567186.toInt()),
            WeatherCondition.SNOW to (0xFF486880.toInt() to 0xFF58788E.toInt()),
            WeatherCondition.THUNDERSTORM to (0xFF262B40.toInt() to 0xFF454C66.toInt()),
        )

        /** Насколько ночное небо темнее дневного. */
        const val NIGHT_SHARE = 0.55f
        const val SUN = 0xFFFFC24B.toInt()
        const val MOON = 0xFFE9EEF7.toInt()
        const val CLOUD_LIGHT = 0xFFD9E3E8.toInt()
        const val CLOUD_DARK = 0xFFA9B9C2.toInt()
        const val MOON_RADIUS = 28f
        const val SUN_RAYS = 10
        const val SUN_DEGREES_PER_SECOND = 10f
        const val STAR_COUNT = 40
        const val STAR_SEED = 7
        const val DRIFTING_CLOUDS = 3
        const val FOG_BANDS = 6
        const val LIGHTNING_PERIOD = 6f
        const val LIGHTNING_DURATION = 0.7f
    }
}
