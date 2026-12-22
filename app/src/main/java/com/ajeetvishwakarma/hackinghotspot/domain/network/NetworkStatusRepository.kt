package com.ajeetvishwakarma.hackinghotspot.domain.network

import kotlinx.coroutines.flow.Flow

interface NetworkStatusRepository {
    fun observeStatus(): Flow<NetworkStatus>
}
