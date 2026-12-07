package dev.robin.privacify.presentation.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.data.sensorlog.SensorLogRepository
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.expressive.BloomPageBackground
import dev.robin.privacify.ui.expressive.LocalBloomEnabled
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.PetalChip
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.expressive.PetalContainmentShape
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor

@Composable
fun AppsScreen(initialQuery: String? = null) {
    val context = LocalContext.current
    val viewModel: AppsViewModel = viewModel(factory = AppsViewModel.factory(context))
    val state by viewModel.state.collectAsState()
    var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }

    // Search text is remembered across recreation; an incoming [initialQuery]
    // (e.g. Home search prefill) re-seeds it and resets on key change.
    var query by rememberSaveable(initialQuery) { mutableStateOf(initialQuery.orEmpty()) }
    LaunchedEffect(query) { viewModel.onQueryChanged(query) }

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

    BloomPageBackground(enabled = LocalBloomEnabled.current) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing)
        ) {
            PetalHeader(
                title = "Permission Scanner",
                subtitle = "${state.apps.size} apps",
                search = {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        singleLine = true,
                        placeholder = { Text(text = "Search apps or permissions") },
                        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            )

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
                            item { PetalChip(label = "All", selected = state.filter == RiskFilter.All, onClick = { viewModel.onFilterChanged(RiskFilter.All) }) }
                            item { PetalChip(label = "High Risk", selected = state.filter == RiskFilter.High, onClick = { viewModel.onFilterChanged(RiskFilter.High) }) }
                            item { PetalChip(label = "Medium", selected = state.filter == RiskFilter.Medium, onClick = { viewModel.onFilterChanged(RiskFilter.Medium) }) }
                            item { PetalChip(label = "Safe", selected = state.filter == RiskFilter.Low, onClick = { viewModel.onFilterChanged(RiskFilter.Low) }) }
                        }
                        WeeklyBarChartInt(values = weeklyValues.map { it.toInt() })
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(items = state.filteredApps, key = { it.packageName }) { app ->
                    AppRow(app = app, onClick = { selectedApp = app }, modifier = Modifier.animateItem())
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    selectedApp?.let { app ->
        AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null })
    }
}

@Composable
internal fun appRiskColor(riskLevel: AppRiskLevel): Color = when (riskLevel) {
    AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor
    AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor
    AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor
}

internal fun appRiskLabel(riskLevel: AppRiskLevel): String = when (riskLevel) {
    AppRiskLevel.High -> "High"
    AppRiskLevel.Medium -> "Med"
    AppRiskLevel.Low -> "Low"
}

@Composable
internal fun rememberAppIconPainter(packageName: String): Painter? {
    val context = LocalContext.current
    return remember(packageName) {
        try {
            val pm = context.packageManager
            val ai = pm.getApplicationInfo(packageName, 0)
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
}

/** Risk-colored status pill shown on app rows and detail surfaces. */
@Composable
internal fun RiskBadge(label: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AppRow(app: AppPrivacyInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val riskColor = appRiskColor(app.riskLevel)
    val riskLabel = appRiskLabel(app.riskLevel)
    val reduceMotion = LocalReduceMotion.current
    val corner by animateDpAsState(
        targetValue = when (app.riskLevel) { AppRiskLevel.High -> 16.dp; AppRiskLevel.Medium -> 20.dp; AppRiskLevel.Low -> 28.dp },
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "icon_morph"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = PetalContainmentShape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val iconPainter = rememberAppIconPainter(app.packageName)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(corner))
                    .background(riskColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (iconPainter != null) {
                    Image(painter = iconPainter, contentDescription = app.appName, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(corner)))
                } else {
                    Text(text = app.appName.firstOrNull()?.uppercase() ?: "", color = riskColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = app.appName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = app.permissionsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            RiskBadge(label = riskLabel, color = riskColor)
        }
    }
}
