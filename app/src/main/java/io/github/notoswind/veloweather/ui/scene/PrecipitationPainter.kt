package io.github.notoswind.veloweather.ui.scene

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import io.github.notoswind.veloweather.domain.WeatherCondition
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Рисует дождь и снег. Положение каждой частицы зависит только от времени, поэтому хранить его не нужно. */
internal class PrecipitationPainter(private val dp: Float) {

    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFBFE0F7.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val particles = Random(SEED).let { random ->
        List(MAX_PARTICLES) { Particle(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }

    /** [x] и [y] — начальное положение, [size] — размер и скорость, всё от 0 до 1. */
    private class Particle(val x: Float, val y: Float, val size: Float)

    fun draw(canvas: Canvas, width: Float, height: Float, time: Float, scene: WeatherScene) {
        val (drops, flakes) = particleCount(scene)
        // Чем сильнее ветер, тем сильнее наклон.
        val slant = (scene.wind / STRONG_WIND).coerceIn(-1f, 1f)
        particles.take(drops).forEach { drawDrop(canvas, it, width, height, time, slant, scene) }
        particles.takeLast(flakes).forEach { drawFlake(canvas, it, width, height, time, slant) }
    }

    private fun drawDrop(
        canvas: Canvas, drop: Particle, width: Float, height: Float,
        time: Float, slant: Float, scene: WeatherScene,
    ) {
        val isDrizzle = scene.condition == WeatherCondition.DRIZZLE
        val length = (if (isDrizzle) 7f else 14 + 8 * drop.size) * dp
        val speed = (if (isDrizzle) 260 else 420) * (0.8f + 0.4f * drop.size) * dp
        val fall = (drop.y * height + speed * time).mod(height + length)
        val x = (drop.x * width + fall * slant).mod(width)
        rainPaint.strokeWidth = (if (isDrizzle) 1.2f else 1.6f) * dp
        rainPaint.alpha = (90 + 90 * drop.size).toInt()
        canvas.drawLine(x, fall - length, x + length * slant, fall, rainPaint)
    }

    private fun drawFlake(
        canvas: Canvas, flake: Particle, width: Float, height: Float, time: Float, slant: Float,
    ) {
        val radius = (1.4f + 2.2f * flake.size) * dp
        val speed = (28 + 34 * flake.size) * dp
        val fall = (flake.y * height + speed * time).mod(height + 2 * radius)
        val sway = sin(time * 1.2f + flake.x * 2 * PI.toFloat()) * 10 * dp
        val x = (flake.x * width + fall * slant * 0.8f + sway).mod(width)
        snowPaint.alpha = (90 + 100 * flake.size).toInt()
        canvas.drawCircle(x, fall - radius, radius, snowPaint)
    }

    /** Сколько нарисовать капель и снежинок. */
    private fun particleCount(scene: WeatherScene): Pair<Int, Int> {
        val extra = (scene.precipitation * PARTICLES_PER_MM).toInt().coerceIn(0, MAX_EXTRA)
        return when (scene.condition) {
            WeatherCondition.DRIZZLE -> 30 to 0
            WeatherCondition.RAIN, WeatherCondition.THUNDERSTORM -> 45 + extra to 0
            WeatherCondition.SNOW -> 0 to 45 + extra
            WeatherCondition.FREEZING_RAIN -> 25 to 20
            else -> 0 to 0
        }
    }

    private companion object {
        const val SEED = 42
        const val MAX_EXTRA = 55
        const val MAX_PARTICLES = 100
        const val PARTICLES_PER_MM = 12
        const val STRONG_WIND = 15f
    }
}
