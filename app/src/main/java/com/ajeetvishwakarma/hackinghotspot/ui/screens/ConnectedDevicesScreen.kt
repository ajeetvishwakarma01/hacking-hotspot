package com.ajeetvishwakarma.hackinghotspot.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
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
import com.ajeetvishwakarma.hackinghotspot.domain.devices.OwnDeviceInformation
import com.ajeetvishwakarma.hackinghotspot.domain.devices.SavedDeviceLabel
import com.ajeetvishwakarma.hackinghotspot.viewmodel.DeviceCategoryFilter
import com.ajeetvishwakarma.hackinghotspot.viewmodel.DeviceStatusFilter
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
    onCategoryFilterChange: (DeviceCategoryFilter) -> Unit,
    onStatusFilterChange: (DeviceStatusFilter) -> Unit,
    onRemoveLabel: (String) -> Unit,
    onOpenSavedLabel: (String) -> Unit,
    onOpenOwnDevice: () -> Unit,
    onOpenLinkedDevices: () -> Unit,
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
                    text = "Device information center",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Only verified information from this phone and your local notes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRefresh, enabled = !uiState.isRefreshing) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh network information")
            }
        }

        DeviceOverviewCard(uiState)

        OwnDeviceSummaryCard(
            device = uiState.ownDevice,
            onClick = onOpenOwnDevice,
        )

        LocalNetworkCard(
            snapshot = uiState.localNetwork,
            isRefreshing = uiState.isRefreshing,
        )

        LinkedDeviceAvailabilityCard(onOpenLinkedDevices)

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
                    label = { Text("Search device name or local label") },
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

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceCategoryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.categoryFilter == filter,
                            onClick = { onCategoryFilterChange(filter) },
                            label = { Text(filter.title) },
                        )
                    }
                }

                Text(
                    text = "Connection status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceStatusFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.statusFilter == filter,
                            onClick = { onStatusFilterChange(filter) },
                            label = { Text(filter.title) },
                        )
                    }
                }

                if (uiState.showOwnDevice) {
                    OwnDeviceDirectoryRow(
                        device = uiState.ownDevice,
                        onClick = onOpenOwnDevice,
                    )
                }

                if (uiState.filteredLabels.isEmpty() && !uiState.showOwnDevice) {
                    Text(
                        text = if (uiState.savedLabels.isEmpty()) {
                            "No devices match this filter. Adding a local label creates a note only; it does not discover or monitor a device."
                        } else {
                            "No saved labels or visible device match this search or filter."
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
                    val ssid = snapshot.networkName
                    val networkName = when {
                        !snapshot.isConnected -> "Not connected"
                        snapshot.connectionType == "VPN" -> "Unavailable while VPN is active"
                        !snapshot.isWifi -> "Not connected over Wi-Fi"
                        ssid != null -> ssid
                        !snapshot.hasFineLocationPermission -> "Location permission needed"
                        !snapshot.locationEnabled -> "Location services are off"
                        else -> "Unavailable from Android",
                    }
                    DeviceInfoRow(
                        "Network name",
                        networkName,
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
private fun DeviceOverviewCard(uiState: DeviceManagerUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Device overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OverviewMetric(
                    title = "Local labels",
                    value = uiState.savedLabels.size.toString(),
                    modifier = Modifier.weight(1f),
                )
                OverviewMetric(
                    title = "Trusted labels",
                    value = uiState.savedLabels.count(SavedDeviceLabel::trusted).toString(),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OverviewMetric(
                    title = "Online linked",
                    value = "Unavailable",
                    modifier = Modifier.weight(1f),
                )
                OverviewMetric(
                    title = "Offline linked",
                    value = "Unavailable",
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "History records: ${uiState.localObservations.size} saved observations of this phone; not discovered devices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OverviewMetric(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun OwnDeviceSummaryCard(
    device: OwnDeviceInformation?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "My Android device",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = device?.model ?: "Model unavailable",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = listOfNotNull(device?.manufacturer, device?.androidVersion?.let { "Android $it" })
                    .ifEmpty { listOf("Device information unavailable") }
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = device?.let {
                    "${it.network.connectionType} · ${
                        if (it.network.isConnected) "Connected" else "Disconnected"
                    }"
                } ?: "Reading device information…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "View device details and locally saved history",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnDeviceDirectoryRow(
    device: OwnDeviceInformation?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = device?.deviceName ?: device?.model ?: "My Android device",
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = device?.let {
                    "Android device · ${if (it.network.isConnected) "Connected" else "Disconnected"}"
                } ?: "Device information unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LinkedDeviceAvailabilityCard(onOpenLinkedDevices: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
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
                        text = "Linked device details: Unavailable",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "No authenticated companion service is connected.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Android does not expose a general connected-client list to this app. No linked-device count or status is inferred; companion pairing and shared data are not integrated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onOpenLinkedDevices) {
                Text("Linked device settings")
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
