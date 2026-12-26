package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption

val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

val MonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val MerriweatherFontFamily = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal),
    Font(R.font.merriweather, FontWeight.Medium),
    Font(R.font.merriweather, FontWeight.SemiBold),
    Font(R.font.merriweather, FontWeight.Bold)
)

val RobotoMonoFontFamily = FontFamily(
    Font(R.font.roboto_mono, FontWeight.Normal),
    Font(R.font.roboto_mono, FontWeight.Medium),
    Font(R.font.roboto_mono, FontWeight.SemiBold),
    Font(R.font.roboto_mono, FontWeight.Bold)
)

private fun fontFamiliesFor(style: FontStyleOption): Triple<FontFamily, FontFamily, FontFamily> = when (style) {
    FontStyleOption.DEFAULT -> Triple(DisplayFontFamily, BodyFontFamily, MonoFontFamily)
    FontStyleOption.INTER -> Triple(InterFontFamily, InterFontFamily, MonoFontFamily)
    FontStyleOption.OUTFIT -> Triple(OutfitFontFamily, OutfitFontFamily, MonoFontFamily)
    FontStyleOption.SPACE_GROTESK -> Triple(SpaceGroteskFontFamily, SpaceGroteskFontFamily, RobotoMonoFontFamily)
    FontStyleOption.MERRIWEATHER -> Triple(MerriweatherFontFamily, MerriweatherFontFamily, MonoFontFamily)
    FontStyleOption.ROBOTO_MONO -> Triple(RobotoMonoFontFamily, RobotoMonoFontFamily, RobotoMonoFontFamily)
}

fun buildSpendWiseTypography(
    fontStyle: FontStyleOption = FontStyleOption.DEFAULT,
    fontSize: FontSizeOption = FontSizeOption.NORMAL
): Typography {
    val (displayFam, bodyFam, _) = fontFamiliesFor(fontStyle)
    val s = fontSize.scaleFactor
    // Slightly tighten Merriweather/Roboto Mono sizes so they don't overflow narrow pills
    val styleComp = when (fontStyle) {
        FontStyleOption.MERRIWEATHER, FontStyleOption.ROBOTO_MONO -> 0.92f
        else -> 1.0f
    }
    val k = s * styleComp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFam,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * k).sp,
            lineHeight = (42f * k).sp,
            letterSpacing = (-0.75).sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFam,
            fontWeight = FontWeight.Bold,
            fontSize = (30f * k).sp,
            lineHeight = (36f * k).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFam,
            fontWeight = FontWeight.Bold,
            fontSize = (26f * k).sp,
            lineHeight = (32f * k).sp,
            letterSpacing = (-0.3).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (22f * k).sp,
            lineHeight = (28f * k).sp,
            letterSpacing = (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * k).sp,
            lineHeight = (24f * k).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * k).sp,
            lineHeight = (24f * k).sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * k).sp,
            lineHeight = (22f * k).sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * k).sp,
            lineHeight = (18f * k).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * k).sp,
            lineHeight = (22f * k).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (13f * k).sp,
            lineHeight = (19f * k).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * k).sp,
            lineHeight = (16f * k).sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13f * k).sp,
            lineHeight = (18f * k).sp,
            letterSpacing = 0.15.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * k).sp,
            lineHeight = (16f * k).sp,
            letterSpacing = 0.25.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * k).sp,
            lineHeight = (14f * k).sp,
            letterSpacing = 0.35.sp
        )
    )
}

@Immutable
data class SpendWiseAmountTextStyles(
    val amountHero: TextStyle,
    val amountCard: TextStyle,
    val amountRow: TextStyle,
    val amountSmall: TextStyle
)

fun buildSpendWiseAmountStyles(
    fontStyle: FontStyleOption = FontStyleOption.DEFAULT,
    fontSize: FontSizeOption = FontSizeOption.NORMAL
): SpendWiseAmountTextStyles {
    val (_, _, monoFam) = fontFamiliesFor(fontStyle)
    val k = fontSize.scaleFactor
    return SpendWiseAmountTextStyles(
        amountHero = TextStyle(
            fontFamily = monoFam,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * k).sp,
            lineHeight = (34f * k).sp,
            letterSpacing = (-0.8).sp,
            fontFeatureSettings = "tnum"
        ),
        amountCard = TextStyle(
            fontFamily = monoFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (17f * k).sp,
            lineHeight = (22f * k).sp,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum"
        ),
        amountRow = TextStyle(
            fontFamily = monoFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * k).sp,
            lineHeight = (19f * k).sp,
            letterSpacing = (-0.3).sp,
            fontFeatureSettings = "tnum"
        ),
        amountSmall = TextStyle(
            fontFamily = monoFam,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * k).sp,
            lineHeight = (16f * k).sp,
            fontFeatureSettings = "tnum"
        )
    )
}

val SpendWiseTypography: Typography = buildSpendWiseTypography()

val LocalSpendWiseAmountStyles = staticCompositionLocalOf {
    buildSpendWiseAmountStyles()
}

object SpendWiseTextStyles {
    val AmountHero: TextStyle
        @androidx.compose.runtime.Composable
        get() = LocalSpendWiseAmountStyles.current.amountHero
    val AmountCard: TextStyle
        @androidx.compose.runtime.Composable
        get() = LocalSpendWiseAmountStyles.current.amountCard
    val AmountRow: TextStyle
        @androidx.compose.runtime.Composable
        get() = LocalSpendWiseAmountStyles.current.amountRow
    val AmountSmall: TextStyle
        @androidx.compose.runtime.Composable
        get() = LocalSpendWiseAmountStyles.current.amountSmall
}
