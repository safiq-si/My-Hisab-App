package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode

@Immutable
data class HisabSemanticColors(
  val income: Color,
  val expense: Color,
  val savings: Color,
  val benefits: Color,
  val sarAccent: Color,
  val sarContainer: Color,
  val bdtAccent: Color,
  val bdtContainer: Color,
  val offDaySurface: Color,
  val heroGradientStart: Color,
  val heroGradientEnd: Color,
  // Dedicated Dashboard module themes
  val personalCardStart: Color,
  val personalCardEnd: Color,
  val personalCardBorder: Color,
  val workCardStart: Color,
  val workCardEnd: Color,
  val workCardBorder: Color,
  val workAccent: Color,
  val workContainer: Color,
)

private val LightSemanticColors =
  HisabSemanticColors(
    income = IncomeGreenLight,
    expense = ExpenseRedLight,
    savings = SavingsTealLight,
    benefits = BenefitsGoldLight,
    sarAccent = SarAccentLight,
    sarContainer = SarContainerLight,
    bdtAccent = BdtAccentLight,
    bdtContainer = BdtContainerLight,
    offDaySurface = OffDaySurfaceLight,
    heroGradientStart = PersonalCardStartLight,
    heroGradientEnd = PersonalCardEndLight,
    personalCardStart = PersonalCardStartLight,
    personalCardEnd = PersonalCardEndLight,
    personalCardBorder = PersonalCardBorderLight,
    workCardStart = WorkCardStartLight,
    workCardEnd = WorkCardEndLight,
    workCardBorder = WorkCardBorderLight,
    workAccent = SapphireTertiary,
    workContainer = SapphireTertiaryContainer,
  )

private val DarkSemanticColors =
  HisabSemanticColors(
    income = IncomeGreenDark,
    expense = ExpenseRedDark,
    savings = SavingsTealDark,
    benefits = BenefitsGoldDark,
    sarAccent = SarAccentDark,
    sarContainer = SarContainerDark,
    bdtAccent = BdtAccentDark,
    bdtContainer = BdtContainerDark,
    offDaySurface = OffDaySurfaceDark,
    heroGradientStart = PersonalCardStartDark,
    heroGradientEnd = PersonalCardEndDark,
    personalCardStart = PersonalCardStartDark,
    personalCardEnd = PersonalCardEndDark,
    personalCardBorder = PersonalCardBorderDark,
    workCardStart = WorkCardStartDark,
    workCardEnd = WorkCardEndDark,
    workCardBorder = WorkCardBorderDark,
    workAccent = SapphireDarkTertiary,
    workContainer = SapphireDarkTertiaryContainer,
  )

val LocalHisabColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = GoldOnSecondaryContainer,
    tertiary = SapphireTertiary,
    onTertiary = SapphireOnTertiary,
    tertiaryContainer = SapphireTertiaryContainer,
    onTertiaryContainer = SapphireOnTertiaryContainer,
    background = IvoryBackground,
    onBackground = IvoryOnBackground,
    surface = IvorySurface,
    onSurface = IvoryOnSurface,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = IvoryOnSurfaceVariant,
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
    error = ExpenseRedLight,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkPrimaryContainer,
    onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
    secondary = GoldDarkSecondary,
    onSecondary = GoldDarkOnSecondary,
    secondaryContainer = GoldDarkSecondaryContainer,
    onSecondaryContainer = GoldDarkOnSecondaryContainer,
    tertiary = SapphireDarkTertiary,
    onTertiary = SapphireDarkOnTertiary,
    tertiaryContainer = SapphireDarkTertiaryContainer,
    onTertiaryContainer = SapphireDarkOnTertiaryContainer,
    background = ObsidianBackground,
    onBackground = ObsidianOnBackground,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = ExpenseRedDark,
  )

@Composable
fun MyHisabTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  language: AppLanguage = AppLanguage.BN,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }
  val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
  val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors
  val typography = hisabTypography(language)

  CompositionLocalProvider(LocalHisabColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      content = content,
    )
  }
}
