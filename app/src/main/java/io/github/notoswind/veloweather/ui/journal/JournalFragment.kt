package io.github.notoswind.veloweather.ui.journal

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.Weather
import io.github.notoswind.veloweather.databinding.FragmentListBinding
import io.github.notoswind.veloweather.ui.common.APP_LOCALE
import io.github.notoswind.veloweather.ui.common.EditViewModel
import io.github.notoswind.veloweather.ui.common.EntryAdapter
import io.github.notoswind.veloweather.ui.common.ListEntry
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.drawable
import io.github.notoswind.veloweather.ui.common.formatTemperature
import io.github.notoswind.veloweather.ui.common.label
import io.github.notoswind.veloweather.ui.common.setEmptyState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Журнал погоды, которую курьер записал сам в выбранном городе. */
class JournalFragment : Fragment(R.layout.fragment_list) {

    private val viewModel by appViewModels {
        JournalViewModel(it.cityRepository, it.weatherRepository, it.settingsRepository)
    }
    private val dateFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", APP_LOCALE)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentListBinding.bind(view)
        val adapter = EntryAdapter(onClick = { openEditor(it.id) })
        binding.list.adapter = adapter
        binding.addButton.setOnClickListener { openEditor(EditViewModel.NEW_ID) }

        collectWhenStarted(viewModel.state) { state -> render(binding, adapter, state) }
    }

    private fun render(binding: FragmentListBinding, adapter: EntryAdapter, state: JournalState) {
        val hasCity = state.city != null
        binding.setEmptyState(
            R.drawable.ic_journal,
            if (hasCity) R.string.journal_empty_title else R.string.journal_no_city_title,
            if (hasCity) R.string.journal_empty_text else R.string.journal_no_city_text,
        )
        binding.emptyState.isVisible = state.records.isEmpty()
        binding.addButton.isVisible = hasCity

        val zone = state.city?.let { ZoneId.of(it.timeZone) } ?: ZoneId.systemDefault()
        val formatter = WeatherFormatter(requireContext(), state.windUnit)
        adapter.submitList(state.records.map { it.toEntry(zone, formatter) })
    }

    private fun Weather.toEntry(zone: ZoneId, formatter: WeatherFormatter) = ListEntry(
        id = id,
        icon = icon.drawable,
        title = Instant.ofEpochSecond(timestamp).atZone(zone).format(dateFormat),
        subtitle = getString(
            R.string.journal_subtitle,
            getString(condition.label),
            formatter.wind(windSpeed),
            formatter.precipitation(precipitationType, precipitation).lowercase(APP_LOCALE),
        ),
        trailing = formatTemperature(temperature),
    )

    private fun openEditor(id: Long) = findNavController()
        .navigate(R.id.journalEditFragment, bundleOf(EditViewModel.ARG_ID to id))
}
