package com.gabriel.vyro

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val VyroPink = Color(0xFFE52AAE)
val VyroPurple = Color(0xFF8126A8)
val VyroBackground = Color(0xFF100812)
val VyroSurface = Color(0xFF211326)

@Composable
fun VyroTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = VyroPink,
        secondary = Color(0xFFB85AD8),
        background = VyroBackground,
        surface = VyroSurface,
        onPrimary = Color.White,
        onBackground = Color(0xFFF8F2FA),
        onSurface = Color(0xFFF8F2FA)
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
