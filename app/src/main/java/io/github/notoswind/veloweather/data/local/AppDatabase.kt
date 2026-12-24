package io.github.notoswind.veloweather.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.notoswind.veloweather.data.local.dao.CityDao
import io.github.notoswind.veloweather.data.local.dao.TransportDao
import io.github.notoswind.veloweather.data.local.dao.WeatherDao
import io.github.notoswind.veloweather.data.local.dao.WorkScheduleDao
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule

@Database(
    entities = [City::class, Weather::class, Transport::class, WorkSchedule::class],
    version = 1,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cityDao(): CityDao
    abstract fun weatherDao(): WeatherDao
    abstract fun transportDao(): TransportDao
    abstract fun workScheduleDao(): WorkScheduleDao

    companion object {
        private const val FILE_NAME = "veloweather.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, FILE_NAME).build()
    }
}
