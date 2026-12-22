package com.ajeetvishwakarma.hackinghotspot.domain.wifi

import kotlinx.coroutines.flow.Flow

class ScanNearbyWifiUseCase(
    private val repository: WifiScannerRepository,
) {
    operator fun invoke(): Flow<WifiScanUpdate> = repository.requestScan()
}
