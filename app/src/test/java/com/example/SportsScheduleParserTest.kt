package com.example

import com.example.data.remote.EspnCompetitionDto
import com.example.data.remote.EspnCompetitorDto
import com.example.data.remote.EspnEventDto
import com.example.data.remote.EspnScoreValue
import com.example.data.remote.EspnScheduleTeamInfoDto
import com.example.data.remote.EspnStatusDto
import com.example.data.remote.EspnStatusTypeDto
import com.example.data.remote.EspnTeamDto
import com.example.data.remote.EspnTeamScheduleResponse
import com.example.data.remote.EspnVenueDto
import com.example.data.remote.MlbGameDto
import com.example.data.remote.MlbGameStatusDto
import com.example.data.remote.MlbGameTeamsDto
import com.example.data.remote.MlbLinescoreDto
import com.example.data.remote.MlbScheduleDateDto
import com.example.data.remote.MlbScheduleResponse
import com.example.data.remote.MlbTeamRefDto
import com.example.data.remote.MlbTeamSideDto
import com.example.data.remote.MlbVenueDto
import com.example.data.remote.NhlClockDto
import com.example.data.remote.NhlClubScheduleResponse
import com.example.data.remote.NhlGameDto
import com.example.data.remote.NhlGameOutcomeDto
import com.example.data.remote.NhlLocalizedTextDto
import com.example.data.remote.NhlPeriodDescriptorDto
import com.example.data.remote.NhlScoreboardGameDto
import com.example.data.remote.NhlTeamDto
import com.example.data.remote.SportsNetworkModule
import com.example.data.repository.SportsDateFormatter
import com.example.data.repository.SportsScheduleParser
import com.example.domain.model.GameStatus
import com.example.domain.model.MnTeamId
import com.example.domain.model.MnTeamsCatalog
import com.example.domain.model.PanelLoadState
import com.example.domain.model.ScheduledGame
import com.example.domain.model.TeamPanelData
import com.example.ui.viewmodel.TwinCitiesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SportsScheduleParserTest {

  private val fixedNow = SportsDateFormatter.parseIsoUtcToMillis("2026-06-15T18:00:00Z")!!

  @Test
  fun parseMlbSchedule_identifiesFinalLiveAndNextHomeGame() {
    val response =
      MlbScheduleResponse(
        dates =
          listOf(
            MlbScheduleDateDto(
              date = "2026-06-14",
              games =
                listOf(
                  MlbGameDto(
                    gamePk = 101,
                    gameType = "R",
                    gameDate = "2026-06-14T19:10:00Z",
                    status = MlbGameStatusDto(abstractGameState = "Final", detailedState = "Final"),
                    teams =
                      MlbGameTeamsDto(
                        home = MlbTeamSideDto(score = 5, isWinner = true, team = MlbTeamRefDto(142, "Minnesota Twins", "MIN")),
                        away = MlbTeamSideDto(score = 2, isWinner = false, team = MlbTeamRefDto(145, "Chicago White Sox", "CWS")),
                      ),
                    venue = MlbVenueDto(name = "Target Field"),
                  ),
                ),
            ),
            MlbScheduleDateDto(
              date = "2026-06-15",
              games =
                listOf(
                  MlbGameDto(
                    gamePk = 102,
                    gameType = "R",
                    gameDate = "2026-06-15T17:10:00Z",
                    status = MlbGameStatusDto(abstractGameState = "Live", detailedState = "In Progress"),
                    teams =
                      MlbGameTeamsDto(
                        home = MlbTeamSideDto(score = 3, team = MlbTeamRefDto(114, "Cleveland Guardians", "CLE")),
                        away = MlbTeamSideDto(score = 4, team = MlbTeamRefDto(142, "Minnesota Twins", "MIN")),
                      ),
                    venue = MlbVenueDto(name = "Progressive Field"),
                    linescore = MlbLinescoreDto(currentInningOrdinal = "7th", inningState = "Top"),
                  ),
                ),
            ),
            MlbScheduleDateDto(
              date = "2026-06-18",
              games =
                listOf(
                  MlbGameDto(
                    gamePk = 103,
                    gameType = "R",
                    gameDate = "2026-06-19T00:10:00Z",
                    status = MlbGameStatusDto(abstractGameState = "Preview", detailedState = "Scheduled"),
                    teams =
                      MlbGameTeamsDto(
                        home = MlbTeamSideDto(team = MlbTeamRefDto(142, "Minnesota Twins", "MIN")),
                        away = MlbTeamSideDto(team = MlbTeamRefDto(118, "Kansas City Royals", "KC")),
                      ),
                    venue = MlbVenueDto(name = "Target Field"),
                  ),
                ),
            ),
          ),
      )

    val parsed =
      SportsScheduleParser.parseMlbSchedule(
        profile = MnTeamsCatalog.twins,
        targetTeamId = 142,
        responses = listOf(response),
        nowMillis = fixedNow,
      )

    assertNotNull(parsed.liveGame)
    assertEquals(GameStatus.LIVE, parsed.liveGame?.status)
    assertEquals("TOP 7th", parsed.liveGame?.statusDetail)
    assertEquals(4, parsed.liveGame?.mnScore)
    assertEquals(3, parsed.liveGame?.opponentScore)

    assertNotNull(parsed.nextHomeGame)
    assertEquals("Kansas City Royals", parsed.nextHomeGame?.opponentName)
    assertEquals(GameStatus.SCHEDULED, parsed.nextHomeGame?.status)

    assertNotNull(parsed.latestFinalGame)
    assertEquals(GameStatus.FINAL, parsed.latestFinalGame?.status)
    assertEquals(true, parsed.latestFinalGame?.didMnWin)
  }

  @Test
  fun parseNhlSchedule_mergesLiveScoreboardClockAndFindsNextHomeGame() {
    val schedule =
      NhlClubScheduleResponse(
        games =
          listOf(
            NhlGameDto(
              id = 201,
              gameType = 2,
              startTimeUTC = "2026-06-14T01:00:00Z",
              gameState = "OFF",
              homeTeam = NhlTeamDto(abbrev = "MIN", score = 3),
              awayTeam = NhlTeamDto(abbrev = "COL", placeName = NhlLocalizedTextDto("Colorado"), commonName = NhlLocalizedTextDto("Avalanche"), score = 2),
              gameOutcome = NhlGameOutcomeDto(lastPeriodType = "OT"),
            ),
            NhlGameDto(
              id = 202,
              gameType = 2,
              startTimeUTC = "2026-06-15T17:30:00Z",
              gameState = "LIVE",
              homeTeam = NhlTeamDto(abbrev = "MIN", score = 1),
              awayTeam = NhlTeamDto(abbrev = "DAL", placeName = NhlLocalizedTextDto("Dallas"), commonName = NhlLocalizedTextDto("Stars"), score = 1),
            ),
          ),
      )
    val liveScoreboard =
      listOf(
        NhlScoreboardGameDto(
          id = 202,
          gameState = "LIVE",
          periodDescriptor = NhlPeriodDescriptorDto(number = 2, periodType = "REG"),
          clock = NhlClockDto(timeRemaining = "08:42", inIntermission = false),
          homeTeam = NhlTeamDto(abbrev = "MIN", score = 2),
          awayTeam = NhlTeamDto(abbrev = "DAL", placeName = NhlLocalizedTextDto("Dallas"), commonName = NhlLocalizedTextDto("Stars"), score = 1),
        ),
      )

    val parsed =
      SportsScheduleParser.parseNhlSchedule(
        profile = MnTeamsCatalog.wild,
        responses = listOf(schedule),
        scoreboardGames = liveScoreboard,
        nowMillis = fixedNow,
      )

    assertEquals(GameStatus.LIVE, parsed.liveGame?.status)
    assertEquals("2ND • 08:42", parsed.liveGame?.statusDetail)
    assertEquals(2, parsed.liveGame?.mnScore)
    assertEquals("FINAL/OT", parsed.latestFinalGame?.statusDetail)
    assertEquals("1-0-0", parsed.seasonRecord)
  }

  @Test
  fun parseEspnNbaSchedule_andPolymorphicScoreAdapter() {
    val jsonStringScore = """{"id":"1","homeAway":"home","score":"118"}"""
    val jsonObjectScore = """{"id":"2","homeAway":"away","score":{"value":109.0,"displayValue":"109"}}"""
    val adapter = SportsNetworkModule.moshi.adapter(EspnCompetitorDto::class.java)

    assertEquals(118, adapter.fromJson(jsonStringScore)?.score?.points)
    assertEquals(109, adapter.fromJson(jsonObjectScore)?.score?.points)

    val schedule =
      EspnTeamScheduleResponse(
        team = EspnScheduleTeamInfoDto(recordSummary = "18-9"),
        events =
          listOf(
            EspnEventDto(
              id = "301",
              date = "2026-06-14T00:00Z",
              competitions =
                listOf(
                  EspnCompetitionDto(
                    date = "2026-06-14T00:00Z",
                    venue = EspnVenueDto("Target Center"),
                    status = EspnStatusDto(type = EspnStatusTypeDto(state = "post", completed = true, shortDetail = "Final")),
                    competitors =
                      listOf(
                        EspnCompetitorDto(homeAway = "home", winner = true, score = EspnScoreValue(118), team = EspnTeamDto(abbreviation = "MIN", displayName = "Minnesota Timberwolves")),
                        EspnCompetitorDto(homeAway = "away", winner = false, score = EspnScoreValue(104), team = EspnTeamDto(abbreviation = "DEN", displayName = "Denver Nuggets")),
                      ),
                  ),
                ),
            ),
            EspnEventDto(
              id = "302",
              date = "2026-06-17T00:00Z",
              competitions =
                listOf(
                  EspnCompetitionDto(
                    date = "2026-06-17T00:00Z",
                    venue = EspnVenueDto("Target Center"),
                    status = EspnStatusDto(type = EspnStatusTypeDto(state = "pre", completed = false)),
                    competitors =
                      listOf(
                        EspnCompetitorDto(homeAway = "home", team = EspnTeamDto(abbreviation = "MIN", displayName = "Minnesota Timberwolves")),
                        EspnCompetitorDto(homeAway = "away", team = EspnTeamDto(abbreviation = "LAL", displayName = "Los Angeles Lakers")),
                      ),
                  ),
                ),
            ),
          ),
      )

    val parsed =
      SportsScheduleParser.parseEspnNbaSchedule(
        profile = MnTeamsCatalog.timberwolves,
        scheduleResponse = schedule,
        nowMillis = fixedNow,
      )

    assertEquals("18-9", parsed.seasonRecord)
    assertEquals(1, parsed.upcomingGames.size)
    assertEquals("Los Angeles Lakers", parsed.nextHomeGame?.opponentName)
    assertEquals(GameStatus.SCHEDULED, parsed.nextHomeGame?.status)
    assertTrue(parsed.latestFinalGame?.didMnWin == true)
  }

  @Test
  fun sortProfilesForDashboard_placesLiveFirstThenChronologicalNextHomeGame() {
    fun game(team: MnTeamId, status: GameStatus, millis: Long) =
      ScheduledGame(
        id = "${team.name}_$millis",
        teamId = team,
        opponentName = "Opponent",
        opponentAbbrev = "OPP",
        opponentLogoUrl = null,
        isHomeGame = true,
        venueName = "Arena",
        startTimeUtcMillis = millis,
        dateLabel = "Dec 5",
        timeLabel = "7:00 PM CT",
        countdownLabel = null,
        status = status,
        statusDetail = status.name,
      )

    val panels =
      mapOf(
        // Twins: next home game far in future (April)
        MnTeamId.TWINS to
          PanelLoadState.Loaded(
            TeamPanelData(
              profile = MnTeamsCatalog.twins,
              liveGame = null,
              nextHomeGame = game(MnTeamId.TWINS, GameStatus.SCHEDULED, 4_000L),
              latestFinalGame = null,
              upcomingGames = emptyList(),
              recentGames = emptyList(),
            ),
          ),
        // Saints: no upcoming home game scheduled
        MnTeamId.SAINTS to
          PanelLoadState.Loaded(
            TeamPanelData(
              profile = MnTeamsCatalog.saints,
              liveGame = null,
              nextHomeGame = null,
              latestFinalGame = null,
              upcomingGames = emptyList(),
              recentGames = emptyList(),
            ),
          ),
        // Wild: playing LIVE right now
        MnTeamId.WILD to
          PanelLoadState.Loaded(
            TeamPanelData(
              profile = MnTeamsCatalog.wild,
              liveGame = game(MnTeamId.WILD, GameStatus.LIVE, 1_000L),
              nextHomeGame = game(MnTeamId.WILD, GameStatus.LIVE, 1_000L),
              latestFinalGame = null,
              upcomingGames = emptyList(),
              recentGames = emptyList(),
            ),
          ),
        // Timberwolves: next home game sooner than Twins (December)
        MnTeamId.TIMBERWOLVES to
          PanelLoadState.Loaded(
            TeamPanelData(
              profile = MnTeamsCatalog.timberwolves,
              liveGame = null,
              nextHomeGame = game(MnTeamId.TIMBERWOLVES, GameStatus.SCHEDULED, 2_000L),
              latestFinalGame = null,
              upcomingGames = emptyList(),
              recentGames = emptyList(),
            ),
          ),
      )

    val orderedIds = TwinCitiesUiState.sortProfilesForDashboard(panels).map { it.id }
    assertEquals(
      listOf(MnTeamId.WILD, MnTeamId.TIMBERWOLVES, MnTeamId.TWINS, MnTeamId.SAINTS),
      orderedIds,
    )
  }
}
