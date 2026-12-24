package io.github.notoswind.veloweather.ui.settings

import android.os.Bundle
import android.view.View
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentSettingsBinding
import io.github.notoswind.veloweather.databinding.ViewSettingsRowBinding

/** Настройки: город, рабочее расписание и вход в журнал замеров. */
class SettingsFragment : Fragment(R.layout.fragment_settings) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentSettingsBinding.bind(view)
        binding.cityRow.setup(
            R.string.settings_city, R.string.city_not_selected, R.id.cityListFragment
        )
        binding.scheduleRow.setup(
            R.string.settings_schedule, R.string.settings_schedule_empty, R.id.scheduleListFragment
        )
        binding.journalRow.setup(
            R.string.settings_journal, R.string.settings_journal_hint, R.id.journalFragment
        )
    }

    private fun ViewSettingsRowBinding.setup(
        @StringRes title: Int,
        @StringRes value: Int,
        @IdRes destination: Int,
    ) {
        rowTitle.setText(title)
        rowValue.setText(value)
        root.setOnClickListener { findNavController().navigate(destination) }
    }
}
