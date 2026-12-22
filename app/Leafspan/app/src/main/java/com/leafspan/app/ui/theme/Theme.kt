package com.leafspan.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Lighter green palette. To make it lighter or darker, change LeafGreen only.
val LeafGreen = Color(0xFF43A047)
val LeafDark = Color(0xFF2E7D32)
val LeafMint = Color(0xFFE8F5E9)
val LeafBackground = Color(0xFFF6FBF6)
val Ink = Color(0xFF1C2B1E)
val InkSoft = Color(0xFF5B6B5D)
val WarningAmber = Color(0xFFF2A81D)

private val LeafspanColors = lightColorScheme(
    primary = LeafGreen,
    onPrimary = Color.White,
    primaryContainer = LeafMint,
    onPrimaryContainer = LeafDark,
    background = LeafBackground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF9DB59E),
)

@Composable
fun LeafspanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LeafspanColors,
        typography = Typography(),
        content = content,
    )
}
