package com.mealprep.crockpot.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Terracotta = Color(0xFFC0562B)
private val TerracottaDark = Color(0xFF8A3D1C)
private val Sage = Color(0xFF6B8F71)
private val CreamBackground = Color(0xFFFCF7F0)

private val LightColors = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    secondary = Sage,
    background = CreamBackground,
    surface = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8895F),
    secondary = Sage,
)

@Composable
fun CrockpotPlannerTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
