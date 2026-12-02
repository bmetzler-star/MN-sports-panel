package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

interface MlbApiService {
  @GET("teams")
  suspend fun getTeams(@Query("sportId") sportId: Int): MlbTeamsResponse

  @GET("schedule")
  suspend fun getSchedule(
    @Query("sportId") sportId: Int,
    @Query("teamId") teamId: Int,
    @Query("season") season: Int,
    @Query("hydrate") hydrate: String = "linescore,team,venue",
  ): MlbScheduleResponse
}

@JsonClass(generateAdapter = true)
data class MlbTeamsResponse(
  val teams: List<MlbTeamDetailDto>? = null,
)

@JsonClass(generateAdapter = true)
data class MlbTeamDetailDto(
  val id: Int,
  val name: String? = null,
  val teamName: String? = null,
  val abbreviation: String? = null,
  val parentOrgId: Int? = null,
  val venue: MlbVenueDto? = null,
)

@JsonClass(generateAdapter = true)
data class MlbScheduleResponse(
  val dates: List<MlbScheduleDateDto>? = null,
)

@JsonClass(generateAdapter = true)
data class MlbScheduleDateDto(
  val date: String? = null,
  val games: List<MlbGameDto>? = null,
)

@JsonClass(generateAdapter = true)
data class MlbGameDto(
  val gamePk: Long,
  val gameType: String? = null,
  val gameDate: String? = null,
  val officialDate: String? = null,
  val status: MlbGameStatusDto? = null,
  val teams: MlbGameTeamsDto? = null,
  val venue: MlbVenueDto? = null,
  val linescore: MlbLinescoreDto? = null,
)

@JsonClass(generateAdapter = true)
data class MlbGameStatusDto(
  val abstractGameState: String? = null,
  val codedGameState: String? = null,
  val detailedState: String? = null,
  val statusCode: String? = null,
  val startTimeTBD: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class MlbGameTeamsDto(
  val away: MlbTeamSideDto? = null,
  val home: MlbTeamSideDto? = null,
)

@JsonClass(generateAdapter = true)
data class MlbTeamSideDto(
  val score: Int? = null,
  val isWinner: Boolean? = null,
  val leagueRecord: MlbLeagueRecordDto? = null,
  val team: MlbTeamRefDto? = null,
)

@JsonClass(generateAdapter = true)
data class MlbLeagueRecordDto(
  val wins: Int? = null,
  val losses: Int? = null,
)

@JsonClass(generateAdapter = true)
data class MlbTeamRefDto(
  val id: Int,
  val name: String? = null,
  val abbreviation: String? = null,
  val teamName: String? = null,
)

@JsonClass(generateAdapter = true)
data class MlbVenueDto(
  val id: Int? = null,
  val name: String? = null,
)

@JsonClass(generateAdapter = true)
data class MlbLinescoreDto(
  val currentInningOrdinal: String? = null,
  val inningState: String? = null,
  val inningHalf: String? = null,
)
