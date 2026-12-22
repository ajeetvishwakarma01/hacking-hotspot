package com.ajeetvishwakarma.hackinghotspot.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ajeetvishwakarma.hackinghotspot.data.network.AndroidNetworkStatusRepository
import com.ajeetvishwakarma.hackinghotspot.domain.network.NetworkStatus
import com.ajeetvishwakarma.hackinghotspot.domain.network.ObserveNetworkStatusUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

sealed interface NetworkStatusUiState {
    data object Loading : NetworkStatusUiState
    data class Available(val status: NetworkStatus) : NetworkStatusUiState
    data class Error(val message: String) : NetworkStatusUiState
}

class NetworkStatusViewModel(
    private val observeNetworkStatus: ObserveNetworkStatusUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow<NetworkStatusUiState>(NetworkStatusUiState.Loading)
    val uiState: StateFlow<NetworkStatusUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeNetworkStatus()
                .catch { error ->
                    _uiState.value = NetworkStatusUiState.Error(
                        error.message ?: "Network status is temporarily unavailable.",
                    )
                }
                .collect { status ->
                    _uiState.value = NetworkStatusUiState.Available(status)
                }
        }
    }

    class Factory(context: Context) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(NetworkStatusViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
            return NetworkStatusViewModel(
                ObserveNetworkStatusUseCase(AndroidNetworkStatusRepository(appContext)),
            ) as T
        }
    }
}
