package com.ajeetvishwakarma.hackinghotspot.data.devices

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.provider.Settings
import com.ajeetvishwakarma.hackinghotspot.domain.devices.DeviceManagerRepository
import com.ajeetvishwakarma.hackinghotspot.domain.devices.LocalDeviceObservation
import com.ajeetvishwakarma.hackinghotspot.domain.devices.LocalNetworkSnapshot
import com.ajeetvishwakarma.hackinghotspot.domain.devices.OwnDeviceInformation
import com.ajeetvishwakarma.hackinghotspot.domain.devices.SavedDeviceLabel
import java.util.UUID
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class AndroidDeviceManagerRepository(context: Context) : DeviceManagerRepository {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(ConnectivityManager::class.java)
    private val wifiManager = appContext.getSystemService(WifiManager::class.java)
    private val locationManager = appContext.getSystemService(LocationManager::class.java)
    private val preferences =
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun readLocalNetwork(): LocalNetworkSnapshot {
        val network = connectivityManager.activeNetwork
        val capabilities = network?.let(connectivityManager::getNetworkCapabilities)
        val linkProperties = network?.let(connectivityManager::getLinkProperties)
        val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasFineLocationPermission = hasLocationPermission()
        val locationEnabled = isLocationEnabled()
        val canReadName = hasFineLocationPermission && locationEnabled
        val wifiInfo = if (isWifi && canReadName) currentWifiInfo(capabilities) else null
        val ssid = wifiInfo?.ssid?.trim('"')?.takeUnless {
            it.isBlank() ||
                it.equals("0x", ignoreCase = true) ||
                it.equals("<unknown ssid>", ignoreCase = true)
        }

        return LocalNetworkSnapshot(
            isConnected = network != null,
            networkName = ssid,
            isWifi = isWifi,
            connectionType = connectionType(capabilities),
            internetValidated = capabilities?.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED,
            ) == true,
            interfaceName = linkProperties?.interfaceName,
            localAddresses = linkProperties?.linkAddresses.orEmpty()
                .mapNotNull { it.address.hostAddress }
                .distinct(),
            hasFineLocationPermission = hasFineLocationPermission,
            locationEnabled = locationEnabled,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    override fun ownDeviceInformation(): OwnDeviceInformation {
        val network = readLocalNetwork()
        return OwnDeviceInformation(
            deviceName = Settings.Global.getString(
                appContext.contentResolver,
                Settings.Global.DEVICE_NAME,
            )?.takeIf { it.isNotBlank() },
            manufacturer = Build.MANUFACTURER.takeIf { it.isNotBlank() },
            model = Build.MODEL.takeIf { it.isNotBlank() },
            androidVersion = Build.VERSION.RELEASE.takeIf { it.isNotBlank() }
                ?: "Unavailable",
            apiLevel = Build.VERSION.SDK_INT,
            category = "Android device (form factor not provided)",
            batteryPercentage = batteryPercentage(),
            network = network,
        )
    }

    override fun observeLocalNetwork(): Flow<LocalNetworkSnapshot> = callbackFlow {
        fun publish() {
            trySend(readLocalNetwork())
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = publish()
            override fun onLost(network: Network) = publish()
            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) = publish()

            override fun onLinkPropertiesChanged(
                network: Network,
                linkProperties: LinkProperties,
            ) = publish()
        }

        connectivityManager.registerDefaultNetworkCallback(callback)
        publish()
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }

    override fun savedLabels(): List<SavedDeviceLabel> {
        val raw = preferences.getString(SAVED_LABELS_KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                SavedDeviceLabel(
                    id = item.getString("id"),
                    label = item.getString("label"),
                    note = item.optString("note", ""),
                    trusted = item.optBoolean("trusted", false),
                    savedAtMillis = item.optLong("savedAtMillis", 0L),
                )
            }
        } catch (error: JSONException) {
            throw IllegalStateException("Saved device labels could not be read.", error)
        }
    }

    override fun addLabel(label: String): SavedDeviceLabel {
        val normalized = label.trim()
        require(normalized.isNotEmpty()) { "Enter a label before saving." }
        require(normalized.length <= MAX_LABEL_LENGTH) {
            "Device labels must be $MAX_LABEL_LENGTH characters or fewer."
        }
        val labels = savedLabels()
        require(labels.size < MAX_SAVED_LABELS) {
            "You can save up to $MAX_SAVED_LABELS local labels."
        }
        val saved = SavedDeviceLabel(
            id = UUID.randomUUID().toString(),
            label = normalized,
            trusted = false,
            savedAtMillis = System.currentTimeMillis(),
        )
        saveLabels(labels + saved)
        return saved
    }

    override fun renameLabel(id: String, label: String) {
        val normalized = label.trim()
        require(normalized.isNotEmpty()) { "Enter a label before saving." }
        require(normalized.length <= MAX_LABEL_LENGTH) {
            "Device labels must be $MAX_LABEL_LENGTH characters or fewer."
        }
        val current = savedLabels()
        require(current.any { it.id == id }) { "Saved device label was not found." }
        saveLabels(current.map { if (it.id == id) it.copy(label = normalized) else it })
    }

    override fun setTrusted(id: String, trusted: Boolean) {
        val current = savedLabels()
        require(current.any { it.id == id }) { "Saved device label was not found." }
        saveLabels(current.map { if (it.id == id) it.copy(trusted = trusted) else it })
    }

    override fun updateLabelNote(id: String, note: String) {
        require(note.length <= MAX_NOTE_LENGTH) {
            "Notes must be $MAX_NOTE_LENGTH characters or fewer."
        }
        val current = savedLabels()
        require(current.any { it.id == id }) { "Saved device label was not found." }
        saveLabels(current.map { if (it.id == id) it.copy(note = note.trim()) else it })
    }

    override fun removeLabel(id: String) {
        val current = savedLabels()
        require(current.any { it.id == id }) { "Saved device label was not found." }
        saveLabels(current.filterNot { it.id == id })
    }

    override fun localObservations(): List<LocalDeviceObservation> {
        val raw = preferences.getString(OBSERVATIONS_KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val addresses = item.getJSONArray("localAddresses")
                LocalDeviceObservation(
                    id = item.getString("id"),
                    recordedAtMillis = item.getLong("recordedAtMillis"),
                    networkName = item.optString("networkName")
                        .takeUnless { it.isBlank() || it == JSONObject.NULL.toString() },
                    connectionType = item.getString("connectionType"),
                    isConnected = item.getBoolean("isConnected"),
                    internetValidated = item.getBoolean("internetValidated"),
                    localAddresses = (0 until addresses.length()).map { addresses.getString(it) },
                )
            }.sortedByDescending(LocalDeviceObservation::recordedAtMillis)
        } catch (error: JSONException) {
            throw IllegalStateException("Local device history could not be read.", error)
        }
    }

    override fun recordLocalObservation(): LocalDeviceObservation {
        val network = readLocalNetwork()
        val observation = LocalDeviceObservation(
            id = UUID.randomUUID().toString(),
            recordedAtMillis = System.currentTimeMillis(),
            networkName = network.networkName,
            connectionType = network.connectionType,
            isConnected = network.isConnected,
            internetValidated = network.internetValidated,
            localAddresses = network.localAddresses,
        )
        saveObservations((listOf(observation) + localObservations()).take(MAX_OBSERVATIONS))
        return observation
    }

    override fun removeLocalObservation(id: String) {
        val current = localObservations()
        require(current.any { it.id == id }) { "History entry was not found." }
        saveObservations(current.filterNot { it.id == id })
    }

    private fun saveLabels(labels: List<SavedDeviceLabel>) {
        val array = JSONArray()
        labels.forEach { saved ->
            array.put(
                JSONObject()
                    .put("id", saved.id)
                    .put("label", saved.label)
                    .put("note", saved.note)
                    .put("trusted", saved.trusted)
                    .put("savedAtMillis", saved.savedAtMillis),
            )
        }
        preferences.edit().putString(SAVED_LABELS_KEY, array.toString()).apply()
    }

    private fun saveObservations(observations: List<LocalDeviceObservation>) {
        val array = JSONArray()
        observations.forEach { observation ->
            val addresses = JSONArray()
            observation.localAddresses.forEach { addresses.put(it) }
            array.put(
                JSONObject()
                    .put("id", observation.id)
                    .put("recordedAtMillis", observation.recordedAtMillis)
                    .put("networkName", observation.networkName)
                    .put("connectionType", observation.connectionType)
                    .put("isConnected", observation.isConnected)
                    .put("internetValidated", observation.internetValidated)
                    .put("localAddresses", addresses),
            )
        }
        preferences.edit().putString(OBSERVATIONS_KEY, array.toString()).apply()
    }

    private fun connectionType(capabilities: NetworkCapabilities?): String = when {
        capabilities == null -> "Disconnected"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile network"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
        else -> "Other network"
    }

    private fun batteryPercentage(): Int? =
        appContext.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }

    private fun hasLocationPermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    private fun isLocationEnabled(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        locationManager?.isLocationEnabled == true
    } else {
        Settings.Secure.getInt(
            appContext.contentResolver,
            Settings.Secure.LOCATION_MODE,
            Settings.Secure.LOCATION_MODE_OFF,
        ) != Settings.Secure.LOCATION_MODE_OFF
    }

    @Suppress("DEPRECATION")
    private fun currentWifiInfo(
        capabilities: NetworkCapabilities?,
    ): WifiInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return capabilities?.transportInfo as? WifiInfo
        }
        return wifiManager?.connectionInfo
    }

    private companion object {
        const val PREFERENCES_NAME = "device_manager_preferences"
        const val SAVED_LABELS_KEY = "saved_device_labels"
        const val OBSERVATIONS_KEY = "local_device_observations"
        const val MAX_LABEL_LENGTH = 40
        const val MAX_SAVED_LABELS = 100
        const val MAX_NOTE_LENGTH = 500
        const val MAX_OBSERVATIONS = 50
    }
}
