package io.github.notoswind.veloweather.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.notoswind.veloweather.data.local.entity.City
import kotlinx.coroutines.flow.Flow

@Dao
interface CityDao {

    @Query("SELECT * FROM cities ORDER BY name")
    fun observeAll(): Flow<List<City>>

    @Query("SELECT * FROM cities WHERE id = :id")
    fun observeById(id: Long): Flow<City?>

    @Query("SELECT * FROM cities WHERE id = :id")
    suspend fun getById(id: Long): City?

    @Query("SELECT * FROM cities ORDER BY name LIMIT 1")
    suspend fun getFirst(): City?

    @Query("SELECT * FROM cities WHERE latitude = :latitude AND longitude = :longitude")
    suspend fun getByCoordinates(latitude: Double, longitude: Double): City?

    @Insert
    suspend fun insert(city: City): Long

    @Update
    suspend fun update(city: City)

    @Delete
    suspend fun delete(city: City)
}
