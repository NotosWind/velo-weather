package io.github.notoswind.veloweather.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.notoswind.veloweather.VeloWeatherApp
import io.github.notoswind.veloweather.data.repository.WeatherRepository
import io.github.notoswind.veloweather.domain.RideAdvisor
import io.github.notoswind.veloweather.domain.RideWindow
import io.github.notoswind.veloweather.domain.ShiftPlanner
import io.github.notoswind.veloweather.ui.common.AdviceFormatter
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.localTime
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Загружает свежий прогноз и показывает уведомление с советом на день. */
class MorningForecastWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    private val container = (context.applicationContext as VeloWeatherApp).container
    private val isPreview = inputData.getBoolean(KEY_IS_PREVIEW, false)

    override suspend fun doWork(): Result {
        val morning = container.settingsRepository.settings.value.morningForecast
        val isLate = !isPreview && minutesLate(morning.timeMinutes) > MAX_DELAY_MINUTES
        val result = if (isLate) Result.success() else showForecast(morning.workDaysOnly)
        // Повтор запустит сам WorkManager. В остальных случаях ставим показ на завтра.
        if (!isPreview && result != Result.retry()) container.morningForecastScheduler.update()
        return result
    }

    private suspend fun showForecast(workDaysOnly: Boolean): Result {
        val city = container.cityRepository.getSelectedCity() ?: return Result.success()
        // Без сети покажем последний сохранённый прогноз.
        container.weatherRepository.refresh(city)

        val zone = ZoneId.of(city.timeZone)
        val now = LocalDateTime.now(zone)
        val schedules = container.scheduleRepository.schedules.first()
        val today = ShiftPlanner.windowOn(now.toLocalDate(), schedules)
        if (!isPreview && workDaysOnly && today.kind != RideWindow.Kind.SHIFT) return Result.success()

        // Если сегодняшняя смена уже позади, образец покажет ближайшую следующую.
        val window = if (today.ranges.last().end > now) {
            today
        } else {
            ShiftPlanner.nextWindow(now, schedules, WeatherRepository.FORECAST_DAYS)
        }
        val hours = container.weatherRepository.observeHourly(city.id).first()
            .filter { window.contains(it.localTime(zone)) }
        val transports = container.transportRepository.transports.first()
        val advice = RideAdvisor.advise(hours, transports)
            ?: return if (isPreview) Result.failure() else Result.retry()

        val windUnit = container.settingsRepository.settings.value.windUnit
        val formatter = AdviceFormatter(
            applicationContext, WeatherFormatter(applicationContext, windUnit)
        )
        val lines = listOfNotNull(
            formatter.upcomingWindow(window, now.toLocalDate()),
            formatter.summary(advice.summary),
            formatter.replacement(advice),
        )
        MorningForecastNotifier(applicationContext).show(
            title = formatter.headline(advice),
            cityName = city.name,
            lines = lines,
        )
        return Result.success()
    }

    /** На сколько минут показ опоздал. Телефон мог быть выключен утром. */
    private fun minutesLate(timeMinutes: Int): Int {
        val now = LocalTime.now().toSecondOfDay() / SECONDS_IN_MINUTE
        return (now - timeMinutes).mod(MINUTES_IN_DAY)
    }

    companion object {
        const val KEY_IS_PREVIEW = "is_preview"

        /** Прогноз «на утро» через четыре часа уже не нужен. */
        private const val MAX_DELAY_MINUTES = 4 * 60
        private const val SECONDS_IN_MINUTE = 60
        private const val MINUTES_IN_DAY = 24 * 60
    }
}
