package com.stark.calendar.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = StarkAccent,
    secondary = StarkAccentMuted,
    tertiary = StarkHoliday,
    background = StarkBackground,
    surface = StarkSurface,
    surfaceVariant = StarkSurfaceElevated,
    onPrimary = StarkBackground,
    onSecondary = StarkBackground,
    onTertiary = StarkBackground,
    onBackground = StarkOnSurfacePrimary,
    onSurface = StarkOnSurfacePrimary,
    onSurfaceVariant = StarkOnSurfaceSecondary,
    outline = StarkDivider,
    error = StarkDestructive
)

private val StarkShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun StarkCalendarTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StarkShapes,
        content = content
    )
}
