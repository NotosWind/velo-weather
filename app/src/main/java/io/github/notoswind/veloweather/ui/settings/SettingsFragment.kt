package io.github.notoswind.veloweather.ui.settings

import android.os.Bundle
import android.view.View
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentSettingsBinding
import io.github.notoswind.veloweather.databinding.ViewSettingsRowBinding
import io.github.notoswind.veloweather.domain.ThemeMode
import io.github.notoswind.veloweather.domain.WindUnit
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.applyThemeMode
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.label

/** Настройки: город, рабочее расписание, журнал замеров и оформление. */
class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private val viewModel by appViewModels {
        SettingsViewModel(it.settingsRepository, it.cityRepository, it.scheduleRepository)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentSettingsBinding.bind(view)
        binding.cityRow.setupLink(R.string.settings_city, R.id.cityListFragment)
        binding.scheduleRow.setupLink(R.string.settings_schedule, R.id.scheduleListFragment)
        binding.journalRow.setupLink(R.string.settings_journal, R.id.journalFragment)
        binding.journalRow.rowValue.setText(R.string.settings_journal_hint)

        binding.windUnitRow.setupChoice(
            R.string.settings_wind_unit, WindUnit.entries, { it.label }, { viewModel.current.windUnit },
        ) { viewModel.setWindUnit(it) }
        binding.themeRow.setupChoice(
            R.string.settings_theme, ThemeMode.entries, { it.label }, { viewModel.current.themeMode },
        ) {
            viewModel.setThemeMode(it)
            applyThemeMode(it)
        }

        collectWhenStarted(viewModel.state) { state -> render(binding, state) }
    }

    private fun render(binding: FragmentSettingsBinding, state: SettingsState) {
        binding.cityRow.rowValue.text = state.cityName ?: getString(R.string.city_not_selected)
        binding.scheduleRow.rowValue.text = if (state.scheduleCount == 0) {
            getString(R.string.settings_schedule_empty)
        } else {
            resources.getQuantityString(
                R.plurals.settings_schedule_count, state.scheduleCount, state.scheduleCount
            )
        }
        binding.windUnitRow.rowValue.setText(state.settings.windUnit.label)
        binding.themeRow.rowValue.setText(state.settings.themeMode.label)
    }

    /** Строка, которая открывает другой экран. */
    private fun ViewSettingsRowBinding.setupLink(@StringRes title: Int, @IdRes destination: Int) {
        rowTitle.setText(title)
        root.setOnClickListener { findNavController().navigate(destination) }
    }

    /** Строка, которая открывает диалог с выбором одного значения. */
    private fun <T> ViewSettingsRowBinding.setupChoice(
        @StringRes title: Int,
        items: List<T>,
        label: (T) -> Int,
        current: () -> T,
        onChosen: (T) -> Unit,
    ) {
        rowTitle.setText(title)
        rowChevron.isVisible = false
        root.setOnClickListener {
            val labels = items.map { getString(label(it)) }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setSingleChoiceItems(labels, items.indexOf(current())) { dialog, index ->
                    dialog.dismiss()
                    onChosen(items[index])
                }
                .show()
        }
    }
}
