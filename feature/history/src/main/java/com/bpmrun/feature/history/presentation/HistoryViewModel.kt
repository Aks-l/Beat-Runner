package com.bpmrun.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.feature.history.domain.model.HistoricalRun
import com.bpmrun.feature.history.domain.model.RunStatistics
import com.bpmrun.feature.history.domain.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = _state.asStateFlow()
    
    init {
        loadHistory()
        loadStatistics()
    }
    
    private fun loadHistory() {
        historyRepository.getAllRuns()
            .onEach { runs ->
                _state.update { it.copy(runs = runs, isLoading = false) }
            }
            .catch { error ->
                _state.update { it.copy(
                    isLoading = false,
                    errorMessage = error.message
                )}
            }
            .launchIn(viewModelScope)
    }
    
    private fun loadStatistics() {
        viewModelScope.launch {
            when (val result = historyRepository.getAllTimeStatistics()) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    _state.update { it.copy(statistics = result.data) }
                }
                is com.bpmrun.core.common.result.Result.Error -> {
                    _state.update { it.copy(errorMessage = result.exception.message) }
                }
                else -> {}
            }
        }
    }
    
    fun deleteRun(runId: String) {
        viewModelScope.launch {
            when (historyRepository.deleteRun(runId)) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    // List will update automatically through Flow
                    loadStatistics() // Reload statistics
                }
                is com.bpmrun.core.common.result.Result.Error -> {
                    _state.update { it.copy(errorMessage = "Failed to delete run") }
                }
                else -> {}
            }
        }
    }
    
    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }
}

data class HistoryState(
    val isLoading: Boolean = true,
    val runs: List<HistoricalRun> = emptyList(),
    val statistics: RunStatistics? = null,
    val errorMessage: String? = null
)
