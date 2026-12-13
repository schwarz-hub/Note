package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkPlannerColorScheme = darkColorScheme(
    primary = AmberAccent,
    onPrimary = ObsidianBackground,
    secondary = AmberAccentMuted,
    onSecondary = IvoryText,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = LeatherSurface,
    onSurface = IvoryText,
    surfaceVariant = PageCardTop,
    onSurfaceVariant = MutedText,
    outline = SubtleDivider,
)

@Composable
fun DarkPlannerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkPlannerColorScheme,
        typography = PlannerTypography,
        content = content,
    )
}
