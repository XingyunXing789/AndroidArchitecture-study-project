package com.xingyun.studytracker.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = IndigoPrimary,
    secondary = TealSecondary,
    surface = SurfaceLight,
    background = BackgroundLight,
)

private val DarkColors = darkColorScheme(
    primary = IndigoLight,
    secondary = TealLight,
    surface = SurfaceDark,
    background = BackgroundDark,
)

/**
 * The single theme entry point. Every screen is wrapped in this composable,
 * so changing colors / typography happens only in :core:designsystem.
 */
@Composable
fun StudyTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = StudyTrackerTypography,
        content = content,
    )
}
