package io.github.notoswind.veloweather.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.notoswind.veloweather.data.settings.SettingsRepository
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Ставит ежедневный показ утреннего прогноза.
 *
 * WorkManager хранит расписание сам, поэтому оно переживает перезагрузку телефона.
 */
class MorningForecastScheduler(
    private val context: Context,
    private val settings: SettingsRepository,
) {
    private val workManager get() = WorkManager.getInstance(context)

    /** Приводит расписание в соответствие с настройками. Можно вызывать сколько угодно раз. */
    fun update() {
        val morning = settings.settings.value.morningForecast
        if (!morning.enabled) {
            workManager.cancelUniqueWork(DAILY_WORK)
            return
        }
        val nextRun = nextRunAfter(ZonedDateTime.now(), morning.timeMinutes)
        val request = PeriodicWorkRequestBuilder<MorningForecastWorker>(Duration.ofDays(1))
            // Точное время задаём перед каждым показом, иначе он сползал бы день ото дня.
            .setNextScheduleTimeOverride(nextRun.toInstant().toEpochMilli())
            .setBackoffCriteria(BackoffPolicy.LINEAR, RETRY_DELAY)
            .build()
        workManager.enqueueUniquePeriodicWork(
            DAILY_WORK, ExistingPeriodicWorkPolicy.UPDATE, request
        )
    }

    /** Показывает уведомление сразу, чтобы курьер увидел, как оно выглядит. */
    fun showNow() {
        val request = OneTimeWorkRequestBuilder<MorningForecastWorker>()
            .setInputData(workDataOf(MorningForecastWorker.KEY_IS_PREVIEW to true))
            .build()
        workManager.enqueueUniqueWork(PREVIEW_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        private const val DAILY_WORK = "morning_forecast"
        private const val PREVIEW_WORK = "morning_forecast_preview"
        private val RETRY_DELAY: Duration = Duration.ofMinutes(10)

        /** Ближайший момент после [now], когда часы покажут [timeMinutes] минут от полуночи. */
        internal fun nextRunAfter(now: ZonedDateTime, timeMinutes: Int): ZonedDateTime {
            val time = LocalTime.of(timeMinutes / 60, timeMinutes % 60)
            val today = now.toLocalDate().atTime(time).atZone(now.zone)
            return if (today > now) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        }
    }
}
