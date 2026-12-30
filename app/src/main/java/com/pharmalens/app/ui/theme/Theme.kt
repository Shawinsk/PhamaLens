package com.pharmalens.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val PharmaLightColorScheme = lightColorScheme(
    primary = PharmaColors.DeepTeal,
    onPrimary = PharmaColors.White,
    primaryContainer = PharmaColors.SoftLime,
    onPrimaryContainer = PharmaColors.NewRxText,
    secondary = PharmaColors.MutedSage,
    onSecondary = PharmaColors.White,
    secondaryContainer = PharmaColors.PackMatchedBg,
    onSecondaryContainer = PharmaColors.PackMatchedText,
    background = PharmaColors.WarmOffWhite,
    onBackground = PharmaColors.DarkInk,
    surface = PharmaColors.White,
    onSurface = PharmaColors.DarkInk,
    surfaceVariant = PharmaColors.SubtleTint,
    onSurfaceVariant = PharmaColors.MutedSage,
    outline = PharmaColors.LightSage
)

@Composable
fun PharmaLensTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PharmaLightColorScheme,
        typography = PharmaTypography,
        content = content
    )
}
