package io.github.notoswind.veloweather.ui.forecast

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayoutMediator
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentForecastBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Прогноз на 5 дней: вкладка на каждый день, дни листаются жестом. */
class ForecastFragment : Fragment(R.layout.fragment_forecast) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentForecastBinding.bind(view)
        val today = LocalDate.now()
        val days = List(FORECAST_DAYS) { today.plusDays(it.toLong()) }
        val tabFormat = DateTimeFormatter.ofPattern("EE\nd")

        binding.dayPager.adapter = ForecastDayAdapter(days)
        TabLayoutMediator(binding.dayTabs, binding.dayPager) { tab, position ->
            tab.text = days[position].format(tabFormat)
        }.attach()
    }

    private companion object {
        const val FORECAST_DAYS = 5
    }
}
