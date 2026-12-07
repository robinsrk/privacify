package dev.robin.privacify.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import dev.robin.privacify.R

sealed class BottomNavDestination(
    val route: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    @StringRes val labelRes: Int
) {
    data object HomeDestination : BottomNavDestination(
        route = "home",
        icon = Icons.Filled.Home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        labelRes = R.string.nav_home
    )

    data object AppsDestination : BottomNavDestination(
        route = "apps",
        icon = Icons.Filled.Apps,
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        labelRes = R.string.nav_apps
    )

    data object AnalyticsDestination : BottomNavDestination(
        route = "analytics",
        icon = Icons.Filled.Analytics,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        labelRes = R.string.nav_analytics
    )

    data object SettingsDestination : BottomNavDestination(
        route = "settings",
        icon = Icons.Filled.Settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        labelRes = R.string.nav_settings
    )

    companion object {
        /**
         * Built lazily: a plain `val` risks reading the nested objects while the
         * sealed superclass is still initialising, which yields a null element
         * and an NPE on cold start.
         */
        val items: List<BottomNavDestination> by lazy {
            listOf(
                HomeDestination,
                AppsDestination,
                AnalyticsDestination,
                SettingsDestination
            )
        }
    }
}
