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

private val Ink = Color(0xFF17213B)
private val Paper = Color(0xFFF5F7FC)
internal val InkBlue = Color(0xFF3649C5)
internal val DeepBlue = Color(0xFF25359C)
private val AccentSoft = Color(0xFFE8ECFF)
private val Warn = Color(0xFF9A3412)

private val LightColors = lightColorScheme(
    primary = InkBlue,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Ink,
    secondaryContainer = Color(0xFFDCF4F0),
    onSecondaryContainer = Color(0xFF064B47),
    secondary = Color(0xFF086B65),
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurfaceVariant = Color(0xFF4F5C74),
    outline = Color(0xFF707C95),
    outlineVariant = Color(0xFFDFE5F0),
    surfaceContainerLow = Paper,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    onSurface = Ink,
    error = Warn,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBBC7FF),
    onPrimary = Color(0xFF142052),
    primaryContainer = Color(0xFF283865),
    onPrimaryContainer = Color(0xFFE6EBFF),
    secondary = Color(0xFF89DFD4),
    onSecondary = Color(0xFF003732),
    background = Color(0xFF101629),
    onBackground = Color(0xFFF0F4FF),
    surface = Color(0xFF1B243B),
    surfaceContainerLow = Color(0xFF141D32),
    surfaceContainer = Color(0xFF1B243B),
    surfaceContainerHigh = Color(0xFF26314D),
    secondaryContainer=Color(0xFF163F40),
    onSecondaryContainer=Color(0xFFACF2E9),
    onSurfaceVariant = Color(0xFFB8C5DC),
    outline = Color(0xFF93A2C1),
    outlineVariant = Color(0xFF33415F),
    onSurface = Color(0xFFF0F4FF),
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
        lineHeight = 26.sp,
        letterSpacing = (-.35).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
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
