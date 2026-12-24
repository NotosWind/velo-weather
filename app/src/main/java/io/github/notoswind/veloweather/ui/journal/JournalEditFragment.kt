package io.github.notoswind.veloweather.ui.journal

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.createSavedStateHandle
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.data.local.entity.WeatherSource
import io.github.notoswind.veloweather.databinding.FragmentJournalEditBinding
import io.github.notoswind.veloweather.domain.PrecipitationType
import io.github.notoswind.veloweather.domain.WeatherCondition
import io.github.notoswind.veloweather.domain.WeatherIcon
import io.github.notoswind.veloweather.domain.WindDirection
import io.github.notoswind.veloweather.domain.hectopascalsToMmHg
import io.github.notoswind.veloweather.domain.mmHgToHectopascals
import io.github.notoswind.veloweather.ui.common.APP_LOCALE
import io.github.notoswind.veloweather.ui.common.EditFragment
import io.github.notoswind.veloweather.ui.common.EnumDropdown
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatDecimal
import io.github.notoswind.veloweather.ui.common.formatMinutes
import io.github.notoswind.veloweather.ui.common.label
import io.github.notoswind.veloweather.ui.common.pickPastDate
import io.github.notoswind.veloweather.ui.common.pickTime
import io.github.notoswind.veloweather.ui.common.requireNumber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Форма замера: курьер записывает погоду, которую видит на маршруте. */
class JournalEditFragment : EditFragment<Weather>(R.layout.fragment_journal_edit) {

    override val viewModel by appViewModels {
        JournalEditViewModel(createSavedStateHandle(), it.weatherRepository, it.cityRepository)
    }
    override val deleteQuestion = R.string.journal_delete_question

    private lateinit var binding: FragmentJournalEditBinding
    private lateinit var condition: EnumDropdown<WeatherCondition>
    private lateinit var windDirection: EnumDropdown<WindDirection>
    private lateinit var precipitationType: EnumDropdown<PrecipitationType>
    private val dateFormat = DateTimeFormatter.ofPattern("d MMMM", APP_LOCALE)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentJournalEditBinding.bind(view)
        condition = EnumDropdown(binding.condition, WeatherCondition.entries) { it.label }
        windDirection = EnumDropdown(binding.windDirection, WindDirection.entries) { it.label }
        precipitationType =
            EnumDropdown(binding.precipitationType, PrecipitationType.entries) { it.label }
        super.onViewCreated(view, savedInstanceState)

        precipitationType.onSelected { updatePrecipitationField() }
        binding.dateButton.setOnClickListener {
            pickPastDate(LocalDate.ofEpochDay(viewModel.epochDay.value), viewModel::setDate)
        }
        binding.timeButton.setOnClickListener {
            pickTime(viewModel.minutes.value, viewModel::setMinutes)
        }
        binding.saveButton.setOnClickListener { save() }

        collectWhenStarted(viewModel.epochDay) {
            binding.dateButton.text = LocalDate.ofEpochDay(it).format(dateFormat)
        }
        collectWhenStarted(viewModel.minutes) { binding.timeButton.text = formatMinutes(it) }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        updatePrecipitationField()
    }

    override suspend fun fillForm(item: Weather?) {
        viewModel.initDateTime(item)
        condition.value = item?.condition ?: WeatherCondition.CLEAR
        windDirection.value =
            item?.let { WindDirection.fromDegrees(it.windDirection) } ?: WindDirection.NORTH
        precipitationType.value = item?.precipitationType ?: PrecipitationType.NONE
        updatePrecipitationField()
        if (item == null) return
        binding.temperature.setText(formatDecimal(item.temperature))
        binding.feelsLike.setText(formatDecimal(item.feelsLike))
        binding.windSpeed.setText(formatDecimal(item.windSpeed))
        binding.precipitation.setText(formatDecimal(item.precipitation))
        binding.humidity.setText(formatDecimal(item.humidity.toDouble()))
        binding.pressure.setText(formatDecimal(hectopascalsToMmHg(item.pressure).roundToInt().toDouble()))
    }

    private fun updatePrecipitationField() {
        binding.precipitationLayout.isVisible = precipitationType.value != PrecipitationType.NONE
    }

    private fun save() {
        val temperature = binding.temperatureLayout.requireNumber(TEMPERATURE_RANGE)
        val feelsLike = binding.feelsLikeLayout.requireNumber(TEMPERATURE_RANGE)
        val windSpeed = binding.windSpeedLayout.requireNumber(WIND_RANGE)
        val precipitation = if (precipitationType.value == PrecipitationType.NONE) {
            0.0
        } else {
            binding.precipitationLayout.requireNumber(PRECIPITATION_RANGE)
        }
        val humidity = binding.humidityLayout.requireNumber(HUMIDITY_RANGE)
        val pressure = binding.pressureLayout.requireNumber(PRESSURE_RANGE)
        if (temperature == null || feelsLike == null || windSpeed == null ||
            precipitation == null || humidity == null || pressure == null
        ) {
            return
        }
        val isDay = viewModel.minutes.value in DAY_MINUTES
        viewModel.save { id, cityId, timestamp ->
            Weather(
                id = id,
                cityId = cityId,
                source = WeatherSource.MANUAL,
                timestamp = timestamp,
                temperature = temperature,
                feelsLike = feelsLike,
                windSpeed = windSpeed,
                windDirection = windDirection.value.degrees,
                precipitationType = precipitationType.value,
                precipitation = precipitation,
                humidity = humidity.roundToInt(),
                pressure = mmHgToHectopascals(pressure),
                icon = WeatherIcon.of(condition.value, isDay),
                condition = condition.value,
            )
        }
    }

    private companion object {
        val TEMPERATURE_RANGE = -60.0..60.0
        val WIND_RANGE = 0.0..60.0
        val PRECIPITATION_RANGE = 0.0..200.0
        val HUMIDITY_RANGE = 0.0..100.0
        val PRESSURE_RANGE = 600.0..820.0

        /** Для значка считаем днём время с 7:00 до 21:00. */
        val DAY_MINUTES = 7 * 60 until 21 * 60
    }
}
