package com.example.domain.model

import androidx.annotation.DrawableRes
import com.example.R

enum class MnTeamId {
  TWINS,
  SAINTS,
  WILD,
  TIMBERWOLVES,
}

enum class GameStatus {
  LIVE,
  FINAL,
  SCHEDULED,
}

data class TeamProfile(
  val id: MnTeamId,
  val displayName: String,
  val shortName: String,
  val leagueLabel: String,
  val homeVenue: String,
  val primaryLogoUrl: String,
  val fallbackMonogram: String,
  @DrawableRes val backdropResId: Int,
)

data class ScheduledGame(
  val id: String,
  val teamId: MnTeamId,
  val opponentName: String,
  val opponentAbbrev: String,
  val opponentLogoUrl: String?,
  val isHomeGame: Boolean,
  val venueName: String,
  val startTimeUtcMillis: Long?,
  val dateLabel: String,
  val timeLabel: String,
  val countdownLabel: String?,
  val status: GameStatus,
  val statusDetail: String,
  val mnScore: Int? = null,
  val opponentScore: Int? = null,
  val didMnWin: Boolean? = null,
  val gameTypeTag: String? = null,
)

data class TeamPanelData(
  val profile: TeamProfile,
  val liveGame: ScheduledGame?,
  val nextHomeGame: ScheduledGame?,
  val latestFinalGame: ScheduledGame?,
  val upcomingGames: List<ScheduledGame>,
  val recentGames: List<ScheduledGame>,
  val seasonRecord: String? = null,
) {
  /**
   * Determines the headline status shown on the panel header badge:
   * LIVE if a game is currently in progress,
   * SCHEDULED if a future home/upcoming game is on deck (while still surfacing latest final score),
   * or FINAL if the season just concluded with no future games scheduled yet.
   */
  val headlineStatus: GameStatus
    get() =
      when {
        liveGame != null -> GameStatus.LIVE
        nextHomeGame != null || upcomingGames.isNotEmpty() -> GameStatus.SCHEDULED
        latestFinalGame != null -> GameStatus.FINAL
        else -> GameStatus.SCHEDULED
      }
}

sealed interface PanelLoadState {
  data object Loading : PanelLoadState

  data class Loaded(val data: TeamPanelData) : PanelLoadState

  data class Error(val message: String, val cached: TeamPanelData? = null) : PanelLoadState
}

object MnTeamsCatalog {
  val twins =
    TeamProfile(
      id = MnTeamId.TWINS,
      displayName = "Minnesota Twins",
      shortName = "Twins",
      leagueLabel = "MLB • AL CENTRAL",
      homeVenue = "Target Field",
      primaryLogoUrl = "https://www.mlbstatic.com/team-logos/142.svg",
      fallbackMonogram = "TC",
      backdropResId = R.drawable.img_backdrop_twins_1796177835732,
    )

  val saints =
    TeamProfile(
      id = MnTeamId.SAINTS,
      displayName = "St. Paul Saints",
      shortName = "Saints",
      leagueLabel = "TRIPLE-A • INT'L LEAGUE",
      homeVenue = "CHS Field",
      primaryLogoUrl = "https://www.mlbstatic.com/team-logos/1960.svg",
      fallbackMonogram = "STP",
      backdropResId = R.drawable.img_backdrop_saints_1796177836356,
    )

  val wild =
    TeamProfile(
      id = MnTeamId.WILD,
      displayName = "Minnesota Wild",
      shortName = "Wild",
      leagueLabel = "NHL • CENTRAL DIV",
      homeVenue = "Xcel Energy Center",
      primaryLogoUrl = "https://assets.nhle.com/logos/nhl/svg/MIN_dark.svg",
      fallbackMonogram = "MIN",
      backdropResId = R.drawable.img_backdrop_wild_1796177839703,
    )

  val timberwolves =
    TeamProfile(
      id = MnTeamId.TIMBERWOLVES,
      displayName = "Minnesota Timberwolves",
      shortName = "Timberwolves",
      leagueLabel = "NBA • NORTHWEST DIV",
      homeVenue = "Target Center",
      primaryLogoUrl = "https://a.espncdn.com/i/teamlogos/nba/500/min.png",
      fallbackMonogram = "WOLVES",
      backdropResId = R.drawable.img_backdrop_wolves_1796177837128,
    )

  val orderedProfiles: List<TeamProfile> = listOf(twins, saints, wild, timberwolves)
}
