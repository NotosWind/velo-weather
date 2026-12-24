package io.github.notoswind.veloweather.ui.transport

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.View
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.lifecycle.createSavedStateHandle
import coil3.load
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.RideConditions
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.data.repository.TransportRepository
import io.github.notoswind.veloweather.databinding.FragmentTransportEditBinding
import io.github.notoswind.veloweather.domain.TransportCategory
import io.github.notoswind.veloweather.ui.common.EditFragment
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatDecimal
import io.github.notoswind.veloweather.ui.common.formatTemperature
import io.github.notoswind.veloweather.ui.common.requireText

/** Форма транспорта: категория, модель, описание и допустимая погода. */
class TransportEditFragment : EditFragment<Transport>(R.layout.fragment_transport_edit) {

    override val viewModel by appViewModels {
        TransportEditViewModel(
            createSavedStateHandle(), it.transportRepository, it.settingsRepository, it.photoStorage
        )
    }
    override val deleteQuestion = R.string.transport_delete_question

    private lateinit var binding: FragmentTransportEditBinding

    /** Системное окно выбора: приложение видит только тот снимок, который выбрал пользователь. */
    private val photoPicker = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importPhoto(uri)
    }
    private val camera = registerForActivityResult(TakePicture()) { isSaved ->
        if (isSaved) viewModel.onPhotoTaken()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentTransportEditBinding.bind(view)
        super.onViewCreated(view, savedInstanceState)

        listOf(binding.minTemperature, binding.maxWind, binding.maxPrecipitation).forEach { slider ->
            slider.addOnChangeListener { _, _, _ -> updateLabels() }
        }
        binding.saveButton.setOnClickListener { save() }
        binding.takePhotoButton.setOnClickListener { takePhoto() }
        binding.pickPhotoButton.setOnClickListener {
            photoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        }
        binding.removePhotoButton.setOnClickListener { viewModel.setPhoto(null) }
        collectWhenStarted(viewModel.photoFileName) { showPhoto(it) }
        collectWhenStarted(viewModel.photoFailed) { failed ->
            if (failed) {
                showMessage(R.string.photo_failed)
                viewModel.onPhotoFailureShown()
            }
        }
    }

    /** Ползунки восстанавливают положение после поворота, подписи к ним обновляем здесь. */
    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        updateLabels()
        // Подставляем условия категории, только когда её меняет пользователь, а не восстановление.
        binding.categoryGroup.setOnCheckedStateChangeListener { _, _ ->
            if (viewModel.isNew && viewModel.isFormFilled) {
                showConditions(TransportRepository.defaultConditions(selectedCategory()))
            }
        }
    }

    override suspend fun fillForm(item: Transport?) {
        if (item == null) {
            showConditions(TransportRepository.defaultConditions(selectedCategory()))
            return
        }
        viewModel.setPhoto(item.photoFileName)
        binding.categoryGroup.check(chipId(item.category))
        binding.model.setText(item.model)
        binding.description.setText(item.description)
        showConditions(item.conditions)
    }

    private fun takePhoto() = try {
        camera.launch(viewModel.createCameraUri())
    } catch (_: ActivityNotFoundException) {
        showMessage(R.string.photo_no_camera)
    }

    private fun showPhoto(name: String?) {
        binding.photo.isVisible = name != null
        binding.removePhotoButton.isVisible = name != null
        binding.photo.load(name?.let(viewModel::photoFile))
    }

    private fun showMessage(@StringRes text: Int) =
        Snackbar.make(binding.root, text, Snackbar.LENGTH_LONG).show()

    private fun showConditions(conditions: RideConditions) {
        binding.minTemperature.setClamped(conditions.minTemperature.toFloat())
        binding.maxWind.setClamped(conditions.maxWindSpeed.toFloat())
        binding.maxPrecipitation.setClamped(conditions.maxPrecipitation.toFloat())
        binding.snowAllowed.isChecked = conditions.snowAllowed
        updateLabels()
    }

    private fun updateLabels() {
        val formatter = WeatherFormatter(requireContext(), viewModel.windUnit)
        val precipitation = binding.maxPrecipitation.value.toDouble()
        binding.minTemperatureLabel.text = getString(
            R.string.transport_min_temperature,
            formatTemperature(binding.minTemperature.value.toDouble()),
        )
        binding.maxWindLabel.text = getString(
            R.string.transport_max_wind, formatter.wind(binding.maxWind.value.toDouble())
        )
        binding.maxPrecipitationLabel.text = if (precipitation == 0.0) {
            getString(R.string.transport_no_precipitation)
        } else {
            getString(R.string.transport_max_precipitation, formatDecimal(precipitation))
        }
        binding.minTemperature.contentDescription = binding.minTemperatureLabel.text
        binding.maxWind.contentDescription = binding.maxWindLabel.text
        binding.maxPrecipitation.contentDescription = binding.maxPrecipitationLabel.text
    }

    private fun save() {
        val model = binding.modelLayout.requireText() ?: return
        viewModel.save(
            category = selectedCategory(),
            model = model,
            description = binding.description.text?.toString()?.trim().orEmpty(),
            conditions = RideConditions(
                minTemperature = binding.minTemperature.value.toInt(),
                maxWindSpeed = binding.maxWind.value.toInt(),
                maxPrecipitation = binding.maxPrecipitation.value.toDouble(),
                snowAllowed = binding.snowAllowed.isChecked,
            ),
        )
    }

    private fun selectedCategory(): TransportCategory =
        TransportCategory.entries.first { chipId(it) == binding.categoryGroup.checkedChipId }

    private fun chipId(category: TransportCategory) = when (category) {
        TransportCategory.BICYCLE -> R.id.categoryBicycle
        TransportCategory.E_BIKE -> R.id.categoryEBike
        TransportCategory.PMD -> R.id.categoryPmd
    }

    private fun Slider.setClamped(newValue: Float) {
        value = newValue.coerceIn(valueFrom, valueTo)
    }
}
