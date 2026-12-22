package com.ajeetvishwakarma.hackinghotspot.domain.devices

data class SavedDeviceLabel(
    val id: String,
    val label: String,
    val trusted: Boolean,
    val savedAtMillis: Long,
)

data class LocalNetworkSnapshot(
    val isConnected: Boolean,
    val networkName: String?,
    val isWifi: Boolean,
    val internetValidated: Boolean,
    val interfaceName: String?,
    val localAddresses: List<String>,
    val hasFineLocationPermission: Boolean,
    val locationEnabled: Boolean,
    val updatedAtMillis: Long,
)

interface DeviceManagerRepository {
    fun observeLocalNetwork(): kotlinx.coroutines.flow.Flow<LocalNetworkSnapshot>
    fun readLocalNetwork(): LocalNetworkSnapshot
    fun savedLabels(): List<SavedDeviceLabel>
    fun addLabel(label: String): SavedDeviceLabel
    fun renameLabel(id: String, label: String)
    fun setTrusted(id: String, trusted: Boolean)
    fun removeLabel(id: String)
}
