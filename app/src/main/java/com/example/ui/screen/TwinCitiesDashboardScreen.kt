package com.example.ui.screen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.MnTeamsCatalog
import com.example.domain.model.PanelLoadState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.TeamBroadcastPanel
import com.example.ui.components.TeamScheduleSheet
import com.example.ui.components.rememberSvgImageLoader
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.FrostSecondary
import com.example.ui.theme.HomeGold
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveCrimsonContainer
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ScheduledCyan
import com.example.ui.viewmodel.DashboardLayoutMode
import com.example.ui.viewmodel.TwinCitiesUiState
import com.example.ui.viewmodel.TwinCitiesViewModel

@Composable
fun TwinCitiesDashboardScreen(
  viewModel: TwinCitiesViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val imageLoader = rememberSvgImageLoader()

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = ObsidianCanvas,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(ArenaSurface.copy(alpha = 0.6f), ObsidianCanvas, ObsidianCanvas),
            ),
          )
          .padding(innerPadding),
    ) {
      val isWideScreen = maxWidth >= 600.dp
      val effectiveLayout =
        uiState.userPreferredLayout
          ?: if (isWideScreen) DashboardLayoutMode.QUAD_GRID else DashboardLayoutMode.STACK

      Column(
        modifier = Modifier.fillMaxSize().widthIn(max = 1120.dp).align(Alignment.TopCenter),
      ) {
        DashboardHeaderBar(
          uiState = uiState,
          effectiveLayout = effectiveLayout,
          onToggleLayout = { viewModel.toggleLayoutMode(effectiveLayout) },
          onRefresh = { viewModel.refreshAll(showInitialLoading = false) },
        )

        if (effectiveLayout == DashboardLayoutMode.QUAD_GRID) {
          QuadGridPanels(
            uiState = uiState,
            imageLoader = imageLoader,
            isCompactCard = !isWideScreen,
            onPanelClick = { viewModel.openTeamSchedule(it) },
            onRetry = { viewModel.retryTeam(it) },
          )
        } else {
          StackedPanels(
            uiState = uiState,
            imageLoader = imageLoader,
            onPanelClick = { viewModel.openTeamSchedule(it) },
            onRetry = { viewModel.retryTeam(it) },
          )
        }
      }
    }
  }

  val selectedTeamData = uiState.selectedTeamData
  if (selectedTeamData != null) {
    TeamScheduleSheet(
      data = selectedTeamData,
      selectedFilter = uiState.sheetFilter,
      imageLoader = imageLoader,
      onSelectFilter = { viewModel.selectSheetFilter(it) },
      onDismiss = { viewModel.closeTeamSchedule() },
    )
  }
}

@Composable
private fun DashboardHeaderBar(
  uiState: TwinCitiesUiState,
  effectiveLayout: DashboardLayoutMode,
  onToggleLayout: () -> Unit,
  onRefresh: () -> Unit,
) {
  val spinTransition = rememberInfiniteTransition(label = "refresh_spin")
  val rotation by
    spinTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "refresh_rotation",
    )

  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = HomeGold,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.app_name).uppercase(),
          style = MaterialTheme.typography.headlineMedium,
          color = IceWhite,
        )
        if (uiState.liveGamesCount > 0) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = LiveCrimsonContainer,
            border = BorderStroke(1.dp, LiveCrimson),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              LivePulseDot(dotSize = 6.dp)
              Text(
                text = stringResource(R.string.label_games_live_count, uiState.liveGamesCount),
                style = MaterialTheme.typography.labelSmall,
                color = IceWhite,
              )
            }
          }
        }
      }

      val statusSubtitle =
        when {
          uiState.isRefreshing -> stringResource(R.string.label_updating)
          !uiState.lastUpdatedLabel.isNullOrBlank() ->
            "${stringResource(R.string.header_subtitle)} • ${stringResource(R.string.label_updated_prefix, uiState.lastUpdatedLabel)}"
          else -> stringResource(R.string.header_subtitle)
        }

      Text(
        text = statusSubtitle,
        style = MaterialTheme.typography.labelSmall,
        color = FrostSecondary,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onToggleLayout,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_layout_button"),
      ) {
        Icon(
          imageVector =
            if (effectiveLayout == DashboardLayoutMode.STACK) Icons.Rounded.GridView
            else Icons.Rounded.ViewAgenda,
          contentDescription =
            if (effectiveLayout == DashboardLayoutMode.STACK) {
              stringResource(R.string.action_toggle_grid)
            } else {
              stringResource(R.string.action_toggle_stack)
            },
          tint = FrostSecondary,
        )
      }

      IconButton(
        onClick = onRefresh,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_all_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.action_refresh),
          tint = if (uiState.isRefreshing) ScheduledCyan else IceWhite,
          modifier = Modifier.rotate(if (uiState.isRefreshing) rotation else 0f),
        )
      }
    }
  }
}

@Composable
private fun StackedPanels(
  uiState: TwinCitiesUiState,
  imageLoader: coil.ImageLoader,
  onPanelClick: (com.example.domain.model.MnTeamId) -> Unit,
  onRetry: (com.example.domain.model.MnTeamId) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dashboard_stack_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(items = MnTeamsCatalog.orderedProfiles, key = { it.id.name }) { profile ->
      TeamBroadcastPanel(
        profile = profile,
        loadState = uiState.panels[profile.id] ?: PanelLoadState.Loading,
        imageLoader = imageLoader,
        isCompactCard = false,
        onPanelClick = { onPanelClick(profile.id) },
        onRetryClick = { onRetry(profile.id) },
      )
    }
    item { Spacer(modifier = Modifier.height(8.dp)) }
  }
}

@Composable
private fun QuadGridPanels(
  uiState: TwinCitiesUiState,
  imageLoader: coil.ImageLoader,
  isCompactCard: Boolean,
  onPanelClick: (com.example.domain.model.MnTeamId) -> Unit,
  onRetry: (com.example.domain.model.MnTeamId) -> Unit,
) {
  val profiles = MnTeamsCatalog.orderedProfiles
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .testTag("dashboard_quad_grid"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val twins = profiles[0]
      val saints = profiles[1]
      TeamBroadcastPanel(
        profile = twins,
        loadState = uiState.panels[twins.id] ?: PanelLoadState.Loading,
        imageLoader = imageLoader,
        isCompactCard = isCompactCard,
        onPanelClick = { onPanelClick(twins.id) },
        onRetryClick = { onRetry(twins.id) },
        modifier = Modifier.weight(1f),
      )
      TeamBroadcastPanel(
        profile = saints,
        loadState = uiState.panels[saints.id] ?: PanelLoadState.Loading,
        imageLoader = imageLoader,
        isCompactCard = isCompactCard,
        onPanelClick = { onPanelClick(saints.id) },
        onRetryClick = { onRetry(saints.id) },
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val wild = profiles[2]
      val wolves = profiles[3]
      TeamBroadcastPanel(
        profile = wild,
        loadState = uiState.panels[wild.id] ?: PanelLoadState.Loading,
        imageLoader = imageLoader,
        isCompactCard = isCompactCard,
        onPanelClick = { onPanelClick(wild.id) },
        onRetryClick = { onRetry(wild.id) },
        modifier = Modifier.weight(1f),
      )
      TeamBroadcastPanel(
        profile = wolves,
        loadState = uiState.panels[wolves.id] ?: PanelLoadState.Loading,
        imageLoader = imageLoader,
        isCompactCard = isCompactCard,
        onPanelClick = { onPanelClick(wolves.id) },
        onRetryClick = { onRetry(wolves.id) },
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}
