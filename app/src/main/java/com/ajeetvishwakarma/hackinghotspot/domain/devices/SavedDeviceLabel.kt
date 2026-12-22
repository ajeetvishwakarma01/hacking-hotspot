package com.ajeetvishwakarma.hackinghotspot.domain.devices

data class SavedDeviceLabel(
    val id: String,
    val label: String,
    val note: String = "",
    val trusted: Boolean,
    val savedAtMillis: Long,
)

data class LocalNetworkSnapshot(
    val isConnected: Boolean,
    val networkName: String?,
    val isWifi: Boolean,
    val connectionType: String,
    val internetValidated: Boolean,
    val interfaceName: String?,
    val localAddresses: List<String>,
    val hasFineLocationPermission: Boolean,
    val locationEnabled: Boolean,
    val updatedAtMillis: Long,
)

data class OwnDeviceInformation(
    val deviceName: String?,
    val manufacturer: String?,
    val model: String?,
    val androidVersion: String,
    val apiLevel: Int,
    val category: String,
    val batteryPercentage: Int?,
    val network: LocalNetworkSnapshot,
)

data class LocalDeviceObservation(
    val id: String,
    val recordedAtMillis: Long,
    val networkName: String?,
    val connectionType: String,
    val isConnected: Boolean,
    val internetValidated: Boolean,
    val localAddresses: List<String>,
)

interface DeviceManagerRepository {
    fun observeLocalNetwork(): kotlinx.coroutines.flow.Flow<LocalNetworkSnapshot>
    fun readLocalNetwork(): LocalNetworkSnapshot
    fun ownDeviceInformation(): OwnDeviceInformation
    fun savedLabels(): List<SavedDeviceLabel>
    fun addLabel(label: String): SavedDeviceLabel
    fun renameLabel(id: String, label: String)
    fun updateLabelNote(id: String, note: String)
    fun setTrusted(id: String, trusted: Boolean)
    fun removeLabel(id: String)
    fun localObservations(): List<LocalDeviceObservation>
    fun recordLocalObservation(): LocalDeviceObservation
    fun removeLocalObservation(id: String)
}
