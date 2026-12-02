package com.habitflow.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.habitflow.app.data.preferences.ThemeMode

@Immutable
data class HabitFlowExtendedColors(
    val cardSurface: Color,
    val elevatedSurface: Color,
    val cardBorder: Color,
    val navCapsuleBackground: Color,
    val navActivePill: Color,
    val navActiveIcon: Color,
    val navInactiveIcon: Color,
    val mutedText: Color,
    val vibrantAccent: Color,
    val softAccent: Color,
    val jamaatColor: Color,
    val aloneColor: Color,
    val qazaColor: Color,
    val missedColor: Color,
    val isDark: Boolean
)

val DarkHabitFlowExtendedColors = HabitFlowExtendedColors(
    cardSurface = DarkForestGreen,
    elevatedSurface = CharcoalGreen,
    cardBorder = BorderGreenDark,
    navCapsuleBackground = CharcoalGreen,
    navActivePill = ActiveNavPillDark,
    navActiveIcon = SoftMintGreen,
    navInactiveIcon = MutedGreyDark,
    mutedText = MutedGreyDark,
    vibrantAccent = VibrantGreen,
    softAccent = SoftMintGreen,
    jamaatColor = VibrantGreen,
    aloneColor = TealStatusDark,
    qazaColor = AmberStatusDark,
    missedColor = RoseStatusDark,
    isDark = true
)

val LightHabitFlowExtendedColors = HabitFlowExtendedColors(
    cardSurface = PureForestWhite,
    elevatedSurface = SoftMintSurface,
    cardBorder = BorderGreenLight,
    navCapsuleBackground = SoftMintSurface,
    navActivePill = ActiveNavPillLight,
    navActiveIcon = ForestActiveIconLight,
    navInactiveIcon = MutedGreyLight,
    mutedText = MutedGreyLight,
    vibrantAccent = EmeraldPrimaryLight,
    softAccent = ForestActiveIconLight,
    jamaatColor = EmeraldPrimaryLight,
    aloneColor = TealStatusLight,
    qazaColor = AmberStatusLight,
    missedColor = RoseStatusLight,
    isDark = false
)

val LocalHabitFlowColors = staticCompositionLocalOf { DarkHabitFlowExtendedColors }

private val HabitFlowDarkColorScheme = darkColorScheme(
    primary = VibrantGreen,
    onPrimary = DeepBlackGreen,
    primaryContainer = ActiveNavPillDark,
    onPrimaryContainer = SoftMintGreen,
    secondary = SoftMintGreen,
    onSecondary = DeepBlackGreen,
    secondaryContainer = CharcoalGreen,
    onSecondaryContainer = SoftMintGreen,
    tertiary = TealStatusDark,
    onTertiary = DeepBlackGreen,
    background = DeepBlackGreen,
    onBackground = SoftWhite,
    surface = DarkForestGreen,
    onSurface = SoftWhite,
    surfaceVariant = CharcoalGreen,
    onSurfaceVariant = MutedGreyDark,
    surfaceContainerLowest = DeepBlackGreen,
    surfaceContainerLow = DarkForestGreen,
    surfaceContainer = DarkForestGreen,
    surfaceContainerHigh = CharcoalGreen,
    surfaceContainerHighest = ActiveNavPillDark,
    outline = BorderGreenDark,
    outlineVariant = BorderGreenDark,
    error = RoseStatusDark,
    onError = DeepBlackGreen
)

private val HabitFlowLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = PureForestWhite,
    primaryContainer = ActiveNavPillLight,
    onPrimaryContainer = ForestActiveIconLight,
    secondary = ForestActiveIconLight,
    onSecondary = PureForestWhite,
    secondaryContainer = SoftMintSurface,
    onSecondaryContainer = ForestActiveIconLight,
    tertiary = TealStatusLight,
    onTertiary = PureForestWhite,
    background = SoftSageBackground,
    onBackground = DeepForestText,
    surface = PureForestWhite,
    onSurface = DeepForestText,
    surfaceVariant = SoftMintSurface,
    onSurfaceVariant = MutedGreyLight,
    surfaceContainerLowest = PureForestWhite,
    surfaceContainerLow = SoftSageBackground,
    surfaceContainer = PureForestWhite,
    surfaceContainerHigh = SoftMintSurface,
    surfaceContainerHighest = ActiveNavPillLight,
    outline = BorderGreenLight,
    outlineVariant = BorderGreenLight,
    error = RoseStatusLight,
    onError = PureForestWhite
)

val HabitFlowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun HabitFlowTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) HabitFlowDarkColorScheme else HabitFlowLightColorScheme
    val extendedColors = if (useDarkTheme) DarkHabitFlowExtendedColors else LightHabitFlowExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalHabitFlowColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HabitFlowTypography,
            shapes = HabitFlowShapes,
            content = content
        )
    }
}

object HabitFlowThemeTokens {
    val colors: HabitFlowExtendedColors
        @Composable
        get() = LocalHabitFlowColors.current
}
