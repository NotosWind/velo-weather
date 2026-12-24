package io.github.notoswind.veloweather.domain

import kotlin.math.roundToInt

/** Восемь румбов. Направление показывает, откуда дует ветер. */
enum class WindDirection(val degrees: Int) {
    NORTH(0),
    NORTH_EAST(45),
    EAST(90),
    SOUTH_EAST(135),
    SOUTH(180),
    SOUTH_WEST(225),
    WEST(270),
    NORTH_WEST(315);

    companion object {
        fun fromDegrees(degrees: Int): WindDirection {
            val index = (degrees / 45.0).roundToInt().mod(entries.size)
            return entries[index]
        }
    }
}
