package io.github.notoswind.veloweather.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {

    @Query("SELECT * FROM weather WHERE cityId = :cityId AND source = :source ORDER BY timestamp DESC")
    fun observeBySource(cityId: Long, source: WeatherSource): Flow<List<Weather>>

    @Query("SELECT * FROM weather WHERE id = :id")
    suspend fun getById(id: Long): Weather?

    @Insert
    suspend fun insert(weather: Weather): Long

    @Update
    suspend fun update(weather: Weather)

    @Delete
    suspend fun delete(weather: Weather)
}
