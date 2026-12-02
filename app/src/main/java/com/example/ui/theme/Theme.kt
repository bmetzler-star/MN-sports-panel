package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.MnTeamId

@Immutable
data class TeamBrandPalette(
  val primaryTint: Color,
  val accent: Color,
  val secondaryAccent: Color,
  val badgeSurface: Color,
)

fun teamBrandPaletteFor(teamId: MnTeamId): TeamBrandPalette =
  when (teamId) {
    MnTeamId.TWINS ->
      TeamBrandPalette(
        primaryTint = TwinsNavy,
        accent = TwinsScarlet,
        secondaryAccent = TwinsGold,
        badgeSurface = TwinsNavy,
      )
    MnTeamId.SAINTS ->
      TeamBrandPalette(
        primaryTint = SaintsRoyal,
        accent = SaintsSky,
        secondaryAccent = SaintsGold,
        badgeSurface = SaintsRoyal,
      )
    MnTeamId.WILD ->
      TeamBrandPalette(
        primaryTint = WildForest,
        accent = WildCrimson,
        secondaryAccent = WildWheat,
        badgeSurface = WildForest,
      )
    MnTeamId.TIMBERWOLVES ->
      TeamBrandPalette(
        primaryTint = WolvesArcticNavy,
        accent = WolvesAuroraGreen,
        secondaryAccent = WolvesLakeBlue,
        badgeSurface = WolvesArcticNavy,
      )
  }

private val BroadcastDarkColorScheme =
  darkColorScheme(
    primary = ScheduledCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = ScheduledCyanContainer,
    onPrimaryContainer = IceWhite,
    secondary = WolvesAuroraGreen,
    onSecondary = ObsidianCanvas,
    secondaryContainer = WildForest,
    onSecondaryContainer = IceWhite,
    tertiary = HomeGold,
    onTertiary = ObsidianCanvas,
    background = ObsidianCanvas,
    onBackground = IceWhite,
    surface = ArenaSurface,
    onSurface = IceWhite,
    surfaceVariant = ArenaSurfaceVariant,
    onSurfaceVariant = FrostSecondary,
    outline = ArenaOutline,
    outlineVariant = ArenaOutlineSubtle,
    error = LiveCrimson,
    onError = IceWhite,
    errorContainer = LiveCrimsonContainer,
    onErrorContainer = IceWhite,
  )

@Composable
fun TwinCitiesLiveTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = BroadcastDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
