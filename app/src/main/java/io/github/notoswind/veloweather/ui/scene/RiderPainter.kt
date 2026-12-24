package io.github.notoswind.veloweather.ui.scene

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.domain.WeatherCondition
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Рисует дорогу и курьера с коробом за спиной.
 *
 * Фигура построена в своих единицах: 1 — радиус велосипедного колеса, начало координат —
 * на дороге под центром транспорта, ось Y направлена вниз.
 */
internal class RiderPainter(private val dp: Float) {

    private val roadPaint = Paint()
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = 150
        strokeWidth = 2 * dp
        strokeCap = Paint.Cap.ROUND
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val beam = Path().apply {
        moveTo(0f, 0f)
        lineTo(4.2f, -0.2f)
        lineTo(4.2f, 1.7f)
        close()
    }

    fun draw(canvas: Canvas, width: Float, height: Float, time: Float, scene: WeatherScene) {
        val rider = scene.rider ?: return
        val roadTop = height - ROAD_HEIGHT * dp
        val travel = if (rider.isMoving) time * SPEED * dp else 0f
        drawRoad(canvas, width, height, roadTop, travel, scene.condition == WeatherCondition.SNOW)

        val unit = WHEEL_RADIUS * dp
        canvas.withTranslation(width * RIDER_POSITION, roadTop + 6 * dp) {
            scale(unit, unit)
            // Колесо катится без проскальзывания: угол равен пути, делённому на радиус.
            val distance = travel / unit
            if (rider.category == TransportCategory.PMD) {
                drawScooter(this, distance, scene.isDay)
            } else {
                drawBicycle(
                    this, distance, scene.isDay, hasBattery = rider.category == TransportCategory.E_BIKE
                )
            }
        }
    }

    private fun drawRoad(
        canvas: Canvas, width: Float, height: Float, top: Float, travel: Float, isSnowy: Boolean,
    ) {
        roadPaint.color = if (isSnowy) 0x66FFFFFF else 0x59000000
        canvas.drawRect(0f, top, width, height, roadPaint)
        val step = 44 * dp
        var x = -travel.mod(step)
        while (x < width) {
            canvas.drawLine(x, height - 9 * dp, x + 20 * dp, height - 9 * dp, dashPaint)
            x += step
        }
    }

    private fun drawBicycle(canvas: Canvas, distance: Float, isDay: Boolean, hasBattery: Boolean) {
        val rear = PointF(-1.35f, -1f)
        val front = PointF(1.35f, -1f)
        val crank = PointF(-0.1f, -0.95f)
        val seat = PointF(-0.5f, -2.15f)
        val head = PointF(0.95f, -2.1f)
        val handlebar = PointF(1.05f, -2.65f)

        if (!isDay) drawBeam(canvas, handlebar.x + 0.1f, -2.2f)
        drawWheel(canvas, rear, 0.95f, distance)
        drawWheel(canvas, front, 0.95f, distance)

        // Педали крутятся медленнее колёс.
        val pedalAngle = distance * 0.4f
        val nearPedal = offset(crank, 0.42f, pedalAngle)
        val farPedal = offset(crank, 0.42f, pedalAngle + PI.toFloat())
        val hip = PointF(-0.55f, -2.5f)
        drawLeg(canvas, hip, farPedal, CLOTHES_SHADE)

        line.color = FRAME
        line.strokeWidth = 0.15f
        drawPolyline(canvas, rear, crank, seat, rear)
        drawPolyline(canvas, seat, head, crank)
        drawPolyline(canvas, front, head, handlebar)
        if (hasBattery) {
            line.color = LIME
            line.strokeWidth = 0.34f
            canvas.drawLine(0.12f, -1.2f, 0.62f, -1.75f, line)
        }

        drawLeg(canvas, hip, nearPedal, CLOTHES)
        val sway = 0.03f * sin(pedalAngle * 2)
        drawUpperBody(
            canvas, hip,
            shoulder = PointF(0.1f, -3.75f + sway),
            hands = handlebar,
            backpackAngle = 18f,
        )
    }

    private fun drawScooter(canvas: Canvas, distance: Float, isDay: Boolean) {
        val wheel = 0.45f
        val rear = PointF(-1.15f, -wheel)
        val front = PointF(1.15f, -wheel)
        val handlebar = PointF(0.85f, -2.75f)

        if (!isDay) drawBeam(canvas, 0.95f, -2.3f)
        drawWheel(canvas, rear, wheel - 0.05f, distance / wheel)
        drawWheel(canvas, front, wheel - 0.05f, distance / wheel)

        line.color = FRAME
        line.strokeWidth = 0.2f
        drawPolyline(canvas, rear, PointF(-0.8f, -0.62f), PointF(0.9f, -0.62f))
        line.strokeWidth = 0.15f
        drawPolyline(canvas, front, handlebar, PointF(handlebar.x - 0.25f, handlebar.y - 0.05f))

        val sway = 0.03f * sin(distance * 0.8f)
        val hip = PointF(-0.3f, -2.55f + sway)
        drawLeg(canvas, hip, PointF(0.25f, -0.75f), CLOTHES_SHADE)
        drawLeg(canvas, hip, PointF(-0.4f, -0.75f), CLOTHES)
        drawUpperBody(
            canvas, hip,
            shoulder = PointF(-0.1f, -3.9f + sway),
            hands = handlebar,
            backpackAngle = 6f,
        )
    }

    private fun drawWheel(canvas: Canvas, center: PointF, radius: Float, angle: Float) {
        line.color = FRAME
        line.strokeWidth = 0.14f
        canvas.drawCircle(center.x, center.y, radius, line)
        line.strokeWidth = 0.05f
        repeat(SPOKES) { spoke ->
            val end = offset(center, radius, angle + spoke * 2 * PI.toFloat() / SPOKES)
            canvas.drawLine(center.x, center.y, end.x, end.y, line)
        }
    }

    private fun drawLeg(canvas: Canvas, hip: PointF, foot: PointF, color: Int) {
        line.color = color
        line.strokeWidth = 0.32f
        drawPolyline(canvas, hip, joint(hip, foot, THIGH, SHIN), foot)
        line.color = SHOE
        canvas.drawLine(foot.x - 0.08f, foot.y, foot.x + 0.28f, foot.y, line)
    }

    private fun drawUpperBody(
        canvas: Canvas, hip: PointF, shoulder: PointF, hands: PointF, backpackAngle: Float,
    ) {
        // Короб
        canvas.withTranslation(shoulder.x - 0.72f, shoulder.y + 0.35f) {
            withRotation(backpackAngle) {
                fill.color = LIME
                drawRoundRect(-0.62f, -0.68f, 0.52f, 0.62f, 0.14f, 0.14f, fill)
                fill.color = LIME_SHADE
                drawRect(-0.62f, -0.12f, 0.52f, 0.02f, fill)
            }
        }
        line.color = JACKET
        line.strokeWidth = 0.55f
        canvas.drawLine(hip.x, hip.y, shoulder.x, shoulder.y + 0.1f, line)
        line.strokeWidth = 0.24f
        val elbow = PointF((shoulder.x + hands.x) / 2 - 0.02f, (shoulder.y + hands.y) / 2 + 0.28f)
        drawPolyline(canvas, PointF(shoulder.x, shoulder.y + 0.1f), elbow, hands)

        val headX = shoulder.x + 0.25f
        val headY = shoulder.y - 0.6f
        fill.color = SKIN
        canvas.drawCircle(headX, headY, 0.36f, fill)
        fill.color = LIME
        canvas.drawArc(
            headX - 0.44f, headY - 0.5f, headX + 0.44f, headY + 0.38f, 180f, 180f, true, fill
        )
    }

    private fun drawBeam(canvas: Canvas, x: Float, y: Float) {
        fill.color = BEAM
        canvas.withTranslation(x, y) { drawPath(beam, fill) }
    }

    private fun drawPolyline(canvas: Canvas, vararg points: PointF) {
        for (i in 1 until points.size) {
            canvas.drawLine(points[i - 1].x, points[i - 1].y, points[i].x, points[i].y, line)
        }
    }

    private fun offset(from: PointF, distance: Float, angle: Float) =
        PointF(from.x + distance * cos(angle), from.y + distance * sin(angle))

    /** Колено: вершина треугольника со сторонами [upper] и [lower], согнутая вперёд. */
    private fun joint(hip: PointF, foot: PointF, upper: Float, lower: Float): PointF {
        val dx = foot.x - hip.x
        val dy = foot.y - hip.y
        val distance = hypot(dx, dy).coerceIn(0.1f, upper + lower - 0.01f)
        val cosine = (upper * upper + distance * distance - lower * lower) / (2 * upper * distance)
        val angle = atan2(dy, dx) - acos(cosine.coerceIn(-1f, 1f))
        return offset(hip, upper, angle)
    }

    private companion object {
        const val WHEEL_RADIUS = 15f
        const val ROAD_HEIGHT = 24f
        const val RIDER_POSITION = 0.72f

        /** Скорость дороги, dp в секунду. */
        const val SPEED = 80f
        const val SPOKES = 6
        const val THIGH = 1.0f
        const val SHIN = 1.05f

        const val FRAME = 0xFFF2F6F5.toInt()
        const val LIME = 0xFFDDF266.toInt()
        const val LIME_SHADE = 0xFFA9C41F.toInt()
        const val JACKET = 0xFFFF8A4C.toInt()
        const val CLOTHES = 0xFFD5DEE0.toInt()
        const val CLOTHES_SHADE = 0xFF9FB0B5.toInt()
        const val SHOE = 0xFFFFFFFF.toInt()
        const val SKIN = 0xFFF0C6A4.toInt()
        const val BEAM = 0x33FFF3B0
    }
}
