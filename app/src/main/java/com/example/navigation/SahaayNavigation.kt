package com.example.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.di.AppContainer
import com.example.presentation.alerts.EmergencyAlertDetailScreen
import com.example.presentation.alerts.EmergencyInfoScreen
import com.example.presentation.history.HistoryScreen
import com.example.presentation.history.HistoryViewModel
import com.example.presentation.home.HomeScreen
import com.example.presentation.home.HomeViewModel
import com.example.presentation.map.MapScreen
import com.example.presentation.map.MapSettingsScreen
import com.example.presentation.map.MapViewModel
import com.example.presentation.onboarding.OnboardingScreen
import com.example.presentation.onboarding.OnboardingViewModel
import com.example.presentation.profile.UserScreen
import com.example.presentation.profile.UserViewModel
import com.example.presentation.settings.HardwareConfigScreen
import com.example.presentation.settings.TechnicalSettingsScreen
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey
import kotlinx.serialization.Serializable

@Serializable object OnboardingRoute
@Serializable object HomeRoute
@Serializable data class MapRoute(val alertId: String? = null)
@Serializable object MapSettingsRoute
@Serializable data class AlertDetailRoute(val alertId: String)
@Serializable object HistoryRoute
@Serializable object UserRoute
@Serializable object TechnicalSettingsRoute
@Serializable object EmergencyInfoRoute
@Serializable object HardwareConfigRoute

private enum class SahaayTopDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val routeObj: Any,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, HomeRoute, "nav_tab_home"),
    MAP("Map", Icons.Filled.Map, Icons.Outlined.Map, MapRoute(null), "nav_tab_map"),
    HISTORY("History", Icons.Filled.History, Icons.Outlined.History, HistoryRoute, "nav_tab_history"),
    USER("Profile", Icons.Filled.Person, Icons.Outlined.Person, UserRoute, "nav_tab_user")
}

@Composable
fun SahaayAppRoot(
    container: AppContainer,
    onboardingCompleted: Boolean
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isMainTab = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<MapRoute>() ||
            dest.hasRoute<HistoryRoute>() ||
            dest.hasRoute<UserRoute>()
    } ?: false

    val startDestination: Any = if (onboardingCompleted) HomeRoute else OnboardingRoute

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(SoftIvory)) {
        val useNavigationRail = maxWidth >= 840.dp

        val navigateTopLevel: (SahaayTopDestination) -> Unit = { dest ->
            navController.navigate(dest.routeObj) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            containerColor = SoftIvory,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (isMainTab && !useNavigationRail) {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(thickness = 1.dp, color = WarmGrey)
                        NavigationBar(
                            containerColor = PureIvory,
                            contentColor = MidnightBlack,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            SahaayTopDestination.entries.forEach { tab ->
                                val selected = when (tab) {
                                    SahaayTopDestination.HOME -> currentDestination?.hasRoute<HomeRoute>() == true
                                    SahaayTopDestination.MAP -> currentDestination?.hasRoute<MapRoute>() == true
                                    SahaayTopDestination.HISTORY -> currentDestination?.hasRoute<HistoryRoute>() == true
                                    SahaayTopDestination.USER -> currentDestination?.hasRoute<UserRoute>() == true
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MidnightBlack,
                                        selectedTextColor = MidnightBlack,
                                        indicatorColor = NeonLime,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isMainTab && useNavigationRail) {
                    NavigationRail(
                        containerColor = PureIvory,
                        contentColor = MidnightBlack
                    ) {
                        SahaayTopDestination.entries.forEach { tab ->
                            val selected = when (tab) {
                                SahaayTopDestination.HOME -> currentDestination?.hasRoute<HomeRoute>() == true
                                SahaayTopDestination.MAP -> currentDestination?.hasRoute<MapRoute>() == true
                                SahaayTopDestination.HISTORY -> currentDestination?.hasRoute<HistoryRoute>() == true
                                SahaayTopDestination.USER -> currentDestination?.hasRoute<UserRoute>() == true
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MidnightBlack,
                                    selectedTextColor = MidnightBlack,
                                    indicatorColor = NeonLime,
                                    unselectedIconColor = MutedSlate,
                                    unselectedTextColor = MutedSlate
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination
                    ) {
                        composable<OnboardingRoute> {
                            val vm: OnboardingViewModel = viewModel(
                                factory = OnboardingViewModel.Factory(container.profileRepository)
                            )
                            OnboardingScreen(
                                viewModel = vm,
                                onCompleted = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo<OnboardingRoute> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<HomeRoute> {
                            val context = LocalContext.current.applicationContext
                            val vm: HomeViewModel = viewModel(
                                factory = HomeViewModel.Factory(
                                    alertRepository = container.alertRepository,
                                    profileRepository = container.profileRepository,
                                    connectivityMonitor = container.connectivityMonitor,
                                    gatewayManager = container.gatewayManager,
                                    generateDemoAlertUseCase = container.generateDemoAlertUseCase,
                                    notificationManager = container.notificationManager,
                                    smsDispatcher = container.smsDispatcher,
                                    processIncomingAlertUseCase = container.processIncomingAlertUseCase,
                                    deviceLocationProvider = container.deviceLocationProvider,
                                    appContext = context
                                )
                            )
                            HomeScreen(
                                viewModel = vm,
                                onOpenMap = { alertId ->
                                    navController.navigate(MapRoute(alertId)) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenHistory = { navigateTopLevel(SahaayTopDestination.HISTORY) },
                                onOpenEmergencyInfo = { navController.navigate(EmergencyInfoRoute) },
                                onOpenHardwareSetup = { navController.navigate(HardwareConfigRoute) }
                            )
                        }

                        composable<MapRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<MapRoute>()
                            val vm: MapViewModel = viewModel(
                                factory = MapViewModel.Factory(
                                    alertRepository = container.alertRepository,
                                    mapRepository = container.mapRepository,
                                    deviceLocationProvider = container.deviceLocationProvider,
                                    offlineDownloadManager = container.offlineMapDownloadManager,
                                    preferencesDataStore = container.preferencesDataStore,
                                    profileRepository = container.profileRepository,
                                    smsDispatcher = container.smsDispatcher,
                                    syncRepository = container.syncRepository
                                )
                            )
                            MapScreen(
                                viewModel = vm,
                                initialAlertId = route.alertId,
                                onOpenMapSettings = { navController.navigate(MapSettingsRoute) },
                                onOpenAlertDetail = { id -> navController.navigate(AlertDetailRoute(id)) }
                            )
                        }

                        composable<AlertDetailRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<AlertDetailRoute>()
                            val parentEntry = remember(backStackEntry) {
                                runCatching { navController.getBackStackEntry<MapRoute>() }
                                    .getOrElse { backStackEntry }
                            }
                            val vm: MapViewModel = viewModel(
                                viewModelStoreOwner = parentEntry,
                                factory = MapViewModel.Factory(
                                    alertRepository = container.alertRepository,
                                    mapRepository = container.mapRepository,
                                    deviceLocationProvider = container.deviceLocationProvider,
                                    offlineDownloadManager = container.offlineMapDownloadManager,
                                    preferencesDataStore = container.preferencesDataStore,
                                    profileRepository = container.profileRepository,
                                    smsDispatcher = container.smsDispatcher,
                                    syncRepository = container.syncRepository
                                )
                            )
                            EmergencyAlertDetailScreen(
                                alertId = route.alertId,
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onCenterOnMap = { id ->
                                    vm.selectAlert(id)
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable<MapSettingsRoute> { backStackEntry ->
                            val parentEntry = remember(backStackEntry) {
                                runCatching { navController.getBackStackEntry<MapRoute>() }
                                    .getOrElse { backStackEntry }
                            }
                            val vm: MapViewModel = viewModel(
                                viewModelStoreOwner = parentEntry,
                                factory = MapViewModel.Factory(
                                    alertRepository = container.alertRepository,
                                    mapRepository = container.mapRepository,
                                    deviceLocationProvider = container.deviceLocationProvider,
                                    offlineDownloadManager = container.offlineMapDownloadManager,
                                    preferencesDataStore = container.preferencesDataStore,
                                    profileRepository = container.profileRepository,
                                    smsDispatcher = container.smsDispatcher,
                                    syncRepository = container.syncRepository
                                )
                            )
                            MapSettingsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onFocusRegionOnMap = { navController.popBackStack() }
                            )
                        }

                        composable<HistoryRoute> {
                            val vm: HistoryViewModel = viewModel(
                                factory = HistoryViewModel.Factory(
                                    alertRepository = container.alertRepository,
                                    exportAlertsJsonUseCase = container.exportAlertsJsonUseCase,
                                    syncRepository = container.syncRepository
                                )
                            )
                            HistoryScreen(
                                viewModel = vm,
                                onOpenOnMap = { alertId ->
                                    navController.navigate(MapRoute(alertId)) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable<UserRoute> {
                            val context = LocalContext.current.applicationContext
                            val vm: UserViewModel = viewModel(
                                factory = UserViewModel.Factory(
                                    profileRepository = container.profileRepository,
                                    alertRepository = container.alertRepository,
                                    smsRepository = container.smsRepository,
                                    connectivityMonitor = container.connectivityMonitor,
                                    gatewayManager = container.gatewayManager,
                                    syncRepository = container.syncRepository,
                                    backendClient = container.backendClient,
                                    appContext = context
                                )
                            )
                            UserScreen(
                                viewModel = vm,
                                onOpenTechnicalSettings = { navController.navigate(TechnicalSettingsRoute) },
                                onProfileResetToOnboarding = {
                                    navController.navigate(OnboardingRoute) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<TechnicalSettingsRoute> {
                            val context = LocalContext.current.applicationContext
                            val vm: UserViewModel = viewModel(
                                factory = UserViewModel.Factory(
                                    profileRepository = container.profileRepository,
                                    alertRepository = container.alertRepository,
                                    smsRepository = container.smsRepository,
                                    connectivityMonitor = container.connectivityMonitor,
                                    gatewayManager = container.gatewayManager,
                                    syncRepository = container.syncRepository,
                                    backendClient = container.backendClient,
                                    appContext = context
                                )
                            )
                            TechnicalSettingsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onOpenHardwareSetup = { navController.navigate(HardwareConfigRoute) },
                                onOpenMapSettings = { navController.navigate(MapSettingsRoute) },
                                onOpenEmergencyInfo = { navController.navigate(EmergencyInfoRoute) },
                                onProfileResetToOnboarding = {
                                    navController.navigate(OnboardingRoute) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<EmergencyInfoRoute> {
                            EmergencyInfoScreen(onBack = { navController.popBackStack() })
                        }

                        composable<HardwareConfigRoute> {
                            val context = LocalContext.current.applicationContext
                            val vm: UserViewModel = viewModel(
                                factory = UserViewModel.Factory(
                                    profileRepository = container.profileRepository,
                                    alertRepository = container.alertRepository,
                                    smsRepository = container.smsRepository,
                                    connectivityMonitor = container.connectivityMonitor,
                                    gatewayManager = container.gatewayManager,
                                    syncRepository = container.syncRepository,
                                    backendClient = container.backendClient,
                                    appContext = context
                                )
                            )
                            HardwareConfigScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
