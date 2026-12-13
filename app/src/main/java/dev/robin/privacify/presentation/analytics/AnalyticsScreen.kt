package dev.robin.privacify.presentation.analytics

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.presentation.apps.AppDetailBottomSheet
import dev.robin.privacify.ui.components.rememberAppIcon
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveBadgeShape
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveEmptyState
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveIconTile
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedDisplaySmall
import dev.robin.privacify.ui.theme.successColor
import dev.robin.privacify.ui.theme.emphasizedHeadlineMedium
import dev.robin.privacify.ui.theme.tabular

@Composable
fun AnalyticsScreen(
    onNavigateToHistory: () -> Unit = {},
    onPermissionClick: (String) -> Unit = {},
    onRiskClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: AnalyticsViewModel = viewModel(factory = AnalyticsViewModel.factory(context))
    val state by viewModel.state.collectAsState()
    var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }

    // The analytics are derived from the app list, so they need the same rescan.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    ExpressivePage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing)
        ) {
            ExpressiveHeader(
                title = "Analytics",
                subtitle = "${state.totalPermissionGrants} grants across ${state.totalApps} apps",
            )

            RiskSummaryCard(state = state, onRiskClick = onRiskClick)

            ExpressiveSection(title = "Permission grants") {
                PermissionDistributionCard(state, onPermissionClick)
            }

            ExpressiveSection(title = "High risk apps") {
                HighRiskAppsCard(state = state, onAppClick = { selectedApp = it })
            }

            if (ProFeature.isAutoGuardAvailable()) {
                ExpressiveSection(title = "Sensor activity") {
                    SensorHistoryCard(onClick = onNavigateToHistory)
                }
            }
        }
    }

    selectedApp?.let { app ->
        AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null })
    }
}

/** Real per-risk app counts, one tappable column each. */
@Composable
private fun RiskSummaryCard(state: AnalyticsUiState, onRiskClick: (String) -> Unit) {
    ExpressiveCard(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RiskStat(
                label = "High",
                count = state.highRiskCount,
                color = MaterialTheme.colorScheme.riskHighColor,
                onClick = { onRiskClick("high") },
                modifier = Modifier.weight(1f),
            )
            VerticalRule()
            RiskStat(
                label = "Medium",
                count = state.mediumRiskCount,
                color = MaterialTheme.colorScheme.riskMediumColor,
                onClick = { onRiskClick("medium") },
                modifier = Modifier.weight(1f),
            )
            VerticalRule()
            RiskStat(
                label = "Low",
                count = state.lowRiskCount,
                color = MaterialTheme.colorScheme.riskLowColor,
                onClick = { onRiskClick("low") },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RiskStat(
    label: String,
    count: Int,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PrivateShapeValues.iconTile))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.emphasizedDisplaySmall.tabular(),
            color = color,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VerticalRule() {
    Box(
        modifier = Modifier
            .height(36.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    )
}

/** Real grant counts per permission group. */
@Composable
private fun PermissionDistributionCard(state: AnalyticsUiState, onPermissionClick: (String) -> Unit) {
    val maxCount = maxOf(
        state.locationAppCount,
        state.cameraAppCount,
        state.micAppCount,
        state.contactsAppCount,
        state.smsAppCount,
        1,
    )

    ExpressiveCard {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            PermissionBar("Location", state.locationAppCount, MaterialTheme.colorScheme.locationColor, maxCount) { onPermissionClick("location_on") }
            PermissionBar("Camera", state.cameraAppCount, MaterialTheme.colorScheme.cameraColor, maxCount) { onPermissionClick("photo_camera") }
            PermissionBar("Microphone", state.micAppCount, MaterialTheme.colorScheme.micColor, maxCount) { onPermissionClick("mic") }
            PermissionBar("Contacts", state.contactsAppCount, MaterialTheme.colorScheme.primary, maxCount) { onPermissionClick("contacts") }
            PermissionBar("SMS and phone", state.smsAppCount, MaterialTheme.colorScheme.tertiary, maxCount) { onPermissionClick("phone") }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionBar(
    label: String,
    count: Int,
    color: Color,
    maxCount: Int,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$count app${if (count != 1) "s" else ""}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The amplitude-based indicator needs room to read as a wave instead of a
        // scribble, so the bar is taller than a stock progress line.
        LinearWavyProgressIndicator(
            progress = { (count.toFloat() / maxCount).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .padding(horizontal = 1.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            amplitude = { 1f },
        )
    }
}

@Composable
private fun HighRiskAppsCard(state: AnalyticsUiState, onAppClick: (AppPrivacyInfo) -> Unit) {
    if (state.highRiskApps.isEmpty()) {
        ExpressiveCard {
            ExpressiveEmptyState(
                title = "No high risk apps",
                body = "Every installed app stays in the low risk band.",
                icon = Icons.Outlined.Shield,
                shape = ExpressiveBadgeShape.CLOVER,
                tint = MaterialTheme.colorScheme.successColor,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
    } else {
        ExpressiveRowGroup {
            state.highRiskApps.forEach { app ->
                HighRiskAppRow(app = app, onClick = { onAppClick(app) })
            }
        }
    }
}

/**
 * High-risk app row with the real launcher icon, so the list is recognisable at a
 * glance instead of a column of identical warning glyphs.
 */
@Composable
private fun HighRiskAppRow(app: AppPrivacyInfo, onClick: () -> Unit) {
    val icon = rememberAppIcon(app.packageName)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon.painter != null) {
            Image(
                painter = icon.painter,
                contentDescription = null,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(PrivateShapeValues.iconTile)),
            )
        } else {
            ExpressiveIconTile(
                icon = Icons.Outlined.Warning,
                tint = MaterialTheme.colorScheme.riskHighColor,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = app.permissionsSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SensorHistoryCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { SensorLogRepository(context.applicationContext) }
    val events = remember { repository.getEvents() }

    ExpressiveCard(modifier = Modifier.clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveIconTile(
                    icon = Icons.Outlined.History,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Usage history",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (events.isEmpty()) "No sensor usage recorded yet" else "${pairMiniSessions(events).size} sessions recorded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }

            val sessions = pairMiniSessions(events).take(3)
            sessions.forEach { session ->
                HorizontalDivider(
                    modifier = Modifier.padding(start = 72.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
                MiniTimelineRow(session = session)
            }
        }
    }
}

@Composable
private fun MiniTimelineRow(session: MiniSession) {
    val sensorIcon = when (session.type) {
        SensorEvent.TYPE_MIC -> Icons.Outlined.MicOff
        SensorEvent.TYPE_CAMERA -> Icons.Outlined.CameraAlt
        SensorEvent.TYPE_LOCATION -> Icons.Outlined.LocationOn
        else -> Icons.Outlined.History
    }
    val sensorColor = when (session.type) {
        SensorEvent.TYPE_MIC -> MaterialTheme.colorScheme.micColor
        SensorEvent.TYPE_CAMERA -> MaterialTheme.colorScheme.cameraColor
        SensorEvent.TYPE_LOCATION -> MaterialTheme.colorScheme.locationColor
        else -> MaterialTheme.colorScheme.primary
    }
    val label = when (session.type) {
        SensorEvent.TYPE_MIC -> "Microphone"
        SensorEvent.TYPE_CAMERA -> "Camera"
        SensorEvent.TYPE_LOCATION -> "Location"
        else -> session.type
    }
    val durationText = if (session.stopTime != null) {
        val sec = (session.stopTime - session.startTime) / 1000
        if (sec < 60) "${sec}s" else "${sec / 60}m ${sec % 60}s"
    } else "Running"
    val appIcon = rememberAppIcon(session.appPackage)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveIconTile(icon = sensorIcon, tint = sensorColor)
        Spacer(modifier = Modifier.width(14.dp))
        val title = appIcon.name?.takeIf { it.isNotBlank() } ?: label
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (title.equals(label, ignoreCase = true)) durationText else "$label · $durationText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = miniTimeFormat.format(Date(session.startTime)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class MiniSession(val type: String, val appPackage: String?, val startTime: Long, val stopTime: Long?)

private fun pairMiniSessions(events: List<SensorEvent>): List<MiniSession> {
    val chrono = events.reversed()
    val sessions = mutableListOf<MiniSession>()
    val pending = mutableMapOf<String, Long>()
    for (event in chrono) {
        val key = "${event.type}|${event.appPackage ?: "unknown"}"
        if (event.isStart) pending[key] = event.timestamp else {
            val start = pending.remove(key) ?: event.timestamp
            sessions.add(MiniSession(event.type, event.appPackage, start, event.timestamp))
        }
    }
    for ((key, start) in pending) {
        val parts = key.split("|")
        sessions.add(MiniSession(parts[0], parts.getOrNull(1).takeIf { it != "unknown" }, start, null))
    }
    return sessions.sortedByDescending { it.startTime }
}

private val miniTimeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
