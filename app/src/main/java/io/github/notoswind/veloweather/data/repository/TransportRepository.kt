package io.github.notoswind.veloweather.data.repository

import android.content.Context
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.dao.TransportDao
import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import io.github.notoswind.veloweather.domain.TransportCategory
import kotlinx.coroutines.flow.Flow

/** Гараж курьера. */
class TransportRepository(
    private val context: Context,
    private val transportDao: TransportDao,
    private val settings: SettingsRepository,
) {
    val transports: Flow<List<Transport>> = transportDao.observeAll()

    suspend fun getById(id: Long): Transport? = transportDao.getById(id)

    suspend fun save(transport: Transport) {
        if (transport.id == 0L) transportDao.insert(transport) else transportDao.update(transport)
    }

    suspend fun delete(transport: Transport) = transportDao.delete(transport)

    /** При первом запуске кладёт в гараж по одному примеру каждой категории. */
    suspend fun addDefaultsOnce() {
        if (settings.defaultTransportAdded) return
        transportDao.insertAll(
            TransportCategory.entries.map { category ->
                Transport(
                    category = category,
                    model = context.getString(category.defaultModel()),
                    description = context.getString(category.defaultDescription()),
                    conditions = defaultConditions(category),
                )
            }
        )
        settings.defaultTransportAdded = true
    }

    private fun TransportCategory.defaultModel() = when (this) {
        TransportCategory.BICYCLE -> R.string.default_bicycle_model
        TransportCategory.E_BIKE -> R.string.default_ebike_model
        TransportCategory.PMD -> R.string.default_pmd_model
    }

    private fun TransportCategory.defaultDescription() = when (this) {
        TransportCategory.BICYCLE -> R.string.default_bicycle_description
        TransportCategory.E_BIKE -> R.string.default_ebike_description
        TransportCategory.PMD -> R.string.default_pmd_description
    }

    companion object {
        /** Осторожные значения по умолчанию, которые курьер может поменять под себя. */
        fun defaultConditions(category: TransportCategory): RideConditions = when (category) {
            TransportCategory.BICYCLE -> RideConditions(
                minTemperature = -10, maxWindSpeed = 10, maxPrecipitation = 2.5, snowAllowed = true,
            )
            TransportCategory.E_BIKE -> RideConditions(
                minTemperature = -10, maxWindSpeed = 12, maxPrecipitation = 1.5, snowAllowed = false,
            )
            TransportCategory.PMD -> RideConditions(
                minTemperature = 0, maxWindSpeed = 8, maxPrecipitation = 0.0, snowAllowed = false,
            )
        }
    }
}
