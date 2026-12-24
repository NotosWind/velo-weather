package io.github.notoswind.veloweather.ui.forecast

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.ItemForecastDayBinding
import io.github.notoswind.veloweather.ui.common.APP_LOCALE
import io.github.notoswind.veloweather.ui.common.AdviceFormatter
import io.github.notoswind.veloweather.ui.common.HourRowAdapter
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.formatDecimal
import io.github.notoswind.veloweather.ui.common.label
import io.github.notoswind.veloweather.ui.common.show
import io.github.notoswind.veloweather.ui.common.toHourItem
import io.github.notoswind.veloweather.ui.scene.WeatherScene
import java.time.format.DateTimeFormatter

/** Страницы прогноза: одна страница — один день. */
class ForecastDayAdapter :
    ListAdapter<DayForecast, ForecastDayAdapter.DayViewHolder>(DayDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = DayViewHolder(
        ItemForecastDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) =
        holder.bind(getItem(position))

    class DayViewHolder(private val binding: ItemForecastDayBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val hoursAdapter = HourRowAdapter()

        init {
            binding.hours.adapter = hoursAdapter
        }

        fun bind(day: DayForecast) = with(binding) {
            val context = root.context
            val formatter = WeatherFormatter(context, day.windUnit)
            val adviceFormatter = AdviceFormatter(context, formatter)

            summary.dayTitle.text = day.date.format(TITLE_FORMAT).replaceFirstChar(Char::titlecase)
            summary.scene.scene = WeatherScene(
                condition = day.summary.condition,
                isDay = true,
                wind = day.windAlongScreen,
                precipitation = day.summary.maxPrecipitation.toFloat(),
            )
            summary.dayTemperature.text = adviceFormatter.temperatureRange(day.summary)
            summary.dayCondition.setText(day.summary.condition.label)
            summary.dayDetails.text = context.getString(
                R.string.day_details,
                formatter.wind(day.summary.maxWindSpeed),
                if (day.summary.totalPrecipitation > 0) {
                    context.getString(
                        R.string.day_precipitation, formatDecimal(day.summary.totalPrecipitation)
                    )
                } else {
                    context.getString(R.string.conditions_no_precipitation)
                },
            )

            advice.root.isVisible = day.advice != null
            day.advice?.let { advice.show(adviceFormatter.dayWindow(day.window), it, adviceFormatter) }
            hoursAdapter.submitList(
                day.hours.map { it.toHourItem(context, day.zone, day.window, formatter) }
            )
        }
    }

    private object DayDiff : DiffUtil.ItemCallback<DayForecast>() {
        override fun areItemsTheSame(oldItem: DayForecast, newItem: DayForecast) =
            oldItem.date == newItem.date

        override fun areContentsTheSame(oldItem: DayForecast, newItem: DayForecast) =
            oldItem == newItem
    }

    private companion object {
        val TITLE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", APP_LOCALE)
    }
}
