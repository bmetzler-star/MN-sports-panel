package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.R
import com.example.domain.model.GameStatus
import com.example.domain.model.ScheduledGame
import com.example.domain.model.TeamPanelData
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.FinalEmerald
import com.example.ui.theme.FinalLossCoral
import com.example.ui.theme.FrostSecondary
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.teamBrandPaletteFor
import com.example.ui.viewmodel.ScheduleFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScheduleSheet(
  data: TeamPanelData,
  selectedFilter: ScheduleFilter,
  imageLoader: ImageLoader,
  onSelectFilter: (ScheduleFilter) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val palette = teamBrandPaletteFor(data.profile.id)

  val displayedGames =
    remember(data, selectedFilter) {
      when (selectedFilter) {
        ScheduleFilter.ALL -> {
          val active = listOfNotNull(data.liveGame)
          active + data.upcomingGames
        }
        ScheduleFilter.HOME_ONLY -> {
          val activeHome = listOfNotNull(data.liveGame?.takeIf { it.isHomeGame })
          activeHome + data.upcomingGames.filter { it.isHomeGame }
        }
        ScheduleFilter.RECENT_FINALS -> data.recentGames
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ArenaSurface,
    contentColor = IceWhite,
    modifier = Modifier.testTag("team_schedule_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp),
    ) {
      // Sheet Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TeamLogoBadge(
          logoUrl = data.profile.primaryLogoUrl,
          fallbackMonogram = data.profile.fallbackMonogram,
          contentDescription = stringResource(R.string.cd_team_logo, data.profile.displayName),
          badgeSurface = palette.badgeSurface,
          accentColor = palette.accent,
          imageLoader = imageLoader,
          size = 48.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = data.profile.displayName.uppercase(),
            style = MaterialTheme.typography.headlineSmall,
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val recordSuffix = data.seasonRecord?.let { " • $it" }.orEmpty()
          Text(
            text = "${data.profile.homeVenue}$recordSuffix",
            style = MaterialTheme.typography.bodySmall,
            color = FrostSecondary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_sheet_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.action_close_sheet),
            tint = FrostSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Filter Chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ScheduleFilterChip(
          label = stringResource(R.string.label_filter_all),
          selected = selectedFilter == ScheduleFilter.ALL,
          accentColor = palette.accent,
          testTag = "filter_all",
          onClick = { onSelectFilter(ScheduleFilter.ALL) },
        )
        ScheduleFilterChip(
          label = stringResource(R.string.label_filter_home),
          selected = selectedFilter == ScheduleFilter.HOME_ONLY,
          accentColor = palette.accent,
          testTag = "filter_home",
          onClick = { onSelectFilter(ScheduleFilter.HOME_ONLY) },
        )
        ScheduleFilterChip(
          label = stringResource(R.string.label_filter_recent),
          selected = selectedFilter == ScheduleFilter.RECENT_FINALS,
          accentColor = palette.accent,
          testTag = "filter_recent",
          onClick = { onSelectFilter(ScheduleFilter.RECENT_FINALS) },
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (displayedGames.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.label_no_upcoming_home),
            style = MaterialTheme.typography.titleMedium,
            color = IceWhite,
          )
          Text(
            text = stringResource(R.string.label_offseason_awaiting),
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().height(420.dp),
        ) {
          items(items = displayedGames, key = { it.id }) { game ->
            ScheduleGameRow(
              game = game,
              teamShort = data.profile.shortName,
              accentColor = palette.accent,
              imageLoader = imageLoader,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ScheduleFilterChip(
  label: String,
  selected: Boolean,
  accentColor: androidx.compose.ui.graphics.Color,
  testTag: String,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(text = label, style = MaterialTheme.typography.bodySmall) },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = accentColor.copy(alpha = 0.22f),
        selectedLabelColor = IceWhite,
        containerColor = ArenaSurfaceVariant,
        labelColor = FrostSecondary,
      ),
    border =
      FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = MaterialTheme.colorScheme.outline,
        selectedBorderColor = accentColor,
      ),
    modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
  )
}

@Composable
private fun ScheduleGameRow(
  game: ScheduledGame,
  teamShort: String,
  accentColor: androidx.compose.ui.graphics.Color,
  imageLoader: ImageLoader,
) {
  val borderColor =
    if (game.status == GameStatus.LIVE) LiveCrimson.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.outlineVariant

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = ObsidianCanvas.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OpponentMiniLogo(
        logoUrl = game.opponentLogoUrl,
        abbrev = game.opponentAbbrev,
        contentDescription = stringResource(R.string.cd_opponent_logo, game.opponentName),
        imageLoader = imageLoader,
        size = 34.dp,
      )

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(4.dp),
            color =
              if (game.isHomeGame) accentColor.copy(alpha = 0.22f)
              else ArenaSurfaceVariant,
          ) {
            Text(
              text =
                if (game.isHomeGame) stringResource(R.string.badge_home_game)
                else stringResource(R.string.badge_away_game),
              style = MaterialTheme.typography.labelSmall,
              color = if (game.isHomeGame) accentColor else FrostSecondary,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            )
          }
          Text(
            text = "${if (game.isHomeGame) "vs." else "@"} ${game.opponentName}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = "${game.dateLabel} • ${game.venueName}",
          style = MaterialTheme.typography.bodySmall,
          color = SlateMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        GameStatusPill(
          status = game.status,
          detailText = if (game.status == GameStatus.LIVE) game.statusDetail else null,
          didMnWin = game.didMnWin,
        )
        if (game.mnScore != null && game.opponentScore != null && game.status != GameStatus.SCHEDULED) {
          val scoreColor =
            when {
              game.status == GameStatus.LIVE -> IceWhite
              game.didMnWin == true -> FinalEmerald
              game.didMnWin == false -> FinalLossCoral
              else -> IceWhite
            }
          Text(
            text = "${teamShort.take(3).uppercase()} ${game.mnScore}–${game.opponentScore}",
            style = MaterialTheme.typography.labelMedium,
            color = scoreColor,
          )
        } else {
          Text(
            text = game.timeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = FrostSecondary,
          )
        }
      }
    }
  }
}
