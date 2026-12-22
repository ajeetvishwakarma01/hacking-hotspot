package com.ajeetvishwakarma.hackinghotspot.domain.network

import kotlinx.coroutines.flow.Flow

class ObserveNetworkStatusUseCase(
    private val repository: NetworkStatusRepository,
) {
    operator fun invoke(): Flow<NetworkStatus> = repository.observeStatus()
}
