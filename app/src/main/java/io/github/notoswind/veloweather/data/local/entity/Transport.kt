package io.github.notoswind.veloweather.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.notoswind.veloweather.domain.TransportCategory

/** Погодные условия, при которых транспорт рекомендуется. */
data class RideConditions(
    /** Самая низкая допустимая температура, °C */
    val minTemperature: Int,
    /** Самый сильный допустимый ветер, м/с */
    val maxWindSpeed: Int,
    /** Самые сильные допустимые осадки, мм/ч */
    val maxPrecipitation: Double,
    /** Можно ли ехать по снегу */
    val snowAllowed: Boolean,
)

/** Транспорт из гаража курьера. */
@Entity(tableName = "transports")
data class Transport(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: TransportCategory,
    val model: String,
    val description: String,
    /** Имя файла с фотографией во внутренней памяти приложения. */
    val photoFileName: String? = null,
    @Embedded val conditions: RideConditions,
)
