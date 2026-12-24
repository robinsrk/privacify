package dev.robin.privacify.presentation.analytics

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveIconTile
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.expressive.ExpressiveStatusHeroCard
import dev.robin.privacify.ui.expressive.ExpressiveTonalButton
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
import dev.robin.privacify.ui.theme.emphasizedHeadlineLarge
import dev.robin.privacify.ui.theme.emphasizedHeadlineMedium
import dev.robin.privacify.ui.theme.emphasizedLabelMedium
import dev.robin.privacify.ui.theme.emphasizedTitleSmall
import dev.robin.privacify.ui.theme.successColor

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
            val permissionCount = if (state.totalPermissionGrants == 1) {
                "1 permission"
            } else {
                "${state.totalPermissionGrants} permissions"
            }
            val appCount = if (state.totalApps == 1) "1 app" else "${state.totalApps} apps"
            ExpressiveHeader(
                title = "Analytics",
                subtitle = if (state.totalApps == 0) {
                    "No apps scanned yet"
                } else {
                    "$permissionCount across $appCount"
                },
            )

            val insight = analyticsInsight(
                totalApps = state.totalApps,
                highRiskCount = state.highRiskCount,
                mediumRiskCount = state.mediumRiskCount,
                lowRiskCount = state.lowRiskCount,
            )
            val insightAccent = when {
                state.totalApps == 0 -> MaterialTheme.colorScheme.primary
                state.highRiskCount > 0 -> MaterialTheme.colorScheme.riskHighColor
                state.mediumRiskCount > 0 -> MaterialTheme.colorScheme.riskMediumColor
                else -> MaterialTheme.colorScheme.successColor
            }
            val insightAction: (() -> Unit)? = when (insight.action) {
                AnalyticsInsightAction.HIGH_RISK -> { { onRiskClick("high") } }
                AnalyticsInsightAction.MEDIUM_RISK -> { { onRiskClick("medium") } }
                null -> null
            }
            ExpressiveStatusHeroCard(
                title = insight.title,
                subtitle = insight.subtitle,
                accent = insightAccent,
                actionLabel = insight.actionLabel,
                onAction = insightAction,
                decorativeShape = ExpressiveBadgeShape.CLOVER,
            )

            ExpressiveSection(title = "Risk breakdown") {
                RiskBreakdownCard(state = state, onRiskClick = onRiskClick)
            }

            ExpressiveSection(title = "Permission grants") {
                PermissionDistributionCard(state, onPermissionClick)
            }

            ExpressiveSection(title = "High risk apps") {
                HighRiskAppsCard(
                    state = state,
                    onAppClick = { selectedApp = it },
                    onRiskClick = onRiskClick,
                )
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

/** Per-risk app counts as full-width, clearly tappable rows. */
@Composable
private fun RiskBreakdownCard(state: AnalyticsUiState, onRiskClick: (String) -> Unit) {
    ExpressiveCard {
        RiskBreakdownRow(
            label = "High risk",
            count = state.highRiskCount,
            color = MaterialTheme.colorScheme.riskHighColor,
            onClick = { onRiskClick("high") },
        )
        RiskBreakdownDivider()
        RiskBreakdownRow(
            label = "Medium risk",
            count = state.mediumRiskCount,
            color = MaterialTheme.colorScheme.riskMediumColor,
            onClick = { onRiskClick("medium") },
        )
        RiskBreakdownDivider()
        RiskBreakdownRow(
            label = "Low risk",
            count = state.lowRiskCount,
            color = MaterialTheme.colorScheme.riskLowColor,
            onClick = { onRiskClick("low") },
        )
    }
}

@Composable
private fun RiskBreakdownRow(
    label: String,
    count: Int,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClickLabel = "View apps", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(color),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (count == 1) "1 app" else "$count apps",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RiskBreakdownDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 38.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

/** Real grant counts per permission group, laid out as a dashboard grid. */
@Composable
private fun PermissionDistributionCard(state: AnalyticsUiState, onPermissionClick: (String) -> Unit) {
    val tileGap = 12.dp

    Column(verticalArrangement = Arrangement.spacedBy(tileGap)) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(tileGap),
        ) {
            PermissionMetricTile(
                label = "Location",
                count = state.locationAppCount,
                icon = Icons.Outlined.LocationOn,
                tint = MaterialTheme.colorScheme.locationColor,
                onClick = { onPermissionClick("location_on") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            PermissionMetricTile(
                label = "Camera",
                count = state.cameraAppCount,
                icon = Icons.Outlined.CameraAlt,
                tint = MaterialTheme.colorScheme.cameraColor,
                onClick = { onPermissionClick("photo_camera") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(tileGap),
        ) {
            PermissionMetricTile(
                label = "Microphone",
                count = state.micAppCount,
                icon = Icons.Outlined.Mic,
                tint = MaterialTheme.colorScheme.micColor,
                onClick = { onPermissionClick("mic") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            PermissionMetricTile(
                label = "Contacts",
                count = state.contactsAppCount,
                icon = Icons.Outlined.Contacts,
                tint = MaterialTheme.colorScheme.primary,
                onClick = { onPermissionClick("contacts") },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        PermissionWideTile(
            label = "SMS & phone",
            count = state.smsAppCount,
            icon = Icons.Outlined.Sms,
            tint = MaterialTheme.colorScheme.tertiary,
            onClick = { onPermissionClick("phone") },
        )
    }
}

@Composable
private fun PermissionMetricTile(
    label: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileShape = RoundedCornerShape(PrivateShapeValues.card)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = tileShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveIconTile(icon = icon, tint = tint, size = 44.dp)
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.emphasizedHeadlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alignByBaseline(),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (count == 1) "app" else "apps",
                    style = MaterialTheme.typography.emphasizedLabelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.emphasizedTitleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermissionWideTile(
    label: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    val tileShape = RoundedCornerShape(PrivateShapeValues.card)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = tileShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpressiveIconTile(icon = icon, tint = tint, size = 44.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.emphasizedTitleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.emphasizedHeadlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (count == 1) "app" else "apps",
                        style = MaterialTheme.typography.emphasizedLabelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val MAX_HIGH_RISK_ROWS = 3

@Composable
private fun HighRiskAppsCard(
    state: AnalyticsUiState,
    onAppClick: (AppPrivacyInfo) -> Unit,
    onRiskClick: (String) -> Unit,
) {
    if (state.highRiskApps.isEmpty()) {
        ExpressiveCard {
            ExpressiveEmptyState(
                title = "No high-risk apps",
                body = "No installed app is in the high-risk band.",
                icon = Icons.Outlined.Shield,
                shape = ExpressiveBadgeShape.CLOVER,
                tint = MaterialTheme.colorScheme.successColor,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveRowGroup {
                state.highRiskApps.take(MAX_HIGH_RISK_ROWS).forEach { app ->
                    HighRiskAppRow(app = app, onClick = { onAppClick(app) })
                }
            }
            if (state.highRiskApps.size > MAX_HIGH_RISK_ROWS) {
                ExpressiveTonalButton(
                    text = "View all ${state.highRiskApps.size} high-risk apps",
                    onClick = { onRiskClick("high") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = Icons.Filled.ChevronRight,
                )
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

    ExpressiveGroupRow(
        leading = {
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
                    size = 42.dp,
                )
            }
        },
        title = app.appName,
        subtitle = app.permissionsSummary,
        trailing = {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun SensorHistoryCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { SensorLogRepository(context.applicationContext) }
    val events = remember { repository.getEvents() }
    val sessions = remember(events) { pairMiniSessions(events) }

    ExpressiveCard(modifier = Modifier.clickable(onClickLabel = "View sensor history", onClick = onClick)) {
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
                        text = "Sensor history",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (sessions.isEmpty()) {
                            "No sensor usage recorded yet"
                        } else {
                            val sessionCount = if (sessions.size == 1) "1 session" else "${sessions.size} sessions"
                            "$sessionCount recorded · Tap to view all"
                        },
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

            sessions.take(2).forEach { session ->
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
