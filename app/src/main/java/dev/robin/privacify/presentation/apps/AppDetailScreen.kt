package dev.robin.privacify.presentation.apps

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.expressive.PetalPage
import dev.robin.privacify.ui.expressive.PetalBottomSheet
import dev.robin.privacify.ui.expressive.PetalButton
import dev.robin.privacify.ui.expressive.PetalCard
import dev.robin.privacify.ui.expressive.PetalDialog
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalGroupRow
import dev.robin.privacify.ui.expressive.PetalIconTile
import dev.robin.privacify.ui.expressive.PetalOutlinedButton
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.successColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PermissionDetail(val name: String, val description: String, val isGranted: Boolean)
data class AppDetailInfo(val packageName: String, val appName: String, val riskLevel: AppRiskLevel, val permissions: List<PermissionDetail>, val grantedCount: Int, val totalCount: Int)

@Composable
fun AppDetailRoute(packageName: String) {
    val context = LocalContext.current
    val viewModel: AppDetailViewModel = viewModel(factory = AppDetailViewModel.factory(packageName, context))
    val app by viewModel.state.collectAsState()
    val isRooted by viewModel.isRooted.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    LaunchedEffect(actionResult) { actionResult?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); viewModel.clearActionResult() } }
    val current = app
    if (current != null) AppDetailScreen(app = current, isRooted = isRooted, onAction = { when (it) { "revoke" -> viewModel.forceRevokePermissions(); "freeze" -> viewModel.freezeApp(); "sensors" -> viewModel.blockSensorAccess() } })
}

private fun calculateRiskFromDetails(perms: List<PermissionDetail>, requested: List<String>): AppRiskLevel {
    val hasInternet = requested.any { it == android.Manifest.permission.INTERNET }
    val grantedNames = perms.filter { it.isGranted }.map { it.name.lowercase() }
    val hasMic = grantedNames.any { it.contains("record") || it.contains("audio") }
    val hasCamera = grantedNames.any { it.contains("camera") }
    val hasLocation = grantedNames.any { it.contains("location") }
    val hasContacts = grantedNames.any { it.contains("contacts") }
    val hasSms = grantedNames.any { it.contains("sms") }
    val sensitiveGranted = listOf(hasMic, hasCamera, hasLocation, hasContacts, hasSms).count { it }
    if (sensitiveGranted == 0) return AppRiskLevel.Low
    if (sensitiveGranted >= 3 && hasInternet) return AppRiskLevel.High
    if ((hasMic || hasCamera) && hasInternet) return AppRiskLevel.High
    return AppRiskLevel.Medium
}

@Composable
private fun AppDetailScreen(app: AppDetailInfo, isRooted: Boolean = false, onAction: (String) -> Unit) {
    PetalPage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
        ) {
            AppDetailContent(app = app, isRooted = isRooted, onAction = onAction)
        }
    }
}

/**
 * App identity plus the three numbers that matter, on one calm card.
 */
@Composable
private fun AppIdentityCard(app: AppDetailInfo, riskColor: Color) {
    val iconPainter = rememberAppIconPainter(app.packageName)

    PetalCard {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iconPainter != null) {
                    Image(
                        painter = iconPainter,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(riskColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = app.appName.firstOrNull()?.uppercase() ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            color = riskColor,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))
                RiskBadge(
                    label = when (app.riskLevel) {
                        AppRiskLevel.High -> "High risk"
                        AppRiskLevel.Medium -> "Medium"
                        AppRiskLevel.Low -> "Low risk"
                    },
                    color = riskColor,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                DetailStat(
                    value = "${app.grantedCount}/${app.totalCount}",
                    label = "Granted",
                    modifier = Modifier.weight(1f),
                )
                DetailStat(
                    value = when (app.riskLevel) { AppRiskLevel.High -> "High"; AppRiskLevel.Medium -> "Medium"; AppRiskLevel.Low -> "Low" },
                    label = "Risk",
                    tint = riskColor,
                    modifier = Modifier.weight(1f),
                )
                DetailStat(
                    value = app.permissions.size.toString(),
                    label = "Sensitive",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DetailStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = tint)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionsSection(app: AppDetailInfo) {
    PetalSection(title = "Permissions · ${app.grantedCount} of ${app.totalCount} granted") {
        if (app.permissions.isEmpty()) {
            PetalCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No sensitive permissions detected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val lastIndex = app.permissions.lastIndex
            PetalRowGroup {
                app.permissions.forEachIndexed { index, perm ->
                    val position = when {
                        lastIndex == 0 -> PetalGroupPosition.SINGLE
                        index == 0 -> PetalGroupPosition.TOP
                        index == lastIndex -> PetalGroupPosition.BOTTOM
                        else -> PetalGroupPosition.MIDDLE
                    }
                    PermissionRow(title = perm.name, description = perm.description, isGranted = perm.isGranted, position = position)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, description: String, isGranted: Boolean, position: PetalGroupPosition) {
    val lower = title.lowercase()
    val icon: ImageVector = when {
        lower.contains("camera") -> Icons.Outlined.CameraAlt
        lower.contains("location") -> Icons.Outlined.LocationOn
        lower.contains("record") || lower.contains("audio") || lower.contains("mic") -> Icons.Outlined.Mic
        lower.contains("contact") -> Icons.Outlined.Contacts
        lower.contains("call") -> Icons.Outlined.Call
        lower.contains("phone") -> Icons.Outlined.PhoneAndroid
        lower.contains("sms") || lower.contains("message") -> Icons.Outlined.Sms
        lower.contains("internet") || lower.contains("network") -> Icons.Outlined.Wifi
        lower.contains("notification") -> Icons.Outlined.Notifications
        lower.contains("photo") || lower.contains("image") -> Icons.Outlined.PhotoLibrary
        lower.contains("file") || lower.contains("storage") -> Icons.Outlined.Folder
        lower.contains("calendar") -> Icons.Outlined.CalendarMonth
        else -> Icons.Outlined.Sensors
    }
    val iconTint = when {
        lower.contains("camera") -> MaterialTheme.colorScheme.cameraColor
        lower.contains("location") -> MaterialTheme.colorScheme.locationColor
        lower.contains("record") || lower.contains("audio") || lower.contains("mic") -> MaterialTheme.colorScheme.micColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    PetalGroupRow(
        icon = icon,
        iconTint = iconTint,
        title = title,
        subtitle = description,
        position = position,
        trailing = { PermissionStatus(isGranted = isGranted) },
    )
}

@Composable
private fun PermissionStatus(isGranted: Boolean) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isGranted) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = if (isGranted) "Granted" else "Denied",
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
private fun SensorTimelineSection(packageName: String) {
    val context = LocalContext.current
    val events = remember(packageName) {
        SensorLogRepository(context.applicationContext).getEvents()
            .filter { it.appPackage == packageName }
            .sortedByDescending { it.timestamp }
            .take(12)
    }

    PetalSection(title = "Sensor activity") {
        PetalCard {
            if (events.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No sensor usage recorded for this app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    events.forEach { event ->
                        TimelineRow(event = event)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(event: SensorEvent) {
    val color = when (event.type) {
        SensorEvent.TYPE_CAMERA -> MaterialTheme.colorScheme.cameraColor
        SensorEvent.TYPE_MIC -> MaterialTheme.colorScheme.micColor
        else -> MaterialTheme.colorScheme.locationColor
    }
    val icon = when (event.type) {
        SensorEvent.TYPE_CAMERA -> Icons.Outlined.CameraAlt
        SensorEvent.TYPE_MIC -> Icons.Outlined.Mic
        else -> Icons.Outlined.LocationOn
    }
    val label = when (event.type) {
        SensorEvent.TYPE_CAMERA -> "Camera"
        SensorEvent.TYPE_MIC -> "Microphone"
        else -> "Location"
    }
    val time = remember(event.timestamp) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(event.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PetalIconTile(icon = icon, tint = color, size = 36.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (event.isStart) "Started" else "Stopped",
            style = MaterialTheme.typography.labelMedium,
            color = if (event.isStart) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun AppDetailBottomSheet(packageName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val viewModel: AppDetailViewModel = viewModel(key = packageName, factory = AppDetailViewModel.factory(packageName, context))
    val app by viewModel.state.collectAsState()
    val isRooted by viewModel.isRooted.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    LaunchedEffect(actionResult) { actionResult?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); viewModel.clearActionResult() } }

    PetalBottomSheet(onDismiss = onDismiss) {
        val current = app
        if (current != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
            ) {
                AppDetailContent(
                    app = current,
                    isRooted = isRooted,
                    onAction = {
                        when (it) {
                            "revoke" -> viewModel.forceRevokePermissions()
                            "freeze" -> viewModel.freezeApp()
                            "sensors" -> viewModel.blockSensorAccess()
                        }
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AppDetailContent(app: AppDetailInfo, isRooted: Boolean = false, onAction: (String) -> Unit) {
    val riskColor = appRiskColor(app.riskLevel)
    AppIdentityCard(app = app, riskColor = riskColor)
    PermissionsSection(app = app)
    SensorTimelineSection(packageName = app.packageName)
    AdvancedControls(isRooted = isRooted, onAction = onAction)
}

@Composable
private fun AdvancedControls(isRooted: Boolean = false, onAction: (String) -> Unit) {
    var showConfirmDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf("") }
    var pendingActionId by remember { mutableStateOf("") }

    if (showConfirmDialog) {
        PetalDialog(onDismiss = { showConfirmDialog = false }) {
            Text(
                text = "Confirm root action",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "This action requires root privileges and may affect system stability. Are you sure you want to $pendingAction?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PetalOutlinedButton(text = "Cancel", onClick = { showConfirmDialog = false })
                PetalButton(text = "Execute", onClick = { showConfirmDialog = false; onAction(pendingActionId) })
            }
        }
    }

    PetalSection(title = "Advanced · root only") {
        PetalRowGroup {
            AdvancedActionRow(
                icon = Icons.Outlined.Block,
                title = "Force revoke permissions",
                description = if (isRooted) "Bypass system restrictions" else "Requires root access",
                enabled = isRooted,
                onClick = { pendingAction = "force revoke permissions"; pendingActionId = "revoke"; showConfirmDialog = true },
            )
            AdvancedActionRow(
                icon = Icons.Outlined.Dangerous,
                title = "Freeze app state",
                description = if (isRooted) "Suspend execution entirely" else "Requires root access",
                enabled = isRooted,
                onClick = { pendingAction = "freeze this app"; pendingActionId = "freeze"; showConfirmDialog = true },
            )
            AdvancedActionRow(
                icon = Icons.Outlined.Sensors,
                title = "Block sensor access",
                description = if (isRooted) "Disable gyro, GPS and accelerometer" else "Requires root access",
                enabled = isRooted,
                onClick = { pendingAction = "block sensor access"; pendingActionId = "sensors"; showConfirmDialog = true },
            )
        }
    }
}

@Composable
private fun AdvancedActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PetalIconTile(icon = icon, tint = MaterialTheme.colorScheme.riskHighColor)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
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
