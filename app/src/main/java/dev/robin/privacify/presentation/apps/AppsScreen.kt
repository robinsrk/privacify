package dev.robin.privacify.presentation.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.ui.expressive.PetalPage
import dev.robin.privacify.ui.expressive.PetalChip
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSearchField
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor
import dev.robin.privacify.ui.theme.tileContainer

@OptIn(ExperimentalLayoutApi::class)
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

    val groups = remember(state.filteredApps) { state.filteredApps.chunked(8) }

    // Installers and uninstall dialogs return before the package state settles, so
    // a broadcast can be missed; rescanning on resume recovers the list.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    PetalPage {
        Column(modifier = Modifier.fillMaxSize()) {
            PetalHeader(
                title = "Apps",
                subtitle = "${state.apps.size} apps scanned",
                search = {
                    PetalSearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Search apps or permissions",
                        onSubmit = {},
                    )
                },
            )

            Spacer(modifier = Modifier.heightIn(min = 16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PetalChip(label = "All", selected = state.filter == RiskFilter.All, onClick = { viewModel.onFilterChanged(RiskFilter.All) })
                PetalChip(label = "High", selected = state.filter == RiskFilter.High, onClick = { viewModel.onFilterChanged(RiskFilter.High) })
                PetalChip(label = "Medium", selected = state.filter == RiskFilter.Medium, onClick = { viewModel.onFilterChanged(RiskFilter.Medium) })
                PetalChip(label = "Safe", selected = state.filter == RiskFilter.Low, onClick = { viewModel.onFilterChanged(RiskFilter.Low) })
            }

            Spacer(modifier = Modifier.heightIn(min = 16.dp))

            if (groups.isEmpty()) {
                EmptyAppsState(
                    title = "No matching apps",
                    body = "Try a different name, package or permission.",
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(items = groups) { group ->
                        PetalRowGroup {
                            group.forEach { app ->
                                AppRow(app = app, onClick = { selectedApp = app })
                            }
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null })
    }
}

@Composable
internal fun EmptyAppsState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
    AppRiskLevel.Medium -> "Medium"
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

/** Quiet risk marker used on app rows and detail surfaces. */
@Composable
internal fun RiskBadge(label: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, color = color, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * One app inside a [PetalRowGroup]: real launcher icon, name, permission summary
 * and a risk marker. The row draws no silhouette of its own; the group does.
 */
@Composable
internal fun AppRow(app: AppPrivacyInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val riskColor = appRiskColor(app.riskLevel)
    val riskLabel = appRiskLabel(app.riskLevel)
    val iconPainter = rememberAppIconPainter(app.packageName)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RectangleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconPainter != null) {
                Image(
                    painter = iconPainter,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(riskColor.tileContainer()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = app.appName.firstOrNull()?.uppercase() ?: "",
                        color = riskColor,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.size(1.dp))
                Text(
                    text = app.permissionsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))
            RiskBadge(label = riskLabel, color = riskColor)
        }
    }
}
