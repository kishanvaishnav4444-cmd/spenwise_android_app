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
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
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
    val heroGradientEnd: Color,
    val iconAccent: Color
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

    ThemePalette.OCEAN_TEAL -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFF5AD8E0),
            onPrimary = Color(0xFF00363A),
            primaryContainer = Color(0xFF004F55),
            onPrimaryContainer = Color(0xFFC2F5F8),
            secondary = Color(0xFF9ACBD0),
            onSecondary = Color(0xFF0E3337),
            secondaryContainer = Color(0xFF20484C),
            onSecondaryContainer = Color(0xFFD5EFF2),
            tertiary = Color(0xFF6FE0B4),
            onTertiary = Color(0xFF003824),
            tertiaryContainer = Color(0xFF0B5239),
            onTertiaryContainer = Color(0xFFC4F7E2),
            background = Color(0xFF091315),
            onBackground = Color(0xFFE8F4F5),
            surface = Color(0xFF101E21),
            onSurface = Color(0xFFE8F4F5),
            surfaceVariant = Color(0xFF1A2D31),
            onSurfaceVariant = Color(0xFF95B3B8),
            surfaceContainerLowest = Color(0xFF091315),
            surfaceContainerLow = Color(0xFF0D191C),
            surfaceContainer = Color(0xFF101E21),
            surfaceContainerHigh = Color(0xFF17272B),
            surfaceContainerHighest = Color(0xFF1E3237),
            outline = Color(0xFF344F54),
            outlineVariant = Color(0xFF203539),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0B6E75),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFCEF2F5),
            onPrimaryContainer = Color(0xFF002629),
            secondary = Color(0xFF3B6E73),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFDCEFF1),
            onSecondaryContainer = Color(0xFF102C2F),
            tertiary = Color(0xFF1E8E6E),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD2F4E9),
            onTertiaryContainer = Color(0xFF042B20),
            background = Color(0xFFF3F9FA),
            onBackground = Color(0xFF0E1D20),
            surface = Color.White,
            onSurface = Color(0xFF0E1D20),
            surfaceVariant = Color(0xFFE5F0F2),
            onSurfaceVariant = Color(0xFF4B6266),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FCFC),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFEBF4F5),
            surfaceContainerHighest = Color(0xFFE1ECEE),
            outline = Color(0xFFBFD3D6),
            outlineVariant = Color(0xFFD8E6E8),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.MIDNIGHT_INDIGO -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFF9FB2FF),
            onPrimary = Color(0xFF101F6B),
            primaryContainer = Color(0xFF24358E),
            onPrimaryContainer = Color(0xFFDEE4FF),
            secondary = Color(0xFFB3BDE8),
            onSecondary = Color(0xFF1D274D),
            secondaryContainer = Color(0xFF303B66),
            onSecondaryContainer = Color(0xFFE0E5FA),
            tertiary = Color(0xFF7EC8F2),
            onTertiary = Color(0xFF04324A),
            tertiaryContainer = Color(0xFF144966),
            onTertiaryContainer = Color(0xFFD1EEFF),
            background = Color(0xFF0B0E1A),
            onBackground = Color(0xFFECEFFA),
            surface = Color(0xFF131829),
            onSurface = Color(0xFFECEFFA),
            surfaceVariant = Color(0xFF1F263D),
            onSurfaceVariant = Color(0xFFA0A9C9),
            surfaceContainerLowest = Color(0xFF0B0E1A),
            surfaceContainerLow = Color(0xFF101423),
            surfaceContainer = Color(0xFF131829),
            surfaceContainerHigh = Color(0xFF1B2136),
            surfaceContainerHighest = Color(0xFF232B44),
            outline = Color(0xFF3D4769),
            outlineVariant = Color(0xFF262E47),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2D3E9F),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDFE5FF),
            onPrimaryContainer = Color(0xFF0B1659),
            secondary = Color(0xFF505D8F),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE5E9FA),
            onSecondaryContainer = Color(0xFF172042),
            tertiary = Color(0xFF3B82B6),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD8EEFC),
            onTertiaryContainer = Color(0xFF082840),
            background = Color(0xFFF5F6FC),
            onBackground = Color(0xFF13172B),
            surface = Color.White,
            onSurface = Color(0xFF13172B),
            surfaceVariant = Color(0xFFE9ECF7),
            onSurfaceVariant = Color(0xFF525A75),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF9FAFE),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFEDF0FA),
            surfaceContainerHighest = Color(0xFFE3E7F5),
            outline = Color(0xFFC5CBE0),
            outlineVariant = Color(0xFFDDE1F0),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.FOREST_SAGE -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFF8FD488),
            onPrimary = Color(0xFF0E380B),
            primaryContainer = Color(0xFF235220),
            onPrimaryContainer = Color(0xFFD6F7D2),
            secondary = Color(0xFFB5CCA9),
            onSecondary = Color(0xFF22351A),
            secondaryContainer = Color(0xFF354A2C),
            onSecondaryContainer = Color(0xFFE0EED8),
            tertiary = Color(0xFFE5C470),
            onTertiary = Color(0xFF3B2C02),
            tertiaryContainer = Color(0xFF54410D),
            onTertiaryContainer = Color(0xFFFCE9B8),
            background = Color(0xFF0D130C),
            onBackground = Color(0xFFEEF4EC),
            surface = Color(0xFF151E14),
            onSurface = Color(0xFFEEF4EC),
            surfaceVariant = Color(0xFF212D20),
            onSurfaceVariant = Color(0xFFA3B59F),
            surfaceContainerLowest = Color(0xFF0D130C),
            surfaceContainerLow = Color(0xFF121911),
            surfaceContainer = Color(0xFF151E14),
            surfaceContainerHigh = Color(0xFF1D281C),
            surfaceContainerHighest = Color(0xFF253324),
            outline = Color(0xFF41543E),
            outlineVariant = Color(0xFF2A3828),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF3A6B35),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9F2D5),
            onPrimaryContainer = Color(0xFF0C2B09),
            secondary = Color(0xFF5F7558),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE6EFE2),
            onSecondaryContainer = Color(0xFF1C2B17),
            tertiary = Color(0xFFA67C2E),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF9EBD0),
            onTertiaryContainer = Color(0xFF332304),
            background = Color(0xFFF6F9F4),
            onBackground = Color(0xFF151F14),
            surface = Color.White,
            onSurface = Color(0xFF151F14),
            surfaceVariant = Color(0xFFEBF0E8),
            onSurfaceVariant = Color(0xFF536350),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFAFDF9),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFEFF4EC),
            surfaceContainerHighest = Color(0xFFE5ECE1),
            outline = Color(0xFFC5D2C1),
            outlineVariant = Color(0xFFDDE6DA),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.CRIMSON_RUBY -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFFF8C9A),
            onPrimary = Color(0xFF570716),
            primaryContainer = Color(0xFF781527),
            onPrimaryContainer = Color(0xFFFFD9DE),
            secondary = Color(0xFFE0B4BC),
            onSecondary = Color(0xFF422128),
            secondaryContainer = Color(0xFF57333A),
            onSecondaryContainer = Color(0xFFFCE0E5),
            tertiary = Color(0xFFF2BE7E),
            onTertiary = Color(0xFF452703),
            tertiaryContainer = Color(0xFF613B0E),
            onTertiaryContainer = Color(0xFFFFE5C7),
            background = Color(0xFF160D0F),
            onBackground = Color(0xFFFAEDEF),
            surface = Color(0xFF211518),
            onSurface = Color(0xFFFAEDEF),
            surfaceVariant = Color(0xFF301F23),
            onSurfaceVariant = Color(0xFFC7A3AA),
            surfaceContainerLowest = Color(0xFF160D0F),
            surfaceContainerLow = Color(0xFF1C1114),
            surfaceContainer = Color(0xFF211518),
            surfaceContainerHigh = Color(0xFF2B1C20),
            surfaceContainerHighest = Color(0xFF362328),
            outline = Color(0xFF593D43),
            outlineVariant = Color(0xFF3B272B),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFA41E34),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFDADF),
            onPrimaryContainer = Color(0xFF3F030E),
            secondary = Color(0xFF7A4B54),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF7E1E5),
            onSecondaryContainer = Color(0xFF2E1218),
            tertiary = Color(0xFFC47A2C),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFCE6CC),
            onTertiaryContainer = Color(0xFF3B2003),
            background = Color(0xFFFCF6F7),
            onBackground = Color(0xFF241316),
            surface = Color.White,
            onSurface = Color(0xFF241316),
            surfaceVariant = Color(0xFFF5E9EB),
            onSurfaceVariant = Color(0xFF6E5358),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFDFBFB),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF8ECEE),
            surfaceContainerHighest = Color(0xFFF0E1E4),
            outline = Color(0xFFDEC5C9),
            outlineVariant = Color(0xFFEFDCE0),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.AMBER_BRONZE -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFFFBC6B),
            onPrimary = Color(0xFF472700),
            primaryContainer = Color(0xFF663B05),
            onPrimaryContainer = Color(0xFFFFE2BE),
            secondary = Color(0xFFE0C09F),
            onSecondary = Color(0xFF3E2B15),
            secondaryContainer = Color(0xFF543E26),
            onSecondaryContainer = Color(0xFFFAE4CD),
            tertiary = Color(0xFF7BD9C4),
            onTertiary = Color(0xFF00382E),
            tertiaryContainer = Color(0xFF0D5245),
            onTertiaryContainer = Color(0xFFC8F7EC),
            background = Color(0xFF15100B),
            onBackground = Color(0xFFF7EFE6),
            surface = Color(0xFF201811),
            onSurface = Color(0xFFF7EFE6),
            surfaceVariant = Color(0xFF2E2319),
            onSurfaceVariant = Color(0xFFC4B09B),
            surfaceContainerLowest = Color(0xFF15100B),
            surfaceContainerLow = Color(0xFF1B140E),
            surfaceContainer = Color(0xFF201811),
            surfaceContainerHigh = Color(0xFF2A2017),
            surfaceContainerHighest = Color(0xFF34281D),
            outline = Color(0xFF544434),
            outlineVariant = Color(0xFF382C21),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF9E5B13),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE2C2),
            onPrimaryContainer = Color(0xFF361B00),
            secondary = Color(0xFF7A5D41),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF5E6D7),
            onSecondaryContainer = Color(0xFF2D1D0D),
            tertiary = Color(0xFF2B7A69),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD2F2EA),
            onTertiaryContainer = Color(0xFF042B23),
            background = Color(0xFFFAF6F1),
            onBackground = Color(0xFF21180F),
            surface = Color.White,
            onSurface = Color(0xFF21180F),
            surfaceVariant = Color(0xFFF3EBE1),
            onSurfaceVariant = Color(0xFF695848),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFDFBF8),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFF5EEE6),
            surfaceContainerHighest = Color(0xFFEDE4D9),
            outline = Color(0xFFD9C9B8),
            outlineVariant = Color(0xFFEBE0D4),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.SLATE_GRAPHITE -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFF9EC0DE),
            onPrimary = Color(0xFF0E2940),
            primaryContainer = Color(0xFF233F57),
            onPrimaryContainer = Color(0xFFD9EBFA),
            secondary = Color(0xFFB5C4D1),
            onSecondary = Color(0xFF1F2D38),
            secondaryContainer = Color(0xFF31414E),
            onSecondaryContainer = Color(0xFFE1EBF2),
            tertiary = Color(0xFF78D0DE),
            onTertiary = Color(0xFF00353D),
            tertiaryContainer = Color(0xFF104D57),
            onTertiaryContainer = Color(0xFFC8F1F7),
            background = Color(0xFF0C1014),
            onBackground = Color(0xFFEDF2F7),
            surface = Color(0xFF141B21),
            onSurface = Color(0xFFEDF2F7),
            surfaceVariant = Color(0xFF202A33),
            onSurfaceVariant = Color(0xFF9FB0BF),
            surfaceContainerLowest = Color(0xFF0C1014),
            surfaceContainerLow = Color(0xFF11161C),
            surfaceContainer = Color(0xFF141B21),
            surfaceContainerHigh = Color(0xFF1C252E),
            surfaceContainerHighest = Color(0xFF25303B),
            outline = Color(0xFF404F5C),
            outlineVariant = Color(0xFF28333D),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF3B4F66),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCE7F2),
            onPrimaryContainer = Color(0xFF0E1D2E),
            secondary = Color(0xFF5C6B7A),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE6ECF2),
            onSecondaryContainer = Color(0xFF1B2630),
            tertiary = Color(0xFF2F7D8C),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD4EFF5),
            onTertiaryContainer = Color(0xFF052A32),
            background = Color(0xFFF4F6F9),
            onBackground = Color(0xFF131A21),
            surface = Color.White,
            onSurface = Color(0xFF131A21),
            surfaceVariant = Color(0xFFE8EDF2),
            onSurfaceVariant = Color(0xFF52606E),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF9FBFC),
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color(0xFFEDF1F5),
            surfaceContainerHighest = Color(0xFFE3E9EF),
            outline = Color(0xFFC4CED8),
            outlineVariant = Color(0xFFDCE3EA),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.TITANIUM_SILVER -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFBCCCDC),
            onPrimary = Color(0xFF102A43),
            primaryContainer = Color(0xFF334E68),
            onPrimaryContainer = Color(0xFFF0F4F8),
            secondary = Color(0xFF9FB3C8),
            onSecondary = Color(0xFF1B2B3A),
            secondaryContainer = Color(0xFF283A4A),
            onSecondaryContainer = Color(0xFFE1EAF2),
            tertiary = Color(0xFF7CC4FA),
            onTertiary = Color(0xFF062C43),
            tertiaryContainer = Color(0xFF164B6E),
            onTertiaryContainer = Color(0xFFDCEFFD),
            background = Color(0xFF0F1318),
            onBackground = Color(0xFFE6EDF3),
            surface = Color(0xFF181E26),
            onSurface = Color(0xFFE6EDF3),
            surfaceVariant = Color(0xFF232C36),
            onSurfaceVariant = Color(0xFF9EB0C2),
            surfaceContainerLowest = Color(0xFF0B0E12),
            surfaceContainerLow = Color(0xFF141A21),
            surfaceContainer = Color(0xFF181E26),
            surfaceContainerHigh = Color(0xFF202832),
            surfaceContainerHighest = Color(0xFF28323E),
            outline = Color(0xFF42505F),
            outlineVariant = Color(0xFF2C3743),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF4A5568),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE2E8F0),
            onPrimaryContainer = Color(0xFF1A202C),
            secondary = Color(0xFF64748B),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDF2F7),
            onSecondaryContainer = Color(0xFF2D3748),
            tertiary = Color(0xFF2B6CB0),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFDBEAFE),
            onTertiaryContainer = Color(0xFF102A43),
            background = Color(0xFFF1F5F9),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFCFDFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = Color(0xFFFCFDFF),
            surfaceContainerHigh = Color(0xFFEBF0F6),
            surfaceContainerHighest = Color(0xFFE2E8F0),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFDCE3EC),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.BRUSHED_COPPER -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFE8A27A),
            onPrimary = Color(0xFF421C06),
            primaryContainer = Color(0xFF632F12),
            onPrimaryContainer = Color(0xFFFFE4D3),
            secondary = Color(0xFFCBB09E),
            onSecondary = Color(0xFF312117),
            secondaryContainer = Color(0xFF483326),
            onSecondaryContainer = Color(0xFFF4E4D9),
            tertiary = Color(0xFFE9BE6B),
            onTertiary = Color(0xFF3F2A00),
            tertiaryContainer = Color(0xFF5D410A),
            onTertiaryContainer = Color(0xFFFFECC2),
            background = Color(0xFF120F0E),
            onBackground = Color(0xFFF5ECE6),
            surface = Color(0xFF1D1816),
            onSurface = Color(0xFFF5ECE6),
            surfaceVariant = Color(0xFF2B2320),
            onSurfaceVariant = Color(0xFFBBA79B),
            surfaceContainerLowest = Color(0xFF0D0B0A),
            surfaceContainerLow = Color(0xFF171311),
            surfaceContainer = Color(0xFF1D1816),
            surfaceContainerHigh = Color(0xFF26201D),
            surfaceContainerHighest = Color(0xFF302824),
            outline = Color(0xFF53433B),
            outlineVariant = Color(0xFF362C27),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF9C4E28),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFBE2D4),
            onPrimaryContainer = Color(0xFF361505),
            secondary = Color(0xFF6B4C3B),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF3E7DF),
            onSecondaryContainer = Color(0xFF2C1B12),
            tertiary = Color(0xFFAD7425),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFDF0D5),
            onTertiaryContainer = Color(0xFF331F00),
            background = Color(0xFFF7F2EE),
            onBackground = Color(0xFF211814),
            surface = Color(0xFFFFFCFA),
            onSurface = Color(0xFF211814),
            surfaceVariant = Color(0xFFEEE5DF),
            onSurfaceVariant = Color(0xFF69554A),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFAF6F3),
            surfaceContainer = Color(0xFFFFFCFA),
            surfaceContainerHigh = Color(0xFFF2EAE4),
            surfaceContainerHighest = Color(0xFFE9DFD8),
            outline = Color(0xFFD4C5BC),
            outlineVariant = Color(0xFFE6DBD3),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.CHAMPAGNE_PLATINUM -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFFE3C87D),
            onPrimary = Color(0xFF382D0D),
            primaryContainer = Color(0xFF53441B),
            onPrimaryContainer = Color(0xFFFAF0CE),
            secondary = Color(0xFFCFC8BA),
            onSecondary = Color(0xFF2E2A22),
            secondaryContainer = Color(0xFF423D33),
            onSecondaryContainer = Color(0xFFECE7DC),
            tertiary = Color(0xFFBAC3CB),
            onTertiary = Color(0xFF1E262C),
            tertiaryContainer = Color(0xFF313D47),
            onTertiaryContainer = Color(0xFFE5EAEE),
            background = Color(0xFF121110),
            onBackground = Color(0xFFF3EFE8),
            surface = Color(0xFF1C1A18),
            onSurface = Color(0xFFF3EFE8),
            surfaceVariant = Color(0xFF282521),
            onSurfaceVariant = Color(0xFFB5AEA1),
            surfaceContainerLowest = Color(0xFF0C0B0A),
            surfaceContainerLow = Color(0xFF171513),
            surfaceContainer = Color(0xFF1C1A18),
            surfaceContainerHigh = Color(0xFF24211E),
            surfaceContainerHighest = Color(0xFF2E2A26),
            outline = Color(0xFF4E4940),
            outlineVariant = Color(0xFF332F2A),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF6B655B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFECE8DF),
            onPrimaryContainer = Color(0xFF221F1A),
            secondary = Color(0xFF8E8577),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFF3EFE7),
            onSecondaryContainer = Color(0xFF2D2821),
            tertiary = Color(0xFFA68329),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFBF1D3),
            onTertiaryContainer = Color(0xFF2E2200),
            background = Color(0xFFF6F4F0),
            onBackground = Color(0xFF1E1B17),
            surface = Color(0xFFFFFEFC),
            onSurface = Color(0xFF1E1B17),
            surfaceVariant = Color(0xFFECE9E2),
            onSurfaceVariant = Color(0xFF625B50),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFAF8F5),
            surfaceContainer = Color(0xFFFFFEFC),
            surfaceContainerHigh = Color(0xFFF0EDE6),
            surfaceContainerHighest = Color(0xFFE7E3DA),
            outline = Color(0xFFD1CCC0),
            outlineVariant = Color(0xFFE4E0D6),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.GUNMETAL_DARK -> if (isDark) {
        darkColorScheme(
            primary = Color(0xFF66C7F4),
            onPrimary = Color(0xFF002D40),
            primaryContainer = Color(0xFF13485E),
            onPrimaryContainer = Color(0xFFD0F0FF),
            secondary = Color(0xFF9EB3BE),
            onSecondary = Color(0xFF1A2A32),
            secondaryContainer = Color(0xFF2A3D47),
            onSecondaryContainer = Color(0xFFDCE8EE),
            tertiary = Color(0xFFB0BEC5),
            onTertiary = Color(0xFF1C272C),
            tertiaryContainer = Color(0xFF34454D),
            onTertiaryContainer = Color(0xFFE6EDF0),
            background = Color(0xFF0B1014),
            onBackground = Color(0xFFE6EEF2),
            surface = Color(0xFF131B21),
            onSurface = Color(0xFFE6EEF2),
            surfaceVariant = Color(0xFF1E2931),
            onSurfaceVariant = Color(0xFF94A8B4),
            surfaceContainerLowest = Color(0xFF080C0F),
            surfaceContainerLow = Color(0xFF10161B),
            surfaceContainer = Color(0xFF131B21),
            surfaceContainerHigh = Color(0xFF1A242C),
            surfaceContainerHighest = Color(0xFF222E38),
            outline = Color(0xFF3A4C59),
            outlineVariant = Color(0xFF25323C),
            error = ErrorDark,
            onError = OnErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF37474F),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD9E3E8),
            onPrimaryContainer = Color(0xFF101C22),
            secondary = Color(0xFF546E7A),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE4ECEF),
            onSecondaryContainer = Color(0xFF1C2B32),
            tertiary = Color(0xFF0284C7),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD6EFFE),
            onTertiaryContainer = Color(0xFF042B42),
            background = Color(0xFFF0F4F6),
            onBackground = Color(0xFF111A1E),
            surface = Color(0xFFFAFCFD),
            onSurface = Color(0xFF111A1E),
            surfaceVariant = Color(0xFFE1E8EC),
            onSurfaceVariant = Color(0xFF4A5D66),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF6F9FA),
            surfaceContainer = Color(0xFFFAFCFD),
            surfaceContainerHigh = Color(0xFFE7EEF1),
            surfaceContainerHighest = Color(0xFFDDE6EA),
            outline = Color(0xFFBCC9CF),
            outlineVariant = Color(0xFFD6DFE4),
            error = ErrorLight,
            onError = OnErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }

    ThemePalette.AMOLED_BLACK -> darkColorScheme(
        primary = Color(0xFF00E676),
        onPrimary = Color(0xFF002B14),
        primaryContainer = Color(0xFF0A3A22),
        onPrimaryContainer = Color(0xFFBAFFD6),
        secondary = Color(0xFFA0AEC0),
        onSecondary = Color(0xFF0A0A0A),
        secondaryContainer = Color(0xFF1A1A1A),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFF69F0AE),
        onTertiary = Color(0xFF002914),
        tertiaryContainer = Color(0xFF103824),
        onTertiaryContainer = Color(0xFFC8FFE2),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF7FAFC),
        surface = Color(0xFF0A0A0A),
        onSurface = Color(0xFFF7FAFC),
        surfaceVariant = Color(0xFF141414),
        onSurfaceVariant = Color(0xFFA3A3A3),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF070707),
        surfaceContainer = Color(0xFF0D0D0D),
        surfaceContainerHigh = Color(0xFF151515),
        surfaceContainerHighest = Color(0xFF1F1F1F),
        outline = Color(0xFF333333),
        outlineVariant = Color(0xFF1F1F1F),
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )

    ThemePalette.AMOLED_CYAN -> darkColorScheme(
        primary = Color(0xFF00E5FF),
        onPrimary = Color(0xFF002830),
        primaryContainer = Color(0xFF053842),
        onPrimaryContainer = Color(0xFFC2F9FF),
        secondary = Color(0xFF80DEEA),
        onSecondary = Color(0xFF00272E),
        secondaryContainer = Color(0xFF0D2126),
        onSecondaryContainer = Color(0xFFD5F6FA),
        tertiary = Color(0xFF64FFDA),
        onTertiary = Color(0xFF002920),
        tertiaryContainer = Color(0xFF08382C),
        onTertiaryContainer = Color(0xFFC9FFF0),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF2FCFF),
        surface = Color(0xFF080D0F),
        onSurface = Color(0xFFF2FCFF),
        surfaceVariant = Color(0xFF10191C),
        onSurfaceVariant = Color(0xFF8FAAB2),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF050809),
        surfaceContainer = Color(0xFF0A1012),
        surfaceContainerHigh = Color(0xFF111B1E),
        surfaceContainerHighest = Color(0xFF1A272B),
        outline = Color(0xFF284147),
        outlineVariant = Color(0xFF17272B),
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )

    ThemePalette.AMOLED_GOLD -> darkColorScheme(
        primary = Color(0xFFFFCA28),
        onPrimary = Color(0xFF332300),
        primaryContainer = Color(0xFF3B2D05),
        onPrimaryContainer = Color(0xFFFFF0B8),
        secondary = Color(0xFFD7C28D),
        onSecondary = Color(0xFF2B220B),
        secondaryContainer = Color(0xFF211C10),
        onSecondaryContainer = Color(0xFFF5EBD0),
        tertiary = Color(0xFFFFE082),
        onTertiary = Color(0xFF332400),
        tertiaryContainer = Color(0xFF42320B),
        onTertiaryContainer = Color(0xFFFFF5D4),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFAF7EE),
        surface = Color(0xFF0B0A07),
        onSurface = Color(0xFFFAF7EE),
        surfaceVariant = Color(0xFF17140D),
        onSurfaceVariant = Color(0xFFB5AC96),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF070604),
        surfaceContainer = Color(0xFF0E0C08),
        surfaceContainerHigh = Color(0xFF18150E),
        surfaceContainerHighest = Color(0xFF242016),
        outline = Color(0xFF3F3826),
        outlineVariant = Color(0xFF241F14),
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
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
    TextColorTheme.SLATE -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFE2E8F0),
            onSurface = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF94A3B8)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF1E293B),
            onSurface = Color(0xFF1E293B),
            onSurfaceVariant = Color(0xFF475569)
        )
    }
    TextColorTheme.PLUM -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFF2E8FA),
            onSurface = Color(0xFFF2E8FA),
            onSurfaceVariant = Color(0xFFBBA3D0)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF2B163B),
            onSurface = Color(0xFF2B163B),
            onSurfaceVariant = Color(0xFF624675)
        )
    }
    TextColorTheme.OCEAN -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFE2F5F8),
            onSurface = Color(0xFFE2F5F8),
            onSurfaceVariant = Color(0xFF93BDC4)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF0C2D36),
            onSurface = Color(0xFF0C2D36),
            onSurfaceVariant = Color(0xFF3E626B)
        )
    }
    TextColorTheme.CRIMSON_INK -> if (isDark) {
        scheme.copy(
            onBackground = Color(0xFFFAE8ED),
            onSurface = Color(0xFFFAE8ED),
            onSurfaceVariant = Color(0xFFCFA3B0)
        )
    } else {
        scheme.copy(
            onBackground = Color(0xFF36121C),
            onSurface = Color(0xFF36121C),
            onSurfaceVariant = Color(0xFF704551)
        )
    }
}

private fun resolveIconAccent(
    iconColorTheme: IconColorTheme,
    colorScheme: ColorScheme,
    isDark: Boolean
): Color = when (iconColorTheme) {
    IconColorTheme.THEME_MATCHED -> colorScheme.primary
    IconColorTheme.MONOCHROME -> colorScheme.onSurface
    else -> Color(if (isDark) iconColorTheme.previewDarkArgb else iconColorTheme.previewLightArgb)
}

private fun buildHeroGradient(palette: ThemePalette): Triple<Color, Color, Color> = when (palette) {
    ThemePalette.EMERALD -> Triple(Color(0xFF083D2F), Color(0xFF0D5B45), Color(0xFF157A5E))
    ThemePalette.SAPPHIRE -> Triple(Color(0xFF0C2E5E), Color(0xFF144B8F), Color(0xFF1C6BB5))
    ThemePalette.TERRACOTTA -> Triple(Color(0xFF6E2614), Color(0xFF9B3B21), Color(0xFFC25433))
    ThemePalette.AMETHYST -> Triple(Color(0xFF2E1A6B), Color(0xFF4B2FA6), Color(0xFF6947C9))
    ThemePalette.ROSE -> Triple(Color(0xFF6B1636), Color(0xFF96254E), Color(0xFFBD3968))
    ThemePalette.OBSIDIAN_GOLD -> Triple(Color(0xFF181C1F), Color(0xFF2A3136), Color(0xFF5A4820))
    ThemePalette.OCEAN_TEAL -> Triple(Color(0xFF053B40), Color(0xFF0A5C63), Color(0xFF148087))
    ThemePalette.MIDNIGHT_INDIGO -> Triple(Color(0xFF172163), Color(0xFF26368E), Color(0xFF3B4FB8))
    ThemePalette.FOREST_SAGE -> Triple(Color(0xFF1F3D1C), Color(0xFF315C2C), Color(0xFF487D42))
    ThemePalette.CRIMSON_RUBY -> Triple(Color(0xFF5C0C1A), Color(0xFF8A162B), Color(0xFFB3253E))
    ThemePalette.AMBER_BRONZE -> Triple(Color(0xFF593106), Color(0xFF854B0D), Color(0xFFB36818))
    ThemePalette.SLATE_GRAPHITE -> Triple(Color(0xFF1C2733), Color(0xFF2F4054), Color(0xFF455D78))
    ThemePalette.TITANIUM_SILVER -> Triple(Color(0xFF232B36), Color(0xFF3D4B5E), Color(0xFF60748E))
    ThemePalette.BRUSHED_COPPER -> Triple(Color(0xFF3D1E10), Color(0xFF6E351B), Color(0xFF9E5129))
    ThemePalette.CHAMPAGNE_PLATINUM -> Triple(Color(0xFF2B2823), Color(0xFF4D473D), Color(0xFF7D6F51))
    ThemePalette.GUNMETAL_DARK -> Triple(Color(0xFF11191E), Color(0xFF24343D), Color(0xFF354F5E))
    ThemePalette.AMOLED_BLACK -> Triple(Color(0xFF000000), Color(0xFF0B1F14), Color(0xFF0D3D24))
    ThemePalette.AMOLED_CYAN -> Triple(Color(0xFF000000), Color(0xFF052126), Color(0xFF08424D))
    ThemePalette.AMOLED_GOLD -> Triple(Color(0xFF000000), Color(0xFF1F1807), Color(0xFF3D2E08))
}

private fun buildSemanticColors(
    palette: ThemePalette,
    isDark: Boolean,
    iconAccent: Color
): SpendWiseSemanticColors {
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
            heroGradientEnd = gEnd,
            iconAccent = iconAccent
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
            heroGradientEnd = gEnd,
            iconAccent = iconAccent
        )
    }
}

val LocalSpendWiseColors = staticCompositionLocalOf {
    buildSemanticColors(ThemePalette.EMERALD, isDark = false, iconAccent = EmeraldPrimaryLight)
}

val LocalIconPack = staticCompositionLocalOf { IconPackOption.ROUNDED }

object SpendWiseThemeExtras {
    val colors: SpendWiseSemanticColors
        @Composable
        get() = LocalSpendWiseColors.current

    val iconPack: IconPackOption
        @Composable
        get() = LocalIconPack.current
}

@Composable
fun SpendWiseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: ThemePalette = ThemePalette.EMERALD,
    textColorTheme: TextColorTheme = TextColorTheme.DEFAULT,
    iconColorTheme: IconColorTheme = IconColorTheme.THEME_MATCHED,
    fontStyle: FontStyleOption = FontStyleOption.DEFAULT,
    fontSizeOption: FontSizeOption = FontSizeOption.NORMAL,
    iconPack: IconPackOption = IconPackOption.ROUNDED,
    content: @Composable () -> Unit
) {
    val isDark = if (themePalette.isAmoled) {
        true
    } else {
        when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
    }
    val baseScheme = buildBaseColorScheme(themePalette, isDark)
    val colorScheme = applyTextColorTheme(baseScheme, textColorTheme, isDark)
    val iconAccent = resolveIconAccent(iconColorTheme, colorScheme, isDark)
    val semanticColors = buildSemanticColors(themePalette, isDark, iconAccent)
    val typography = buildSpendWiseTypography(fontStyle, fontSizeOption)
    val amountStyles = buildSpendWiseAmountStyles(fontStyle, fontSizeOption)

    CompositionLocalProvider(
        LocalSpendWiseColors provides semanticColors,
        LocalIconPack provides iconPack,
        LocalSpendWiseAmountStyles provides amountStyles
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SpendWiseShapes,
            content = content
        )
    }
}
