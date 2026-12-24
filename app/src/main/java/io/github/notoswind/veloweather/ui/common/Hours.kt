package io.github.notoswind.veloweather.ui.common

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.databinding.ItemHourBinding
import io.github.notoswind.veloweather.databinding.ItemHourRowBinding
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.RideWindow
import io.github.notoswind.veloweather.domain.WindDirection
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Час прогноза, готовый к показу. */
data class HourItem(
    val timestamp: Long,
    val time: String,
    @DrawableRes val icon: Int,
    val temperature: String,
    val precipitation: String,
    val wind: String,
    /** Поворот стрелки: она показывает, куда дует ветер. */
    val windRotation: Float,
    val isInShift: Boolean,
    /** Полное описание часа для программ чтения с экрана. */
    val description: String,
)

fun Weather.localTime(zone: ZoneId): LocalDateTime =
    Instant.ofEpochSecond(timestamp).atZone(zone).toLocalDateTime()

/** Стрелка направлена по ветру, а в базе хранится сторона, откуда он дует. */
val Weather.windArrowRotation: Float get() = (windDirection + 180) % 360f

private val hourFormat = DateTimeFormatter.ofPattern("HH:mm", APP_LOCALE)

fun Weather.toHourItem(
    context: Context,
    zone: ZoneId,
    window: RideWindow?,
    formatter: WeatherFormatter,
): HourItem {
    val hour = localTime(zone)
    val time = hour.format(hourFormat)
    val temperatureText = formatTemperature(temperature)
    val windText = formatter.wind(windSpeed)
    val precipitationText = when {
        precipitationType != PrecipitationType.NONE ->
            context.getString(R.string.format_millimeters, formatDecimal(precipitation))
        (precipitationProbability ?: 0) > 0 ->
            context.getString(R.string.format_percent, precipitationProbability)
        else -> context.getString(R.string.value_unknown)
    }
    return HourItem(
        timestamp = timestamp,
        time = time,
        icon = icon.drawable,
        temperature = temperatureText,
        precipitation = precipitationText,
        wind = windText,
        windRotation = windArrowRotation,
        isInShift = window?.kind == RideWindow.Kind.SHIFT && window.contains(hour),
        description = context.getString(
            R.string.hour_description,
            time,
            context.getString(condition.label),
            temperatureText,
            context.getString(WindDirection.fromDegrees(windDirection).label).lowercase(APP_LOCALE),
            windText,
            formatter.precipitation(precipitationType, precipitation).lowercase(APP_LOCALE),
        ),
    )
}

/** Горизонтальная лента ближайших часов. */
class HourStripAdapter : ListAdapter<HourItem, HourStripAdapter.HourViewHolder>(HourDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = HourViewHolder(
        ItemHourBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: HourViewHolder, position: Int) = with(holder.binding) {
        val item = getItem(position)
        root.isActivated = item.isInShift
        root.contentDescription = item.description
        time.text = item.time
        icon.setImageResource(item.icon)
        temperature.text = item.temperature
        precipitation.text = item.precipitation
        windArrow.rotation = item.windRotation
        wind.text = item.wind
    }

    class HourViewHolder(val binding: ItemHourBinding) : RecyclerView.ViewHolder(binding.root)
}

/** Почасовой список на странице дня. */
class HourRowAdapter : ListAdapter<HourItem, HourRowAdapter.HourViewHolder>(HourDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = HourViewHolder(
        ItemHourRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: HourViewHolder, position: Int) = with(holder.binding) {
        val item = getItem(position)
        root.isActivated = item.isInShift
        root.contentDescription = item.description
        time.text = item.time
        icon.setImageResource(item.icon)
        temperature.text = item.temperature
        precipitation.text = item.precipitation
        windArrow.rotation = item.windRotation
        wind.text = item.wind
    }

    class HourViewHolder(val binding: ItemHourRowBinding) : RecyclerView.ViewHolder(binding.root)
}

private object HourDiff : DiffUtil.ItemCallback<HourItem>() {
    override fun areItemsTheSame(oldItem: HourItem, newItem: HourItem) =
        oldItem.timestamp == newItem.timestamp

    override fun areContentsTheSame(oldItem: HourItem, newItem: HourItem) = oldItem == newItem
}
