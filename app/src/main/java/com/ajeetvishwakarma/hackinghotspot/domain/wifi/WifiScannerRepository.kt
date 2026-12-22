package com.ajeetvishwakarma.hackinghotspot.domain.wifi

import kotlinx.coroutines.flow.Flow

data class WifiScanUpdate(
    val resultsUpdated: Boolean,
    val accessPoints: List<WifiAccessPoint>,
    val completedAtMillis: Long,
    val failureMessage: String? = null,
    val permissionDenied: Boolean = false,
)

interface WifiScannerRepository {
    fun requestScan(): Flow<WifiScanUpdate>
    fun isWifiSupported(): Boolean
    fun isWifiEnabled(): Boolean
    fun isLocationEnabled(): Boolean
}
