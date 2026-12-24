package io.github.notoswind.veloweather.ui.forecast

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayoutMediator
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentForecastBinding
import io.github.notoswind.veloweather.databinding.ViewDayTabBinding
import io.github.notoswind.veloweather.domain.WeatherIcon
import io.github.notoswind.veloweather.ui.common.APP_LOCALE
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.drawable
import io.github.notoswind.veloweather.ui.common.formatTemperature
import io.github.notoswind.veloweather.ui.common.hide
import io.github.notoswind.veloweather.ui.common.openScreen
import io.github.notoswind.veloweather.ui.common.shortName
import io.github.notoswind.veloweather.ui.common.showError
import io.github.notoswind.veloweather.ui.common.showLoading
import io.github.notoswind.veloweather.ui.common.showMessage
import java.time.format.DateTimeFormatter

/** Прогноз на 5 дней: вкладка на каждый день, дни листаются жестом. */
class ForecastFragment : Fragment(R.layout.fragment_forecast) {

    private val viewModel by appViewModels {
        ForecastViewModel(
            it.cityRepository,
            it.weatherRepository,
            it.transportRepository,
            it.scheduleRepository,
            it.settingsRepository,
        )
    }
    private val dateFormat = DateTimeFormatter.ofPattern("d MMMM", APP_LOCALE)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentForecastBinding.bind(view)
        val adapter = ForecastDayAdapter()
        binding.dayPager.adapter = adapter
        binding.dayPager.setPageTransformer(DayPageTransformer())
        binding.dayTabs.addOnTabSelectedListener(DayTabAnimator())
        TabLayoutMediator(binding.dayTabs, binding.dayPager) { tab, position ->
            val day = adapter.currentList[position]
            val content = ViewDayTabBinding.inflate(layoutInflater, binding.dayTabs, false)
            content.dayName.text = day.date.dayOfWeek.shortName()
            content.dayIcon.setImageResource(
                WeatherIcon.of(day.summary.condition, isDay = true).drawable
            )
            content.dayTemperature.text = formatTemperature(day.summary.maxTemperature)
            tab.customView = content.root
            tab.contentDescription = day.date.format(dateFormat)
        }.attach()

        collectWhenStarted(viewModel.state) { render(binding, adapter, it) }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refreshIfStale()
    }

    private fun render(
        binding: FragmentForecastBinding,
        adapter: ForecastDayAdapter,
        state: ForecastState,
    ) {
        binding.content.isVisible = state is ForecastState.Content
        when (state) {
            ForecastState.Loading -> binding.loadState.showLoading()
            ForecastState.NoCity -> binding.loadState.showMessage(
                R.drawable.ic_place,
                R.string.cities_empty_title,
                R.string.cities_empty_text,
                R.string.action_choose_city,
            ) { openScreen(R.id.cityListFragment) }
            is ForecastState.Failed -> binding.loadState.showError(state.error, viewModel::refresh)
            is ForecastState.Content -> {
                binding.loadState.hide()
                adapter.submitList(state.days)
            }
        }
    }
}
