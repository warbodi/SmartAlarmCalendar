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

// Blue Schemes
private val DarkBlueColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF0D47A1),
    primaryContainer = Color(0xFF1565C0),
    onPrimaryContainer = Color(0xFFE3F2FD),
    secondary = Color(0xFF80DEEA),
    surfaceVariant = Color(0xFF263238),
    onSurfaceVariant = Color(0xFFCFD8DC)
)

private val LightBlueColorScheme = lightColorScheme(
    primary = Color(0xFF1976D2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBBDEFB),
    onPrimaryContainer = Color(0xFF0D47A1),
    secondary = Color(0xFF00ACC1),
    surfaceVariant = Color(0xFFECEFF1)
)

// Green Schemes
private val DarkGreenColorScheme = darkColorScheme(
    primary = Color(0xFFA5D6A7),
    onPrimary = Color(0xFF1B5E20),
    primaryContainer = Color(0xFF2E7D32),
    onPrimaryContainer = Color(0xFFE8F5E9),
    secondary = Color(0xFF80CBC4),
    surfaceVariant = Color(0xFF1B2E1C),
    onSurfaceVariant = Color(0xFFC8E6C9)
)

private val LightGreenColorScheme = lightColorScheme(
    primary = Color(0xFF388E3C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF1B5E20),
    secondary = Color(0xFF00897B),
    surfaceVariant = Color(0xFFE8F5E9)
)

// Red Schemes
private val DarkRedColorScheme = darkColorScheme(
    primary = Color(0xFFEF9A9A),
    onPrimary = Color(0xFFB71C1C),
    primaryContainer = Color(0xFFC62828),
    onPrimaryContainer = Color(0xFFFFEBEE),
    secondary = Color(0xFFFFAB91),
    surfaceVariant = Color(0xFF2C1B1D),
    onSurfaceVariant = Color(0xFFFFCDD2)
)

private val LightRedColorScheme = lightColorScheme(
    primary = Color(0xFFD32F2F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFCDD2),
    onPrimaryContainer = Color(0xFFB71C1C),
    secondary = Color(0xFFF4511E),
    surfaceVariant = Color(0xFFFFEBEE)
)

// Orange Schemes
private val DarkOrangeColorScheme = darkColorScheme(
    primary = Color(0xFFFFCC80),
    onPrimary = Color(0xFFE65100),
    primaryContainer = Color(0xFFEF6C00),
    onPrimaryContainer = Color(0xFFFFF3E0),
    secondary = Color(0xFFFFB74D),
    surfaceVariant = Color(0xFF2E2218),
    onSurfaceVariant = Color(0xFFFFE0B2)
)

private val LightOrangeColorScheme = lightColorScheme(
    primary = Color(0xFFF57C00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE0B2),
    onPrimaryContainer = Color(0xFFE65100),
    secondary = Color(0xFFFB8C00),
    surfaceVariant = Color(0xFFFFF3E0)
)

@Composable
fun SmartAlarmCalendarTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        "dark", "pure_black" -> true
        "light" -> false
        else -> isSystemDark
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
        "pure_black" -> {
            val baseDark = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context)
            } else {
                DarkColorScheme
            }
            baseDark.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceDim = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainer = Color(0xFF121212),
                surfaceContainerHigh = Color(0xFF1A1A1A),
                surfaceContainerHighest = Color(0xFF222222),
                surfaceVariant = Color(0xFF141414)
            )
        }
        "blue" -> if (darkTheme) DarkBlueColorScheme else LightBlueColorScheme
        "green" -> if (darkTheme) DarkGreenColorScheme else LightGreenColorScheme
        "red" -> if (darkTheme) DarkRedColorScheme else LightRedColorScheme
        "orange" -> if (darkTheme) DarkOrangeColorScheme else LightOrangeColorScheme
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
