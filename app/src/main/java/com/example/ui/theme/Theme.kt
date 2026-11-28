package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette

val SpendWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class SpendWiseSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val cardElevated: Color,
    val heroGradientStart: Color,
    val heroGradientMid: Color,
    val heroGradientEnd: Color
)

private fun buildBaseColorScheme(palette: ThemePalette, isDark: Boolean): ColorScheme = when (palette) {
    ThemePalette.EMERALD -> if (isDark) {
        darkColorScheme(
            primary = EmeraldPrimaryDark,
            onPrimary = OnEmeraldDark,
            primaryContainer = EmeraldContainerDark,
            onPrimaryContainer = OnEmeraldContainerDark,
            secondary = SageSecondaryDark,
            onSecondary = OnSageDark,
            secondaryContainer = SageContainerDark,
            onSecondaryContainer = OnSageContainerDark,
            tertiary = GoldTertiaryDark,
            onTertiary = OnGoldDark,
            tertiaryContainer = GoldContainerDark,
            onTertiaryContainer = OnGoldContainerDark,
            background = ObsidianBackgroundDark,
            onBackground = InkOnSurfaceDark,
            surface = CardSurfaceDark,
            onSurface = InkOnSurfaceDark,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = MutedInkDark,
            surfaceContainerLowest = ObsidianBackgroundDark,
            surfaceContainerLow = SurfaceContainerLowDark,
            surfaceContainer = CardSurfaceDark,
            surfaceContainerHigh = SurfaceContainerHighDark,
            surfaceContainerHighest = SurfaceVariantDark,
            outline = OutlineDark,
            outlineVariant = OutlineVariantDark,
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = EmeraldPrimaryLight,
            onPrimary = OnEmeraldLight,
            primaryContainer = EmeraldContainerLight,
            onPrimaryContainer = OnEmeraldContainerLight,
            secondary = SageSecondaryLight,
            onSecondary = OnSageLight,
            secondaryContainer = SageContainerLight,
            onSecondaryContainer = OnSageContainerLight,
            tertiary = GoldTertiaryLight,
            onTertiary = OnGoldLight,
            tertiaryContainer = GoldContainerLight,
            onTertiaryContainer = OnGoldContainerLight,
            background = AlabasterBackgroundLight,
            onBackground = InkOnSurfaceLight,
            surface = CardSurfaceLight,
            onSurface = InkOnSurfaceLight,
            surfaceVariant = SurfaceVariantLight,
            onSurfaceVariant = MutedInkLight,
            surfaceContainerLowest = CardSurfaceLight,
            surfaceContainerLow = SurfaceContainerLowLight,
            surfaceContainer = CardSurfaceLight,
            surfaceContainerHigh = SurfaceContainerHighLight,
            surfaceContainerHighest = SurfaceVariantLight,
            outline = OutlineLight,
            outlineVariant = OutlineVariantLight,
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.SAPPHIRE -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFF7CB7FF),
            onPrimary = Color(0xFF002D63),
            primaryContainer = Color(0xFF103F77),
            onPrimaryContainer = Color(0xFFD6E8FF),
            secondary = Color(0xFF9AC0E5),
            onSecondary = Color(0xFF102E4A),
            secondaryContainer = Color(0xFF1E3C5C),
            onSecondaryContainer = Color(0xFFD8E8F8),
            tertiary = Color(0xFF67D5D2),
            onTertiary = Color(0xFF003736),
            tertiaryContainer = Color(0xFF0C4F4E),
            onTertiaryContainer = Color(0xFFC3F4F2),
            background = Color(0xFF0A1018),
            onBackground = Color(0xFFEAF1FA),
            surface = Color(0xFF121B27),
            onSurface = Color(0xFFEAF1FA),
            surfaceVariant = Color(0xFF1C2938),
            onSurfaceVariant = Color(0xFF99ACC2),
            surfaceContainerLowest = Color(0xFF0A1018),
            surfaceContainerLow = Color(0xFF0F1620),
            surfaceContainer = Color(0xFF121B27),
            surfaceContainerHigh = Color(0xFF192433),
            surfaceContainerHighest = Color(0xFF1F2D40),
            outline = Color(0xFF374A60),
            outlineVariant = Color(0xFF223042),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF1557A0),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9E9FF),
            onPrimaryContainer = Color(0xFF001E44),
            secondary = Color(0xFF3E638C),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE1ECF8),
            onSecondaryContainer = Color(0xFF112A45),
            tertiary = Color(0xFF0E7C7B),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD2F2F1),
            onTertiaryContainer = Color(0xFF002B2B),
            background = Color(0xFFF4F7FB),
            onBackground = Color(0xFF101B29),
            surface = Color.White,
            onSurface = Color(0xFF101B29),
            surfaceVariant = Color(0xFFE8EEF5),
            onSurfaceVariant = Color(0xFF4F5E70),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF9FBFE),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFEDF2F8),
            surfaceContainerHighest = Color(0xFFE5ECF4),
            outline = Color(0xFFC5D0DE),
            outlineVariant = Color(0xFFDCE4EE),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.TERRACOTTA -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFFF9B7A),
            onPrimary = Color(0xFF4C1504),
            primaryContainer = Color(0xFF6B2814),
            onPrimaryContainer = Color(0xFFFFDBD0),
            secondary = Color(0xFFE0B3A3),
            onSecondary = Color(0xFF3F231A),
            secondaryContainer = Color(0xFF533329),
            onSecondaryContainer = Color(0xFFFADFD6),
            tertiary = Color(0xFFF2C66E),
            onTertiary = Color(0xFF3E2900),
            tertiaryContainer = Color(0xFF5A3E07),
            onTertiaryContainer = Color(0xFFFFE5B4),
            background = Color(0xFF150E0C),
            onBackground = Color(0xFFF7ECE8),
            surface = Color(0xFF201613),
            onSurface = Color(0xFFF7ECE8),
            surfaceVariant = Color(0xFF2E201C),
            onSurfaceVariant = Color(0xFFC2A79E),
            surfaceContainerLowest = Color(0xFF150E0C),
            surfaceContainerLow = Color(0xFF1B1210),
            surfaceContainer = Color(0xFF201613),
            surfaceContainerHigh = Color(0xFF291D19),
            surfaceContainerHighest = Color(0xFF33241F),
            outline = Color(0xFF543F39),
            outlineVariant = Color(0xFF382823),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFB5472A),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFDDD3),
            onPrimaryContainer = Color(0xFF3D0E02),
            secondary = Color(0xFF7A5648),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF4E4DD),
            onSecondaryContainer = Color(0xFF2E1911),
            tertiary = Color(0xFFC5851E),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFCEBC8),
            onTertiaryContainer = Color(0xFF372200),
            background = Color(0xFFFAF6F3),
            onBackground = Color(0xFF211612),
            surface = Color.White,
            onSurface = Color(0xFF211612),
            surfaceVariant = Color(0xFFF2E9E4),
            onSurfaceVariant = Color(0xFF68554E),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFDFBF9),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF5ECE7),
            surfaceContainerHighest = Color(0xFFEDE2DC),
            outline = Color(0xFFD8C6BE),
            outlineVariant = Color(0xFFEADDD6),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.AMETHYST -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFB9A3FF),
            onPrimary = Color(0xFF290C7A),
            primaryContainer = Color(0xFF3E2692),
            onPrimaryContainer = Color(0xFFE8E0FF),
            secondary = Color(0xFFC7B8E8),
            onSecondary = Color(0xFF2F234B),
            secondaryContainer = Color(0xFF423561),
            onSecondaryContainer = Color(0xFFE9E1FA),
            tertiary = Color(0xFFF1A7D6),
            onTertiary = Color(0xFF4D153A),
            tertiaryContainer = Color(0xFF662950),
            onTertiaryContainer = Color(0xFFFFD8EF),
            background = Color(0xFF0F0D18),
            onBackground = Color(0xFFF0EDF9),
            surface = Color(0xFF181525),
            onSurface = Color(0xFFF0EDF9),
            surfaceVariant = Color(0xFF242036),
            onSurfaceVariant = Color(0xFFABA3C4),
            surfaceContainerLowest = Color(0xFF0F0D18),
            surfaceContainerLow = Color(0xFF141120),
            surfaceContainer = Color(0xFF181525),
            surfaceContainerHigh = Color(0xFF211D32),
            surfaceContainerHighest = Color(0xFF2A253E),
            outline = Color(0xFF453E5E),
            outlineVariant = Color(0xFF2D2842),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF5D3FD3),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE7DFFF),
            onPrimaryContainer = Color(0xFF1B035E),
            secondary = Color(0xFF6B5A8E),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFECE6F8),
            onSecondaryContainer = Color(0xFF24173D),
            tertiary = Color(0xFFB85D9A),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFCE0F1),
            onTertiaryContainer = Color(0xFF3E0E2F),
            background = Color(0xFFF7F5FC),
            onBackground = Color(0xFF181424),
            surface = Color.White,
            onSurface = Color(0xFF181424),
            surfaceVariant = Color(0xFFEDEAF6),
            onSurfaceVariant = Color(0xFF5D5570),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFBFAFE),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF0EDF8),
            surfaceContainerHighest = Color(0xFFE7E3F3),
            outline = Color(0xFFCCC5DE),
            outlineVariant = Color(0xFFE2DCF0),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.ROSE -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFFF8DB2),
            onPrimary = Color(0xFF520824),
            primaryContainer = Color(0xFF721B3B),
            onPrimaryContainer = Color(0xFFFFD9E4),
            secondary = Color(0xFFE3B1C1),
            onSecondary = Color(0xFF43212D),
            secondaryContainer = Color(0xFF583340),
            onSecondaryContainer = Color(0xFFFCE0E9),
            tertiary = Color(0xFFF2BE89),
            onTertiary = Color(0xFF452806),
            tertiaryContainer = Color(0xFF603B14),
            onTertiaryContainer = Color(0xFFFFE5CC),
            background = Color(0xFF160E12),
            onBackground = Color(0xFFF9EDF1),
            surface = Color(0xFF21161C),
            onSurface = Color(0xFFF9EDF1),
            surfaceVariant = Color(0xFF302129),
            onSurfaceVariant = Color(0xFFC4A3AE),
            surfaceContainerLowest = Color(0xFF160E12),
            surfaceContainerLow = Color(0xFF1C1217),
            surfaceContainer = Color(0xFF21161C),
            surfaceContainerHigh = Color(0xFF2B1D24),
            surfaceContainerHighest = Color(0xFF35252D),
            outline = Color(0xFF573E49),
            outlineVariant = Color(0xFF3A2830),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFAD2E5A),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFDAE6),
            onPrimaryContainer = Color(0xFF3E041A),
            secondary = Color(0xFF7B5260),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF6E3EA),
            onSecondaryContainer = Color(0xFF2F151F),
            tertiary = Color(0xFFC97B36),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFDE6D2),
            onTertiaryContainer = Color(0xFF3A1D03),
            background = Color(0xFFFCF6F8),
            onBackground = Color(0xFF221419),
            surface = Color.White,
            onSurface = Color(0xFF221419),
            surfaceVariant = Color(0xFFF4E9ED),
            onSurfaceVariant = Color(0xFF6B545D),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFDFBFC),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF7ECF0),
            surfaceContainerHighest = Color(0xFFEFE2E7),
            outline = Color(0xFFDCC6CE),
            outlineVariant = Color(0xFFEDDCE2),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.OBSIDIAN_GOLD -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFE7C46F),
            onPrimary = Color(0xFF362600),
            primaryContainer = Color(0xFF4F3B09),
            onPrimaryContainer = Color(0xFFFFEAB5),
            secondary = Color(0xFFC6C9CC),
            onSecondary = Color(0xFF23272A),
            secondaryContainer = Color(0xFF343A3F),
            onSecondaryContainer = Color(0xFFE6E9EC),
            tertiary = Color(0xFF8FD4B6),
            onTertiary = Color(0xFF0A3827),
            tertiaryContainer = Color(0xFF174F3A),
            onTertiaryContainer = Color(0xFFCFF5E5),
            background = Color(0xFF0E1012),
            onBackground = Color(0xFFF2F3F4),
            surface = Color(0xFF171A1D),
            onSurface = Color(0xFFF2F3F4),
            surfaceVariant = Color(0xFF23282D),
            onSurfaceVariant = Color(0xFFA4ABB1),
            surfaceContainerLowest = Color(0xFF0E1012),
            surfaceContainerLow = Color(0xFF131618),
            surfaceContainer = Color(0xFF171A1D),
            surfaceContainerHigh = Color(0xFF202428),
            surfaceContainerHighest = Color(0xFF2A2F35),
            outline = Color(0xFF444B52),
            outlineVariant = Color(0xFF2B3036),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2C3539),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE4E9EC),
            onPrimaryContainer = Color(0xFF111618),
            secondary = Color(0xFF5D666B),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFECEFF1),
            onSecondaryContainer = Color(0xFF1D2326),
            tertiary = Color(0xFFB5892A),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFAEDD0),
            onTertiaryContainer = Color(0xFF332300),
            background = Color(0xFFF6F7F8),
            onBackground = Color(0xFF15191C),
            surface = Color.White,
            onSurface = Color(0xFF15191C),
            surfaceVariant = Color(0xFFEBEEF0),
            onSurfaceVariant = Color(0xFF555E65),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFAFAFB),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF0F2F4),
            surfaceContainerHighest = Color(0xFFE7EAEF),
            outline = Color(0xFFC8CFD4),
            outlineVariant = Color(0xFFDFE4E8),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }
}

private fun applyTextColorTheme(
    scheme: ColorScheme,
    textColorTheme: TextColorTheme,
    isDark: Boolean
): ColorScheme = when (textColorTheme) {
    TextColorTheme.DEFAULT -> scheme
    TextColorTheme.CLASSIC -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFFAFAFA),
            onSurface = Color(0xFFFAFAFA),
            onSurfaceVariant = Color(0xFFB4B4BC)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF18181B),
            onSurface = Color(0xFF18181B),
            onSurfaceVariant = Color(0xFF52525B)
        )
    }
    TextColorTheme.NAVY -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFE6F0FA),
            onSurface = Color(0xFFE6F0FA),
            onSurfaceVariant = Color(0xFF98B4D4)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF0F2540),
            onSurface = Color(0xFF0F2540),
            onSurfaceVariant = Color(0xFF45607D)
        )
    }
    TextColorTheme.WARM -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFF7EFE7),
            onSurface = Color(0xFFF7EFE7),
            onSurfaceVariant = Color(0xFFC7B4A3)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF2B1D14),
            onSurface = Color(0xFF2B1D14),
            onSurfaceVariant = Color(0xFF6B5344)
        )
    }
    TextColorTheme.FOREST -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFE3F5EC),
            onSurface = Color(0xFFE3F5EC),
            onSurfaceVariant = Color(0xFF94BBA8)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF0E291F),
            onSurface = Color(0xFF0E291F),
            onSurfaceVariant = Color(0xFF436357)
        )
    }
    TextColorTheme.HIGH_CONTRAST -> if (isDark) {
        scheme.copy(
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFFD6DCE0)
        )
    } else {
        scheme.copy(
            onBackground = Color.Black,
            onSurface = Color.Black,
            onSurfaceVariant = Color(0xFF2D3338)
        )
    }
}

private fun buildHeroGradient(palette: ThemePalette): Triple<Color, Color, Color> = when (palette) {
    ThemePalette.EMERALD -> Triple(Color(0xFF083D2F), Color(0xFF0D5B45), Color(0xFF157A5E))
    ThemePalette.SAPPHIRE -> Triple(Color(0xFF0C2E5E), Color(0xFF144B8F), Color(0xFF1C6BB5))
    ThemePalette.TERRACOTTA -> Triple(Color(0xFF6E2614), Color(0xFF9B3B21), Color(0xFFC25433))
    ThemePalette.AMETHYST -> Triple(Color(0xFF2E1A6B), Color(0xFF4B2FA6), Color(0xFF6947C9))
    ThemePalette.ROSE -> Triple(Color(0xFF6B1636), Color(0xFF96254E), Color(0xFFBD3968))
    ThemePalette.OBSIDIAN_GOLD -> Triple(Color(0xFF181C1F), Color(0xFF2A3136), Color(0xFF5A4820))
}

private fun buildSemanticColors(palette: ThemePalette, isDark: Boolean): SpendWiseSemanticColors {
    val (gStart, gMid, gEnd) = buildHeroGradient(palette)
    return if (isDark) {
        SpendWiseSemanticColors(
            income = IncomeGreenDark,
            incomeContainer = IncomeContainerDark,
            expense = ExpenseRedDark,
            expenseContainer = ExpenseContainerDark,
            warning = WarningAmberDark,
            warningContainer = WarningContainerDark,
            cardElevated = CardSurfaceDark,
            heroGradientStart = gStart,
            heroGradientMid = gMid,
            heroGradientEnd = gEnd
        )
    } else {
        SpendWiseSemanticColors(
            income = IncomeGreenLight,
            incomeContainer = IncomeContainerLight,
            expense = ExpenseRedLight,
            expenseContainer = ExpenseContainerLight,
            warning = WarningAmberLight,
            warningContainer = WarningContainerLight,
            cardElevated = CardSurfaceLight,
            heroGradientStart = gStart,
            heroGradientMid = gMid,
            heroGradientEnd = gEnd
        )
    }
}

val LocalSpendWiseColors = staticCompositionLocalOf {
    buildSemanticColors(ThemePalette.EMERALD, isDark = false)
}

object SpendWiseThemeExtras {
    val colors: SpendWiseSemanticColors
        @Composable
        get() = LocalSpendWiseColors.current
}

@Composable
fun SpendWiseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: ThemePalette = ThemePalette.EMERALD,
    textColorTheme: TextColorTheme = TextColorTheme.DEFAULT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val baseScheme = buildBaseColorScheme(themePalette, isDark)
    val colorScheme = applyTextColorTheme(baseScheme, textColorTheme, isDark)
    val semanticColors = buildSemanticColors(themePalette, isDark)

    CompositionLocalProvider(LocalSpendWiseColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SpendWiseTypography,
            shapes = SpendWiseShapes,
            content = content
        )
    }
}
