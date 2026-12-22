package com.ajeetvishwakarma.hackinghotspot.data.wifi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiAccessPoint
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiScanUpdate
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiScannerRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidWifiScannerRepository(context: Context) : WifiScannerRepository {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(WifiManager::class.java)
    private val locationManager = appContext.getSystemService(LocationManager::class.java)

    override fun isWifiSupported(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI) && wifiManager != null

    override fun isWifiEnabled(): Boolean = wifiManager?.isWifiEnabled == true

    @Suppress("DEPRECATION")
    override fun isLocationEnabled(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        locationManager?.isLocationEnabled == true
    } else {
        Settings.Secure.getInt(
            appContext.contentResolver,
            Settings.Secure.LOCATION_MODE,
            Settings.Secure.LOCATION_MODE_OFF,
        ) != Settings.Secure.LOCATION_MODE_OFF
    }

    @Suppress("DEPRECATION")
    override fun requestScan(): Flow<WifiScanUpdate> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action != WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) return

                val updated = intent.getBooleanExtra(
                    WifiManager.EXTRA_RESULTS_UPDATED,
                    false,
                )
                val scanUpdate = if (!updated) {
                    WifiScanUpdate(
                        resultsUpdated = false,
                        accessPoints = emptyList(),
                        completedAtMillis = System.currentTimeMillis(),
                    )
                } else {
                    try {
                        WifiScanUpdate(
                            resultsUpdated = true,
                            accessPoints = wifiManager?.scanResults.orEmpty()
                                .map { it.toAccessPoint() }
                                .sortedByDescending(WifiAccessPoint::rssi),
                            completedAtMillis = System.currentTimeMillis(),
                        )
                    } catch (_: SecurityException) {
                        WifiScanUpdate(
                            resultsUpdated = false,
                            accessPoints = emptyList(),
                            completedAtMillis = System.currentTimeMillis(),
                            failureMessage = "Location permission is required to read scan results.",
                            permissionDenied = true,
                        )
                    }
                }
                trySend(scanUpdate)
                close()
            }
        }
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(receiver, filter)
        }
        try {
            if (wifiManager?.startScan() != true) {
                trySend(
                    WifiScanUpdate(
                        resultsUpdated = false,
                        accessPoints = emptyList(),
                        completedAtMillis = System.currentTimeMillis(),
                        failureMessage = "Android did not start a new scan. Scans may be throttled; try again later.",
                    ),
                )
                close()
            }
        } catch (error: SecurityException) {
            close(error)
        }

        awaitClose { appContext.unregisterReceiver(receiver) }
    }

    private fun ScanResult.toAccessPoint(): WifiAccessPoint {
        val rssi = level
        val capabilities = capabilities.orEmpty().uppercase()
        val signalPercent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            (WifiManager.calculateSignalLevel(rssi, 100) + 1).coerceIn(1, 100)
        } else {
            @Suppress("DEPRECATION")
            (WifiManager.calculateSignalLevel(rssi, 5) * 20).coerceIn(0, 100)
        }
        val visibleSsid = SSID?.takeUnless {
            it.isBlank() || it.equals("<unknown ssid>", ignoreCase = true)
        }
        val visibleBssid = BSSID?.takeUnless {
            it.isBlank() || it.equals("02:00:00:00:00:00", ignoreCase = true)
        }

        return WifiAccessPoint(
            ssid = visibleSsid ?: "Hidden network",
            bssid = visibleBssid,
            rssi = rssi,
            signalPercent = signalPercent,
            frequencyMhz = frequency,
            security = capabilities.toSecurityLabel(),
        )
    }

    private fun String.toSecurityLabel(): String = when {
        contains("SAE") || contains("WPA3") -> "WPA3"
        contains("EAP") -> "Enterprise"
        contains("PSK") && contains("WPA2") -> "WPA2"
        contains("PSK") || contains("WPA") -> "WPA"
        contains("WEP") -> "WEP"
        contains("OWE") -> "Enhanced Open"
        contains("ESS") -> "Open"
        else -> "Unknown"
    }
}
