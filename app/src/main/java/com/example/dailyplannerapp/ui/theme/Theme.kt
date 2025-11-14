package com.example.dailyplannerapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.dailyplanner.ui.theme.BlueAccent
import com.example.dailyplanner.ui.theme.BlueLight
import com.example.dailyplanner.ui.theme.DarkBackground
import com.example.dailyplanner.ui.theme.DarkText
import com.example.dailyplanner.ui.theme.LightBackground
import com.example.dailyplanner.ui.theme.LightText

private val DarkColors = darkColorScheme(
    primary = BlueLight,
    onPrimary = DarkText,
    background = DarkBackground,
    onBackground = DarkText,
)

private val LightColors = lightColorScheme(
    primary = BlueAccent,
    onPrimary = LightText,
    background = LightBackground,
    onBackground = LightText,
)

@Composable
fun DailyPlannerAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        // The parameter now correctly uses the 'Shapes' object instance
        // This assumes 'Shapes' is defined in a 'Shape.kt' file.
        shapes = Shapes,
        content = content
    )
}
