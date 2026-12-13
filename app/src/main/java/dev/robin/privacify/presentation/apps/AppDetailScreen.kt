package dev.robin.privacify.presentation.apps

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Wifi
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.MainActivity
import dev.robin.privacify.data.apps.shareSubject
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.expressive.ExpressiveActionRow
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveBottomSheet
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveDialog
import dev.robin.privacify.ui.expressive.ExpressiveGroupPosition
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveIconTile
import dev.robin.privacify.ui.expressive.ExpressiveOutlinedButton
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.successColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedHeadlineMedium
import dev.robin.privacify.ui.theme.tabular
import dev.robin.privacify.ui.theme.emphasizedTitleLarge

data class PermissionDetail(val permission: String, val name: String, val description: String, val isGranted: Boolean)
data class AppDetailInfo(val packageName: String, val appName: String, val riskLevel: AppRiskLevel, val permissions: List<PermissionDetail>, val grantedCount: Int, val totalCount: Int, val enabled: Boolean)

@Composable
fun AppDetailRoute(packageName: String) {
    val context = LocalContext.current
    val viewModel: AppDetailViewModel = viewModel(factory = AppDetailViewModel.factory(packageName, context))
    StatefulAppDetail(viewModel = viewModel, onDismiss = {}, inSheet = false)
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

/**
 * Single stateful body shared by the route and the bottom sheet.
 *
 * Every piece of view-model state is collected here once: the action toasts, the
 * share chooser, the confirmation dialog and the privilege request sheet all live
 * in this composable, so neither caller duplicates the wiring. The caller only
 * decides whether the content renders as a full page or as a sheet's scrollable
 * column.
 */
@Composable
private fun StatefulAppDetail(
    viewModel: AppDetailViewModel,
    onDismiss: () -> Unit,
    inSheet: Boolean,
) {
    val context = LocalContext.current
    val app by viewModel.state.collectAsState()
    val capabilities by viewModel.capabilities.collectAsState()
    val sensorBlocked by viewModel.sensorBlocked.collectAsState()
    val pendingReason by viewModel.pendingReason.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    val shareRequest by viewModel.shareRequest.collectAsState()
    val closeSheet by viewModel.closeSheet.collectAsState()
    var pendingConfirm by remember { mutableStateOf<String?>(null) }

    // The view-model outlives the sheet, so the app snapshot (a batch freeze can
    // change `enabled` elsewhere), the capabilities and the sensor state are all
    // refreshed every time the detail is opened.
    LaunchedEffect(Unit) {
        viewModel.loadAppDetails()
        viewModel.onOpen()
    }

    LaunchedEffect(actionResult) {
        actionResult?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearActionResult()
        }
    }

    LaunchedEffect(shareRequest) {
        val apk = shareRequest ?: return@LaunchedEffect
        // Clear before launching so a recomposition cannot start the chooser twice.
        viewModel.clearShareRequest()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (apk.splitBundle) "application/zip" else "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apk.uri)
            putExtra(Intent.EXTRA_SUBJECT, shareSubject(apk.appLabel, apk.splitBundle))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share APK"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app can share the APK", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(closeSheet) {
        if (closeSheet) {
            onDismiss()
            viewModel.ackClose()
        }
    }

    val current = app
    if (current != null) {
        if (inSheet) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing),
            ) {
                AppDetailContent(
                    app = current,
                    sensorBlocked = sensorBlocked,
                    onAction = viewModel::perform,
                    onConfirm = { pendingConfirm = it },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            ExpressivePage {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing),
                ) {
                    AppDetailContent(
                        app = current,
                        sensorBlocked = sensorBlocked,
                        onAction = viewModel::perform,
                        onConfirm = { pendingConfirm = it },
                    )
                }
            }
        }
    }

    val confirmId = pendingConfirm
    if (confirmId != null && current != null) {
        val title: String
        val body: String
        when (confirmId) {
            "uninstall" -> {
                title = "Uninstall app?"
                body = "This removes ${current.appName} (${current.packageName}) from this device."
            }
            "revoke" -> {
                title = "Force revoke permissions?"
                body = "This revokes every permission from ${current.appName} (${current.packageName})."
            }
            else -> {
                title = "Clear app data?"
                body = "This deletes all data for ${current.appName} (${current.packageName})."
            }
        }
        ExpressiveDialog(onDismiss = { pendingConfirm = null }) {
            Text(
                text = title,
                style = MaterialTheme.typography.emphasizedTitleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveOutlinedButton(text = "Cancel", onClick = { pendingConfirm = null })
                ExpressiveButton(
                    text = "Confirm",
                    onClick = {
                        pendingConfirm = null
                        viewModel.perform(confirmId)
                    },
                )
            }
        }
    }

    val reason = pendingReason
    if (reason != null) {
        PrivilegeRequestSheet(
            reason = reason,
            capabilities = capabilities,
            onGrantShizuku = { MainActivity.instance?.requestShizukuPermission() },
            onCheckRoot = { viewModel.onPendingPrivilege() },
            onOpenShellSettings = {
                Toast.makeText(
                    context,
                    "Open Settings › Advanced to change the shell backend",
                    Toast.LENGTH_LONG,
                ).show()
            },
            onDismiss = { viewModel.dismissPending() },
        )
    }
}

/**
 * App identity plus the three numbers that matter, on one calm card.
 */
@Composable
private fun AppIdentityCard(app: AppDetailInfo, riskColor: Color) {
    val iconPainter = rememberAppIconPainter(app.packageName)

    ExpressiveCard {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iconPainter != null) {
                    Image(
                        painter = iconPainter,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(PrivateShapeValues.iconTile)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(PrivateShapeValues.iconTile))
                            .background(riskColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = app.appName.firstOrNull()?.uppercase() ?: "",
                            style = MaterialTheme.typography.emphasizedTitleLarge,
                            color = riskColor,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.emphasizedTitleLarge,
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
                if (!app.enabled) {
                    FrozenPill()
                    Spacer(modifier = Modifier.width(8.dp))
                }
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
private fun FrozenPill() {
    Text(
        text = "Frozen",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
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
        Text(
            text = value,
            style = MaterialTheme.typography.emphasizedHeadlineMedium.tabular(),
            color = tint,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionsSection(app: AppDetailInfo) {
    ExpressiveSection(title = "Permissions · ${app.grantedCount} of ${app.totalCount} granted") {
        if (app.permissions.isEmpty()) {
            ExpressiveCard {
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
            ExpressiveRowGroup {
                app.permissions.forEachIndexed { index, perm ->
                    val position = when {
                        lastIndex == 0 -> ExpressiveGroupPosition.SINGLE
                        index == 0 -> ExpressiveGroupPosition.TOP
                        index == lastIndex -> ExpressiveGroupPosition.BOTTOM
                        else -> ExpressiveGroupPosition.MIDDLE
                    }
                    PermissionRow(title = perm.name, description = perm.description, isGranted = perm.isGranted, position = position)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, description: String, isGranted: Boolean, position: ExpressiveGroupPosition) {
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

    ExpressiveGroupRow(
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

    ExpressiveSection(title = "Sensor activity") {
        ExpressiveCard {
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
        ExpressiveIconTile(icon = icon, tint = color, size = 36.dp)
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
    ExpressiveBottomSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        StatefulAppDetail(viewModel = viewModel, onDismiss = onDismiss, inSheet = true)
    }
}

@Composable
private fun AppDetailContent(
    app: AppDetailInfo,
    sensorBlocked: Boolean?,
    onAction: (String) -> Unit,
    onConfirm: (String) -> Unit,
) {
    val riskColor = appRiskColor(app.riskLevel)
    AppIdentityCard(app = app, riskColor = riskColor)
    PermissionsSection(app = app)
    SensorTimelineSection(packageName = app.packageName)
    ManageSection(app = app, onAction = onAction, onConfirm = onConfirm)
    AdvancedControls(sensorBlocked = sensorBlocked, onAction = onAction, onConfirm = onConfirm)
}

/**
 * Destructive and everyday app actions. Every row stays enabled: when no shell
 * backend is available the action itself asks for access instead of the row
 * pretending to be unavailable.
 */
@Composable
private fun ManageSection(
    app: AppDetailInfo,
    onAction: (String) -> Unit,
    onConfirm: (String) -> Unit,
) {
    val neutralTint = MaterialTheme.colorScheme.onSurfaceVariant
    val destructiveTint = MaterialTheme.colorScheme.error

    ExpressiveSection(title = "Manage") {
        ExpressiveRowGroup {
            ExpressiveActionRow(
                icon = if (app.enabled) Icons.Outlined.AcUnit else Icons.Outlined.PlayCircle,
                iconTint = neutralTint,
                title = if (app.enabled) "Freeze app" else "Unfreeze app",
                subtitle = "Suspend until you unfreeze it",
                position = ExpressiveGroupPosition.TOP,
                onClick = { onAction("freeze") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.StopCircle,
                iconTint = neutralTint,
                title = "Force stop",
                subtitle = "Stop the app now",
                position = ExpressiveGroupPosition.MIDDLE,
                onClick = { onAction("force_stop") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.CleaningServices,
                iconTint = neutralTint,
                title = "Clear cache",
                subtitle = "Delete temporary files",
                position = ExpressiveGroupPosition.MIDDLE,
                onClick = { onAction("clear_cache") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.DeleteForever,
                iconTint = destructiveTint,
                title = "Clear data",
                subtitle = "Delete all app data",
                position = ExpressiveGroupPosition.MIDDLE,
                onClick = { onConfirm("clear_data") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.Delete,
                iconTint = destructiveTint,
                title = "Uninstall",
                subtitle = "Remove this app",
                position = ExpressiveGroupPosition.MIDDLE,
                onClick = { onConfirm("uninstall") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.Share,
                iconTint = neutralTint,
                title = "Share APK",
                subtitle = "Send the APK file",
                position = ExpressiveGroupPosition.MIDDLE,
                onClick = { onAction("share") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.Info,
                iconTint = neutralTint,
                title = "Open app info",
                subtitle = "System app settings",
                position = ExpressiveGroupPosition.BOTTOM,
                onClick = { onAction("open_info") },
            )
        }
    }
}

@Composable
private fun AdvancedControls(
    sensorBlocked: Boolean?,
    onAction: (String) -> Unit,
    onConfirm: (String) -> Unit,
) {
    val sensorBlockedNow = sensorBlocked == true

    ExpressiveSection(title = "Advanced") {
        ExpressiveRowGroup {
            ExpressiveActionRow(
                icon = Icons.Outlined.Block,
                iconTint = MaterialTheme.colorScheme.riskHighColor,
                title = "Force revoke permissions",
                subtitle = "Bypass system restrictions",
                position = ExpressiveGroupPosition.TOP,
                onClick = { onConfirm("revoke") },
            )
            ExpressiveActionRow(
                icon = Icons.Outlined.Sensors,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = if (sensorBlockedNow) "Restore sensor access" else "Block sensor access",
                subtitle = if (sensorBlockedNow) "Allow this app's sensors again" else "Stop this app from using sensors",
                position = ExpressiveGroupPosition.BOTTOM,
                onClick = { onAction("sensor") },
            )
        }
    }
}
