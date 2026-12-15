package io.github.kolod.bridgeszp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BridgesUiState(
    val stored: StoredState = StoredState(),
    val refreshing: Boolean = false,
    /** True when the last attempt failed; the cached data stays on screen. */
    val offline: Boolean = false,
)

class BridgesViewModel(private val repository: BridgeRepository) : ViewModel() {
    private val failures = MutableStateFlow(0)

    val state: StateFlow<BridgesUiState> =
        combine(repository.state, repository.refreshing, failures) { stored, refreshing, failed ->
            BridgesUiState(stored, refreshing, failed > 0)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, BridgesUiState(repository.state.value))

    /** Pull-to-refresh and the refresh button. */
    fun refresh() {
        viewModelScope.launch { refreshOnce() }
    }

    /**
     * Polls while the screen is visible (the caller cancels it when the app goes to the
     * background): every minute normally, with growing pauses while the server is unreachable.
     */
    suspend fun pollWhileVisible() {
        while (true) {
            refreshOnce()
            delay(TrafficRules.nextDelayMs(failures.value))
        }
    }

    private suspend fun refreshOnce() {
        when (repository.refresh()) {
            is RefreshResult.Success -> failures.value = 0
            is RefreshResult.Failure -> failures.value += 1
        }
    }

    companion object {
        fun factory(repository: BridgeRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { BridgesViewModel(repository) }
        }
    }
}
