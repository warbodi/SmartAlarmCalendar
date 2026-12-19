package com.warbodi.smartalarmcalendar.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

private val BlueColorScheme = lightColorScheme(
    primary = Color(0xFF1E88E5),
    secondary = Color(0xFF546E7A),
    tertiary = Color(0xFF00ACC1)
)

private val GreenColorScheme = lightColorScheme(
    primary = Color(0xFF43A047),
    secondary = Color(0xFF558B2F),
    tertiary = Color(0xFF00897B)
)

private val RedColorScheme = lightColorScheme(
    primary = Color(0xFFE53935),
    secondary = Color(0xFFD81B60),
    tertiary = Color(0xFFFB8C00)
)

private val OrangeColorScheme = lightColorScheme(
    primary = Color(0xFFFB8C00),
    secondary = Color(0xFFF4511E),
    tertiary = Color(0xFF6D4C41)
)

@Composable
fun SmartAlarmCalendarTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when (themeMode) {
        "system", "dynamic" -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) DarkColorScheme else LightColorScheme
            }
        }
        "blue" -> BlueColorScheme
        "green" -> GreenColorScheme
        "red" -> RedColorScheme
        "orange" -> OrangeColorScheme
        "dark" -> DarkColorScheme
        "light" -> LightColorScheme
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) DarkColorScheme else LightColorScheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
