package io.github.notoswind.veloweather.domain

/** Единицы скорости ветра. В базе скорость всегда хранится в м/с. */
enum class WindUnit(private val factor: Double) {
    METERS_PER_SECOND(1.0),
    KILOMETERS_PER_HOUR(3.6);

    fun fromMetersPerSecond(value: Double): Double = value * factor
}

private const val HPA_TO_MMHG = 0.750062

/** Давление хранится в гектопаскалях, а показывается в привычных мм рт. ст. */
fun hectopascalsToMmHg(value: Double): Double = value * HPA_TO_MMHG

fun mmHgToHectopascals(value: Double): Double = value / HPA_TO_MMHG
