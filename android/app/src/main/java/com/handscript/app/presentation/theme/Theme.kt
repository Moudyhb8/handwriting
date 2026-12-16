package com.handscript.app.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF171A2C)
private val Paper = Color(0xFFF4F5FA)
private val Accent = Color(0xFF4058DA)
private val AccentSoft = Color(0xFFE6EBFF)
private val Warn = Color(0xFF9A3412)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Ink,
    secondaryContainer = AccentSoft,
    onSecondaryContainer = Ink,
    secondary = Color(0xFF3D4F5F),
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurfaceVariant = Color(0xFF646A80),
    outlineVariant = Color(0xFFE0E3EF),
    surfaceContainerLow = Color(0xFFF4F5FA),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    onSurface = Ink,
    error = Warn,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFADBFFF),
    onPrimary = Color(0xFF142052),
    primaryContainer = Color(0xFF4058DA),
    onPrimaryContainer = Color(0xFFE6EBFF),
    secondary = Color(0xFFB7C5D1),
    onSecondary = Color(0xFF22303B),
    background = Color(0xFF101118),
    onBackground = Color(0xFFE8EEF2),
    surface = Color(0xFF1E202B),
    secondaryContainer=Color(0xFF323959),
    onSecondaryContainer=Color(0xFFDFE5FF),
    onSurfaceVariant = Color(0xFFA8B0CC),
    outlineVariant = Color(0xFF363B52),
    onSurface = Color(0xFFE8EEF2),
    error = Color(0xFFFFB4A1),
)

private val AppTypography = androidx.compose.material3.Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    ),
)

@Composable
fun HandScriptTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
