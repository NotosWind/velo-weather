package io.github.notoswind.veloweather.ui.city

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.lifecycle.createSavedStateHandle
import com.google.android.material.snackbar.Snackbar
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.City
import io.github.notoswind.veloweather.databinding.FragmentCityEditBinding
import io.github.notoswind.veloweather.ui.common.EditFragment
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatCoordinate
import io.github.notoswind.veloweather.ui.common.requireNumber
import io.github.notoswind.veloweather.ui.common.requireText
import java.time.ZoneId

/** Форма города: название, координаты и часовой пояс. */
class CityEditFragment : EditFragment<City>(R.layout.fragment_city_edit) {

    override val viewModel by appViewModels {
        CityEditViewModel(createSavedStateHandle(), it.cityRepository)
    }
    override val deleteQuestion = R.string.city_delete_question

    private lateinit var binding: FragmentCityEditBinding
    private val timeZones by lazy { ZoneId.getAvailableZoneIds().filter { '/' in it }.sorted() }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentCityEditBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        binding.timeZone.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, timeZones)
        )
        binding.saveButton.setOnClickListener { save() }
        collectWhenStarted(viewModel.isDuplicate) { isDuplicate ->
            if (isDuplicate) {
                Snackbar.make(view, R.string.city_duplicate, Snackbar.LENGTH_LONG).show()
                viewModel.onDuplicateShown()
            }
        }
    }

    override suspend fun fillForm(item: City?) {
        binding.timeZone.setText(item?.timeZone ?: ZoneId.systemDefault().id, false)
        if (item == null) return
        binding.name.setText(item.name)
        binding.latitude.setText(formatCoordinate(item.latitude))
        binding.longitude.setText(formatCoordinate(item.longitude))
    }

    private fun save() {
        // Проверяем все поля сразу, чтобы показать каждую ошибку.
        val name = binding.nameLayout.requireText()
        val latitude = binding.latitudeLayout.requireNumber(-90.0..90.0)
        val longitude = binding.longitudeLayout.requireNumber(-180.0..180.0)
        val timeZone = requireTimeZone()
        if (name == null || latitude == null || longitude == null || timeZone == null) return
        viewModel.save(name, latitude, longitude, timeZone)
    }

    private fun requireTimeZone(): String? {
        val text = binding.timeZone.text.toString().trim()
        val valid = text in ZoneId.getAvailableZoneIds()
        binding.timeZoneLayout.error =
            if (valid) null else getString(R.string.city_time_zone_invalid)
        return text.takeIf { valid }
    }
}
