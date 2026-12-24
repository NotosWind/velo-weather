package io.github.notoswind.veloweather.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Город, для которого загружается погода. */
@Entity(
    tableName = "cities",
    indices = [Index("latitude", "longitude", unique = true)],
)
data class City(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Идентификатор IANA, например Europe/Moscow. */
    val timeZone: String,
)
