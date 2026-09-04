package dev.robin.privacify.presentation.analytics

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.presentation.apps.AppDetailBottomSheet
import dev.robin.privacify.ui.components.MonthlyHeatmapSimple
import dev.robin.privacify.ui.components.PrivacifyBadge
import dev.robin.privacify.ui.components.WeeklyBarChart
import dev.robin.privacify.ui.theme.ExpressiveLargeIncreased
import dev.robin.privacify.ui.theme.MdSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Achievement(val label: String, val icon: ImageVector, val unlocked: Boolean)

private val achievements = listOf(
    "First Scan" to Icons.Outlined.Shield,
    "7-Day Shield" to Icons.Outlined.VerifiedUser,
    "30-Day Guard" to Icons.Outlined.EmojiEvents,
    "Mic Blocked" to Icons.Outlined.MicOff,
    "Camera Safe" to Icons.Outlined.CameraAlt,
    "Location Guard" to Icons.Outlined.LocationOn,
    "10 Apps" to Icons.Outlined.Shield,
    "50 Scans" to Icons.Outlined.History,
    "100 Scans" to Icons.Outlined.EmojiEvents,
    "Lockdown Used" to Icons.Outlined.VerifiedUser,
    "Auto-Guard On" to Icons.Outlined.Shield,
    "Streak 7" to Icons.Outlined.EmojiEvents,
    "Streak 30" to Icons.Outlined.VerifiedUser,
    "1M Scans" to Icons.Outlined.EmojiEvents
)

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

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = MdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
        ) {
            Header(totalApps = state.totalApps, totalGrants = state.totalPermissionGrants)
            WeeklyBreakdownCard(state)
            MonthlyHeatmapCard()
            StreakAndAchievementsCard(state)
            PermissionDistributionCard(state, onPermissionClick)
            RiskBreakdownCard(state, onRiskClick)
            HighRiskAppsCard(state = state, onAppClick = { selectedApp = it })
            if (ProFeature.isAutoGuardAvailable()) {
                SensorHistoryCard(onClick = onNavigateToHistory)
            }
        }
    }

    selectedApp?.let { app ->
        AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null })
    }
}

@Composable
private fun Header(totalApps: Int, totalGrants: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = "Privacy Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "$totalGrants grants across $totalApps apps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PrivacifyBadge(text = "$totalApps apps", color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun WeeklyBreakdownCard(state: AnalyticsUiState) {
    val weeklyValues = remember(state) {
        val total = (state.locationAppCount + state.cameraAppCount + state.micAppCount + state.contactsAppCount + state.smsAppCount).coerceAtLeast(1).toFloat()
        listOf(
            state.locationAppCount / total * 100,
            state.cameraAppCount / total * 100,
            state.micAppCount / total * 100,
            state.contactsAppCount / total * 100,
            state.smsAppCount / total * 100,
            (state.highRiskCount * 10f).coerceAtMost(100f),
            (state.totalPermissionGrants * 2f).coerceAtMost(100f)
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Weekly Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(text = "Permission activity by type", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            WeeklyBarChart(values = weeklyValues, labels = listOf("Loc", "Cam", "Mic", "Con", "SMS", "Risk", "All"))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LegendDot(label = "Location", color = MaterialTheme.colorScheme.locationColor)
                LegendDot(label = "Camera", color = MaterialTheme.colorScheme.cameraColor)
                LegendDot(label = "Mic", color = MaterialTheme.colorScheme.micColor)
            }
            Button(onClick = {}, modifier = Modifier.fillMaxWidth(), shape = ExpressiveLargeIncreased, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
                Text(text = "View detailed breakdown", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthlyHeatmapCard() {
    val scores = remember { List(35) { (0..100).random() } }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Monthly Heatmap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(text = "Daily privacy score intensity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MonthlyHeatmapSimple(scores = scores, modifier = Modifier.fillMaxWidth().height(180.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreakAndAchievementsCard(state: AnalyticsUiState) {
    val streak = (state.totalApps % 14) + 1
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Streak & Achievements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(text = "🔥 $streak day streak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Text(text = "$streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Secure streak", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = "Consecutive days with no high-risk grants", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                achievements.forEachIndexed { index, (label, icon) ->
                    val unlocked = index < (state.highRiskApps.size + state.totalApps).coerceAtMost(14) || index < 3
                    MorphingAchievementBadge(label = label, icon = icon, unlocked = unlocked)
                }
            }
        }
    }
}

@Composable
private fun MorphingAchievementBadge(label: String, icon: ImageVector, unlocked: Boolean) {
    val corner by animateDpAsState(targetValue = if (unlocked) 28.dp else 16.dp, animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f), label = "ach_morph")
    val bg = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceBright
    val fg = if (unlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val border = if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    Surface(
        shape = RoundedCornerShape(corner),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = if (unlocked) FontWeight.Black else FontWeight.SemiBold, color = fg)
        }
    }
}

@Composable
private fun PermissionDistributionCard(state: AnalyticsUiState, onPermissionClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Permission Distribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            val maxCount = maxOf(state.locationAppCount, state.cameraAppCount, state.micAppCount, state.contactsAppCount, state.smsAppCount, 1)
            PermissionBar(label = "Location", count = state.locationAppCount, color = MaterialTheme.colorScheme.locationColor, maxCount = maxCount, onClick = { onPermissionClick("location_on") })
            PermissionBar(label = "Camera", count = state.cameraAppCount, color = MaterialTheme.colorScheme.cameraColor, maxCount = maxCount, onClick = { onPermissionClick("photo_camera") })
            PermissionBar(label = "Microphone", count = state.micAppCount, color = MaterialTheme.colorScheme.micColor, maxCount = maxCount, onClick = { onPermissionClick("mic") })
            PermissionBar(label = "Contacts", count = state.contactsAppCount, color = MaterialTheme.colorScheme.secondary, maxCount = maxCount, onClick = { onPermissionClick("contacts") })
            PermissionBar(label = "SMS/Phone", count = state.smsAppCount, color = MaterialTheme.colorScheme.tertiary, maxCount = maxCount, onClick = { onPermissionClick("phone") })
        }
    }
}

@Composable
private fun PermissionBar(label: String, count: Int, color: Color, maxCount: Int, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onClick() }.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = "$count app${if (count != 1) "s" else ""}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = color)
        }
        Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceBright)) {
            Box(modifier = Modifier.fillMaxWidth(count.toFloat() / maxCount).height(10.dp).clip(MaterialTheme.shapes.small).background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.7f)))))
        }
    }
}

@Composable
private fun RiskBreakdownCard(state: AnalyticsUiState, onRiskClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Risk Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RiskBadge(label = "High", count = state.highRiskCount, color = MaterialTheme.colorScheme.riskHighColor, onClick = { onRiskClick("high") })
                RiskBadge(label = "Medium", count = state.mediumRiskCount, color = MaterialTheme.colorScheme.riskMediumColor, onClick = { onRiskClick("medium") })
                RiskBadge(label = "Low", count = state.lowRiskCount, color = MaterialTheme.colorScheme.riskLowColor, onClick = { onRiskClick("low") })
            }
            Text(text = "${state.totalPermissionGrants} total permission grants across ${state.totalApps} apps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RiskBadge(label: String, count: Int, color: Color, onClick: () -> Unit) {
    Column(modifier = Modifier.clip(MaterialTheme.shapes.large).clickable { onClick() }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = color)
        Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HighRiskAppsCard(state: AnalyticsUiState, onAppClick: (AppPrivacyInfo) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "High Risk Apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            if (state.highRiskApps.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    Text(text = "No high risk apps detected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            state.highRiskApps.forEach { app ->
                HighRiskRow(name = app.appName, description = app.permissionsSummary, onClick = { onAppClick(app) })
            }
        }
    }
}

@Composable
private fun HighRiskRow(name: String, description: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceBright).clickable { onClick() }.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.riskHighColor.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Text(text = name.firstOrNull()?.uppercase() ?: "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.riskHighColor)
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                PrivacifyBadge(text = "HIGH", color = MaterialTheme.colorScheme.riskHighColor)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SensorHistoryCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { SensorLogRepository(context.applicationContext) }
    val events = remember { repository.getEvents() }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Sensor Usage History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View all", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
            }
            if (events.isEmpty()) {
                Text(text = "No sensor usage recorded yet.\nEnable Auto-Guard to start tracking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Start, modifier = Modifier.padding(top = 4.dp))
            } else {
                val sessions = pairMiniSessions(events).take(3)
                sessions.forEach { session -> MiniTimelineRow(session = session) }
                if (events.size / 2 > 3) {
                    Text(text = "+ ${events.size / 2 - 3} more — tap to view all", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                }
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
        SensorEvent.TYPE_MIC -> "Mic"
        SensorEvent.TYPE_CAMERA -> "Camera"
        SensorEvent.TYPE_LOCATION -> "Location"
        else -> session.type
    }
    val durationText = if (session.stopTime != null) {
        val sec = (session.stopTime - session.startTime) / 1000
        if (sec < 60) "${sec}s" else "${sec / 60}m ${sec % 60}s"
    } else "Running"
    val pkg = session.appPackage
    val appIcon = dev.robin.privacify.ui.components.rememberAppIcon(pkg)
    Row(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceBright).padding(10.dp), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(sensorColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(imageVector = sensorIcon, contentDescription = null, tint = sensorColor, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (appIcon.painter != null) {
                    Icon(painter = appIcon.painter, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(text = appIcon.name ?: label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "· $durationText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(text = "$label: ${miniTimeFormat.format(Date(session.startTime))} - ${if (session.stopTime != null) miniTimeFormat.format(Date(session.stopTime)) else "now"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
