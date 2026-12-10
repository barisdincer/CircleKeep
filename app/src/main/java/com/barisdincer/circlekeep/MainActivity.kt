package com.barisdincer.circlekeep

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.barisdincer.circlekeep.ui.AppNavigation
import com.barisdincer.circlekeep.ui.theme.CircleKeepTheme
import com.barisdincer.circlekeep.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as NetworkApplication

        setContent {
            val userPreferences by app.preferencesStore.preferences.collectAsState()
            val darkTheme = resolveDarkTheme(userPreferences.themeMode)

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            CircleKeepTheme(
                themeMode = userPreferences.themeMode,
                themePalette = userPreferences.themePalette,
            ) {
                AppNavigation(
                    userPreferences = userPreferences,
                    preferencesStore = app.preferencesStore,
                )
            }
        }
    }
}
