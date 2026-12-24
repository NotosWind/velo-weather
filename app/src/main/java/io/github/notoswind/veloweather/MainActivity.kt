package io.github.notoswind.veloweather

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.navigationrail.NavigationRailView
import io.github.notoswind.veloweather.databinding.ActivityMainBinding

/** Единственная Activity: держит панель навигации, а экраны — это фрагменты из графа nav_main. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration

    private val topLevelDestinations = setOf(
        R.id.currentWeatherFragment,
        R.id.forecastFragment,
        R.id.transportListFragment,
        R.id.settingsFragment,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        navController = binding.navHost.getFragment<NavHostFragment>().navController
        appBarConfiguration = AppBarConfiguration(topLevelDestinations)
        setupActionBarWithNavController(navController, appBarConfiguration)
        binding.navigationBar.setupWithNavController(navController)
        navController.addOnDestinationChangedListener { _, _, _ ->
            ViewCompat.requestApplyInsets(binding.root)
        }

        applyWindowInsets()
    }

    override fun onSupportNavigateUp(): Boolean =
        navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()

    /**
     * Приложение рисуется под системными панелями, поэтому отступы раздаём вручную.
     * Нижняя панель видна только на главных экранах и прячется, пока открыта клавиатура.
     */
    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            val keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())

            root.updatePadding(left = bars.left, right = bars.right)
            binding.toolbar.updatePadding(top = bars.top)

            val bottomInset = maxOf(bars.bottom, keyboard.bottom)
            if (binding.navigationBar is NavigationRailView) {
                binding.navigationBar.updatePadding(top = bars.top, bottom = bars.bottom)
                binding.navHost.updatePadding(bottom = bottomInset)
            } else {
                val barVisible = !keyboardVisible &&
                    navController.currentDestination?.id in topLevelDestinations
                binding.navigationBar.isVisible = barVisible
                binding.navigationBar.updatePadding(bottom = bars.bottom)
                binding.navHost.updatePadding(bottom = if (barVisible) 0 else bottomInset)
            }
            WindowInsetsCompat.CONSUMED
        }
    }
}
