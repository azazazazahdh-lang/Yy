package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val VamosDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = ObsidianDeep,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanBright,
    secondary = VioletShizuku,
    onSecondary = InkPrimary,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = InkPrimary,
    tertiary = EmeraldOnline,
    onTertiary = ObsidianDeep,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnline,
    background = ObsidianDeep,
    onBackground = InkPrimary,
    surface = ObsidianBase,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianCardHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CrimsonAlert,
    onError = ObsidianDeep,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

val VamosShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun VamosCloudTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = VamosDarkColorScheme,
        typography = VamosTypography,
        shapes = VamosShapes,
        content = content
    )
}
