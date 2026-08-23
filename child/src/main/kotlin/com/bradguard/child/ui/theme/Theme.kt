package com.bradguard.child.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Slate = Color(0xFF607D8B)
private val SlateDark = Color(0xFF37474F)

private val LightColors = lightColorScheme(primary = Slate, secondary = SlateDark)
private val DarkColors = darkColorScheme(primary = Slate, secondary = SlateDark)

@Composable
fun BradGuardChildTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
