package com.ajeetvishwakarma.hackinghotspot

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.view.WindowCompat
import com.ajeetvishwakarma.hackinghotspot.ui.HackingHotspotApp
import com.ajeetvishwakarma.hackinghotspot.ui.theme.HackingHotspotTheme
import com.ajeetvishwakarma.hackinghotspot.ui.theme.ThemeMode
import com.ajeetvishwakarma.hackinghotspot.viewmodel.NetworkStatusViewModel

class MainActivity : ComponentActivity() {
    private val preferences by lazy {
        getSharedPreferences("app_preferences", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var themeMode by remember {
                mutableStateOf(
                    ThemeMode.entries.firstOrNull {
                        it.preferenceValue == preferences.getString("theme_mode", "system")
                    } ?: ThemeMode.SYSTEM,
                )
            }
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val networkViewModel: NetworkStatusViewModel = viewModel(
                factory = NetworkStatusViewModel.Factory(applicationContext),
            )

            HackingHotspotTheme(darkTheme = darkTheme) {
                SideEffect {
                    window.statusBarColor = if (darkTheme) {
                        Color.rgb(8, 11, 20)
                    } else {
                        Color.rgb(245, 247, 252)
                    }
                    window.navigationBarColor = if (darkTheme) {
                        Color.rgb(8, 11, 20)
                    } else {
                        Color.rgb(245, 247, 252)
                    }
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !darkTheme
                        isAppearanceLightNavigationBars = !darkTheme
                    }
                }
                HackingHotspotApp(
                    networkViewModel = networkViewModel,
                    themeMode = themeMode,
                    onThemeModeChange = { selectedMode ->
                        themeMode = selectedMode
                        preferences.edit()
                            .putString("theme_mode", selectedMode.preferenceValue)
                            .apply()
                    },
                )
            }
        }
    }
}
