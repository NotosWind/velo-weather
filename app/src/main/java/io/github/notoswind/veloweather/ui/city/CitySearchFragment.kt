package io.github.notoswind.veloweather.ui.city

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.remote.PlaceDto
import io.github.notoswind.veloweather.databinding.FragmentCitySearchBinding
import io.github.notoswind.veloweather.ui.common.EditViewModel
import io.github.notoswind.veloweather.ui.common.EntryAdapter
import io.github.notoswind.veloweather.ui.common.ListEntry
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.hide
import io.github.notoswind.veloweather.ui.common.showError
import io.github.notoswind.veloweather.ui.common.showLoading
import io.github.notoswind.veloweather.ui.common.showMessage

/** Поиск города по названию через сеть. Город можно добавить и вручную. */
class CitySearchFragment : Fragment(R.layout.fragment_city_search) {

    private val viewModel by appViewModels { CitySearchViewModel(it.cityRepository) }
    private var places: List<PlaceDto> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentCitySearchBinding.bind(view)
        val adapter = EntryAdapter(
            onClick = { entry -> places.firstOrNull { it.id == entry.id }?.let(viewModel::add) }
        )
        binding.list.adapter = adapter
        binding.query.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.manualButton.setOnClickListener {
            findNavController().navigate(
                R.id.cityEditFragment, bundleOf(EditViewModel.ARG_ID to EditViewModel.NEW_ID)
            )
        }
        if (savedInstanceState == null) showKeyboard(binding.query)

        collectWhenStarted(viewModel.state) { render(binding, adapter, it) }
        collectWhenStarted(viewModel.isFinished) { finished ->
            if (finished) {
                keyboard(binding.query).hide(WindowInsetsCompat.Type.ime())
                findNavController().popBackStack(R.id.cityListFragment, false)
            }
        }
    }

    private fun render(
        binding: FragmentCitySearchBinding,
        adapter: EntryAdapter,
        state: CitySearchState,
    ) {
        places = (state as? CitySearchState.Found)?.places.orEmpty()
        binding.list.isVisible = places.isNotEmpty()
        adapter.submitList(places.map { it.toEntry() })
        when (state) {
            CitySearchState.Idle -> binding.loadState.hide()
            CitySearchState.Loading -> binding.loadState.showLoading()
            is CitySearchState.Failed ->
                binding.loadState.showError(state.error, viewModel::retry)
            is CitySearchState.Found -> if (state.places.isEmpty()) {
                binding.loadState.showMessage(
                    R.drawable.ic_place, R.string.search_empty_title, R.string.search_empty_text, null
                )
            } else {
                binding.loadState.hide()
            }
        }
    }

    private fun PlaceDto.toEntry() = ListEntry(
        id = id,
        icon = R.drawable.ic_place,
        title = name,
        subtitle = listOfNotNull(admin1, country).joinToString(),
    )

    private fun showKeyboard(field: View) {
        field.requestFocus()
        field.post { if (isAdded) keyboard(field).show(WindowInsetsCompat.Type.ime()) }
    }

    private fun keyboard(field: View) =
        WindowCompat.getInsetsController(requireActivity().window, field)
}
