package com.m3waifu.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Violet → pink Material 3 Expressive palette (used when dynamic color is off or unavailable). */
private val LightColors = lightColorScheme(
    primary = Color(0xFF6A3DE8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DDFF),
    onPrimaryContainer = Color(0xFF1F005C),
    inversePrimary = Color(0xFFCFBDFE),
    secondary = Color(0xFFB9317B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD8E8),
    onSecondaryContainer = Color(0xFF3E0023),
    tertiary = Color(0xFFB25A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC2),
    onTertiaryContainer = Color(0xFF3A1A00),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDF8FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFDF8FF),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFE7E0EB),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF4EFF4),
    surfaceBright = Color(0xFFFDF8FF),
    surfaceDim = Color(0xFFDDD8E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF1ECF4),
    surfaceContainerHigh = Color(0xFFEBE6EE),
    surfaceContainerHighest = Color(0xFFE6E1E9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFCFBDFE),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F2BB0),
    onPrimaryContainer = Color(0xFFE9DDFF),
    inversePrimary = Color(0xFF6A3DE8),
    secondary = Color(0xFFFFB0CF),
    onSecondary = Color(0xFF66003B),
    secondaryContainer = Color(0xFF8E1D57),
    onSecondaryContainer = Color(0xFFFFD9E6),
    tertiary = Color(0xFFFFB77C),
    onTertiary = Color(0xFF4D2600),
    tertiaryContainer = Color(0xFF6E3900),
    onTertiaryContainer = Color(0xFFFFDCC2),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF15121C),
    onBackground = Color(0xFFE7E0EC),
    surface = Color(0xFF15121C),
    onSurface = Color(0xFFE7E0EC),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE7E0EC),
    inverseOnSurface = Color(0xFF313033),
    surfaceBright = Color(0xFF3B3745),
    surfaceDim = Color(0xFF15121C),
    surfaceContainerLowest = Color(0xFF0F0D15),
    surfaceContainerLow = Color(0xFF1D1A24),
    surfaceContainer = Color(0xFF211E28),
    surfaceContainerHigh = Color(0xFF2B2833),
    surfaceContainerHighest = Color(0xFF36333E),
)

@Composable
fun M3WaifuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
