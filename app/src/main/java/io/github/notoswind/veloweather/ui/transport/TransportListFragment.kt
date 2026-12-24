package io.github.notoswind.veloweather.ui.transport

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentListBinding
import io.github.notoswind.veloweather.ui.common.EditViewModel
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.openScreen
import io.github.notoswind.veloweather.ui.common.setEmptyState
import kotlinx.coroutines.flow.combine

/** Гараж: список транспорта курьера. */
class TransportListFragment : Fragment(R.layout.fragment_list) {

    private val viewModel by appViewModels {
        TransportListViewModel(it.transportRepository, it.settingsRepository, it.photoStorage)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentListBinding.bind(view)
        binding.setEmptyState(
            R.drawable.ic_nav_transport,
            R.string.transport_empty_title,
            R.string.transport_empty_text,
        )
        val adapter = TransportAdapter(viewModel::photoFile) { openEditor(it.id) }
        binding.list.adapter = adapter
        binding.addButton.setOnClickListener { openEditor(EditViewModel.NEW_ID) }

        val state = combine(viewModel.transports, viewModel.settings) { transports, settings ->
            transports to settings.windUnit
        }
        collectWhenStarted(state) { (transports, windUnit) ->
            adapter.formatter = WeatherFormatter(requireContext(), windUnit)
            adapter.submitList(transports)
            binding.emptyState.isVisible = transports.isEmpty()
        }
    }

    private fun openEditor(id: Long) = openScreen(R.id.transportEditFragment, id)
}
