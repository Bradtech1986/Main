package com.bradguard.parent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BradGuardBlue = Color(0xFF1565C0)
private val BradGuardBlueDark = Color(0xFF0D47A1)

private val LightColors = lightColorScheme(primary = BradGuardBlue, secondary = BradGuardBlueDark, onPrimary = Color.White)
private val DarkColors = darkColorScheme(primary = BradGuardBlue, secondary = BradGuardBlueDark, onPrimary = Color.White)

@Composable
fun BradGuardParentTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
