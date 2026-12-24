package dev.robin.privacify.presentation.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import kotlinx.coroutines.launch

@Composable
fun AppListScreen(kind: String, value: String) {
    val context = LocalContext.current
    val scanner = remember { SystemPermissionScanner.getInstance(context) }
    val apps by scanner.apps.collectAsState()
    var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }
    val scope = rememberCoroutineScope()

    // Installers and uninstall dialogs return before the package state settles, so
    // a broadcast can be missed; rescanning on resume recovers the list.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scope.launch { scanner.refresh() } }

    val title = when (kind) {
        "risk" -> when (value) { "high" -> "High risk apps"; "medium" -> "Moderate risk apps"; else -> "Low risk apps" }
        "perm" -> {
            val label = when (value) { "location_on" -> "Location"; "photo_camera" -> "Camera"; "mic" -> "Microphone"; "contacts" -> "Contacts"; "phone" -> "SMS/Phone"; else -> value }
            "Apps with $label access"
        }
        else -> "Apps"
    }
    val filtered = remember(apps, kind, value) {
        when (kind) {
            "risk" -> when (value) { "high" -> apps.filter { it.riskLevel == AppRiskLevel.High }; "medium" -> apps.filter { it.riskLevel == AppRiskLevel.Medium }; else -> apps.filter { it.riskLevel == AppRiskLevel.Low } }
            "perm" -> apps.filter { it.permissionIcons.contains(value) }
            else -> apps
        }
    }
    val groups = remember(filtered) { filtered.chunked(8) }

    ExpressivePage {
        Column(modifier = Modifier.fillMaxSize()) {
            ExpressiveHeader(
                title = title,
                subtitle = "${filtered.size} app${if (filtered.size != 1) "s" else ""}",
            )

            if (groups.isEmpty()) {
                EmptyAppsState(
                    title = when (kind) {
                        "risk" -> when (value) { "high" -> "No high risk apps" ; "medium" -> "No moderate risk apps"; else -> "No low risk apps" }
                        else -> "No apps found"
                    },
                    body = "Nothing to review here right now.",
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(items = groups) { group ->
                        ExpressiveRowGroup {
                            group.forEach { app ->
                                AppRow(app = app, onClick = { selectedApp = app })
                            }
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app -> AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null }) }
}
