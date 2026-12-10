package com.barisdincer.circlekeep.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.barisdincer.circlekeep.data.ThemeMode
import com.barisdincer.circlekeep.data.ThemePalette

/** Semantic rhythm extras (success / warning) and dark-mode awareness. */
data class CircleExtraColors(
    val isDark: Boolean,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

private val LightExtraColors = CircleExtraColors(
    isDark = false,
    success = Color(0xFF2D7A52),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDCEEE3),
    onSuccessContainer = Color(0xFF103823),
    warning = Color(0xFFA66E1E),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFF8ECD6),
    onWarningContainer = Color(0xFF4A3006),
)

private val DarkExtraColors = CircleExtraColors(
    isDark = true,
    success = Color(0xFF7BC89C),
    onSuccess = Color(0xFF0E3220),
    successContainer = Color(0xFF203D2D),
    onSuccessContainer = Color(0xFFD5EEDD),
    warning = Color(0xFFDFB267),
    onWarning = Color(0xFF3E2906),
    warningContainer = Color(0xFF4A3815),
    onWarningContainer = Color(0xFFF8ECD6),
)

val LocalCircleExtraColors = staticCompositionLocalOf { LightExtraColors }

object CircleTheme {
    val extras: CircleExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCircleExtraColors.current
}

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun CircleKeepTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: ThemePalette = ThemePalette.SAGE,
    content: @Composable () -> Unit,
) {
    val darkTheme = resolveDarkTheme(themeMode)
    val colorScheme = colorSchemeFor(themePalette, darkTheme)
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalCircleExtraColors provides extraColors) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
}
