package com.example.data.repository

import com.example.data.remote.EspnEventDto
import com.example.data.remote.EspnTeamScheduleResponse
import com.example.data.remote.MlbGameDto
import com.example.data.remote.MlbScheduleResponse
import com.example.data.remote.NhlClubScheduleResponse
import com.example.data.remote.NhlGameDto
import com.example.data.remote.NhlScoreboardGameDto
import com.example.domain.model.GameStatus
import com.example.domain.model.MnTeamId
import com.example.domain.model.ScheduledGame
import com.example.domain.model.TeamPanelData
import com.example.domain.model.TeamProfile
import java.util.Locale

object SportsScheduleParser {

  fun parseMlbSchedule(
    profile: TeamProfile,
    targetTeamId: Int,
    responses: List<MlbScheduleResponse>,
    nowMillis: Long = System.currentTimeMillis(),
  ): TeamPanelData {
    val allGames =
      responses
        .flatMap { it.dates.orEmpty() }
        .flatMap { it.games.orEmpty() }
        .distinctBy { it.gamePk }
        .filter { game ->
          val code = game.status?.statusCode.orEmpty()
          // Skip postponed/cancelled duplicates when building clean schedule
          code !in setOf("D", "C", "CR", "DR")
        }

    var latestRecord: String? = null
    val mapped =
      allGames.mapNotNull { game ->
        mapMlbGame(profile.id, targetTeamId, game, nowMillis).also { mappedGame ->
          if (mappedGame != null && mappedGame.status != GameStatus.SCHEDULED) {
            val side =
              if (game.teams?.home?.team?.id == targetTeamId) game.teams.home else game.teams?.away
            val w = side?.leagueRecord?.wins
            val l = side?.leagueRecord?.losses
            if (w != null && l != null) {
              latestRecord = "$w-$l"
            }
          }
        }
      }

    return assembleTeamPanelData(profile = profile, games = mapped, seasonRecord = latestRecord)
  }

  private fun mapMlbGame(
    mnTeamId: MnTeamId,
    targetTeamId: Int,
    game: MlbGameDto,
    nowMillis: Long,
  ): ScheduledGame? {
    val home = game.teams?.home ?: return null
    val away = game.teams?.away ?: return null
    val homeId = home.team?.id ?: return null
    val awayId = away.team?.id ?: return null
    val isHome = homeId == targetTeamId
    if (!isHome && awayId != targetTeamId) return null

    val mnSide = if (isHome) home else away
    val oppSide = if (isHome) away else home
    val oppId = oppSide.team?.id
    val oppName = oppSide.team?.name ?: "Opponent"
    val oppAbbrev = oppSide.team?.abbreviation ?: abbreviate(oppName)

    val abstractState = game.status?.abstractGameState.orEmpty()
    val detailedState = game.status?.detailedState.orEmpty()
    val status =
      when {
        abstractState.equals("Live", ignoreCase = true) ||
          detailedState.contains("In Progress", ignoreCase = true) -> GameStatus.LIVE
        abstractState.equals("Final", ignoreCase = true) ||
          detailedState.contains("Final", ignoreCase = true) ||
          detailedState.contains("Game Over", ignoreCase = true) -> GameStatus.FINAL
        else -> GameStatus.SCHEDULED
      }

    val startMillis = SportsDateFormatter.parseIsoUtcToMillis(game.gameDate)
    val startTbd = game.status?.startTimeTBD == true
    val statusDetail =
      when (status) {
        GameStatus.LIVE -> {
          val half = game.linescore?.inningState ?: game.linescore?.inningHalf
          val ordinal = game.linescore?.currentInningOrdinal
          if (!half.isNullOrBlank() && !ordinal.isNullOrBlank()) {
            "${half.take(3).uppercase(Locale.US)} $ordinal"
          } else {
            detailedState.ifBlank { "In Progress" }
          }
        }
        GameStatus.FINAL -> detailedState.ifBlank { "Final" }
        GameStatus.SCHEDULED -> SportsDateFormatter.formatTimeLabel(startMillis, startTbd)
      }

    val gameTypeTag =
      when (game.gameType) {
        "S" -> "Spring Training"
        "E" -> "Exhibition"
        "F", "D", "L", "W" -> "Postseason"
        else -> null
      }

    val mnScore = mnSide.score
    val oppScore = oppSide.score
    val didWin =
      if (status == GameStatus.FINAL && mnScore != null && oppScore != null) {
        mnSide.isWinner ?: (mnScore > oppScore)
      } else {
        null
      }

    return ScheduledGame(
      id = game.gamePk.toString(),
      teamId = mnTeamId,
      opponentName = oppName,
      opponentAbbrev = oppAbbrev,
      opponentLogoUrl = oppId?.let { "https://www.mlbstatic.com/team-logos/$it.svg" },
      isHomeGame = isHome,
      venueName = game.venue?.name ?: if (isHome) defaultVenue(mnTeamId) else "Road Game",
      startTimeUtcMillis = startMillis,
      dateLabel = SportsDateFormatter.formatDateLabel(startMillis, game.officialDate, nowMillis),
      timeLabel = SportsDateFormatter.formatTimeLabel(startMillis, startTbd),
      countdownLabel =
        when (status) {
          GameStatus.LIVE -> "LIVE NOW"
          GameStatus.FINAL -> "FINAL"
          GameStatus.SCHEDULED -> SportsDateFormatter.formatCountdown(startMillis, nowMillis)
        },
      status = status,
      statusDetail = statusDetail,
      mnScore = mnScore,
      opponentScore = oppScore,
      didMnWin = didWin,
      gameTypeTag = gameTypeTag,
    )
  }

  fun parseNhlSchedule(
    profile: TeamProfile,
    responses: List<NhlClubScheduleResponse>,
    scoreboardGames: List<NhlScoreboardGameDto> = emptyList(),
    nowMillis: Long = System.currentTimeMillis(),
  ): TeamPanelData {
    val liveById = scoreboardGames.associateBy { it.id }
    val allGames = responses.flatMap { it.games.orEmpty() }.distinctBy { it.id }

    var wins = 0
    var losses = 0
    var otLosses = 0
    val mapped =
      allGames.mapNotNull { game ->
        mapNhlGame(game, liveById[game.id], nowMillis)?.also { parsed ->
          if (parsed.status == GameStatus.FINAL && game.gameType == 2) {
            val mnScore = parsed.mnScore
            val oppScore = parsed.opponentScore
            if (mnScore != null && oppScore != null) {
              if (mnScore > oppScore) {
                wins++
              } else {
                val periodType = game.gameOutcome?.lastPeriodType
                if (periodType == "OT" || periodType == "SO") otLosses++ else losses++
              }
            }
          }
        }
      }

    val record = if (wins + losses + otLosses > 0) "$wins-$losses-$otLosses" else null
    return assembleTeamPanelData(profile = profile, games = mapped, seasonRecord = record)
  }

  private fun mapNhlGame(
    game: NhlGameDto,
    liveOverride: NhlScoreboardGameDto?,
    nowMillis: Long,
  ): ScheduledGame? {
    val home = liveOverride?.homeTeam ?: game.homeTeam ?: return null
    val away = liveOverride?.awayTeam ?: game.awayTeam ?: return null
    val isHome = home.abbrev.equals("MIN", ignoreCase = true)
    if (!isHome && !away.abbrev.equals("MIN", ignoreCase = true)) return null

    val mnSide = if (isHome) home else away
    val oppSide = if (isHome) away else home
    val oppPlace = oppSide.placeName?.default.orEmpty()
    val oppCommon = oppSide.commonName?.default.orEmpty()
    val oppFullName =
      listOf(oppPlace, oppCommon).filter { it.isNotBlank() }.joinToString(" ").ifBlank {
        oppSide.abbrev ?: "Opponent"
      }
    val oppAbbrev = oppSide.abbrev ?: abbreviate(oppFullName)

    val rawState = (liveOverride?.gameState ?: game.gameState).orEmpty().uppercase(Locale.US)
    val status =
      when (rawState) {
        "LIVE", "CRIT" -> GameStatus.LIVE
        "FINAL", "OFF" -> GameStatus.FINAL
        else -> GameStatus.SCHEDULED
      }

    val startMillis = SportsDateFormatter.parseIsoUtcToMillis(game.startTimeUTC)
    val periodDescriptor = liveOverride?.periodDescriptor ?: game.periodDescriptor
    val clock = liveOverride?.clock

    val statusDetail =
      when (status) {
        GameStatus.LIVE -> {
          val periodText = formatNhlPeriod(periodDescriptor?.number, periodDescriptor?.periodType)
          when {
            clock?.inIntermission == true -> "$periodText INT"
            !clock?.timeRemaining.isNullOrBlank() -> "$periodText • ${clock?.timeRemaining}"
            periodText.isNotBlank() -> periodText
            else -> "In Progress"
          }
        }
        GameStatus.FINAL -> {
          val endType = game.gameOutcome?.lastPeriodType
          when (endType) {
            "OT" -> "FINAL/OT"
            "SO" -> "FINAL/SO"
            else -> "FINAL"
          }
        }
        GameStatus.SCHEDULED -> SportsDateFormatter.formatTimeLabel(startMillis)
      }

    val gameTypeTag =
      when (game.gameType) {
        1 -> "Preseason"
        3 -> "Playoffs"
        else -> null
      }

    val mnScore = mnSide.score
    val oppScore = oppSide.score
    val didWin =
      if (status == GameStatus.FINAL && mnScore != null && oppScore != null) {
        mnScore > oppScore
      } else {
        null
      }

    return ScheduledGame(
      id = game.id.toString(),
      teamId = MnTeamId.WILD,
      opponentName = oppFullName,
      opponentAbbrev = oppAbbrev,
      opponentLogoUrl = oppSide.darkLogo ?: oppSide.logo,
      isHomeGame = isHome,
      venueName = game.venue?.default ?: if (isHome) "Xcel Energy Center" else "Road Game",
      startTimeUtcMillis = startMillis,
      dateLabel = SportsDateFormatter.formatDateLabel(startMillis, game.gameDate, nowMillis),
      timeLabel = SportsDateFormatter.formatTimeLabel(startMillis),
      countdownLabel =
        when (status) {
          GameStatus.LIVE -> "LIVE NOW"
          GameStatus.FINAL -> "FINAL"
          GameStatus.SCHEDULED -> SportsDateFormatter.formatCountdown(startMillis, nowMillis)
        },
      status = status,
      statusDetail = statusDetail,
      mnScore = mnScore,
      opponentScore = oppScore,
      didMnWin = didWin,
      gameTypeTag = gameTypeTag,
    )
  }

  fun parseEspnNbaSchedule(
    profile: TeamProfile,
    scheduleResponse: EspnTeamScheduleResponse,
    scoreboardEvents: List<EspnEventDto> = emptyList(),
    nowMillis: Long = System.currentTimeMillis(),
  ): TeamPanelData {
    val liveById = scoreboardEvents.associateBy { it.id }
    val mergedEvents =
      scheduleResponse.events.orEmpty().map { event -> liveById[event.id] ?: event }

    val mapped = mergedEvents.mapNotNull { event -> mapEspnNbaEvent(event, nowMillis) }
    return assembleTeamPanelData(
      profile = profile,
      games = mapped,
      seasonRecord = scheduleResponse.team?.recordSummary,
    )
  }

  private fun mapEspnNbaEvent(event: EspnEventDto, nowMillis: Long): ScheduledGame? {
    val comp = event.competitions?.firstOrNull() ?: return null
    val competitors = comp.competitors.orEmpty()
    if (competitors.size < 2) return null

    val mnComp =
      competitors.firstOrNull {
        it.team?.abbreviation.equals("MIN", ignoreCase = true) ||
          it.team?.id == "16" ||
          it.team?.displayName?.contains("Timberwolves", ignoreCase = true) == true
      } ?: return null
    val oppComp = competitors.firstOrNull { it != mnComp } ?: return null

    val isHome = mnComp.homeAway.equals("home", ignoreCase = true)
    val oppTeam = oppComp.team
    val oppName = oppTeam?.displayName ?: oppTeam?.shortDisplayName ?: oppTeam?.name ?: "Opponent"
    val oppAbbrev = oppTeam?.abbreviation ?: abbreviate(oppName)
    val oppLogo = oppTeam?.logo ?: oppTeam?.logos?.firstOrNull()?.href

    val statusType = comp.status?.type
    val state = statusType?.state.orEmpty().lowercase(Locale.US)
    val status =
      when {
        state == "in" -> GameStatus.LIVE
        state == "post" || statusType?.completed == true -> GameStatus.FINAL
        else -> GameStatus.SCHEDULED
      }

    val startMillis = SportsDateFormatter.parseIsoUtcToMillis(comp.date ?: event.date)
    val statusDetail =
      when (status) {
        GameStatus.LIVE -> {
          statusType?.shortDetail?.takeIf { it.isNotBlank() }
            ?: statusType?.detail?.takeIf { it.isNotBlank() }
            ?: "In Progress"
        }
        GameStatus.FINAL -> statusType?.shortDetail?.takeIf { it.isNotBlank() } ?: "FINAL"
        GameStatus.SCHEDULED -> SportsDateFormatter.formatTimeLabel(startMillis)
      }

    val mnScore = mnComp.score?.points
    val oppScore = oppComp.score?.points
    val didWin =
      if (status == GameStatus.FINAL && mnScore != null && oppScore != null) {
        mnComp.winner ?: (mnScore > oppScore)
      } else {
        null
      }

    val gameTypeTag =
      when (event.seasonType?.type) {
        1 -> "Preseason"
        3 -> "Playoffs"
        else -> null
      }

    return ScheduledGame(
      id = event.id,
      teamId = MnTeamId.TIMBERWOLVES,
      opponentName = oppName,
      opponentAbbrev = oppAbbrev,
      opponentLogoUrl = oppLogo,
      isHomeGame = isHome,
      venueName = comp.venue?.fullName ?: if (isHome) "Target Center" else "Road Game",
      startTimeUtcMillis = startMillis,
      dateLabel = SportsDateFormatter.formatDateLabel(startMillis, null, nowMillis),
      timeLabel = SportsDateFormatter.formatTimeLabel(startMillis),
      countdownLabel =
        when (status) {
          GameStatus.LIVE -> "LIVE NOW"
          GameStatus.FINAL -> "FINAL"
          GameStatus.SCHEDULED -> SportsDateFormatter.formatCountdown(startMillis, nowMillis)
        },
      status = status,
      statusDetail = statusDetail,
      mnScore = mnScore,
      opponentScore = oppScore,
      didMnWin = didWin,
      gameTypeTag = gameTypeTag,
    )
  }

  private fun assembleTeamPanelData(
    profile: TeamProfile,
    games: List<ScheduledGame>,
    seasonRecord: String?,
  ): TeamPanelData {
    val sorted = games.sortedBy { it.startTimeUtcMillis ?: Long.MAX_VALUE }
    val liveGame = sorted.firstOrNull { it.status == GameStatus.LIVE }
    val upcoming = sorted.filter { it.status == GameStatus.SCHEDULED }
    val recentFinals = sorted.filter { it.status == GameStatus.FINAL }.reversed()

    // Prefer a live home game if currently playing at home, else earliest upcoming regular-season
    // home game, else earliest upcoming home game (including spring training / preseason).
    val nextHomeGame =
      liveGame?.takeIf { it.isHomeGame }
        ?: upcoming.firstOrNull { it.isHomeGame && it.gameTypeTag == null }
        ?: upcoming.firstOrNull { it.isHomeGame }

    return TeamPanelData(
      profile = profile,
      liveGame = liveGame,
      nextHomeGame = nextHomeGame,
      latestFinalGame = recentFinals.firstOrNull(),
      upcomingGames = upcoming,
      recentGames = recentFinals.take(15),
      seasonRecord = seasonRecord,
    )
  }

  private fun formatNhlPeriod(periodNumber: Int?, periodType: String?): String {
    if (periodType == "OT") return "OT"
    if (periodType == "SO") return "SO"
    return when (periodNumber) {
      1 -> "1ST"
      2 -> "2ND"
      3 -> "3RD"
      null -> ""
      else -> "P$periodNumber"
    }
  }

  private fun defaultVenue(teamId: MnTeamId): String =
    when (teamId) {
      MnTeamId.TWINS -> "Target Field"
      MnTeamId.SAINTS -> "CHS Field"
      MnTeamId.WILD -> "Xcel Energy Center"
      MnTeamId.TIMBERWOLVES -> "Target Center"
    }

  private fun abbreviate(name: String): String {
    val words = name.split(" ").filter { it.isNotBlank() }
    return when {
      words.size >= 2 -> (words.first().take(1) + words.last().take(2)).uppercase(Locale.US)
      else -> name.take(3).uppercase(Locale.US)
    }
  }
}
