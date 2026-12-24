package io.github.notoswind.veloweather.ui.city

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentListBinding
import io.github.notoswind.veloweather.ui.common.setEmptyState

/** Список городов, для которых загружается погода. */
class CityListFragment : Fragment(R.layout.fragment_list) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentListBinding.bind(view)
        binding.setEmptyState(R.drawable.ic_nav_weather, R.string.cities_empty_title, R.string.cities_empty_text)
        binding.addButton.setOnClickListener {
            Snackbar.make(view, R.string.stub_in_development, Snackbar.LENGTH_SHORT)
                .setAnchorView(binding.addButton)
                .show()
        }
    }
}
