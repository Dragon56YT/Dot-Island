package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.i18n.LocalAppStrings

val LocalIslandAccent = staticCompositionLocalOf { NothingRed }

private val NothingShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DotIslandTheme(
    accentColor: Color = NothingRed,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = if (accentColor == NothingWhite) NothingObsidian else NothingWhite,
        primaryContainer = NothingSurfaceElevated,
        onPrimaryContainer = NothingWhite,
        secondary = NothingWhite,
        onSecondary = NothingObsidian,
        secondaryContainer = NothingCharcoal,
        onSecondaryContainer = NothingOffWhite,
        tertiary = NothingGrayLight,
        onTertiary = NothingObsidian,
        background = NothingObsidian,
        onBackground = NothingWhite,
        surface = NothingObsidian,
        onSurface = NothingWhite,
        surfaceVariant = NothingCharcoal,
        onSurfaceVariant = NothingGrayLight,
        surfaceContainerLowest = NothingPitchBlack,
        surfaceContainerLow = NothingObsidian,
        surfaceContainer = NothingCharcoal,
        surfaceContainerHigh = NothingSurfaceElevated,
        surfaceContainerHighest = NothingSurfaceHigh,
        outline = NothingBorder,
        outlineVariant = NothingBorderSubtle,
        error = NothingRed,
        onError = NothingWhite,
    )

    CompositionLocalProvider(
        LocalIslandAccent provides accentColor,
        LocalAppStrings provides AppStringsCatalog.forLanguage(language),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DotIslandTypography,
            shapes = NothingShapes,
            content = content,
        )
    }
}
