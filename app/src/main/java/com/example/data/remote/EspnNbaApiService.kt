package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EspnNbaApiService {
  @GET("sports/basketball/nba/teams/{team}/schedule")
  suspend fun getTeamSchedule(
    @Path("team") team: String = "min",
    @Query("season") season: Int? = null,
  ): EspnTeamScheduleResponse

  @GET("sports/basketball/nba/scoreboard")
  suspend fun getScoreboard(): EspnScoreboardResponse
}

@JsonClass(generateAdapter = true)
data class EspnTeamScheduleResponse(
  val team: EspnScheduleTeamInfoDto? = null,
  val events: List<EspnEventDto>? = null,
)

@JsonClass(generateAdapter = true)
data class EspnScoreboardResponse(
  val events: List<EspnEventDto>? = null,
)

@JsonClass(generateAdapter = true)
data class EspnScheduleTeamInfoDto(
  val id: String? = null,
  val abbreviation: String? = null,
  val displayName: String? = null,
  val recordSummary: String? = null,
  val logo: String? = null,
)

@JsonClass(generateAdapter = true)
data class EspnEventDto(
  val id: String,
  val date: String? = null,
  val name: String? = null,
  val shortName: String? = null,
  val seasonType: EspnSeasonTypeDto? = null,
  val competitions: List<EspnCompetitionDto>? = null,
)

@JsonClass(generateAdapter = true)
data class EspnSeasonTypeDto(
  val id: String? = null,
  val type: Int? = null,
  val name: String? = null,
)

@JsonClass(generateAdapter = true)
data class EspnCompetitionDto(
  val id: String? = null,
  val date: String? = null,
  val venue: EspnVenueDto? = null,
  val competitors: List<EspnCompetitorDto>? = null,
  val status: EspnStatusDto? = null,
)

@JsonClass(generateAdapter = true)
data class EspnVenueDto(
  val fullName: String? = null,
)

@JsonClass(generateAdapter = true)
data class EspnCompetitorDto(
  val id: String? = null,
  val homeAway: String? = null,
  val winner: Boolean? = null,
  val score: EspnScoreValue? = null,
  val team: EspnTeamDto? = null,
)

data class EspnScoreValue(val points: Int?)

@JsonClass(generateAdapter = true)
data class EspnTeamDto(
  val id: String? = null,
  val abbreviation: String? = null,
  val displayName: String? = null,
  val shortDisplayName: String? = null,
  val name: String? = null,
  val logo: String? = null,
  val logos: List<EspnLogoDto>? = null,
)

@JsonClass(generateAdapter = true)
data class EspnLogoDto(
  val href: String? = null,
)

@JsonClass(generateAdapter = true)
data class EspnStatusDto(
  val displayClock: String? = null,
  val period: Int? = null,
  val type: EspnStatusTypeDto? = null,
)

@JsonClass(generateAdapter = true)
data class EspnStatusTypeDto(
  val name: String? = null,
  val state: String? = null,
  val completed: Boolean? = null,
  val description: String? = null,
  val detail: String? = null,
  val shortDetail: String? = null,
)
