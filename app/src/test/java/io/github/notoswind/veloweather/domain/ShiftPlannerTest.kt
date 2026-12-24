package io.github.notoswind.veloweather.domain

import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class ShiftPlannerTest {

    /** Четверг */
    private val thursday = LocalDate.of(2026, 12, 24)
    private val dayShift = schedule(9, 18, DayOfWeek.THURSDAY)
    private val nightShift = schedule(22, 6, DayOfWeek.THURSDAY)

    @Test
    fun `night shift ends on the next day`() {
        val shift = ShiftPlanner.shiftsOn(thursday, listOf(nightShift)).single()
        assertEquals(thursday.atTime(22, 0), shift.start)
        assertEquals(thursday.plusDays(1).atTime(6, 0), shift.end)
    }

    @Test
    fun `day without shifts uses daytime hours`() {
        val window = ShiftPlanner.windowOn(thursday.plusDays(1), listOf(dayShift))
        assertEquals(RideWindow.Kind.DAYTIME, window.kind)
        assertTrue(window.contains(thursday.plusDays(1).atTime(12, 0)))
        assertFalse(window.contains(thursday.plusDays(1).atTime(23, 0)))
    }

    @Test
    fun `current shift excludes past hours`() {
        val window = nextWindow(thursday.atTime(14, 30), dayShift)
        assertEquals(RideWindow.Kind.SHIFT, window.kind)
        assertFalse(window.contains(thursday.atTime(13, 0)))
        assertTrue(window.contains(thursday.atTime(14, 0)))
        assertTrue(window.contains(thursday.atTime(17, 0)))
        assertFalse(window.contains(thursday.atTime(18, 0)))
    }

    @Test
    fun `after midnight the night shift from yesterday is still current`() {
        val now = thursday.plusDays(1).atTime(2, 0)
        assertEquals(now, nextWindow(now, nightShift).start)
    }

    @Test
    fun `finished shift gives way to the next one`() {
        val friday = schedule(10, 15, DayOfWeek.FRIDAY)
        val window = nextWindow(thursday.atTime(20, 0), dayShift, friday)
        assertEquals(thursday.plusDays(1).atTime(10, 0), window.start)
    }

    @Test
    fun `without upcoming shifts the next twelve hours are used`() {
        val window = nextWindow(thursday.atTime(20, 15), dayShift)
        assertEquals(RideWindow.Kind.NEXT_HOURS, window.kind)
        assertTrue(window.contains(thursday.plusDays(1).atTime(7, 0)))
        assertFalse(window.contains(thursday.plusDays(1).atTime(8, 0)))
    }

    private fun nextWindow(now: LocalDateTime, vararg schedules: WorkSchedule) =
        ShiftPlanner.nextWindow(now, schedules.toList(), daysAhead = 5)

    private fun schedule(startHour: Int, endHour: Int, vararg days: DayOfWeek) =
        WorkSchedule(1, "Курьер", startHour * 60, endHour * 60, days.toSet())
}
