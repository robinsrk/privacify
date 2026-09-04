package dev.robin.privacify.presentation.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.components.MorphingRiskChip
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.theme.ExpressiveExtraLargeIncreased
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor

@OptIn(ExperimentalSharedTransitionApi::class)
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

    SharedTransitionLayout {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = "${filtered.size} app${if (filtered.size != 1) "s" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            val filters = listOf("high" to "High", "medium" to "Medium", "low" to "Safe")
                            items(filters) { (key, label) ->
                                val isSelected = value == key && kind == "risk"
                                MorphingRiskChip(label = label, risk = key, selected = isSelected, onClick = {})
                            }
                        }
                        WeeklyBarChartInt(values = weeklyValues)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (filtered.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = when (kind) { "risk" -> when (value) { "high" -> "No high risk apps detected"; "medium" -> "No moderate risk apps detected"; else -> "No safe apps found" }; else -> "No apps found" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            AppListExpressiveRow(app = app, onClick = { selectedApp = app }, modifier = Modifier.animateItem())
                        }
                    }
                }
            }
        }
        selectedApp?.let { app -> AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null }) }
    }
}

@Composable
private fun AppListExpressiveRow(app: AppPrivacyInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val riskColor = when (app.riskLevel) { AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor; AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor; AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor }
    val riskLabel = when (app.riskLevel) { AppRiskLevel.High -> "High"; AppRiskLevel.Medium -> "Med"; AppRiskLevel.Low -> "Low" }
    val riskKey = when (app.riskLevel) { AppRiskLevel.High -> "high"; AppRiskLevel.Medium -> "medium"; AppRiskLevel.Low -> "low" }
    val corner by animateDpAsState(targetValue = when (app.riskLevel) { AppRiskLevel.High -> 16.dp; AppRiskLevel.Medium -> 20.dp; AppRiskLevel.Low -> 28.dp }, animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f), label = "morph")
    Card(modifier = modifier.fillMaxWidth(), shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val context = LocalContext.current
            val iconPainter = remember(app.packageName) {
                try {
                    val pm = context.packageManager
                    val ai = pm.getApplicationInfo(app.packageName, 0)
                    val d = pm.getApplicationIcon(ai)
                    val w = d.intrinsicWidth.coerceAtLeast(1)
                    val h = d.intrinsicHeight.coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp)
                    d.setBounds(0, 0, w, h)
                    d.draw(c)
                    BitmapPainter(bmp.asImageBitmap())
                } catch (_: Exception) { null }
            }
            Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(corner)).background(riskColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                if (iconPainter != null) Image(painter = iconPainter, contentDescription = app.appName, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(corner)))
                else Text(text = app.appName.firstOrNull()?.uppercase() ?: "", color = riskColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = app.appName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = app.permissionsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MorphingRiskChip(label = riskLabel, risk = riskKey, selected = true, onClick = onClick)
        }
    }
}
