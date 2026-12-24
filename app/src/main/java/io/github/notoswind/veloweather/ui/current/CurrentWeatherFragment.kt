package io.github.notoswind.veloweather.ui.current

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentCurrentWeatherBinding

/** Главный экран: погода в выбранном городе и совет по транспорту. */
class CurrentWeatherFragment : Fragment(R.layout.fragment_current_weather) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentCurrentWeatherBinding.bind(view)
        with(binding.metrics) {
            windMetric.metricLabel.setText(R.string.metric_wind)
            precipitationMetric.metricLabel.setText(R.string.metric_precipitation)
            humidityMetric.metricLabel.setText(R.string.metric_humidity)
            pressureMetric.metricLabel.setText(R.string.metric_pressure)
        }
    }
}
