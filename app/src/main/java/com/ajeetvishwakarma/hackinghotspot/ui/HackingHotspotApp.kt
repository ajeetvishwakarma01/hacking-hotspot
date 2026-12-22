package com.ajeetvishwakarma.hackinghotspot.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ajeetvishwakarma.hackinghotspot.ui.navigation.AppRoute
import com.ajeetvishwakarma.hackinghotspot.ui.screens.ConnectByMobileNumberScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.ConnectedDevicesScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.DashboardScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.DeviceDiscoveryScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.FeaturePlaceholderScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.LinkedDevicesScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.MyDeviceDetailsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.RemoteDeviceDashboardScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.RemoteSettingsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.SavedDeviceDetailsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.SettingsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.WifiNetworkDetailsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.WifiScannerScreen
import com.ajeetvishwakarma.hackinghotspot.ui.theme.ThemeMode
import com.ajeetvishwakarma.hackinghotspot.viewmodel.NetworkStatusViewModel
import com.ajeetvishwakarma.hackinghotspot.viewmodel.DeviceManagerViewModel
import com.ajeetvishwakarma.hackinghotspot.viewmodel.WifiScannerViewModel

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(AppRoute.HOME, "Home", Icons.Outlined.Dashboard),
    BottomDestination(AppRoute.SCANNER, "Scanner", Icons.Outlined.Wifi),
    BottomDestination(AppRoute.DEVICES, "Devices", Icons.Outlined.Devices),
    BottomDestination(AppRoute.SECURITY, "Security", Icons.Outlined.Security),
    BottomDestination(AppRoute.SETTINGS, "Settings", Icons.Outlined.Settings),
)

private val deviceRoutes = setOf(
    AppRoute.SAVED_DEVICE_DETAILS,
    AppRoute.DEVICE_DISCOVERY,
    AppRoute.MY_DEVICE_DETAILS,
    AppRoute.LINK_DEVICE,
    AppRoute.LINKED_DEVICES,
    AppRoute.REMOTE_DASHBOARD,
    AppRoute.REMOTE_SETTINGS,
)

private val scannerRoutes = setOf(
    AppRoute.NETWORK_DETAILS,
    AppRoute.HOTSPOT,
    AppRoute.HOTSPOT_DETAILS,
)

@Composable
fun HackingHotspotApp(
    networkViewModel: NetworkStatusViewModel,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val wifiScannerViewModel: WifiScannerViewModel = viewModel(
        factory = WifiScannerViewModel.Factory(context.applicationContext),
    )
    val deviceManagerViewModel: DeviceManagerViewModel = viewModel(
        factory = DeviceManagerViewModel.Factory(context.applicationContext),
    )
    val deviceManagerState by deviceManagerViewModel.uiState.collectAsStateWithLifecycle()
    val wifiScannerState by wifiScannerViewModel.uiState.collectAsStateWithLifecycle()
    val selectedAccessPoint by wifiScannerViewModel.selectedAccessPoint.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val networkState by networkViewModel.uiState.collectAsStateWithLifecycle()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                bottomDestinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == destination.route
                    } == true || (
                        destination.route == AppRoute.SCANNER &&
                            currentDestination?.route?.let { it in scannerRoutes } == true
                        ) || (
                        destination.route == AppRoute.DEVICES &&
                            currentDestination?.route?.let { it in deviceRoutes } == true
                        )
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                            )
                        },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(AppRoute.HOME) {
                DashboardScreen(
                    networkState = networkState,
                    onNavigate = { route -> navController.navigate(route) },
                )
            }
            composable(AppRoute.SCANNER) {
                WifiScannerScreen(
                    uiState = wifiScannerState,
                    onScan = wifiScannerViewModel::scan,
                    onNetworkSelected = { accessPoint ->
                        wifiScannerViewModel.selectAccessPoint(accessPoint)
                        navController.navigate(AppRoute.NETWORK_DETAILS)
                    },
                    onPermissionDenied = wifiScannerViewModel::setPermissionDenied,
                    onEnvironmentRefresh = wifiScannerViewModel::refreshEnvironment,
                )
            }
            composable(AppRoute.HOTSPOT) {
                WifiScannerScreen(
                    uiState = wifiScannerState,
                    onScan = wifiScannerViewModel::scan,
                    onNetworkSelected = { accessPoint ->
                        wifiScannerViewModel.selectAccessPoint(accessPoint)
                        navController.navigate(AppRoute.HOTSPOT_DETAILS)
                    },
                    onPermissionDenied = wifiScannerViewModel::setPermissionDenied,
                    onEnvironmentRefresh = wifiScannerViewModel::refreshEnvironment,
                    title = "Hotspot Scanner",
                )
            }
            composable(AppRoute.NETWORK_DETAILS) {
                WifiNetworkDetailsScreen(
                    accessPoint = selectedAccessPoint,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoute.HOTSPOT_DETAILS) {
                WifiNetworkDetailsScreen(
                    accessPoint = selectedAccessPoint,
                    onBack = { navController.popBackStack() },
                    title = "Hotspot details",
                )
            }
            composable(AppRoute.DEVICES) {
                ConnectedDevicesScreen(
                    uiState = deviceManagerState,
                    onRefresh = deviceManagerViewModel::refresh,
                    onAddLabel = deviceManagerViewModel::addLabel,
                    onRenameLabel = deviceManagerViewModel::renameLabel,
                    onSetTrusted = deviceManagerViewModel::setTrusted,
                    onSearchChange = deviceManagerViewModel::updateSearch,
                    onTrustedFilterChange = deviceManagerViewModel::setTrustedOnly,
                    onCategoryFilterChange = deviceManagerViewModel::setCategoryFilter,
                    onStatusFilterChange = deviceManagerViewModel::setStatusFilter,
                    onRemoveLabel = deviceManagerViewModel::removeLabel,
                    onOpenOwnDevice = { navController.navigate(AppRoute.MY_DEVICE_DETAILS) },
                    onOpenLinkedDevices = { navController.navigate(AppRoute.LINKED_DEVICES) },
                    onOpenSavedLabel = { id ->
                        deviceManagerViewModel.selectLabel(id)
                        navController.navigate(AppRoute.SAVED_DEVICE_DETAILS)
                    },
                    onOpenDiscovery = { navController.navigate(AppRoute.DEVICE_DISCOVERY) },
                )
            }
            composable(AppRoute.MY_DEVICE_DETAILS) {
                MyDeviceDetailsScreen(
                    device = deviceManagerState.ownDevice,
                    observations = deviceManagerState.localObservations,
                    isRefreshing = deviceManagerState.isRefreshing,
                    errorMessage = deviceManagerState.errorMessage,
                    onBack = { navController.popBackStack() },
                    onRefresh = deviceManagerViewModel::refresh,
                    onRecordObservation = deviceManagerViewModel::recordCurrentObservation,
                    onRemoveObservation = deviceManagerViewModel::removeObservation,
                    onOpenLinkedDevices = { navController.navigate(AppRoute.LINKED_DEVICES) },
                )
            }
            composable(AppRoute.SAVED_DEVICE_DETAILS) {
                SavedDeviceDetailsScreen(
                    label = deviceManagerState.selectedLabel,
                    errorMessage = deviceManagerState.errorMessage,
                    onBack = { navController.popBackStack() },
                    onRename = { label ->
                        deviceManagerState.selectedLabel?.let { saved ->
                            deviceManagerViewModel.renameLabel(saved.id, label)
                        }
                    },
                    onUpdateNote = { note ->
                        deviceManagerState.selectedLabel?.let { saved ->
                            deviceManagerViewModel.updateLabelNote(saved.id, note)
                        }
                    },
                    onSetTrusted = { trusted ->
                        deviceManagerState.selectedLabel?.let { saved ->
                            deviceManagerViewModel.setTrusted(saved.id, trusted)
                        }
                    },
                    onRemove = {
                        deviceManagerState.selectedLabel?.let { saved ->
                            deviceManagerViewModel.removeLabel(saved.id)
                        }
                    },
                )
            }
            composable(AppRoute.DEVICE_DISCOVERY) {
                DeviceDiscoveryScreen(
                    onConnectByNumber = { navController.navigate(AppRoute.LINK_DEVICE) },
                    onLinkedDevices = { navController.navigate(AppRoute.LINKED_DEVICES) },
                    onRemoteDashboard = { navController.navigate(AppRoute.REMOTE_DASHBOARD) },
                    onRemoteSettings = { navController.navigate(AppRoute.REMOTE_SETTINGS) },
                )
            }
            composable(AppRoute.LINK_DEVICE) {
                ConnectByMobileNumberScreen(onBack = { navController.popBackStack() })
            }
            composable(AppRoute.LINKED_DEVICES) {
                LinkedDevicesScreen(onConnect = { navController.navigate(AppRoute.LINK_DEVICE) })
            }
            composable(AppRoute.REMOTE_DASHBOARD) {
                RemoteDeviceDashboardScreen()
            }
            composable(AppRoute.REMOTE_SETTINGS) {
                RemoteSettingsScreen()
            }
            composable(AppRoute.SECURITY) {
                FeaturePlaceholderScreen(
                    title = "Security center",
                    icon = Icons.Outlined.Security,
                    description = "Security checks and recommendations are planned for a later phase.",
                )
            }
            composable(AppRoute.SPEED) {
                FeaturePlaceholderScreen(
                    title = "Internet speed",
                    icon = Icons.Outlined.Speed,
                    description = "A speed test has not been run. Testing will be added in a later phase.",
                )
            }
            composable(AppRoute.SETTINGS) {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                )
            }
        }
    }
}
