package io.github.notoswind.veloweather.ui.forecast

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.github.notoswind.veloweather.databinding.ItemForecastDayBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Страницы прогноза: одна страница — один день. */
class ForecastDayAdapter(
    private val days: List<LocalDate>,
) : RecyclerView.Adapter<ForecastDayAdapter.DayViewHolder>() {

    private val titleFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM")

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = DayViewHolder(
        ItemForecastDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.binding.dayTitle.text =
            days[position].format(titleFormat).replaceFirstChar(Char::titlecase)
    }

    override fun getItemCount() = days.size

    class DayViewHolder(val binding: ItemForecastDayBinding) : RecyclerView.ViewHolder(binding.root)
}
