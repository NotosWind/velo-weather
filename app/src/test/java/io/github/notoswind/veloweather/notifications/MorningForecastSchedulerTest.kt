package io.github.notoswind.veloweather.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class MorningForecastSchedulerTest {

    private val now = ZonedDateTime.of(2026, 12, 31, 7, 0, 0, 0, ZoneId.of("Europe/Moscow"))

    @Test
    fun `later today`() {
        assertEquals(now.withHour(8).withMinute(30), nextRun(8 * 60 + 30))
    }

    @Test
    fun `time that has just come moves to tomorrow`() {
        assertEquals(now.plusDays(1), nextRun(7 * 60))
    }

    @Test
    fun `earlier time moves to tomorrow`() {
        assertEquals(now.plusDays(1).withHour(6), nextRun(6 * 60))
    }

    private fun nextRun(minutes: Int) = MorningForecastScheduler.nextRunAfter(now, minutes)
}
