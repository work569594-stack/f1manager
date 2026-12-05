package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GharKhataColors(
    val bg: Color,
    val bgGradTop: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val primary: Color,
    val primary2: Color,
    val primaryDark: Color,
    val primarySoft: Color,
    val gold: Color,
    val goldDark: Color,
    val violet: Color,
    val violetSoft: Color,
    val blue: Color,
    val blueSoft: Color,
    val income: Color,
    val expense: Color,
    val expenseSoft: Color,
    val text: Color,
    val textSoft: Color,
    val border: Color,
    val danger: Color,
    val isDark: Boolean
)

val LightGharColors = GharKhataColors(
    bg = BgLight,
    bgGradTop = BgGradTopLight,
    surface = SurfaceLight,
    surfaceAlt = SurfaceAltLight,
    primary = PrimaryLightTheme,
    primary2 = Primary2Light,
    primaryDark = PrimaryDarkLight,
    primarySoft = PrimarySoftLight,
    gold = GoldLight,
    goldDark = GoldDark,
    violet = VioletLightTheme,
    violetSoft = VioletSoftLight,
    blue = BlueLightTheme,
    blueSoft = BlueSoftLight,
    income = IncomeLight,
    expense = ExpenseLight,
    expenseSoft = ExpenseSoftLight,
    text = TextLight,
    textSoft = TextSoftLight,
    border = BorderLight,
    danger = DangerLight,
    isDark = false
)

val DarkGharColors = GharKhataColors(
    bg = BgDark,
    bgGradTop = BgGradTopDark,
    surface = SurfaceDark,
    surfaceAlt = SurfaceAltDark,
    primary = PrimaryDarkTheme,
    primary2 = Primary2Dark,
    primaryDark = PrimaryDarkDark,
    primarySoft = PrimarySoftDark,
    gold = GoldDarkTheme,
    goldDark = GoldDark,
    violet = VioletDarkTheme,
    violetSoft = VioletSoftDark,
    blue = BlueDarkTheme,
    blueSoft = BlueSoftDark,
    income = IncomeDark,
    expense = ExpenseDark,
    expenseSoft = ExpenseSoftDark,
    text = TextDark,
    textSoft = TextSoftDark,
    border = BorderDark,
    danger = DangerDark,
    isDark = true
)

val LocalGharColors = staticCompositionLocalOf { LightGharColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLightTheme,
    onPrimary = Color.White,
    primaryContainer = PrimarySoftLight,
    onPrimaryContainer = PrimaryDarkLight,
    secondary = GoldLight,
    onSecondary = GoldTextDark,
    tertiary = VioletLightTheme,
    background = BgLight,
    onBackground = TextLight,
    surface = SurfaceLight,
    onSurface = TextLight,
    surfaceVariant = SurfaceAltLight,
    onSurfaceVariant = TextSoftLight,
    outline = BorderLight,
    error = DangerLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDarkTheme,
    onPrimary = Color(0xFF042214),
    primaryContainer = PrimarySoftDark,
    onPrimaryContainer = TextDark,
    secondary = GoldDarkTheme,
    onSecondary = GoldTextDark,
    tertiary = VioletDarkTheme,
    background = BgDark,
    onBackground = TextDark,
    surface = SurfaceDark,
    onSurface = TextDark,
    surfaceVariant = SurfaceAltDark,
    onSurfaceVariant = TextSoftDark,
    outline = BorderDark,
    error = DangerDark,
    onError = Color(0xFF2B0000)
)

private val GharShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun GharKhataTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val gharColors = if (darkTheme) DarkGharColors else LightGharColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalGharColors provides gharColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GharKhataTypography,
            shapes = GharShapes,
            content = content
        )
    }
}
