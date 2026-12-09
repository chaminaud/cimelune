package com.solarsearch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SunColors {
    val Sun = Color(0xFFFFB300)
    val SunHidden = Color(0xFF9E9E9E)
    val Sunrise = Color(0xFFFFD54F)
    val Sunset = Color(0xFFFF7043)
    val Summer = Color(0xFFFF8A65)
    val Winter = Color(0xFF64B5F6)
    val Terrain = Color(0xFF6D7B6A)
    val TerrainEdge = Color(0xFF3E4A3C)
    val SkyTop = Color(0xFF1E3A6E)
    val SkyBottom = Color(0xFF9CC3E6)
    val Moon = Color(0xFFE3ECF5)
    val MoonDark = Color(0xFF37474F)
    val MoonPath = Color(0xFFB0BEC5)
    val Shadow = Color(0xFF1A1A2E)
}

private val Light = lightColorScheme(
    primary = Color(0xFFB26A00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDB5),
    onPrimaryContainer = Color(0xFF2B1700),
    secondary = Color(0xFF3F5F90),
    secondaryContainer = Color(0xFFD6E3FF),
    surface = Color(0xFFFFFBF7),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB95C),
    onPrimary = Color(0xFF462A00),
    primaryContainer = Color(0xFF653E00),
    onPrimaryContainer = Color(0xFFFFDDB5),
    secondary = Color(0xFFA9C7FF),
    secondaryContainer = Color(0xFF26477A),
    surface = Color(0xFF15130F),
)

@Composable
fun SolarSearchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
