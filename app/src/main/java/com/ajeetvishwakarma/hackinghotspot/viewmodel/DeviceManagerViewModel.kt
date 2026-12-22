package com.ajeetvishwakarma.hackinghotspot.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ajeetvishwakarma.hackinghotspot.data.devices.AndroidDeviceManagerRepository
import com.ajeetvishwakarma.hackinghotspot.domain.devices.DeviceManagerRepository
import com.ajeetvishwakarma.hackinghotspot.domain.devices.LocalDeviceObservation
import com.ajeetvishwakarma.hackinghotspot.domain.devices.LocalNetworkSnapshot
import com.ajeetvishwakarma.hackinghotspot.domain.devices.OwnDeviceInformation
import com.ajeetvishwakarma.hackinghotspot.domain.devices.SavedDeviceLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

enum class DeviceCategoryFilter(val title: String) {
    ALL("All categories"),
    ANDROID("Android device"),
    UNKNOWN("Unknown"),
}

enum class DeviceStatusFilter(val title: String) {
    ALL("All statuses"),
    CONNECTED("Connected"),
    DISCONNECTED("Disconnected"),
    UNTRACKED("Untracked"),
}

data class DeviceManagerUiState(
    val ownDevice: OwnDeviceInformation? = null,
    val localNetwork: LocalNetworkSnapshot? = null,
    val savedLabels: List<SavedDeviceLabel> = emptyList(),
    val localObservations: List<LocalDeviceObservation> = emptyList(),
    val searchQuery: String = "",
    val trustedOnly: Boolean = false,
    val categoryFilter: DeviceCategoryFilter = DeviceCategoryFilter.ALL,
    val statusFilter: DeviceStatusFilter = DeviceStatusFilter.ALL,
    val selectedLabelId: String? = null,
    val isRefreshing: Boolean = true,
    val errorMessage: String? = null,
) {
    val selectedLabel: SavedDeviceLabel?
        get() = savedLabels.firstOrNull { it.id == selectedLabelId }

    val filteredLabels: List<SavedDeviceLabel>
        get() = savedLabels.filter { label ->
            (!trustedOnly || label.trusted) &&
                (searchQuery.isBlank() || label.label.contains(searchQuery, ignoreCase = true)) &&
                categoryFilter != DeviceCategoryFilter.ANDROID &&
                statusFilter in setOf(DeviceStatusFilter.ALL, DeviceStatusFilter.UNTRACKED)
        }

    val showOwnDevice: Boolean
        get() {
            val info = ownDevice ?: return false
            val nameMatches = searchQuery.isBlank() ||
                listOfNotNull(info.deviceName, info.model, info.manufacturer)
                    .any { it.contains(searchQuery, ignoreCase = true) }
            val categoryMatches = categoryFilter in setOf(
                DeviceCategoryFilter.ALL,
                DeviceCategoryFilter.ANDROID,
            )
            val statusMatches = when (statusFilter) {
                DeviceStatusFilter.ALL -> true
                DeviceStatusFilter.CONNECTED -> info.network.isConnected
                DeviceStatusFilter.DISCONNECTED -> !info.network.isConnected
                DeviceStatusFilter.UNTRACKED -> false
            }
            return !trustedOnly && nameMatches && categoryMatches && statusMatches
        }
}

class DeviceManagerViewModel(
    private val repository: DeviceManagerRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeviceManagerUiState())
    val uiState: StateFlow<DeviceManagerUiState> = _uiState.asStateFlow()

    init {
        loadSavedLabels()
        loadLocalObservations()
        refresh()
        viewModelScope.launch {
            repository.observeLocalNetwork()
                .catch { error ->
                    update {
                        copy(
                            isRefreshing = false,
                            errorMessage = error.message
                                ?: "Current network information is unavailable.",
                        )
                    }
                }
                .collect { snapshot ->
                    update {
                        copy(
                            localNetwork = snapshot,
                            ownDevice = ownDevice?.copy(network = snapshot),
                            isRefreshing = false,
                            errorMessage = null,
                        )
                    }
                }
        }
    }

    fun refresh() {
        update { copy(isRefreshing = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val info = repository.ownDeviceInformation()
                update {
                    copy(
                        ownDevice = info,
                        localNetwork = info.network,
                        isRefreshing = false,
                        errorMessage = null,
                    )
                }
            } catch (error: SecurityException) {
                update {
                    copy(
                        isRefreshing = false,
                        errorMessage = error.message ?: "Android denied access to network details.",
                    )
                }
            } catch (error: IllegalStateException) {
                update {
                    copy(
                        isRefreshing = false,
                        errorMessage = error.message ?: "Network information could not be refreshed.",
                    )
                }
            }
        }
    }

    fun updateSearch(query: String) {
        update { copy(searchQuery = query) }
    }

    fun setTrustedOnly(trustedOnly: Boolean) {
        update { copy(trustedOnly = trustedOnly) }
    }

    fun setCategoryFilter(filter: DeviceCategoryFilter) {
        update { copy(categoryFilter = filter) }
    }

    fun setStatusFilter(filter: DeviceStatusFilter) {
        update { copy(statusFilter = filter) }
    }

    fun recordCurrentObservation() {
        try {
            repository.recordLocalObservation()
            update {
                copy(
                    localObservations = repository.localObservations(),
                    errorMessage = null,
                )
            }
        } catch (error: SecurityException) {
            update {
                copy(errorMessage = error.message ?: "Android denied access to network details.")
            }
        } catch (error: IllegalArgumentException) {
            update { copy(errorMessage = error.message ?: "The history entry could not be saved.") }
        } catch (error: IllegalStateException) {
            update { copy(errorMessage = error.message ?: "Local device history could not be saved.") }
        }
    }

    fun removeObservation(id: String) {
        try {
            repository.removeLocalObservation(id)
            update { copy(localObservations = repository.localObservations(), errorMessage = null) }
        } catch (error: IllegalArgumentException) {
            update { copy(errorMessage = error.message ?: "History entry was not found.") }
        } catch (error: IllegalStateException) {
            update { copy(errorMessage = error.message ?: "History entry could not be deleted.") }
        }
    }

    fun selectLabel(id: String?) {
        update { copy(selectedLabelId = id) }
    }

    fun addLabel(label: String) {
        updateLabelList { repository.addLabel(label) }
    }

    fun renameLabel(id: String, label: String) {
        mutateLabel { repository.renameLabel(id, label) }
    }

    fun updateLabelNote(id: String, note: String) {
        mutateLabel { repository.updateLabelNote(id, note) }
    }

    fun setTrusted(id: String, trusted: Boolean) {
        mutateLabel { repository.setTrusted(id, trusted) }
    }

    fun removeLabel(id: String) {
        mutateLabel { repository.removeLabel(id) }
        if (_uiState.value.selectedLabelId == id) selectLabel(null)
    }

    fun clearMessage() {
        update { copy(errorMessage = null) }
    }

    private fun loadSavedLabels() {
        try {
            update { copy(savedLabels = repository.savedLabels()) }
        } catch (error: IllegalStateException) {
            update {
                copy(
                    errorMessage = error.message ?: "Saved labels could not be loaded.",
                )
            }
        }
    }

    private fun loadLocalObservations() {
        try {
            update { copy(localObservations = repository.localObservations()) }
        } catch (error: IllegalStateException) {
            update {
                copy(errorMessage = error.message ?: "Local device history could not be loaded.")
            }
        }
    }

    private fun updateLabelList(create: () -> SavedDeviceLabel) {
        try {
            create()
            update { copy(savedLabels = repository.savedLabels(), errorMessage = null) }
        } catch (error: IllegalArgumentException) {
            update { copy(errorMessage = error.message ?: "The label is not valid.") }
        } catch (error: IllegalStateException) {
            update { copy(errorMessage = error.message ?: "The label could not be saved.") }
        }
    }

    private fun mutateLabel(action: () -> Unit) {
        try {
            action()
            update { copy(savedLabels = repository.savedLabels(), errorMessage = null) }
        } catch (error: IllegalArgumentException) {
            update { copy(errorMessage = error.message ?: "The saved label was not found.") }
        } catch (error: IllegalStateException) {
            update { copy(errorMessage = error.message ?: "The saved label could not be updated.") }
        }
    }

    private inline fun update(transform: DeviceManagerUiState.() -> DeviceManagerUiState) {
        _uiState.value = _uiState.value.transform()
    }

    class Factory(context: Context) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(DeviceManagerViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
            return DeviceManagerViewModel(AndroidDeviceManagerRepository(appContext)) as T
        }
    }
}
