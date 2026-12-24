package io.github.notoswind.veloweather.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentSettingsBinding
import io.github.notoswind.veloweather.databinding.ViewSettingsRowBinding
import io.github.notoswind.veloweather.domain.ThemeMode
import io.github.notoswind.veloweather.domain.WindUnit
import io.github.notoswind.veloweather.notifications.MorningForecastNotifier
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.applyThemeMode
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatMinutes
import io.github.notoswind.veloweather.ui.common.label
import io.github.notoswind.veloweather.ui.common.openScreen
import io.github.notoswind.veloweather.ui.common.pickTime

/** Настройки: город, рабочее расписание, журнал замеров, утренний прогноз, оформление и справка. */
class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private val viewModel by appViewModels {
        SettingsViewModel(
            it.settingsRepository,
            it.cityRepository,
            it.scheduleRepository,
            it.morningForecastScheduler,
        )
    }

    /** Что сделать, когда пользователь разрешит уведомления. */
    private var afterPermission: (() -> Unit)? = null

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            withNotifications(canAsk = false) { afterPermission?.invoke() }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentSettingsBinding.bind(view)
        binding.cityRow.setupLink(R.string.settings_city, R.id.cityListFragment)
        binding.scheduleRow.setupLink(R.string.settings_schedule, R.id.scheduleListFragment)
        binding.journalRow.setupLink(R.string.settings_journal, R.id.journalFragment)
        binding.journalRow.rowValue.setText(R.string.settings_journal_hint)
        binding.helpRow.setupLink(R.string.settings_help, R.id.helpFragment)
        binding.helpRow.rowValue.setText(R.string.settings_help_hint)

        setupMorningForecast(binding)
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
        val morning = state.settings.morningForecast
        binding.morningSwitch.isChecked = morning.enabled
        binding.workDaysSwitch.isChecked = morning.workDaysOnly
        binding.workDaysSwitch.isEnabled = morning.enabled
        binding.morningTimeRow.rowValue.text = formatMinutes(morning.timeMinutes)
        binding.windUnitRow.rowValue.setText(state.settings.windUnit.label)
        binding.themeRow.rowValue.setText(state.settings.themeMode.label)
    }

    private fun setupMorningForecast(binding: FragmentSettingsBinding) {
        binding.morningSwitch.setOnClickListener {
            val enable = binding.morningSwitch.isChecked
            if (enable) {
                // Включится, только если уведомления разрешены.
                binding.morningSwitch.isChecked = viewModel.current.morningForecast.enabled
                withNotifications { viewModel.setMorningForecastEnabled(true) }
            } else {
                viewModel.setMorningForecastEnabled(false)
            }
        }
        binding.workDaysSwitch.setOnClickListener {
            viewModel.setMorningForecastWorkDaysOnly(binding.workDaysSwitch.isChecked)
        }
        binding.morningTimeRow.rowTitle.setText(R.string.settings_morning_time)
        binding.morningTimeRow.root.setOnClickListener {
            pickTime(viewModel.current.morningForecast.timeMinutes, viewModel::setMorningForecastTime)
        }
        binding.morningPreviewRow.rowTitle.setText(R.string.settings_morning_preview)
        binding.morningPreviewRow.rowValue.setText(R.string.settings_morning_preview_hint)
        binding.morningPreviewRow.rowChevron.isVisible = false
        binding.morningPreviewRow.root.setOnClickListener {
            withNotifications {
                viewModel.showMorningForecastNow()
                Snackbar.make(
                    binding.root, R.string.settings_morning_preview_sent, Snackbar.LENGTH_SHORT
                ).show()
            }
        }
    }

    /** Выполняет [action], если уведомления разрешены. Иначе просит разрешение или ведёт в настройки. */
    private fun withNotifications(canAsk: Boolean = true, action: () -> Unit) {
        when {
            MorningForecastNotifier(requireContext()).canNotify() -> action()
            canAsk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                afterPermission = action
                permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> Snackbar
                .make(requireView(), R.string.settings_notifications_blocked, Snackbar.LENGTH_LONG)
                .setAction(R.string.action_open_settings) { openNotificationSettings() }
                .show()
        }
    }

    private fun openNotificationSettings() = startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
    )

    /** Строка, которая открывает другой экран. */
    private fun ViewSettingsRowBinding.setupLink(@StringRes title: Int, @IdRes destination: Int) {
        rowTitle.setText(title)
        root.setOnClickListener { openScreen(destination) }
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
