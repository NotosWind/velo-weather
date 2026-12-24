package io.github.notoswind.veloweather.ui.current

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.databinding.FragmentCurrentWeatherBinding
import io.github.notoswind.veloweather.domain.WindDirection
import io.github.notoswind.veloweather.ui.common.APP_LOCALE
import io.github.notoswind.veloweather.ui.common.AdviceFormatter
import io.github.notoswind.veloweather.ui.common.HourStripAdapter
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatTemperature
import io.github.notoswind.veloweather.ui.common.hide
import io.github.notoswind.veloweather.ui.common.label
import io.github.notoswind.veloweather.ui.common.localTime
import io.github.notoswind.veloweather.ui.common.message
import io.github.notoswind.veloweather.ui.common.openScreen
import io.github.notoswind.veloweather.ui.common.show
import io.github.notoswind.veloweather.ui.common.showError
import io.github.notoswind.veloweather.ui.common.showLoading
import io.github.notoswind.veloweather.ui.common.showMessage
import io.github.notoswind.veloweather.ui.common.toHourItem
import io.github.notoswind.veloweather.ui.common.windArrowRotation
import io.github.notoswind.veloweather.ui.scene.WeatherScene
import java.time.format.DateTimeFormatter

/** Главный экран: погода в выбранном городе и совет, на чём ехать в ближайшую смену. */
class CurrentWeatherFragment : Fragment(R.layout.fragment_current_weather) {

    private val viewModel by appViewModels {
        CurrentWeatherViewModel(
            it.cityRepository,
            it.weatherRepository,
            it.transportRepository,
            it.scheduleRepository,
            it.settingsRepository,
        )
    }
    private val hoursAdapter = HourStripAdapter()
    private val updatedFormat = DateTimeFormatter.ofPattern("d MMMM, HH:mm", APP_LOCALE)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentCurrentWeatherBinding.bind(view)
        with(binding.metrics) {
            windMetric.metricLabel.setText(R.string.metric_wind)
            windMetric.metricIcon.setImageResource(R.drawable.ic_wind_arrow)
            precipitationMetric.metricLabel.setText(R.string.metric_precipitation)
            humidityMetric.metricLabel.setText(R.string.metric_humidity)
            pressureMetric.metricLabel.setText(R.string.metric_pressure)
        }
        binding.hours.adapter = hoursAdapter
        binding.refreshLayout.setOnRefreshListener { viewModel.refresh() }
        binding.current.cityName.setOnClickListener { openCities() }
        collectWhenStarted(viewModel.state) { render(binding, it) }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refreshIfStale()
    }

    override fun onDestroyView() {
        // Адаптер живёт дольше экрана, поэтому отвязываем его от старого списка.
        view?.let { FragmentCurrentWeatherBinding.bind(it).hours.adapter = null }
        super.onDestroyView()
    }

    private fun render(binding: FragmentCurrentWeatherBinding, state: CurrentWeatherState) {
        binding.refreshLayout.isVisible = state is CurrentWeatherState.Content
        when (state) {
            CurrentWeatherState.Loading -> binding.loadState.showLoading()
            CurrentWeatherState.NoCity -> binding.loadState.showMessage(
                R.drawable.ic_place,
                R.string.cities_empty_title,
                R.string.cities_empty_text,
                R.string.action_choose_city,
                ::openCities,
            )
            is CurrentWeatherState.Failed ->
                binding.loadState.showError(state.error, viewModel::refresh)
            is CurrentWeatherState.Content -> {
                binding.loadState.hide()
                renderContent(binding, state)
            }
        }
    }

    private fun renderContent(
        binding: FragmentCurrentWeatherBinding,
        state: CurrentWeatherState.Content,
    ) {
        val formatter = WeatherFormatter(requireContext(), state.windUnit)
        val adviceFormatter = AdviceFormatter(requireContext(), formatter)
        val weather = state.weather

        binding.refreshLayout.isRefreshing = state.isRefreshing
        binding.offlineBanner.isVisible = state.error != null
        state.error?.let { error ->
            binding.offlineBanner.text =
                getString(R.string.offline_banner, getString(error.message))
        }

        binding.current.cityName.text = state.city.name
        binding.current.temperature.text = formatTemperature(weather.temperature)
        binding.current.scene.scene = WeatherScene.of(weather, state.now.hour, state.advice)
        binding.current.condition.setText(weather.condition.label)
        binding.current.feelsLike.text =
            getString(R.string.feels_like, formatTemperature(weather.feelsLike))
        binding.current.updatedAt.text = getString(
            R.string.updated_at, weather.localTime(state.zone).format(updatedFormat)
        )

        val window = adviceFormatter.upcomingWindow(state.window, state.now.toLocalDate())
        binding.advice.root.isVisible = state.advice != null
        binding.adviceUnavailable.isVisible = state.advice == null
        state.advice?.let { binding.advice.show(window, it, adviceFormatter) }

        hoursAdapter.submitList(
            state.hours.map { it.toHourItem(requireContext(), state.zone, state.window, formatter) }
        )
        renderMetrics(binding, weather, formatter)
    }

    private fun renderMetrics(
        binding: FragmentCurrentWeatherBinding,
        weather: Weather,
        formatter: WeatherFormatter,
    ) = with(binding.metrics) {
        windMetric.metricValue.text = formatter.wind(weather.windSpeed)
        windMetric.metricIcon.isVisible = true
        windMetric.metricIcon.rotation = weather.windArrowRotation
        val direction = getString(WindDirection.fromDegrees(weather.windDirection).label)
        windMetric.metricHint.isVisible = true
        windMetric.metricHint.text = weather.windGusts
            ?.let { getString(R.string.wind_hint, direction, formatter.wind(it)) }
            ?: direction
        precipitationMetric.metricValue.text =
            formatter.precipitation(weather.precipitationType, weather.precipitation)
        humidityMetric.metricValue.text = getString(R.string.format_percent, weather.humidity)
        pressureMetric.metricValue.text = formatter.pressure(weather.pressure)
    }

    private fun openCities() = openScreen(R.id.cityListFragment)
}
