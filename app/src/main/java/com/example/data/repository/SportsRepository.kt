package com.example.data.repository

import com.example.data.remote.EspnNbaApiService
import com.example.data.remote.MlbApiService
import com.example.data.remote.MlbScheduleResponse
import com.example.data.remote.NhlApiService
import com.example.data.remote.SportsNetworkModule
import com.example.domain.model.MnTeamId
import com.example.domain.model.MnTeamsCatalog
import com.example.domain.model.TeamPanelData
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

class SportsRepository(
  private val mlbApi: MlbApiService = SportsNetworkModule.mlbApi,
  private val nhlApi: NhlApiService = SportsNetworkModule.nhlApi,
  private val espnNbaApi: EspnNbaApiService = SportsNetworkModule.espnNbaApi,
) {
  @Volatile private var resolvedSaintsTeamId: Int? = null

  suspend fun fetchTeamPanel(teamId: MnTeamId): Result<TeamPanelData> =
    withContext(Dispatchers.IO) {
      try {
        val data =
          when (teamId) {
            MnTeamId.TWINS -> fetchTwins()
            MnTeamId.SAINTS -> fetchSaints()
            MnTeamId.WILD -> fetchWild()
            MnTeamId.TIMBERWOLVES -> fetchTimberwolves()
          }
        Result.success(data)
      } catch (e: CancellationException) {
        throw e
      } catch (e: IOException) {
        Result.failure(IOException("Unable to reach league feed. Check network connection.", e))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun fetchTwins(): TeamPanelData {
    val year = SportsDateFormatter.currentYear()
    val responses = mutableListOf<MlbScheduleResponse>()
    val current = mlbApi.getSchedule(sportId = 1, teamId = TWINS_MLB_ID, season = year)
    responses.add(current)

    val parsedCurrent =
      SportsScheduleParser.parseMlbSchedule(
        profile = MnTeamsCatalog.twins,
        targetTeamId = TWINS_MLB_ID,
        responses = responses,
      )
    if (parsedCurrent.nextHomeGame == null) {
      runCatching {
          mlbApi.getSchedule(sportId = 1, teamId = TWINS_MLB_ID, season = year + 1)
        }
        .getOrNull()
        ?.let { nextSeason -> responses.add(nextSeason) }
    }
    return SportsScheduleParser.parseMlbSchedule(
      profile = MnTeamsCatalog.twins,
      targetTeamId = TWINS_MLB_ID,
      responses = responses,
    )
  }

  private suspend fun fetchSaints(): TeamPanelData {
    val saintsId = resolveSaintsTeamId()
    val profile =
      MnTeamsCatalog.saints.copy(
        primaryLogoUrl = "https://www.mlbstatic.com/team-logos/$saintsId.svg",
      )
    val year = SportsDateFormatter.currentYear()
    val responses = mutableListOf<MlbScheduleResponse>()
    val current = mlbApi.getSchedule(sportId = TRIPLE_A_SPORT_ID, teamId = saintsId, season = year)
    responses.add(current)

    val parsedCurrent =
      SportsScheduleParser.parseMlbSchedule(
        profile = profile,
        targetTeamId = saintsId,
        responses = responses,
      )
    if (parsedCurrent.nextHomeGame == null) {
      runCatching {
          mlbApi.getSchedule(sportId = TRIPLE_A_SPORT_ID, teamId = saintsId, season = year + 1)
        }
        .getOrNull()
        ?.let { nextSeason -> responses.add(nextSeason) }
    }
    return SportsScheduleParser.parseMlbSchedule(
      profile = profile,
      targetTeamId = saintsId,
      responses = responses,
    )
  }

  private suspend fun resolveSaintsTeamId(): Int {
    resolvedSaintsTeamId?.let { return it }
    val discovered =
      runCatching {
          val teams = mlbApi.getTeams(sportId = TRIPLE_A_SPORT_ID).teams.orEmpty()
          teams
            .firstOrNull { team ->
              team.parentOrgId == TWINS_MLB_ID ||
                team.name?.contains("St. Paul Saints", ignoreCase = true) == true
            }
            ?.id
        }
        .getOrNull()
    val finalId = discovered ?: DEFAULT_SAINTS_TEAM_ID
    resolvedSaintsTeamId = finalId
    return finalId
  }

  private suspend fun fetchWild(): TeamPanelData =
    withContext(Dispatchers.IO) {
      val scheduleDeferred = async { nhlApi.getClubScheduleNow("MIN") }
      val scoreboardDeferred = async { runCatching { nhlApi.getScoreboardNow() }.getOrNull() }

      val currentSchedule = scheduleDeferred.await()
      val scoreboardGames = scoreboardDeferred.await()?.games.orEmpty()
      val responses = mutableListOf(currentSchedule)

      val preliminary =
        SportsScheduleParser.parseNhlSchedule(
          profile = MnTeamsCatalog.wild,
          responses = responses,
          scoreboardGames = scoreboardGames,
        )
      if (preliminary.nextHomeGame == null && currentSchedule.nextSeason != null) {
        runCatching {
            nhlApi.getClubScheduleSeason("MIN", currentSchedule.nextSeason.toString())
          }
          .getOrNull()
          ?.let { responses.add(it) }
      }
      SportsScheduleParser.parseNhlSchedule(
        profile = MnTeamsCatalog.wild,
        responses = responses,
        scoreboardGames = scoreboardGames,
      )
    }

  private suspend fun fetchTimberwolves(): TeamPanelData =
    withContext(Dispatchers.IO) {
      val scheduleDeferred = async { espnNbaApi.getTeamSchedule("min") }
      val scoreboardDeferred = async { runCatching { espnNbaApi.getScoreboard() }.getOrNull() }

      var schedule = scheduleDeferred.await()
      val scoreboardEvents = scoreboardDeferred.await()?.events.orEmpty()

      var parsed =
        SportsScheduleParser.parseEspnNbaSchedule(
          profile = MnTeamsCatalog.timberwolves,
          scheduleResponse = schedule,
          scoreboardEvents = scoreboardEvents,
        )
      if (parsed.upcomingGames.isEmpty()) {
        val nextSeasonYear = SportsDateFormatter.currentYear() + 1
        runCatching { espnNbaApi.getTeamSchedule("min", season = nextSeasonYear) }
          .getOrNull()
          ?.let { next ->
            if (!next.events.isNullOrEmpty()) {
              schedule = next
              parsed =
                SportsScheduleParser.parseEspnNbaSchedule(
                  profile = MnTeamsCatalog.timberwolves,
                  scheduleResponse = schedule,
                  scoreboardEvents = scoreboardEvents,
                )
            }
          }
      }
      parsed
    }

  companion object {
    private const val TWINS_MLB_ID = 142
    private const val TRIPLE_A_SPORT_ID = 11
    private const val DEFAULT_SAINTS_TEAM_ID = 1960
  }
}
