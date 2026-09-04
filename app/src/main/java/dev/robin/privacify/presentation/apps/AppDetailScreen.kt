package dev.robin.privacify.presentation.apps

import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.components.PrivacifyDivider
import dev.robin.privacify.ui.theme.ExpressiveExtraLargeIncreased
import dev.robin.privacify.ui.theme.ExpressiveLargeIncreased
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppDetailScreen(app: AppDetailInfo, isRooted: Boolean = false, onAction: (String) -> Unit) {
    val riskColor = when (app.riskLevel) { AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor; AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor; AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor }
    SharedTransitionLayout {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HeroSection(app = app, riskColor = riskColor, sharedScope = this@SharedTransitionLayout)
                RiskBreakdownCard(app = app, riskColor = riskColor)
                PermissionsExpressiveSection(app = app)
                SensorTimelineSection(packageName = app.packageName)
                AdvancedControls(isRooted = isRooted, onAction = onAction)
            }
        }
    }
}

@Composable
private fun HeroSection(app: AppDetailInfo, riskColor: Color, sharedScope: androidx.compose.animation.SharedTransitionScope? = null) {
    val context = LocalContext.current
    val corner by animateDpAsState(targetValue = when (app.riskLevel) { AppRiskLevel.High -> 16.dp; AppRiskLevel.Medium -> 22.dp; AppRiskLevel.Low -> 32.dp }, animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f), label = "hero_morph")
    val score = when (app.riskLevel) { AppRiskLevel.High -> 25; AppRiskLevel.Medium -> 55; AppRiskLevel.Low -> 88 }
    Card(shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                val iconPainter = remember(app.packageName) {
                    try {
                        val pm = context.packageManager
                        val ai = pm.getApplicationInfo(app.packageName, 0)
                        val d = pm.getApplicationIcon(ai)
                        val w = d.intrinsicWidth.coerceAtLeast(1); val h = d.intrinsicHeight.coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); d.setBounds(0, 0, w, h); d.draw(c); BitmapPainter(bmp.asImageBitmap())
                    } catch (_: Exception) { null }
                }
                Box(modifier = Modifier.size(96.dp).clip(RoundedCornerShape(corner)).background(riskColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    if (iconPainter != null) Image(painter = iconPainter, contentDescription = app.appName, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(corner)))
                    else Text(text = app.appName.firstOrNull()?.uppercase() ?: "", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = riskColor)
                }
                Spacer(modifier = Modifier.width(16.dp))
                SmallWavyRing(score = score, color = riskColor)
            }
            Text(text = app.appName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(text = app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(riskColor.copy(alpha = 0.15f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(text = when (app.riskLevel) { AppRiskLevel.High -> "High Risk"; AppRiskLevel.Medium -> "Medium Risk"; AppRiskLevel.Low -> "Low Risk" }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = riskColor)
            }
        }
    }
}

@Composable
private fun SmallWavyRing(score: Int, color: Color) {
    val clamped = score.coerceIn(0, 100)
    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator(progress = { clamped / 100f }, modifier = Modifier.size(72.dp), color = color, trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), strokeWidth = 6.dp)
        Text(text = "$clamped", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
private fun RiskBreakdownCard(app: AppDetailInfo, riskColor: Color) {
    Card(shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Risk Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BreakdownPill(label = "${app.grantedCount}/${app.totalCount}", sub = "Granted", color = riskColor, modifier = Modifier.weight(1f))
                BreakdownPill(label = when (app.riskLevel) { AppRiskLevel.High -> "High"; AppRiskLevel.Medium -> "Medium"; AppRiskLevel.Low -> "Low" }, sub = "Risk", color = riskColor, modifier = Modifier.weight(1f))
                BreakdownPill(label = "${app.permissions.size}", sub = "Sensitive", color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            app.permissions.filter { it.isGranted }.take(3).forEach { perm ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(riskColor))
                    Text(text = perm.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = "Granted", style = MaterialTheme.typography.labelSmall, color = riskColor, fontWeight = FontWeight.Bold)
                }
            }
            if (app.permissions.none { it.isGranted }) Text(text = "No elevated permissions granted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BreakdownPill(label: String, sub: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clip(ExpressiveLargeIncreased).background(color.copy(alpha = 0.10f)).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = color)
        Text(text = sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PermissionsExpressiveSection(app: AppDetailInfo) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "PERMISSIONS (${app.grantedCount} granted of ${app.totalCount})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.padding(start = 4.dp))
        Card(shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
            Column {
                if (app.permissions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text(text = "No sensitive permissions detected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                app.permissions.forEachIndexed { index, perm ->
                    ExpressivePermissionRow(title = perm.name, description = perm.description, isGranted = perm.isGranted)
                    if (index < app.permissions.lastIndex) HorizontalDivider(modifier = Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
            }
        }
    }
}

@Composable
private fun ExpressivePermissionRow(title: String, description: String, isGranted: Boolean) {
    val icon: ImageVector = when {
        title.lowercase().contains("camera") -> Icons.Outlined.CameraAlt
        title.lowercase().contains("location") -> Icons.Outlined.LocationOn
        title.lowercase().contains("record") || title.lowercase().contains("audio") -> Icons.Outlined.Mic
        else -> Icons.Outlined.Sensors
    }
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (isGranted) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = if (isGranted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (isGranted) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(text = if (isGranted) "Granted" else "Denied", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isGranted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SensorTimelineSection(packageName: String) {
    val context = LocalContext.current
    val events = remember(packageName) { SensorLogRepository(context.applicationContext).getEvents().filter { it.appPackage == packageName }.sortedByDescending { it.timestamp }.take(20) }
    Card(shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(text = "Sensor Timeline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            }
            if (events.isEmpty()) {
                Text(text = "No sensor usage recorded for this app", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    events.forEachIndexed { idx, ev ->
                        TimelineStep(event = ev, isLast = idx == events.lastIndex)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineStep(event: SensorEvent, isLast: Boolean) {
    val color = when (event.type) { SensorEvent.TYPE_CAMERA -> MaterialTheme.colorScheme.error; SensorEvent.TYPE_MIC -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.tertiary }
    val icon = when (event.type) { SensorEvent.TYPE_CAMERA -> Icons.Outlined.CameraAlt; SensorEvent.TYPE_MIC -> Icons.Outlined.Mic; else -> Icons.Outlined.LocationOn }
    val time = remember(event.timestamp) { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()).format(Date(event.timestamp)) }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(32.dp)) {
            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp)) }
            if (!isLast) Box(modifier = Modifier.width(2.dp).height(24.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f).padding(top = 6.dp, bottom = if (isLast) 0.dp else 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = event.type, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Black, color = color)
                Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (event.isStart) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text(text = event.action, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (event.isStart) color else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(text = time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailBottomSheet(packageName: String, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val viewModel: AppDetailViewModel = viewModel(key = packageName, factory = AppDetailViewModel.factory(packageName, context))
    val app by viewModel.state.collectAsState()
    val isRooted by viewModel.isRooted.collectAsState()
    val actionResult by viewModel.actionResult.collectAsState()
    LaunchedEffect(actionResult) { actionResult?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); viewModel.clearActionResult() } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(modifier = Modifier.height(8.dp))
            val current = app
            if (current != null) AppDetailContent(app = current, isRooted = isRooted, onAction = { when (it) { "revoke" -> viewModel.forceRevokePermissions(); "freeze" -> viewModel.freezeApp(); "sensors" -> viewModel.blockSensorAccess() } })
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AppDetailContent(app: AppDetailInfo, isRooted: Boolean = false, onAction: (String) -> Unit) {
    val riskColor = when (app.riskLevel) { AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor; AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor; AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor }
    HeroSection(app = app, riskColor = riskColor)
    RiskBreakdownCard(app = app, riskColor = riskColor)
    PermissionsExpressiveSection(app = app)
    SensorTimelineSection(packageName = app.packageName)
    AdvancedControls(isRooted = isRooted, onAction = onAction)
}

@Composable
private fun AdvancedControls(isRooted: Boolean = false, onAction: (String) -> Unit) {
    var showConfirmDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf("") }
    var pendingActionId by remember { mutableStateOf("") }
    if (showConfirmDialog) {
        AlertDialog(onDismissRequest = { showConfirmDialog = false }, title = { Text("Confirm Root Action", fontWeight = FontWeight.Black) }, text = { Text("This action requires root privileges and may affect system stability. Are you sure you want to $pendingAction?") }, confirmButton = { TextButton(onClick = { showConfirmDialog = false; onAction(pendingActionId) }) { Text("Execute", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Black) } }, dismissButton = { TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") } })
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = "ADVANCED CONTROLS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
                Text(text = "ROOT ONLY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AdvancedActionCard(icon = Icons.Outlined.Block, title = "Force Revoke Permissions", description = if (isRooted) "Bypass system restrictions" else "Requires root access", enabled = isRooted, onClick = { pendingAction = "force revoke permissions"; pendingActionId = "revoke"; showConfirmDialog = true })
            AdvancedActionCard(icon = Icons.Outlined.Dangerous, title = "Freeze App State", description = if (isRooted) "Suspend execution entirely" else "Requires root access", enabled = isRooted, onClick = { pendingAction = "freeze this app"; pendingActionId = "freeze"; showConfirmDialog = true })
            AdvancedActionCard(icon = Icons.Outlined.Sensors, title = "Block Sensor Access", description = if (isRooted) "Disable Gyro, GPS & Accel" else "Requires root access", enabled = isRooted, onClick = { pendingAction = "block sensor access"; pendingActionId = "sensors"; showConfirmDialog = true })
        }
    }
}

@Composable
private fun AdvancedActionCard(icon: ImageVector, title: String, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.45f
    Row(modifier = Modifier.fillMaxWidth().clip(ExpressiveLargeIncreased).background(MaterialTheme.colorScheme.error.copy(alpha = 0.06f * alpha)).clickable(enabled = enabled) { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 6.dp)) { Text(text = "Action", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error) }
    }
}
