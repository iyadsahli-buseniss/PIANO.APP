package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.view.WindowCompat

private val KlaviaDarkColorScheme = darkColorScheme(
    primary = StudioGold,
    onPrimary = ObsidianBg,
    primaryContainer = StudioGoldSoft,
    onPrimaryContainer = StudioGold,
    secondary = StudioCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = StudioCyanSoft,
    onSecondaryContainer = StudioCyan,
    tertiary = StudioViolet,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = StudioSurface,
    onSurface = InkPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = GlassBorder,
    error = StudioRose,
    onError = ObsidianBg
)

val KlaviaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KlaviaTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = KlaviaDarkColorScheme,
        typography = Typography,
        shapes = KlaviaShapes,
        content = content
    )
}
