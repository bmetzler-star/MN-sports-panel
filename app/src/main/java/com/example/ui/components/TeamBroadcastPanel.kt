package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.R
import com.example.domain.model.GameStatus
import com.example.domain.model.MnTeamId
import com.example.domain.model.PanelLoadState
import com.example.domain.model.ScheduledGame
import com.example.domain.model.TeamPanelData
import com.example.domain.model.TeamProfile
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.FinalEmerald
import com.example.ui.theme.FinalLossCoral
import com.example.ui.theme.FrostSecondary
import com.example.ui.theme.HomeGold
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveCrimsonContainer
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TeamBrandPalette
import com.example.ui.theme.teamBrandPaletteFor

@Composable
fun TeamBroadcastPanel(
  profile: TeamProfile,
  loadState: PanelLoadState,
  imageLoader: ImageLoader,
  isCompactCard: Boolean,
  onPanelClick: () -> Unit,
  onRetryClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = teamBrandPaletteFor(profile.id)
  val loadedData =
    when (loadState) {
      is PanelLoadState.Loaded -> loadState.data
      is PanelLoadState.Error -> loadState.cached
      PanelLoadState.Loading -> null
    }
  val effectiveProfile = loadedData?.profile ?: profile
  val isLive = loadedData?.liveGame != null
  val borderStrokeColor =
    if (isLive) LiveCrimson.copy(alpha = 0.85f) else palette.accent.copy(alpha = 0.42f)

  val panelShape = RoundedCornerShape(20.dp)
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(panelShape)
        .clickable(enabled = loadedData != null, onClick = onPanelClick)
        .testTag("panel_${profile.id.name.lowercase()}"),
    shape = panelShape,
    color = ArenaSurface,
    border = BorderStroke(if (isLive) 1.5.dp else 1.dp, borderStrokeColor),
    tonalElevation = 4.dp,
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      // Moody atmospheric arena/ballpark artwork backdrop
      Image(
        painter = painterResource(id = effectiveProfile.backdropResId),
        contentDescription = stringResource(R.string.cd_venue_backdrop, effectiveProfile.displayName),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize().alpha(0.32f),
      )

      // Directional team-tinted dark scrim for crisp broadcast contrast
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.linearGradient(
                colors =
                  listOf(
                    ObsidianCanvas.copy(alpha = 0.92f),
                    palette.primaryTint.copy(alpha = 0.72f),
                    ObsidianCanvas.copy(alpha = 0.90f),
                  ),
              ),
            ),
      )

      // Top team-colored broadcast accent bar
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(3.dp)
            .background(
              Brush.horizontalGradient(
                colors = listOf(palette.accent, palette.secondaryAccent, Color.Transparent),
              ),
            )
            .align(Alignment.TopCenter),
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(if (isCompactCard) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PanelHeaderRow(
          profile = effectiveProfile,
          data = loadedData,
          palette = palette,
          imageLoader = imageLoader,
          isCompactCard = isCompactCard,
        )

        when (loadState) {
          PanelLoadState.Loading -> PanelLoadingBody(palette = palette)
          is PanelLoadState.Error -> {
            if (loadState.cached != null) {
              PanelLoadedBody(
                data = loadState.cached,
                palette = palette,
                imageLoader = imageLoader,
                isCompactCard = isCompactCard,
              )
            } else {
              PanelErrorBody(
                message = loadState.message,
                teamId = profile.id,
                onRetry = onRetryClick,
              )
            }
          }
          is PanelLoadState.Loaded -> {
            PanelLoadedBody(
              data = loadState.data,
              palette = palette,
              imageLoader = imageLoader,
              isCompactCard = isCompactCard,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PanelHeaderRow(
  profile: TeamProfile,
  data: TeamPanelData?,
  palette: TeamBrandPalette,
  imageLoader: ImageLoader,
  isCompactCard: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    TeamLogoBadge(
      logoUrl = profile.primaryLogoUrl,
      fallbackMonogram = profile.fallbackMonogram,
      contentDescription = stringResource(R.string.cd_team_logo, profile.displayName),
      badgeSurface = palette.badgeSurface,
      accentColor = palette.accent,
      imageLoader = imageLoader,
      size = if (isCompactCard) 46.dp else 54.dp,
    )

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = if (isCompactCard) profile.shortName.uppercase() else profile.displayName.uppercase(),
          style =
            if (isCompactCard) MaterialTheme.typography.titleLarge
            else MaterialTheme.typography.headlineSmall,
          color = IceWhite,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!data?.seasonRecord.isNullOrBlank() && !isCompactCard) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          ) {
            Text(
              text = data?.seasonRecord.orEmpty(),
              style = MaterialTheme.typography.labelSmall,
              color = FrostSecondary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      Text(
        text = "${profile.leagueLabel} • ${profile.homeVenue}",
        style = MaterialTheme.typography.bodySmall,
        color = FrostSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (data != null && !isCompactCard) {
      val live = data.liveGame
      val nextHome = data.nextHomeGame
      val latestFinal = data.latestFinalGame
      when {
        live != null ->
          GameStatusPill(
            status = GameStatus.LIVE,
            detailText = live.statusDetail,
            modifier = Modifier.testTag("status_badge_${profile.id.name.lowercase()}"),
          )
        nextHome != null ->
          GameStatusPill(
            status = GameStatus.SCHEDULED,
            detailText = nextHome.countdownLabel,
            modifier = Modifier.testTag("status_badge_${profile.id.name.lowercase()}"),
          )
        latestFinal != null ->
          GameStatusPill(
            status = GameStatus.FINAL,
            didMnWin = latestFinal.didMnWin,
            modifier = Modifier.testTag("status_badge_${profile.id.name.lowercase()}"),
          )
      }
    }
  }

  if (data != null && isCompactCard) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      val live = data.liveGame
      val nextHome = data.nextHomeGame
      val latestFinal = data.latestFinalGame
      when {
        live != null ->
          GameStatusPill(
            status = GameStatus.LIVE,
            detailText = live.statusDetail,
            modifier = Modifier.testTag("status_badge_${profile.id.name.lowercase()}"),
          )
        nextHome != null ->
          GameStatusPill(
            status = GameStatus.SCHEDULED,
            detailText = nextHome.countdownLabel,
            modifier = Modifier.testTag("status_badge_${profile.id.name.lowercase()}"),
          )
        latestFinal != null ->
          GameStatusPill(
            status = GameStatus.FINAL,
            didMnWin = latestFinal.didMnWin,
            modifier = Modifier.testTag("status_badge_${profile.id.name.lowercase()}"),
          )
      }
      if (!data.seasonRecord.isNullOrBlank()) {
        Text(
          text = data.seasonRecord,
          style = MaterialTheme.typography.labelSmall,
          color = FrostSecondary,
        )
      }
    }
  }
}

@Composable
private fun PanelLoadedBody(
  data: TeamPanelData,
  palette: TeamBrandPalette,
  imageLoader: ImageLoader,
  isCompactCard: Boolean,
) {
  val liveGame = data.liveGame
  val nextHomeGame = data.nextHomeGame
  val latestFinal = data.latestFinalGame

  // 1. Live Scoreboard Block if currently playing
  if (liveGame != null) {
    LiveScoreHeroCard(
      game = liveGame,
      teamShort = data.profile.shortName,
      imageLoader = imageLoader,
      isCompactCard = isCompactCard,
    )
  }

  // 2. Next Home Game Highlight (always shown unless the live game IS already the home game)
  if (nextHomeGame != null && nextHomeGame.id != liveGame?.id) {
    NextHomeGameBlock(
      game = nextHomeGame,
      palette = palette,
      imageLoader = imageLoader,
      isCompactCard = isCompactCard,
    )
  } else if (nextHomeGame == null && liveGame == null) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = ObsidianCanvas.copy(alpha = 0.52f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CalendarMonth,
          contentDescription = null,
          tint = SlateMuted,
          modifier = Modifier.size(18.dp),
        )
        Column {
          Text(
            text = stringResource(R.string.label_no_upcoming_home),
            style = MaterialTheme.typography.titleSmall,
            color = IceWhite,
          )
          Text(
            text = stringResource(R.string.label_offseason_awaiting),
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted,
          )
        }
      }
    }
  }

  // 3. Most Recent Completed Game Score Strip (shows FINAL status + score cleanly)
  if (latestFinal != null && liveGame == null) {
    LatestFinalScoreStrip(
      game = latestFinal,
      teamShort = data.profile.shortName,
      isCompactCard = isCompactCard,
    )
  }

  // 4. Timberwolves Panel: Dedicated inline Upcoming Schedule preview!
  if (data.profile.id == MnTeamId.TIMBERWOLVES && data.upcomingGames.isNotEmpty()) {
    TimberwolvesInlineSchedule(
      games = data.upcomingGames.take(if (isCompactCard) 2 else 3),
      palette = palette,
      imageLoader = imageLoader,
      isCompactCard = isCompactCard,
    )
  }

  // 5. Subtle footer action cue
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.End,
  ) {
    Text(
      text = stringResource(R.string.label_tap_full_schedule),
      style = MaterialTheme.typography.bodySmall,
      color = palette.secondaryAccent,
    )
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = palette.secondaryAccent,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun LiveScoreHeroCard(
  game: ScheduledGame,
  teamShort: String,
  imageLoader: ImageLoader,
  isCompactCard: Boolean,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = LiveCrimsonContainer.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          LivePulseDot(dotSize = 6.dp)
          Text(
            text =
              if (game.isHomeGame) {
                "${stringResource(R.string.badge_live_now)} • ${stringResource(R.string.badge_home_game)}"
              } else {
                "${stringResource(R.string.badge_live_now)} • ${stringResource(R.string.badge_away_game)}"
              },
            style = MaterialTheme.typography.labelSmall,
            color = IceWhite,
          )
        }
        Text(
          text = game.statusDetail,
          style = MaterialTheme.typography.labelMedium,
          color = HomeGold,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          OpponentMiniLogo(
            logoUrl = game.opponentLogoUrl,
            abbrev = game.opponentAbbrev,
            contentDescription = stringResource(R.string.cd_opponent_logo, game.opponentName),
            imageLoader = imageLoader,
            size = 28.dp,
          )
          Text(
            text =
              if (game.isHomeGame) {
                "${stringResource(R.string.label_vs)} ${if (isCompactCard) game.opponentAbbrev else game.opponentName}"
              } else {
                "${stringResource(R.string.label_at)} ${if (isCompactCard) game.opponentAbbrev else game.opponentName}"
              },
            style = MaterialTheme.typography.titleMedium,
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        val mnPts = game.mnScore?.toString() ?: "–"
        val oppPts = game.opponentScore?.toString() ?: "–"
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = ObsidianCanvas.copy(alpha = 0.78f),
        ) {
          Text(
            text = "${teamShort.take(3).uppercase()} $mnPts – $oppPts ${game.opponentAbbrev}",
            style = MaterialTheme.typography.labelLarge,
            color = IceWhite,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun NextHomeGameBlock(
  game: ScheduledGame,
  palette: TeamBrandPalette,
  imageLoader: ImageLoader,
  isCompactCard: Boolean,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = ObsidianCanvas.copy(alpha = 0.62f),
    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = null,
            tint = palette.secondaryAccent,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = stringResource(R.string.badge_next_home),
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryAccent,
          )
        }
        if (!game.gameTypeTag.isNullOrBlank()) {
          Text(
            text = game.gameTypeTag.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = FrostSecondary,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OpponentMiniLogo(
          logoUrl = game.opponentLogoUrl,
          abbrev = game.opponentAbbrev,
          contentDescription = stringResource(R.string.cd_opponent_logo, game.opponentName),
          imageLoader = imageLoader,
          size = if (isCompactCard) 28.dp else 34.dp,
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "${stringResource(R.string.label_vs)} ${game.opponentName}",
            style =
              if (isCompactCard) MaterialTheme.typography.titleSmall
              else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "${game.dateLabel} • ${game.timeLabel}",
              style = MaterialTheme.typography.labelMedium,
              color = FrostSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (!isCompactCard) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = game.venueName,
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LatestFinalScoreStrip(
  game: ScheduledGame,
  teamShort: String,
  isCompactCard: Boolean,
) {
  val mnScore = game.mnScore
  val oppScore = game.opponentScore
  val outcomeColor =
    when (game.didMnWin) {
      true -> FinalEmerald
      false -> FinalLossCoral
      null -> FrostSecondary
    }
  val outcomePrefix =
    when (game.didMnWin) {
      true -> "W"
      false -> "L"
      null -> ""
    }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(ObsidianCanvas.copy(alpha = 0.48f))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
        .padding(horizontal = 10.dp, vertical = 7.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.weight(1f),
    ) {
      Surface(
        shape = RoundedCornerShape(5.dp),
        color = outcomeColor.copy(alpha = 0.16f),
      ) {
        Text(
          text =
            if (outcomePrefix.isNotEmpty()) "${game.statusDetail.uppercase()} • $outcomePrefix"
            else game.statusDetail.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = outcomeColor,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
      val matchupPrefix = if (game.isHomeGame) "vs" else "@"
      Text(
        text = "$matchupPrefix ${if (isCompactCard) game.opponentAbbrev else game.opponentName}",
        style = MaterialTheme.typography.bodySmall,
        color = FrostSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (mnScore != null && oppScore != null) {
      Text(
        text = "${teamShort.take(3).uppercase()} $mnScore–$oppScore ${game.opponentAbbrev}",
        style = MaterialTheme.typography.labelMedium,
        color = IceWhite,
      )
    }
  }
}

@Composable
private fun TimberwolvesInlineSchedule(
  games: List<ScheduledGame>,
  palette: TeamBrandPalette,
  imageLoader: ImageLoader,
  isCompactCard: Boolean,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(ObsidianCanvas.copy(alpha = 0.56f))
        .border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
        .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = stringResource(R.string.label_wolves_schedule),
      style = MaterialTheme.typography.labelSmall,
      color = palette.accent,
    )

    games.forEach { game ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(4.dp),
          color =
            if (game.isHomeGame) palette.accent.copy(alpha = 0.2f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        ) {
          Text(
            text =
              if (game.isHomeGame) stringResource(R.string.badge_home_game)
              else stringResource(R.string.badge_away_game),
            style = MaterialTheme.typography.labelSmall,
            color = if (game.isHomeGame) palette.accent else FrostSecondary,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }

        OpponentMiniLogo(
          logoUrl = game.opponentLogoUrl,
          abbrev = game.opponentAbbrev,
          contentDescription = stringResource(R.string.cd_opponent_logo, game.opponentName),
          imageLoader = imageLoader,
          size = 20.dp,
        )

        Text(
          text = if (isCompactCard) game.opponentAbbrev else game.opponentName,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
          color = IceWhite,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Text(
          text = "${game.dateLabel} • ${game.timeLabel.removeSuffix(" CT")}",
          style = MaterialTheme.typography.labelSmall,
          color = FrostSecondary,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun PanelLoadingBody(palette: TeamBrandPalette) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    CircularProgressIndicator(
      modifier = Modifier.size(20.dp),
      color = palette.accent,
      strokeWidth = 2.5.dp,
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = stringResource(R.string.label_loading_schedule),
      style = MaterialTheme.typography.bodyMedium,
      color = FrostSecondary,
    )
  }
}

@Composable
private fun PanelErrorBody(
  message: String,
  teamId: MnTeamId,
  onRetry: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(ObsidianCanvas.copy(alpha = 0.6f))
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = FinalLossCoral,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = message.ifBlank { stringResource(R.string.label_error_network) },
        style = MaterialTheme.typography.bodySmall,
        color = FrostSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }

    OutlinedButton(
      onClick = onRetry,
      colors = ButtonDefaults.outlinedButtonColors(contentColor = IceWhite),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier =
        Modifier.minimumInteractiveComponentSize().testTag("retry_${teamId.name.lowercase()}"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Refresh,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(text = stringResource(R.string.action_retry))
    }
  }
}
