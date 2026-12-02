package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

interface NhlApiService {
  @GET("club-schedule-season/{team}/now")
  suspend fun getClubScheduleNow(@Path("team") team: String = "MIN"): NhlClubScheduleResponse

  @GET("club-schedule-season/{team}/{season}")
  suspend fun getClubScheduleSeason(
    @Path("team") team: String = "MIN",
    @Path("season") season: String,
  ): NhlClubScheduleResponse

  @GET("score/now")
  suspend fun getScoreboardNow(): NhlScoreboardResponse
}

@JsonClass(generateAdapter = true)
data class NhlClubScheduleResponse(
  val currentSeason: Long? = null,
  val nextSeason: Long? = null,
  val games: List<NhlGameDto>? = null,
)

@JsonClass(generateAdapter = true)
data class NhlScoreboardResponse(
  val games: List<NhlScoreboardGameDto>? = null,
)

@JsonClass(generateAdapter = true)
data class NhlScoreboardGameDto(
  val id: Long,
  val gameState: String? = null,
  val periodDescriptor: NhlPeriodDescriptorDto? = null,
  val clock: NhlClockDto? = null,
  val awayTeam: NhlTeamDto? = null,
  val homeTeam: NhlTeamDto? = null,
)

@JsonClass(generateAdapter = true)
data class NhlGameDto(
  val id: Long,
  val season: Long? = null,
  val gameType: Int? = null,
  val gameDate: String? = null,
  val startTimeUTC: String? = null,
  val gameState: String? = null,
  val venue: NhlLocalizedTextDto? = null,
  val awayTeam: NhlTeamDto? = null,
  val homeTeam: NhlTeamDto? = null,
  val periodDescriptor: NhlPeriodDescriptorDto? = null,
  val gameOutcome: NhlGameOutcomeDto? = null,
)

@JsonClass(generateAdapter = true)
data class NhlTeamDto(
  val id: Int? = null,
  val abbrev: String? = null,
  val placeName: NhlLocalizedTextDto? = null,
  val commonName: NhlLocalizedTextDto? = null,
  val logo: String? = null,
  val darkLogo: String? = null,
  val score: Int? = null,
)

@JsonClass(generateAdapter = true)
data class NhlLocalizedTextDto(
  val default: String? = null,
)

@JsonClass(generateAdapter = true)
data class NhlPeriodDescriptorDto(
  val number: Int? = null,
  val periodType: String? = null,
)

@JsonClass(generateAdapter = true)
data class NhlClockDto(
  val timeRemaining: String? = null,
  val inIntermission: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class NhlGameOutcomeDto(
  val lastPeriodType: String? = null,
)
