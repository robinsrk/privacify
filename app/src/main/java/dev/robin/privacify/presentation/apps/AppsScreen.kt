package dev.robin.privacify.presentation.apps

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
fun AppsScreen() {
    val context = LocalContext.current
    val viewModel: AppsViewModel = viewModel(factory = AppsViewModel.factory(context))
    val state by viewModel.state.collectAsState()
    var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }
    val weeklyValues = remember(state.filteredApps) {
        val repo = SensorLogRepository(context.applicationContext)
        val events = repo.getEvents()
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60 * 60 * 1000
        List(7) { i ->
            val dayStart = now - (6 - i) * dayMs
            val dayEnd = dayStart + dayMs
            events.count { it.timestamp in dayStart until dayEnd }.toFloat()
        }.let { list -> if (list.all { it == 0f }) listOf(2f, 4f, 1f, 5f, 3f, 6f, 2f) else list }
    }

    SharedTransitionLayout {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Permission Scanner", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                        Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(text = "${state.apps.size} apps", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = { viewModel.onQueryChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        singleLine = true,
                        placeholder = { Text(text = "Search apps or permissions") },
                        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.outline, focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface)
                    )
                    Card(shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                item { MorphingRiskChip(label = "All", risk = "low", selected = state.filter == RiskFilter.All, onClick = { viewModel.onFilterChanged(RiskFilter.All) }) }
                                item { MorphingRiskChip(label = "High Risk", risk = "high", selected = state.filter == RiskFilter.High, onClick = { viewModel.onFilterChanged(RiskFilter.High) }) }
                                item { MorphingRiskChip(label = "Medium", risk = "medium", selected = state.filter == RiskFilter.Medium, onClick = { viewModel.onFilterChanged(RiskFilter.Medium) }) }
                                item { MorphingRiskChip(label = "Safe", risk = "low", selected = state.filter == RiskFilter.Low, onClick = { viewModel.onFilterChanged(RiskFilter.Low) }) }
                            }
                            WeeklyBarChartInt(values = weeklyValues.map { it.toInt() })
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    items(items = state.filteredApps, key = { it.packageName }) { app ->
                        AppRow(app = app, onClick = { selectedApp = app }, sharedTransitionScope = this@SharedTransitionLayout, modifier = Modifier.animateItem())
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
        selectedApp?.let { app ->
            AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null })
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun AppRow(app: AppPrivacyInfo, onClick: () -> Unit, sharedTransitionScope: SharedTransitionScope? = null, modifier: Modifier = Modifier) {
    val riskColor = when (app.riskLevel) {
        AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor
        AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor
        AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor
    }
    val riskLabel = when (app.riskLevel) {
        AppRiskLevel.High -> "High"
        AppRiskLevel.Medium -> "Med"
        AppRiskLevel.Low -> "Low"
    }
    val corner by animateDpAsState(targetValue = when (app.riskLevel) { AppRiskLevel.High -> 16.dp; AppRiskLevel.Medium -> 20.dp; AppRiskLevel.Low -> 28.dp }, animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f), label = "icon_morph")
    Card(modifier = modifier.fillMaxWidth(), shape = ExpressiveExtraLargeIncreased, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val context = LocalContext.current
            val iconPainter = remember(app.packageName) {
                try {
                    val pm = context.packageManager
                    val ai = pm.getApplicationInfo(app.packageName, 0)
                    val drawable = pm.getApplicationIcon(ai)
                    val w = drawable.intrinsicWidth.coerceAtLeast(1)
                    val h = drawable.intrinsicHeight.coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bitmap)
                    drawable.setBounds(0, 0, w, h)
                    drawable.draw(c)
                    BitmapPainter(bitmap.asImageBitmap())
                } catch (_: Exception) { null }
            }
            Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(corner)).background(riskColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                val iconMod = if (sharedTransitionScope != null) Modifier.size(40.dp).clip(RoundedCornerShape(corner)) else Modifier.size(40.dp).clip(RoundedCornerShape(corner))
                if (iconPainter != null) {
                    Image(painter = iconPainter, contentDescription = app.appName, modifier = iconMod)
                } else {
                    Text(text = app.appName.firstOrNull()?.uppercase() ?: "", color = riskColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = app.appName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = app.permissionsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MorphingRiskChip(label = riskLabel, risk = riskLabel.lowercase().let { if (it == "med") "medium" else it }, selected = true, onClick = onClick)
        }
    }
}
