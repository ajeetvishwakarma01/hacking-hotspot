package com.ajeetvishwakarma.hackinghotspot.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiAccessPoint
import com.ajeetvishwakarma.hackinghotspot.ui.components.SignalStrengthIndicator
import com.ajeetvishwakarma.hackinghotspot.viewmodel.WifiScannerUiState
import com.ajeetvishwakarma.hackinghotspot.viewmodel.WifiScannerViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun WifiScannerScreen(
    uiState: WifiScannerUiState,
    onScan: (Boolean) -> Unit,
    onNetworkSelected: (WifiAccessPoint) -> Unit,
    onPermissionDenied: () -> Unit,
    onEnvironmentRefresh: (Boolean) -> Unit,
    title: String = "Wi-Fi Scanner",
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasLocationPermission by remember {
        mutableStateOf(context.hasFineLocationPermission())
    }
    var showPermissionRationale by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLocationPermission = granted
        if (granted) onScan(true) else onPermissionDenied()
    }
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        hasLocationPermission = context.hasFineLocationPermission()
    }

    fun refreshPermissionAndEnvironment() {
        hasLocationPermission = context.hasFineLocationPermission()
        onEnvironmentRefresh(hasLocationPermission)
    }

    LaunchedEffect(Unit) { refreshPermissionAndEnvironment() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissionAndEnvironment()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun onScanPressed() {
        hasLocationPermission = context.hasFineLocationPermission()
        if (!hasLocationPermission) {
            showPermissionRationale = true
        } else if (!uiState.isWifiEnabled) {
            settingsLauncher.launch(Intent(Settings.ACTION_WIFI_SETTINGS))
        } else if (!uiState.isLocationEnabled) {
            settingsLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        } else {
            onScan(true)
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = { Text("Location permission needed") },
            text = {
                Text(
                    "Android treats nearby Wi-Fi scan results as location-sensitive. " +
                        "Hacking Hotspot needs location access only when you scan, to read " +
                        "network names and signal details. Your location is not collected or stored.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionRationale = false
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text("Not now")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp,
            top = 22.dp,
            end = 20.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Nearby networks reported by Android",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            ScannerStatusCard(
                uiState = uiState,
                hasLocationPermission = hasLocationPermission,
                onOpenWifiSettings = {
                    settingsLauncher.launch(Intent(Settings.ACTION_WIFI_SETTINGS))
                },
                onOpenLocationSettings = {
                    settingsLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                },
                onOpenAppSettings = {
                    val appSettings = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    settingsLauncher.launch(appSettings)
                },
            )
        }
        item {
            Button(
                onClick = ::onScanPressed,
                enabled = !uiState.isScanning && uiState.isWifiSupported,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                if (uiState.isScanning) {
                    val transition = rememberInfiniteTransition(label = "scan")
                    val rotation by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "scan_rotation",
                    )
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.rotate(rotation),
                    )
                    Spacer(Modifier.size(10.dp))
                    Text("Scanning nearby networks…")
                } else {
                    androidx.compose.material3.Icon(
                        imageVector = if (uiState.hasScanned) {
                            Icons.Outlined.Refresh
                        } else {
                            Icons.Outlined.Wifi
                        },
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(if (uiState.hasScanned) "Scan again" else "Scan nearby networks")
                }
            }
        }
        if (uiState.message != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = uiState.message,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (uiState.hasScanned || uiState.accessPoints.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.accessPoints.size} networks found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        uiState.lastScanAtMillis?.let { scannedAt ->
                            Text(
                                text = "Last scan · ${DateFormat.getDateTimeInstance().format(Date(scannedAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (uiState.isStale) {
                        Text(
                            text = "STALE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        if (!uiState.hasScanned && uiState.accessPoints.isEmpty() && !uiState.isScanning) {
            item { ScannerEmptyState() }
        }
        itemsIndexed(
            items = uiState.accessPoints,
            key = { index, accessPoint ->
                "${accessPoint.bssid ?: accessPoint.ssid}:${accessPoint.frequencyMhz}:$index"
            },
        ) { _, accessPoint ->
            AccessPointCard(
                accessPoint = accessPoint,
                onClick = { onNetworkSelected(accessPoint) },
            )
        }
    }
}

@Composable
private fun ScannerStatusCard(
    uiState: WifiScannerUiState,
    hasLocationPermission: Boolean,
    onOpenWifiSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.isWifiSupported) {
                StatusLine(
                    icon = Icons.Outlined.Wifi,
                    label = "Wi-Fi",
                    value = if (uiState.isWifiEnabled) "On" else "Off",
                    active = uiState.isWifiEnabled,
                )
                StatusLine(
                    icon = Icons.Outlined.LocationOn,
                    label = "Location services",
                    value = if (uiState.isLocationEnabled) "On" else "Off",
                    active = uiState.isLocationEnabled,
                )
            } else {
                Text(
                    text = "Wi-Fi scanning is not supported on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            when {
                !uiState.isWifiSupported -> Unit
                !hasLocationPermission -> {
                    Text(
                        text = "Location access is required by Android to reveal nearby Wi-Fi scan results. It is requested only when you start a scan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Review app permission")
                    }
                }
                !uiState.isWifiEnabled -> {
                    Text(
                        text = "Turn on Wi-Fi in system settings before scanning.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onOpenWifiSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Wi-Fi settings")
                    }
                }
                !uiState.isLocationEnabled -> {
                    Text(
                        text = "Android requires Location services to be enabled to provide Wi-Fi scan results.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenLocationSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Location settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(
    icon: ImageVector,
    label: String,
    value: String,
    active: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        ) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(9.dp).size(20.dp),
            )
        }
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Surface(
            shape = CircleShape,
            color = if (active) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.13f)
            },
        ) {
            Text(
                text = value,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ScannerEmptyState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Outlined.Wifi,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Scan to see nearby networks",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Results appear only when Android returns them. Nothing is simulated.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccessPointCard(
    accessPoint: WifiAccessPoint,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(11.dp).size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = accessPoint.ssid,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = "${accessPoint.band} · ${accessPoint.security} · ${accessPoint.rssi} dBm",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SignalStrengthIndicator(accessPoint)
            }
        }
    }
}

private fun android.content.Context.hasFineLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
