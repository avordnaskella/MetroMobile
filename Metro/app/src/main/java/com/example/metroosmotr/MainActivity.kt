package com.example.metroosmotr

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.fragment.app.FragmentActivity
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.presentation.navigation.AppNavHost
import com.example.metroosmotr.presentation.ui.theme.MetroOsmotrTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)

            val darkTheme by userPreferences.darkTheme
                .collectAsState(initial = false)

            val scope = rememberCoroutineScope()

            MetroOsmotrTheme(darkTheme = darkTheme) {
                AppNavHost(
                    windowSizeClass = windowSizeClass,
                    darkTheme = darkTheme,
                    onThemeChange = { enabled ->
                        scope.launch {
                            userPreferences.saveDarkTheme(enabled)
                        }
                    }
                )
            }
        }
    }
}