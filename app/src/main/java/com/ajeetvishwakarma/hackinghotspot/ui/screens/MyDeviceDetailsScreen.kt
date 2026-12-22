package com.ajeetvishwakarma.hackinghotspot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ajeetvishwakarma.hackinghotspot.domain.devices.LocalDeviceObservation
import com.ajeetvishwakarma.hackinghotspot.domain.devices.OwnDeviceInformation
import java.text.DateFormat
import java.util.Date

@Composable
fun MyDeviceDetailsScreen(
    device: OwnDeviceInformation?,
    observations: List<LocalDeviceObservation>,
    isRefreshing: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRecordObservation: () -> Unit,
    onRemoveObservation: (String) -> Unit,
    onOpenLinkedDevices: () -> Unit,
) {
    var showRecordConsent by remember { mutableStateOf(false) }
    val network = device?.network

    if (showRecordConsent) {
        AlertDialog(
            onDismissRequest = { showRecordConsent = false },
            title = { Text("Save a local observation?") },
            text = {
                Text(
                    "This saves the current connection type, network name when available, local IP addresses, and time in app-private storage on this phone. It is not uploaded and can be deleted here.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRecordObservation()
                        showRecordConsent = false
                    },
                ) { Text("Save on this phone") }
            },
            dismissButton = {
                TextButton(onClick = { showRecordConsent = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back to device center")
            }
            Text(
                text = "My device details",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh device information")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = device?.deviceName ?: device?.model ?: "Android device",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = device?.category ?: "Reading device information…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DetailRow("Device name", device?.deviceName ?: "Not reported by Android")
                DetailRow("Manufacturer", device?.manufacturer ?: "Unavailable")
                DetailRow("Model", device?.model ?: "Unavailable")
                DetailRow(
                    "Operating system",
                    device?.let { "Android ${it.androidVersion} · API ${it.apiLevel}" }
                        ?: "Unavailable",
                )
                DetailRow("Battery", device?.batteryPercentage?.let { "$it%" } ?: "Unavailable")
                DetailRow(
                    "Connection status",
                    network?.let { if (it.isConnected) "Connected" else "Disconnected" }
                        ?: "Unavailable",
                )
                DetailRow("Connection type", network?.connectionType ?: "Unavailable")
                DetailRow(
                    "Internet",
                    network?.let { if (it.internetValidated) "Validated" else "Not validated" }
                        ?: "Unavailable",
                )
                DetailRow(
                    "Wi-Fi network",
                    if (network == null) {
                        "Unavailable"
                    } else {
                        val ssid = network.networkName
                        when {
                            network.connectionType == "VPN" -> "Unavailable while VPN is active"
                            !network.isWifi -> "Not connected over Wi-Fi"
                            ssid != null -> ssid
                            !network.hasFineLocationPermission -> "Location permission needed"
                            !network.locationEnabled -> "Location services are off"
                            else -> "Unavailable from Android"
                        }
                    },
                )
                DetailRow(
                    "Local IP addresses",
                    network?.localAddresses?.take(4)?.ifEmpty { listOf("Unavailable") }
                        ?.joinToString() ?: "Unavailable",
                )
                DetailRow("MAC address", "Unavailable (Android privacy restrictions)")
                DetailRow("Form factor", "Not reported; no category is inferred")
                network?.interfaceName?.let { DetailRow("Network interface", it) }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Shared information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "This is the phone running the app. No Companion App links or remotely shared device information are available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenLinkedDevices,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Open linked devices")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Local connection history",
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = "History is opt-in. Only observations you save are kept on this phone; no linked devices are tracked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { showRecordConsent = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !isRefreshing && device != null,
                ) {
                    Text("Save current network observation")
                }

                if (observations.isEmpty()) {
                    Text(
                        text = "No local observations saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    observations.forEach { observation ->
                        ObservationRow(observation, onRemoveObservation)
                    }
                }
            }
        }

        errorMessage?.let { message ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = message,
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ObservationRow(
    observation: LocalDeviceObservation,
    onRemove: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    DateFormat.getDateTimeInstance().format(Date(observation.recordedAtMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${observation.connectionType} · ${
                        if (observation.isConnected) "Connected" else "Disconnected"
                    } · ${
                        if (observation.internetValidated) "Internet validated" else "Not validated"
                    }",
                    style = MaterialTheme.typography.bodySmall,
                )
                observation.networkName?.let {
                    Text("Network: $it", style = MaterialTheme.typography.bodySmall)
                }
                if (observation.localAddresses.isNotEmpty()) {
                    Text(
                        observation.localAddresses.take(4).joinToString(),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            IconButton(
                onClick = { onRemove(observation.id) },
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete saved observation")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            modifier = Modifier.weight(0.9f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            modifier = Modifier.weight(1.1f),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
    }
}
