package io.github.notoswind.veloweather.ui.help

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import io.github.notoswind.veloweather.BuildConfig
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.FragmentHelpBinding

/** Краткое руководство, сведения о разрешениях и об источнике данных. */
class HelpFragment : Fragment(R.layout.fragment_help) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        FragmentHelpBinding.bind(view).about.text =
            getString(R.string.help_about_text, BuildConfig.VERSION_NAME)
    }
}
