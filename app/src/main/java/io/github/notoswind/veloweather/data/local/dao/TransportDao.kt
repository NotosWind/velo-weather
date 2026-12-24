package io.github.notoswind.veloweather.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.notoswind.veloweather.data.local.entity.Transport
import kotlinx.coroutines.flow.Flow

@Dao
interface TransportDao {

    @Query("SELECT * FROM transports ORDER BY category, model")
    fun observeAll(): Flow<List<Transport>>

    @Query("SELECT * FROM transports WHERE id = :id")
    suspend fun getById(id: Long): Transport?

    @Insert
    suspend fun insert(transport: Transport): Long

    @Insert
    suspend fun insertAll(transports: List<Transport>)

    @Update
    suspend fun update(transport: Transport)

    @Delete
    suspend fun delete(transport: Transport)
}
