package io.github.notoswind.veloweather.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WindDirectionTest {

    @Test
    fun `degrees are rounded to the nearest of eight directions`() {
        assertEquals(WindDirection.NORTH, WindDirection.fromDegrees(0))
        assertEquals(WindDirection.NORTH, WindDirection.fromDegrees(22))
        assertEquals(WindDirection.NORTH_EAST, WindDirection.fromDegrees(23))
        assertEquals(WindDirection.SOUTH, WindDirection.fromDegrees(181))
    }

    @Test
    fun `direction just before full circle is north`() {
        assertEquals(WindDirection.NORTH, WindDirection.fromDegrees(350))
        assertEquals(WindDirection.NORTH, WindDirection.fromDegrees(360))
    }
}
