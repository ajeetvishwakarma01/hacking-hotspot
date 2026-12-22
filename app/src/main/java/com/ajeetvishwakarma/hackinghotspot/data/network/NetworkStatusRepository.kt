package com.ajeetvishwakarma.hackinghotspot.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.ajeetvishwakarma.hackinghotspot.domain.network.NetworkStatus
import com.ajeetvishwakarma.hackinghotspot.domain.network.NetworkStatusRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidNetworkStatusRepository(context: Context) : NetworkStatusRepository {
    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeStatus(): Flow<NetworkStatus> = callbackFlow {
        fun publishCurrentStatus() {
            val network = connectivityManager.activeNetwork
            val capabilities = network?.let(connectivityManager::getNetworkCapabilities)
            trySend(
                NetworkStatus(
                    wifiConnected = capabilities?.hasTransport(
                        NetworkCapabilities.TRANSPORT_WIFI,
                    ) == true,
                    internetAvailable = capabilities?.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED,
                    ) == true,
                ),
            )
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = publishCurrentStatus()
            override fun onLost(network: Network) = publishCurrentStatus()
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) = publishCurrentStatus()
        }

        publishCurrentStatus()
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }
}
