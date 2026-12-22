package com.ajeetvishwakarma.hackinghotspot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.ajeetvishwakarma.hackinghotspot.domain.devices.LocalNetworkSnapshot
import com.ajeetvishwakarma.hackinghotspot.domain.devices.SavedDeviceLabel
import com.ajeetvishwakarma.hackinghotspot.viewmodel.DeviceManagerUiState
import java.text.DateFormat
import java.util.Date

@Composable
fun ConnectedDevicesScreen(
    uiState: DeviceManagerUiState,
    onRefresh: () -> Unit,
    onAddLabel: (String) -> Unit,
    onRenameLabel: (String, String) -> Unit,
    onSetTrusted: (String, Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onTrustedFilterChange: (Boolean) -> Unit,
    onRemoveLabel: (String) -> Unit,
    onOpenSavedLabel: (String) -> Unit,
    onOpenDiscovery: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingLabel by remember { mutableStateOf<SavedDeviceLabel?>(null) }
    var pendingRemoval by remember { mutableStateOf<SavedDeviceLabel?>(null) }

    if (showAddDialog) {
        DeviceLabelDialog(
            title = "Save a local label",
            initialValue = "",
            onDismiss = { showAddDialog = false },
            onSave = { label ->
                onAddLabel(label)
                showAddDialog = false
            },
        )
    }
    editingLabel?.let { label ->
        DeviceLabelDialog(
            title = "Rename local label",
            initialValue = label.label,
            onDismiss = { editingLabel = null },
            onSave = { name ->
                onRenameLabel(label.id, name)
                editingLabel = null
            },
        )
    }
    pendingRemoval?.let { label ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remove saved label?") },
            text = {
                Text("This deletes only the local note “${label.label}”. It does not disconnect or block a device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveLabel(label.id)
                        pendingRemoval = null
                    },
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Connected devices",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Your connection and local device notes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRefresh, enabled = !uiState.isRefreshing) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh network information")
            }
        }

        LocalNetworkCard(
            snapshot = uiState.localNetwork,
            isRefreshing = uiState.isRefreshing,
        )

        ClientVisibilityCard()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saved device labels",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${uiState.savedLabels.size} saved locally · not monitored",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Trusted is a personal note, not device authorization.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add a local device label")
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search saved labels") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                )

                FilterChip(
                    selected = uiState.trustedOnly,
                    onClick = { onTrustedFilterChange(!uiState.trustedOnly) },
                    label = { Text("Trusted only") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Star, contentDescription = null)
                    },
                )

                if (uiState.filteredLabels.isEmpty()) {
                    Text(
                        text = if (uiState.savedLabels.isEmpty()) {
                            "No local labels yet. Adding one creates a private note only; it does not discover, connect, or monitor a device."
                        } else {
                            "No saved labels match this search or filter."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    uiState.filteredLabels.forEach { label ->
                        SavedLabelRow(
                            label = label,
                            onClick = { onOpenSavedLabel(label.id) },
                            onRename = { editingLabel = label },
                            onToggleTrusted = {
                                onSetTrusted(label.id, !label.trusted)
                            },
                            onRemove = { pendingRemoval = label },
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenDiscovery,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Icon(Icons.Outlined.Devices, contentDescription = null)
            Text("Pairing and companion options", modifier = Modifier.padding(start = 8.dp))
        }

        uiState.errorMessage?.let { message ->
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
private fun LocalNetworkCard(
    snapshot: LocalNetworkSnapshot?,
    isRefreshing: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "This device's network",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            when {
                isRefreshing && snapshot == null -> Text("Reading Android network status…")
                snapshot == null -> Text("Network information is unavailable.")
                else -> {
                    DeviceInfoRow(
                        "Network name",
                        when {
                            !snapshot.isConnected -> "Not connected"
                            !snapshot.isWifi -> "Not connected over Wi-Fi"
                            snapshot.networkName != null -> snapshot.networkName
                            !snapshot.hasFineLocationPermission -> "Location permission needed"
                            !snapshot.locationEnabled -> "Location services are off"
                            else -> "Unavailable from Android",
                        },
                    )
                    DeviceInfoRow(
                        "Connection",
                        if (snapshot.isConnected) {
                            if (snapshot.isWifi) "Wi-Fi connected" else "Connected"
                        } else {
                            "No active network"
                        },
                    )
                    DeviceInfoRow(
                        "Internet",
                        if (snapshot.internetValidated) "Available" else "Not validated",
                    )
                    DeviceInfoRow(
                        "This device's local IP",
                        snapshot.localAddresses.take(3).ifEmpty { listOf("Unavailable") }
                            .joinToString(),
                    )
                    snapshot.interfaceName?.let { DeviceInfoRow("Interface", it) }
                    Text(
                        text = "Updated · ${DateFormat.getDateTimeInstance().format(Date(snapshot.updatedAtMillis))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClientVisibilityCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Connected clients: Not exposed",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Online: Not available · Offline: Not tracked",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Public Android APIs do not expose this app's hotspot-client list. This does not mean the network has no clients. Previous authorized device states are unavailable because companion pairing is not integrated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SavedLabelRow(
    label: SavedDeviceLabel,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onToggleTrusted: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Devices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(label.label, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (label.trusted) "Trusted local label · Unknown device"
                        else "Saved locally · Unknown device",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRename) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Rename local label")
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove local label")
                }
            }
            TextButton(
                onClick = onToggleTrusted,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
            ) {
                Icon(Icons.Outlined.Star, contentDescription = null)
                Text(
                    if (label.trusted) "Remove trusted mark" else "Mark trusted",
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun DeviceLabelDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember(title, initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Private label") },
                )
                Text(
                    text = "This label is stored on this device only. It is not a discovered device identity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(value) },
                enabled = value.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DeviceInfoRow(label: String, value: String) {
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
