package io.github.notoswind.veloweather.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.notoswind.veloweather.data.local.AppDatabase
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek

/** Добавление, чтение, изменение и удаление каждой сущности в настоящей базе SQLite. */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    private lateinit var database: AppDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun cityCrud() = runBlocking {
        val dao = database.cityDao()
        val city = orel.copy(id = dao.insert(orel))
        assertEquals(listOf(city), dao.observeAll().first())

        val renamed = city.copy(name = "Орёл, центр")
        dao.update(renamed)
        assertEquals(renamed, dao.getById(city.id))

        dao.delete(renamed)
        assertNull(dao.getById(city.id))
    }

    @Test
    fun sameCoordinatesAreRejected() {
        runBlocking { database.cityDao().insert(orel) }
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { database.cityDao().insert(orel.copy(name = "Другой")) }
        }
    }

    @Test
    fun weatherCrud() = runBlocking {
        val dao = database.weatherDao()
        val cityId = database.cityDao().insert(orel)
        val weather = rain(cityId).let { it.copy(id = dao.insert(it)) }
        assertEquals(
            listOf(weather), dao.observeBySource(cityId, WeatherSource.MANUAL).first()
        )

        val warmer = weather.copy(temperature = 9.5)
        dao.update(warmer)
        assertEquals(warmer, dao.getById(weather.id))

        dao.delete(warmer)
        assertNull(dao.getById(weather.id))
    }

    @Test
    fun deletingCityDeletesItsWeather() = runBlocking {
        val cityId = database.cityDao().insert(orel)
        database.weatherDao().insert(rain(cityId))

        database.cityDao().delete(orel.copy(id = cityId))

        val left = database.weatherDao().observeBySource(cityId, WeatherSource.MANUAL).first()
        assertTrue(left.isEmpty())
    }

    @Test
    fun newForecastReplacesOldOneAndKeepsJournal() = runBlocking {
        val dao = database.weatherDao()
        val cityId = database.cityDao().insert(orel)
        val measurement = rain(cityId).let { it.copy(id = dao.insert(it)) }
        val old = rain(cityId).copy(source = WeatherSource.HOURLY, temperature = 1.0)
        val new = old.copy(temperature = 2.0)

        dao.replaceForecast(cityId, listOf(old))
        dao.replaceForecast(cityId, listOf(new))

        assertEquals(listOf(2.0), dao.observeHourly(cityId).first().map { it.temperature })
        assertEquals(
            listOf(measurement), dao.observeBySource(cityId, WeatherSource.MANUAL).first()
        )
    }

    @Test
    fun transportCrud() = runBlocking {
        val dao = database.transportDao()
        val scooter = Transport(
            category = TransportCategory.PMD,
            model = "Самокат",
            description = "",
            conditions = RideConditions(0, 8, 0.5, snowAllowed = false),
        ).let { it.copy(id = dao.insert(it)) }
        assertEquals(listOf(scooter), dao.observeAll().first())

        val changed = scooter.copy(photoFileName = "photo.jpg")
        dao.update(changed)
        assertEquals(changed, dao.getById(scooter.id))

        dao.delete(changed)
        assertNull(dao.getById(scooter.id))
    }

    @Test
    fun workScheduleCrud() = runBlocking {
        val dao = database.workScheduleDao()
        val shift = WorkSchedule(
            userName = "Курьер",
            startMinutes = 540,
            endMinutes = 1080,
            workDays = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
        ).let { it.copy(id = dao.insert(it)) }
        assertEquals(listOf(shift), dao.observeAll().first())

        val changed = shift.copy(workDays = emptySet())
        dao.update(changed)
        assertEquals(changed, dao.getById(shift.id))

        dao.delete(changed)
        assertNull(dao.getById(shift.id))
    }

    private companion object {
        val orel = City(
            name = "Орёл", latitude = 52.97, longitude = 36.08, timeZone = "Europe/Moscow"
        )

        fun rain(cityId: Long) = Weather(
            cityId = cityId,
            source = WeatherSource.MANUAL,
            timestamp = 1_790_000_000,
            temperature = 8.0,
            feelsLike = 5.0,
            windSpeed = 6.0,
            windDirection = 270,
            precipitationType = PrecipitationType.RAIN,
            precipitation = 1.2,
            humidity = 90,
            pressure = 1005.0,
            icon = WeatherIcon.RAIN,
            condition = WeatherCondition.RAIN,
        )
    }
}
