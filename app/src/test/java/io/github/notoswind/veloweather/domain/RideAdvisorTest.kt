package io.github.notoswind.veloweather.domain

import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RideAdvisorTest {

    private val bicycle = transport(TransportCategory.BICYCLE, RideConditions(-10, 10, 2.5, true))
    private val eBike = transport(TransportCategory.E_BIKE, RideConditions(-10, 12, 1.5, false))
    private val scooter = transport(TransportCategory.PMD, RideConditions(0, 8, 0.0, false))
    private val garage = listOf(scooter, eBike, bicycle)

    @Test
    fun `no advice without forecast`() {
        assertNull(RideAdvisor.advise(emptyList(), garage))
    }

    @Test
    fun `any transport is good on a calm dry day`() {
        val advice = advise(hour(temperature = 18.0, wind = 3.0))
        assertTrue(advice.options.all { it.verdict == RideVerdict.GOOD && it.reasons.isEmpty() })
    }

    @Test
    fun `rain rules out the scooter and suggests a bike instead`() {
        val advice = advise(hour(temperature = 12.0, wind = 3.0, rain = 0.8))
        assertEquals(RideVerdict.GOOD, advice.options.first().verdict)
        assertEquals(scooter, advice.options.last().transport)
        assertEquals(RideVerdict.BAD, advice.options.last().verdict)
        assertEquals(listOf(RideReason.PRECIPITATION), advice.options.last().reasons)
    }

    @Test
    fun `snow leaves only transport that allows it`() {
        val advice = advise(
            hour(temperature = -4.0, wind = 3.0, snow = 0.5, condition = WeatherCondition.SNOW)
        )
        assertEquals(bicycle, advice.options.first().transport)
        assertEquals(RideVerdict.GOOD, advice.options.first().verdict)
        assertEquals(RideVerdict.BAD, advice.verdictOf(eBike))
        assertEquals(RideVerdict.BAD, advice.verdictOf(scooter))
    }

    @Test
    fun `wind close to the limit is a warning and above it is a stop`() {
        assertEquals(RideVerdict.GOOD, advise(hour(wind = 8.0)).verdictOf(bicycle))
        assertEquals(RideVerdict.CAUTION, advise(hour(wind = 9.0)).verdictOf(bicycle))
        assertEquals(RideVerdict.CAUTION, advise(hour(wind = 10.0)).verdictOf(bicycle))
        assertEquals(RideVerdict.BAD, advise(hour(wind = 10.1)).verdictOf(bicycle))
    }

    @Test
    fun `strong gusts are a warning even when average wind is fine`() {
        val advice = advise(hour(wind = 5.0, gusts = 14.0))
        val option = advice.options.first { it.transport == bicycle }
        assertEquals(RideVerdict.CAUTION, option.verdict)
        assertEquals(listOf(RideReason.GUSTS), option.reasons)
    }

    @Test
    fun `rain at zero degrees means ice`() {
        val advice = advise(hour(temperature = 0.2, wind = 2.0, rain = 0.1))
        assertTrue(advice.summary.hasIceRisk)
        assertEquals(RideVerdict.CAUTION, advice.verdictOf(bicycle))
        assertTrue(RideReason.ICE in advice.options.first { it.transport == scooter }.reasons)
    }

    @Test
    fun `the worst hour decides`() {
        val advice = advise(hour(wind = 2.0), hour(wind = 2.0), hour(wind = 15.0))
        assertTrue(advice.options.all { it.verdict == RideVerdict.BAD })
    }

    @Test
    fun `lasting bad weather describes the whole period`() {
        val clear = List(8) { hour() }
        val shortRain = List(2) { hour(rain = 1.0, condition = WeatherCondition.RAIN) }
        val longRain = List(3) { hour(rain = 1.0, condition = WeatherCondition.RAIN) }
        assertEquals(WeatherCondition.CLEAR, RideAdvisor.summarize(clear + shortRain)?.condition)
        assertEquals(WeatherCondition.RAIN, RideAdvisor.summarize(clear + longRain)?.condition)
    }

    private fun advise(vararg hours: Weather) =
        checkNotNull(RideAdvisor.advise(hours.toList(), garage))

    private fun RideAdvice.verdictOf(transport: Transport) =
        options.first { it.transport == transport }.verdict

    private fun transport(category: TransportCategory, conditions: RideConditions) =
        Transport(category = category, model = category.name, description = "", conditions = conditions)

    private fun hour(
        temperature: Double = 15.0,
        wind: Double = 2.0,
        gusts: Double? = null,
        rain: Double = 0.0,
        snow: Double = 0.0,
        condition: WeatherCondition = WeatherCondition.CLEAR,
    ) = Weather(
        cityId = 1,
        source = WeatherSource.HOURLY,
        timestamp = 0,
        temperature = temperature,
        feelsLike = temperature,
        windSpeed = wind,
        windGusts = gusts,
        windDirection = 0,
        precipitationType = when {
            rain > 0 -> PrecipitationType.RAIN
            snow > 0 -> PrecipitationType.SNOW
            else -> PrecipitationType.NONE
        },
        precipitation = rain + snow,
        humidity = 50,
        pressure = 1000.0,
        icon = WeatherIcon.CLEAR_DAY,
        condition = condition,
    )
}
