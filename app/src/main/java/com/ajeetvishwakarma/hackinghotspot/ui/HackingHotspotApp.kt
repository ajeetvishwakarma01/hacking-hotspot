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
import com.ajeetvishwakarma.hackinghotspot.ui.screens.DashboardScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.FeaturePlaceholderScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.SettingsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.WifiNetworkDetailsScreen
import com.ajeetvishwakarma.hackinghotspot.ui.screens.WifiScannerScreen
import com.ajeetvishwakarma.hackinghotspot.ui.theme.ThemeMode
import com.ajeetvishwakarma.hackinghotspot.viewmodel.NetworkStatusViewModel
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
                            currentDestination?.route == AppRoute.NETWORK_DETAILS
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
            composable(AppRoute.NETWORK_DETAILS) {
                WifiNetworkDetailsScreen(
                    accessPoint = selectedAccessPoint,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoute.DEVICES) {
                FeaturePlaceholderScreen(
                    title = "Connected devices",
                    icon = Icons.Outlined.Devices,
                    description = "Device discovery is not active in this version. No nearby devices are being reported.",
                )
            }
            composable(AppRoute.SECURITY) {
                FeaturePlaceholderScreen(
                    title = "Security center",
                    icon = Icons.Outlined.Security,
                    description = "Security checks and recommendations are planned for a later phase.",
                )
            }
            composable(AppRoute.HOTSPOT) {
                FeaturePlaceholderScreen(
                    title = "Hotspot manager",
                    icon = Icons.Outlined.Wifi,
                    description = "Hotspot controls are not available yet. Android restricts access to some tethering controls.",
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
