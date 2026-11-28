package com.smartpcboost.mobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF0D1117)
val CardBg = Color(0xFF161B22)
val Neon = Color(0xFF00D4FF)
val Purple = Color(0xFF8B5CF6)
val Green = Color(0xFF39FF88)
val Red = Color(0xFFFF5C7A)
val Muted = Color(0xFF8B949E)

@Composable
fun SpbTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(primary = Purple, secondary = Neon, tertiary = Green, background = Bg, surface = CardBg,
        onBackground = Color(0xFFE6EDF3), onSurface = Color(0xFFE6EDF3)),
    content = content
)
