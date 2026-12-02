package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SportsDateFormatter
import com.example.data.repository.SportsRepository
import com.example.domain.model.MnTeamId
import com.example.domain.model.PanelLoadState
import com.example.domain.model.TeamPanelData
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class DashboardLayoutMode {
  STACK,
  QUAD_GRID,
}

enum class ScheduleFilter {
  ALL,
  HOME_ONLY,
  RECENT_FINALS,
}

data class TwinCitiesUiState(
  val panels: Map<MnTeamId, PanelLoadState> =
    MnTeamId.entries.associateWith { PanelLoadState.Loading },
  val isRefreshing: Boolean = false,
  val lastUpdatedLabel: String? = null,
  val selectedTeamForSheet: MnTeamId? = null,
  val sheetFilter: ScheduleFilter = ScheduleFilter.ALL,
  val userPreferredLayout: DashboardLayoutMode? = null,
) {
  val liveGamesCount: Int
    get() =
      panels.values.count { state ->
        state is PanelLoadState.Loaded && state.data.liveGame != null
      }

  val selectedTeamData: TeamPanelData?
    get() {
      val teamId = selectedTeamForSheet ?: return null
      return when (val state = panels[teamId]) {
        is PanelLoadState.Loaded -> state.data
        is PanelLoadState.Error -> state.cached
        else -> null
      }
    }
}

class TwinCitiesViewModel(
  private val repository: SportsRepository = SportsRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(TwinCitiesUiState())
  val uiState: StateFlow<TwinCitiesUiState> = _uiState.asStateFlow()

  init {
    refreshAll(showInitialLoading = true)
    startLiveScorePolling()
  }

  fun refreshAll(showInitialLoading: Boolean = false) {
    viewModelScope.launch {
      _uiState.update { current ->
        val updatedPanels =
          if (showInitialLoading) {
            MnTeamId.entries.associateWith { PanelLoadState.Loading }
          } else {
            current.panels
          }
        current.copy(panels = updatedPanels, isRefreshing = true)
      }

      val results =
        MnTeamId.entries
          .map { teamId -> async { teamId to repository.fetchTeamPanel(teamId) } }
          .awaitAll()

      _uiState.update { current ->
        val nextPanels = current.panels.toMutableMap()
        for ((teamId, result) in results) {
          val existingData =
            when (val prev = current.panels[teamId]) {
              is PanelLoadState.Loaded -> prev.data
              is PanelLoadState.Error -> prev.cached
              else -> null
            }
          nextPanels[teamId] =
            result.fold(
              onSuccess = { data -> PanelLoadState.Loaded(data) },
              onFailure = { error ->
                PanelLoadState.Error(
                  message = error.message ?: "Unable to load schedule",
                  cached = existingData,
                )
              },
            )
        }
        current.copy(
          panels = nextPanels,
          isRefreshing = false,
          lastUpdatedLabel = SportsDateFormatter.formatLastUpdated(),
        )
      }
    }
  }

  fun retryTeam(teamId: MnTeamId) {
    viewModelScope.launch {
      _uiState.update { current ->
        val updated = current.panels.toMutableMap()
        updated[teamId] = PanelLoadState.Loading
        current.copy(panels = updated)
      }
      val result = repository.fetchTeamPanel(teamId)
      _uiState.update { current ->
        val updated = current.panels.toMutableMap()
        updated[teamId] =
          result.fold(
            onSuccess = { PanelLoadState.Loaded(it) },
            onFailure = { PanelLoadState.Error(it.message ?: "Unable to load schedule") },
          )
        current.copy(
          panels = updated,
          lastUpdatedLabel = SportsDateFormatter.formatLastUpdated(),
        )
      }
    }
  }

  fun openTeamSchedule(teamId: MnTeamId) {
    _uiState.update {
      it.copy(selectedTeamForSheet = teamId, sheetFilter = ScheduleFilter.ALL)
    }
  }

  fun closeTeamSchedule() {
    _uiState.update { it.copy(selectedTeamForSheet = null) }
  }

  fun selectSheetFilter(filter: ScheduleFilter) {
    _uiState.update { it.copy(sheetFilter = filter) }
  }

  fun toggleLayoutMode(currentEffectiveMode: DashboardLayoutMode) {
    val nextMode =
      if (currentEffectiveMode == DashboardLayoutMode.STACK) {
        DashboardLayoutMode.QUAD_GRID
      } else {
        DashboardLayoutMode.STACK
      }
    _uiState.update { it.copy(userPreferredLayout = nextMode) }
  }

  private fun startLiveScorePolling() {
    viewModelScope.launch {
      while (isActive) {
        delay(LIVE_REFRESH_INTERVAL_MS)
        refreshAll(showInitialLoading = false)
      }
    }
  }

  companion object {
    private const val LIVE_REFRESH_INTERVAL_MS = 60_000L
  }
}
