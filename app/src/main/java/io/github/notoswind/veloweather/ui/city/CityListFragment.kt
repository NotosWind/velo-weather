package io.github.notoswind.veloweather.ui.city

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentListBinding
import io.github.notoswind.veloweather.ui.common.EditViewModel
import io.github.notoswind.veloweather.ui.common.EntryAdapter
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.setEmptyState

/** Список городов. Нажатие выбирает город, карандаш открывает правку. */
class CityListFragment : Fragment(R.layout.fragment_list) {

    private val viewModel by appViewModels {
        CityListViewModel(it.cityRepository, it.settingsRepository)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentListBinding.bind(view)
        binding.setEmptyState(
            R.drawable.ic_place, R.string.cities_empty_title, R.string.cities_empty_text
        )
        val adapter = EntryAdapter(
            onClick = { viewModel.select(it.id) },
            onEdit = { openEditor(it.id) },
        )
        binding.list.adapter = adapter
        binding.addButton.setOnClickListener {
            findNavController().navigate(R.id.citySearchFragment)
        }

        collectWhenStarted(viewModel.entries) { entries ->
            adapter.submitList(entries)
            binding.emptyState.isVisible = entries.isEmpty()
        }
    }

    private fun openEditor(id: Long) = findNavController()
        .navigate(R.id.cityEditFragment, bundleOf(EditViewModel.ARG_ID to id))
}
