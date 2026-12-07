package com.example.medplan.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val Teal = Color(0xFF0F6E6B)
private val TealLight = Color(0xFF8FE0D8)
private val Ivory = Color(0xFFF6F1E8)
private val Paper = Color(0xFFFFFBF5)
private val Ink = Color(0xFF1C2430)
private val Night = Color(0xFF101614)
private val NightPaper = Color(0xFF17201D)

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC7EBE6),
    onPrimaryContainer = Color(0xFF00201E),
    secondary = Color(0xFF8A5A2A),
    onSecondary = Color.White,
    background = Ivory,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7DDD0),
    onSurfaceVariant = Color(0xFF5C6570),
    outline = Color(0xFFD5CBBE),
)

private val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = Color(0xFF003734),
    primaryContainer = Color(0xFF0F4F4C),
    onPrimaryContainer = Color(0xFFC7EBE6),
    secondary = Color(0xFFE6B15A),
    onSecondary = Color(0xFF3D2600),
    background = Night,
    onBackground = Color(0xFFE6E4DE),
    surface = NightPaper,
    onSurface = Color(0xFFE6E4DE),
    surfaceVariant = Color(0xFF2A3531),
    onSurfaceVariant = Color(0xFFB7C2BC),
    outline = Color(0xFF3D4A45),
)

object MedPalette {
    val taken = Color(0xFF2F7D57)
    val takenDark = Color(0xFF8FCBAA)
    val missed = Color(0xFFB86E00)
    val missedDark = Color(0xFFE6B15A)
}

@Composable
fun takenColor(): Color = if (isSystemInDarkTheme()) MedPalette.takenDark else MedPalette.taken

@Composable
fun missedColor(): Color = if (isSystemInDarkTheme()) MedPalette.missedDark else MedPalette.missed

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 44.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
)

@Composable
fun MedPlanTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
