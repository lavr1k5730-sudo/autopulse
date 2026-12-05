package com.autopulse.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.ThemeMode

@Immutable
data class PulsePalette(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardHigh: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentContainer: Color,
    val lpg: Color,
    val petrol: Color,
    val diesel: Color,
    val cng: Color,
    val electric: Color,
    val service: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val DarkPulsePalette = PulsePalette(
    isDark = true,
    bg = Color(0xFF0A0E15),
    card = Color(0xFF131924),
    cardHigh = Color(0xFF1A2230),
    border = Color(0xFF253042),
    textPrimary = Color(0xFFEDF2F7),
    textSecondary = Color(0xFF8C9BB0),
    accent = Color(0xFF38BDF8),
    accentContainer = Color(0xFF0D3248),
    lpg = Color(0xFF34D399),
    petrol = Color(0xFFFB923C),
    diesel = Color(0xFF38BDF8),
    cng = Color(0xFF2DD4BF),
    electric = Color(0xFFA78BFA),
    service = Color(0xFFF472B6),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
)

val LightPulsePalette = PulsePalette(
    isDark = false,
    bg = Color(0xFFF3F6FA),
    card = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFEEF3F9),
    border = Color(0xFFDCE4EF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF5A6B82),
    accent = Color(0xFF0284C7),
    accentContainer = Color(0xFFE0F2FE),
    lpg = Color(0xFF059669),
    petrol = Color(0xFFEA580C),
    diesel = Color(0xFF0284C7),
    cng = Color(0xFF0D9488),
    electric = Color(0xFF7C3AED),
    service = Color(0xFFDB2777),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
)

val LocalPulseColors = staticCompositionLocalOf { DarkPulsePalette }

object PulseTheme {
    val colors: PulsePalette
        @Composable
        get() = LocalPulseColors.current
}

fun FuelType.accentColor(palette: PulsePalette): Color = when (this) {
    FuelType.LPG -> palette.lpg
    FuelType.PETROL -> palette.petrol
    FuelType.DIESEL -> palette.diesel
    FuelType.CNG -> palette.cng
    FuelType.ELECTRIC -> palette.electric
}

fun ExpenseCategory.accentColor(palette: PulsePalette): Color = when (this) {
    ExpenseCategory.MAINTENANCE -> palette.accent
    ExpenseCategory.LPG_SERVICE -> palette.lpg
    ExpenseCategory.REPAIR -> palette.danger
    ExpenseCategory.TIRES -> palette.warning
    ExpenseCategory.INSURANCE -> palette.electric
    ExpenseCategory.TAX_FINES -> palette.petrol
    ExpenseCategory.WASH_CARE -> palette.cng
    ExpenseCategory.PARKING_TOLLS -> palette.textSecondary
    ExpenseCategory.ACCESSORIES -> palette.service
    ExpenseCategory.OTHER -> palette.textSecondary
}

@Composable
fun AutoPulseTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (dark) DarkPulsePalette else LightPulsePalette

    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF001624),
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = Color(0xFFCDEEFF),
            secondary = palette.lpg,
            onSecondary = Color(0xFF002114),
            tertiary = palette.petrol,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.bg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardHigh,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.bg,
            surfaceContainerLow = palette.card,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.cardHigh,
            surfaceContainerHighest = Color(0xFF222C3D),
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = Color(0xFF082F49),
            secondary = palette.lpg,
            onSecondary = Color.White,
            tertiary = palette.petrol,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.bg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardHigh,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = palette.card,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.cardHigh,
            surfaceContainerHighest = Color(0xFFE2E8F0),
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(LocalPulseColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography(),
            content = content,
        )
    }
}
