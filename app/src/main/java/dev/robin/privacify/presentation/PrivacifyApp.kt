package dev.robin.privacify.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.robin.privacify.data.onboarding.DatastoreOnboardingRepository
import dev.robin.privacify.presentation.analytics.AnalyticsScreen
import dev.robin.privacify.presentation.apps.AppListScreen
import dev.robin.privacify.presentation.apps.AppsScreen
import dev.robin.privacify.presentation.home.HomeScreen
import dev.robin.privacify.presentation.lockdown.LockdownScreen
import dev.robin.privacify.presentation.navigation.BottomNavDestination
import dev.robin.privacify.presentation.onboarding.OnboardingRoute
import dev.robin.privacify.presentation.sensorlog.SensorLogScreen
import dev.robin.privacify.presentation.settings.ExemptionsScreen
import dev.robin.privacify.presentation.settings.HostsEditorScreen
import dev.robin.privacify.presentation.settings.SettingsScreen
import dev.robin.privacify.ui.expressive.AppsQueryParameter
import dev.robin.privacify.ui.expressive.AppsQueryRoutePattern
import dev.robin.privacify.ui.expressive.LocalNavLabelsEnabled
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.appsRoute
import dev.robin.privacify.ui.expressive.PetalFloatingNavBar
import dev.robin.privacify.ui.expressive.PetalMotionKind
import dev.robin.privacify.ui.expressive.PetalNavPresentation
import dev.robin.privacify.ui.expressive.navPresentation
import dev.robin.privacify.ui.expressive.petalEffects
import dev.robin.privacify.ui.expressive.petalSpatial
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PrivacifyApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val navLabels = LocalNavLabelsEnabled.current

    LaunchedEffect(Unit) {
        val repo = DatastoreOnboardingRepository(context.applicationContext)
        if (!repo.isOnboardingCompleted.first()) {
            navController.navigate("onboarding")
        }
    }

    val backstackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backstackEntry?.destination?.route

    // Single source of truth for bottom-bar visibility and detail title.
    val presentation = navPresentation(currentRoute)
    val showBottomBar = presentation != PetalNavPresentation.Hidden
    val detailTitle = (presentation as? PetalNavPresentation.Detail)?.title

    // Animation specs honour reduce-motion (snap) via petalSpatial / petalEffects.
    val navSpatial = petalSpatial<IntOffset>(PetalMotionKind.DEFAULT, reduceMotion)
    val navEffects = petalEffects<Float>(PetalMotionKind.DEFAULT, reduceMotion)

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    SharedTransitionLayout {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = slideInVertically(animationSpec = navSpatial) { it } + fadeIn(animationSpec = navEffects),
                    exit = slideOutVertically(animationSpec = navSpatial) { it } + fadeOut(animationSpec = navEffects),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        PetalFloatingNavBar(
                            currentRoute = currentRoute,
                            detailTitle = detailTitle,
                            showLabels = navLabels,
                            onNavigate = { route -> navigateTab(route) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = BottomNavDestination.HomeDestination.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    slideInHorizontally(animationSpec = navSpatial) { it / 4 } +
                        fadeIn(animationSpec = navEffects)
                },
                exitTransition = {
                    fadeOut(animationSpec = navEffects)
                },
                popEnterTransition = {
                    slideInHorizontally(animationSpec = navSpatial) { -it / 4 } +
                        fadeIn(animationSpec = navEffects)
                },
                popExitTransition = {
                    slideOutHorizontally(animationSpec = navSpatial) { it / 4 } +
                        fadeOut(animationSpec = navEffects)
                },
            ) {
                composable(BottomNavDestination.HomeDestination.route) {
                    Box(
                        modifier = Modifier.sharedBounds(
                            rememberSharedContentState(key = "home_bounds"),
                            animatedVisibilityScope = this,
                        ),
                    ) {
                        HomeScreen(
                            onNavigateToApps = { navigateTab(BottomNavDestination.AppsDestination.route) },
                            onNavigateToHighRisk = { navController.navigate("app_list/risk/high") },
                            onNavigateToMediumRisk = { navController.navigate("app_list/risk/medium") },
                            onNavigateToPermissions = { navigateTab(BottomNavDestination.AnalyticsDestination.route) },
                            onNavigateToSensorHistory = { navController.navigate("sensor_history") },
                            onNavigateToLockdown = { navController.navigate("lockdown") },
                            onNavigateToAppsSearch = { query -> navController.navigate(appsRoute(query)) },
                        )
                    }
                }
                composable(BottomNavDestination.AppsDestination.route) {
                    AppsScreen()
                }
                composable(AppsQueryRoutePattern) { backStackEntry ->
                    AppsScreen(initialQuery = backStackEntry.arguments?.getString(AppsQueryParameter))
                }
                composable(BottomNavDestination.AnalyticsDestination.route) {
                    AnalyticsScreen(
                        onNavigateToHistory = { navController.navigate("sensor_history") },
                        onPermissionClick = { icon -> navController.navigate("app_list/perm/$icon") },
                        onRiskClick = { level -> navController.navigate("app_list/risk/$level") },
                    )
                }
                composable(BottomNavDestination.SettingsDestination.route) {
                    SettingsScreen(onNavigateToExemptions = { navController.navigate("exemptions") })
                }
                composable("onboarding") {
                    OnboardingRoute(onFinished = { navController.popBackStack("home", inclusive = false) })
                }
                composable("lockdown") {
                    LockdownScreen()
                }
                composable("hosts_editor") {
                    HostsEditorScreen()
                }
                composable("sensor_history") {
                    SensorLogScreen()
                }
                composable("exemptions") {
                    ExemptionsScreen()
                }
                composable("app_list/{kind}/{value}") { backStackEntry ->
                    AppListScreen(
                        kind = backStackEntry.arguments?.getString("kind") ?: "risk",
                        value = backStackEntry.arguments?.getString("value") ?: "high",
                    )
                }
            }
        }
    }
}
