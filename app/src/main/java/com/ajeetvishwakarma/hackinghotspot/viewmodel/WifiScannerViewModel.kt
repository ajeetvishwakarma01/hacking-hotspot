package com.ajeetvishwakarma.hackinghotspot.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ajeetvishwakarma.hackinghotspot.data.wifi.AndroidWifiScannerRepository
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.ScanNearbyWifiUseCase
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiAccessPoint
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiScannerRepository
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiScanUpdate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class WifiScannerUiState(
    val isWifiSupported: Boolean = true,
    val isWifiEnabled: Boolean = false,
    val isLocationEnabled: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val accessPoints: List<WifiAccessPoint> = emptyList(),
    val lastScanAtMillis: Long? = null,
    val isStale: Boolean = false,
    val message: String? = null,
)

class WifiScannerViewModel(
    private val repository: WifiScannerRepository,
    private val scanNearbyWifi: ScanNearbyWifiUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WifiScannerUiState())
    val uiState: StateFlow<WifiScannerUiState> = _uiState.asStateFlow()
    private val _selectedAccessPoint = MutableStateFlow<WifiAccessPoint?>(null)
    val selectedAccessPoint: StateFlow<WifiAccessPoint?> = _selectedAccessPoint.asStateFlow()
    private var timeoutJob: Job? = null

    init {
        refreshEnvironment(hasLocationPermission = false)
    }

    fun refreshEnvironment(hasLocationPermission: Boolean) {
        val wifiSupported = try {
            repository.isWifiSupported()
        } catch (_: SecurityException) {
            false
        }
        val wifiEnabled = try {
            repository.isWifiEnabled()
        } catch (_: SecurityException) {
            false
        }
        val locationEnabled = try {
            repository.isLocationEnabled()
        } catch (_: SecurityException) {
            false
        }
        update {
            copy(
                isWifiSupported = wifiSupported,
                isWifiEnabled = wifiEnabled,
                isLocationEnabled = locationEnabled,
                hasLocationPermission = hasLocationPermission,
            )
        }
    }

    fun scan(hasLocationPermission: Boolean) {
        refreshEnvironment(hasLocationPermission)
        val current = _uiState.value
        when {
            !current.isWifiSupported -> update {
                copy(
                    isScanning = false,
                    message = "This device does not provide Wi-Fi scanning hardware.",
                )
            }
            !hasLocationPermission -> update {
                copy(
                    isScanning = false,
                    message = "Location permission is needed to read nearby Wi-Fi scan results.",
                )
            }
            !current.isWifiEnabled -> update {
                copy(isScanning = false, message = "Turn on Wi-Fi in Android settings to scan.")
            }
            !current.isLocationEnabled -> update {
                copy(
                    isScanning = false,
                    message = "Android requires Location services to be on for Wi-Fi scanning.",
                )
            }
            else -> startSystemScan()
        }
    }

    fun setPermissionDenied() {
        update {
            copy(
                hasLocationPermission = false,
                isScanning = false,
                message = "Location permission was not granted. Scan results are unavailable.",
            )
        }
    }

    fun selectAccessPoint(accessPoint: WifiAccessPoint) {
        _selectedAccessPoint.value = accessPoint
    }

    private fun startSystemScan() {
        if (_uiState.value.isScanning) return
        update { copy(isScanning = true, message = null) }
        timeoutJob?.cancel()
        timeoutJob = viewModelScope.launch {
            withTimeoutOrNull(SCAN_TIMEOUT_MILLIS) {
                scanNearbyWifi()
                    .catch { error ->
                        update {
                            copy(
                                hasLocationPermission = if (error is SecurityException) {
                                    false
                                } else {
                                    hasLocationPermission
                                },
                                isScanning = false,
                                isStale = lastScanAtMillis != null,
                                message = error.message
                                    ?: "Android denied access to the Wi-Fi scan.",
                            )
                        }
                    }
                    .collect(::onScanUpdate)
            }
            if (_uiState.value.isScanning) {
                update {
                    copy(
                        isScanning = false,
                        isStale = lastScanAtMillis != null,
                        message = "Android did not deliver scan results in time. Previous results, if any, are unchanged.",
                    )
                }
            }
        }
    }

    private fun onScanUpdate(scanUpdate: WifiScanUpdate) {
        if (!_uiState.value.isScanning) return
        if (scanUpdate.failureMessage != null) {
            update {
                copy(
                    hasLocationPermission = if (scanUpdate.permissionDenied) {
                        false
                    } else {
                        hasLocationPermission
                    },
                    isScanning = false,
                    isStale = lastScanAtMillis != null,
                    message = scanUpdate.failureMessage,
                )
            }
        } else if (!scanUpdate.resultsUpdated) {
            update {
                copy(
                    isScanning = false,
                    isStale = lastScanAtMillis != null,
                    message = "Android did not update scan results. Scanning may be throttled; showing the previous scan if available.",
                )
            }
        } else {
            update {
                copy(
                    isScanning = false,
                    hasScanned = true,
                    accessPoints = scanUpdate.accessPoints,
                    lastScanAtMillis = scanUpdate.completedAtMillis,
                    isStale = false,
                    message = if (scanUpdate.accessPoints.isEmpty()) {
                        "No Wi-Fi networks were returned by Android for this scan."
                    } else {
                        null
                    },
                )
            }
        }
    }

    private inline fun update(transform: WifiScannerUiState.() -> WifiScannerUiState) {
        _uiState.value = _uiState.value.transform()
    }

    class Factory(
        context: Context,
    ) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(WifiScannerViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
            val repository: WifiScannerRepository = AndroidWifiScannerRepository(appContext)
            return WifiScannerViewModel(repository, ScanNearbyWifiUseCase(repository)) as T
        }
    }

    private companion object {
        const val SCAN_TIMEOUT_MILLIS = 25_000L
    }
}
