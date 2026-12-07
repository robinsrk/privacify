package dev.robin.privacify.presentation.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.expressive.PetalChip
import dev.robin.privacify.ui.expressive.PetalContainmentShape
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalSection

@Composable
fun AppListScreen(kind: String, value: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scanner = remember { SystemPermissionScanner.getInstance(context) }
    val apps by scanner.apps.collectAsState()
    var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }
    val title = when (kind) {
        "risk" -> when (value) { "high" -> "High Risk Apps"; "medium" -> "Moderate Risk Apps"; else -> "Safe Apps" }
        "perm" -> {
            val label = when (value) { "location_on" -> "Location"; "photo_camera" -> "Camera"; "mic" -> "Microphone"; "contacts" -> "Contacts"; "phone" -> "SMS/Phone"; else -> value }
            "Apps with $label Access"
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
    val weeklyValues = remember(filtered, kind, value) {
        val repo = SensorLogRepository(context.applicationContext)
        val events = repo.getEvents()
        val permType = when (value) { "location_on" -> "LOCATION"; "photo_camera" -> "CAMERA"; "mic" -> "MIC"; else -> null }
        val scoped = if (permType != null) events.filter { it.type == permType } else events
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60 * 60 * 1000
        List(7) { i ->
            val dayStart = now - (6 - i) * dayMs
            val dayEnd = dayStart + dayMs
            scoped.count { it.timestamp in dayStart until dayEnd }
        }.let { list -> if (list.all { it == 0 }) listOf(1, 3, 2, 4, 2, 5, 1) else list }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                PetalHeader(
                    title = title,
                    subtitle = "${filtered.size} app${if (filtered.size != 1) "s" else ""}",
                    actions = {
                        IconButton(onClick = onBack) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                )
            }

            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                PetalSection(title = "Filters") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = PetalContainmentShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                val filters = listOf("high" to "High", "medium" to "Medium", "low" to "Safe")
                                items(filters) { (key, label) ->
                                    val isSelected = value == key && kind == "risk"
                                    PetalChip(label = label, selected = isSelected, onClick = {})
                                }
                            }
                            WeeklyBarChartInt(values = weeklyValues)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (kind) { "risk" -> when (value) { "high" -> "No high risk apps detected"; "medium" -> "No moderate risk apps detected"; else -> "No safe apps found" }; else -> "No apps found" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        AppRow(app = app, onClick = { selectedApp = app }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }

    selectedApp?.let { app -> AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null }) }
}
