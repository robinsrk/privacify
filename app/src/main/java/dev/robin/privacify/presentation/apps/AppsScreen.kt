package dev.robin.privacify.presentation.apps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.MainActivity
import dev.robin.privacify.data.apps.BatchAction
import dev.robin.privacify.data.apps.BatchState
import dev.robin.privacify.data.apps.batchSummary
import dev.robin.privacify.domain.apps.AppControlPolicy
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.domain.apps.freezePlan
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveBadgeShape
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveEmptyState
import dev.robin.privacify.ui.expressive.ExpressiveChip
import dev.robin.privacify.ui.expressive.ExpressiveDialog
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveOutlinedButton
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSearchField
import dev.robin.privacify.ui.expressive.ExpressiveTonalButton
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor
import dev.robin.privacify.ui.theme.tileContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedTitleLarge

/** MIME types the system picker accepts for an APK, including renamed binaries. */
private val APK_MIME_TYPES = arrayOf(
    "application/vnd.android.package-archive",
    "application/octet-stream",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsScreen(initialQuery: String? = null) {
    val context = LocalContext.current
    val viewModel: AppsViewModel = viewModel(factory = AppsViewModel.factory(context))
    val state by viewModel.state.collectAsState()
    val capabilities by viewModel.capabilities.collectAsState()
    val batchState by viewModel.batchState.collectAsState()
    val pendingReason by viewModel.pendingBatchReason.collectAsState()
    val installChoice by viewModel.installChoice.collectAsState()
    val installResult by viewModel.installResult.collectAsState()
    val batchConfirm by viewModel.batchConfirm.collectAsState()
    var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }

    // Search text is remembered across recreation; an incoming [initialQuery]
    // (e.g. Home search prefill) re-seeds it and resets on key change.
    var query by rememberSaveable(initialQuery) { mutableStateOf(initialQuery.orEmpty()) }
    LaunchedEffect(query) { viewModel.onQueryChanged(query) }

    // Rows are grouped under their initial: a segmented gap only means
    // something when it separates real sections, so a fixed chunk of eight
    // would break the list in arbitrary places.
    val groups = remember(state.filteredApps) {
        state.filteredApps.groupBy { app ->
            app.appName.trim().firstOrNull()?.uppercaseChar()
                ?.takeIf { it.isLetter() }
                ?.toString() ?: "#"
        }
    }

    // Installers and uninstall dialogs return before the package state settles, so
    // a broadcast can be missed; rescanning on resume recovers the list.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val pickApk = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::onApkPicked)
    }

    BackHandler(enabled = state.selectionMode) { viewModel.exitSelection() }

    LaunchedEffect(installResult) {
        installResult?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearInstallResult()
        }
    }

    ExpressivePage {
        Column(modifier = Modifier.fillMaxSize()) {
            ExpressiveHeader(
                title = "Apps",
                subtitle = when {
                    state.selectionMode -> "${state.selected.size} selected · Tap apps to toggle"
                    query.isNotBlank() || state.filter != RiskFilter.All ->
                        "${state.filteredApps.size} of ${state.apps.size} apps"
                    else -> "${state.apps.size} apps · Hold to select"
                },
                actions = {
                    if (state.selectionMode) {
                        IconButton(onClick = { viewModel.exitSelection() }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Exit selection",
                            )
                        }
                    } else {
                        ExpressiveTonalButton(
                            text = "Install APK",
                            leadingIcon = Icons.Outlined.InstallMobile,
                            onClick = { pickApk.launch(APK_MIME_TYPES) },
                        )
                    }
                },
                search = {
                    ExpressiveSearchField(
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
                ExpressiveChip(
                    label = "All ${state.countFor(RiskFilter.All)}",
                    selected = state.filter == RiskFilter.All,
                    leadingIcon = if (state.filter == RiskFilter.All) Icons.Filled.Check else null,
                    onClick = { viewModel.onFilterChanged(RiskFilter.All) },
                )
                ExpressiveChip(
                    label = "High ${state.countFor(RiskFilter.High)}",
                    selected = state.filter == RiskFilter.High,
                    leadingIcon = if (state.filter == RiskFilter.High) Icons.Filled.Check else null,
                    onClick = { viewModel.onFilterChanged(RiskFilter.High) },
                )
                ExpressiveChip(
                    label = "Medium ${state.countFor(RiskFilter.Medium)}",
                    selected = state.filter == RiskFilter.Medium,
                    leadingIcon = if (state.filter == RiskFilter.Medium) Icons.Filled.Check else null,
                    onClick = { viewModel.onFilterChanged(RiskFilter.Medium) },
                )
                ExpressiveChip(
                    label = "Low ${state.countFor(RiskFilter.Low)}",
                    selected = state.filter == RiskFilter.Low,
                    leadingIcon = if (state.filter == RiskFilter.Low) Icons.Filled.Check else null,
                    onClick = { viewModel.onFilterChanged(RiskFilter.Low) },
                )
            }

            Spacer(modifier = Modifier.heightIn(min = 16.dp))

            if (groups.isEmpty()) {
                if (state.apps.isEmpty()) {
                    EmptyAppsState(
                        title = "No apps found",
                        body = "No installed apps were returned by the last scan.",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val hasQueryOrFilter = query.isNotBlank() || state.filter != RiskFilter.All
                    EmptyAppsState(
                        title = "No matching apps",
                        body = "Try a different name, permission or filter.",
                        modifier = Modifier.weight(1f),
                        actionLabel = if (hasQueryOrFilter) "Clear search and filters" else null,
                        onAction = if (hasQueryOrFilter) {
                            {
                                query = ""
                                viewModel.onQueryChanged("")
                                viewModel.onFilterChanged(RiskFilter.All)
                            }
                        } else {
                            null
                        },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(items = groups.entries.toList(), key = { it.key }) { (initial, group) ->
                        Column(modifier = Modifier.animateItem()) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                            )
                            ExpressiveRowGroup {
                            group.forEach { app ->
                                // Protected apps cannot join a batch, so their row never
                                // joins one — and says why instead of failing silently,
                                // whether the gesture is a tap while selecting or the
                                // long-press that would otherwise start a selection.
                                val protected = viewModel.isProtected(app.packageName)
                                val blocked = state.selectionMode && protected
                                val explainProtected = {
                                    Toast.makeText(
                                        context,
                                        "Protected apps can't be changed in a batch",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    Unit
                                }
                                val longPress: (() -> Unit)? = when {
                                    state.selectionMode -> null
                                    protected -> explainProtected
                                    else -> ({ viewModel.enterSelection(app.packageName) })
                                }
                                AppRow(
                                    app = app,
                                    onClick = {
                                        when {
                                            blocked -> explainProtected()
                                            state.selectionMode -> viewModel.toggleSelection(app.packageName)
                                            else -> selectedApp = app
                                        }
                                    },
                                    selectionMode = state.selectionMode,
                                    selected = app.packageName in state.selected,
                                    onLongClick = longPress,
                                )
                            }
                            }
                        }
                    }
                }
            }

            if (state.selectionMode) {
                Spacer(modifier = Modifier.heightIn(min = 12.dp))
                BatchActionBar(
                    apps = state.apps,
                    selection = state.selected,
                    batch = batchState,
                    onAction = viewModel::startBatch,
                    onCancel = viewModel::cancelBatch,
                    onClose = { viewModel.exitSelection() },
                )
            }
        }
    }

    selectedApp?.let { app ->
        AppDetailBottomSheet(packageName = app.packageName, onDismiss = { selectedApp = null })
    }

    val pickedApk = installChoice
    // With no backend the system installer is the only route, so the choice would be
    // a lie: hand the APK straight to it, as the design asks.
    val canInstallSilently = AppControlPolicy.isSilentInstallAvailable(capabilities)
    LaunchedEffect(pickedApk, canInstallSilently) {
        if (pickedApk != null && !canInstallSilently) viewModel.install(pickedApk, silent = false)
    }
    // The display name is read from the document provider, so it is resolved off the
    // main thread once the picker hands the URI over.
    var apkName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pickedApk) {
        apkName = pickedApk?.let { uri -> withContext(Dispatchers.IO) { apkDisplayName(context, uri) } }
    }
    if (pickedApk != null && canInstallSilently) {
        ExpressiveDialog(onDismiss = { viewModel.dismissInstallChoice() }) {
            Text(
                text = "Install APK",
                style = MaterialTheme.typography.emphasizedTitleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = apkName?.let { "Install $it on this device." }
                    ?: "Install the APK you picked on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExpressiveButton(
                text = "Install with system installer",
                onClick = { viewModel.install(pickedApk, silent = false) },
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveOutlinedButton(
                text = "Install silently",
                onClick = { viewModel.install(pickedApk, silent = true) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val confirmUninstall = batchConfirm
    if (confirmUninstall != null) {
        ExpressiveDialog(onDismiss = { viewModel.dismissBatchConfirm() }) {
            Text(
                text = "Uninstall ${confirmUninstall.size} apps?",
                style = MaterialTheme.typography.emphasizedTitleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "These apps will be removed from this device:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            confirmUninstall.take(5).forEach { packageName ->
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (confirmUninstall.size > 5) {
                Text(
                    text = "+${confirmUninstall.size - 5} more",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ExpressiveOutlinedButton(text = "Cancel", onClick = { viewModel.dismissBatchConfirm() })
                Spacer(modifier = Modifier.width(8.dp))
                ExpressiveButton(text = "Uninstall", onClick = { viewModel.confirmBatchUninstall() })
            }
        }
    }

    if (batchState.finished) {
        ExpressiveDialog(onDismiss = { viewModel.dismissBatchResult() }) {
            Text(
                text = batchTitle(batchState.action),
                style = MaterialTheme.typography.emphasizedTitleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = batchSummary(batchState),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            batchState.failures.take(5).forEach { failure ->
                Text(
                    text = failure,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (batchState.failures.size > 5) {
                Text(
                    text = "+${batchState.failures.size - 5} more",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ExpressiveButton(text = "Done", onClick = { viewModel.dismissBatchResult() })
            }
        }
    }

    val reason = pendingReason
    if (reason != null) {
        PrivilegeRequestSheet(
            reason = reason,
            capabilities = capabilities,
            onGrantShizuku = { MainActivity.instance?.requestShizukuPermission() },
            onCheckRoot = { viewModel.onBatchPrivilege() },
            onOpenShellSettings = {
                Toast.makeText(
                    context,
                    "Open Settings › Advanced to change the shell backend",
                    Toast.LENGTH_LONG,
                ).show()
            },
            onDismiss = { viewModel.dismissBatchPrivilege() },
        )
    }
}

/** Batch controls shown under the list while apps are selected. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BatchActionBar(
    apps: List<AppPrivacyInfo>,
    selection: Set<String>,
    batch: BatchState,
    onAction: (BatchAction) -> Unit,
    onCancel: () -> Unit,
    onClose: () -> Unit,
) {
    val plan = remember(apps, selection) { freezePlan(apps, selection) }
    val freeze = plan?.freeze ?: true

    ExpressiveCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${selection.size} selected",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Exit selection")
                }
            }

            if (batch.running) {
                val progress = if (batch.total > 0) {
                    batch.completed.toFloat() / batch.total.toFloat()
                } else {
                    0f
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = onCancel) {
                        Text(text = "Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                BatchActionButton(
                    icon = Icons.Outlined.Delete,
                    label = "Uninstall",
                    enabled = !batch.running,
                    onClick = { onAction(BatchAction.UNINSTALL) },
                    modifier = Modifier.weight(1f),
                )
                BatchActionButton(
                    icon = if (freeze) Icons.Outlined.Block else Icons.Outlined.LockOpen,
                    label = if (freeze) "Freeze" else "Unfreeze",
                    enabled = plan != null && !batch.running,
                    onClick = { onAction(BatchAction.FREEZE) },
                    modifier = Modifier.weight(1f),
                )
                BatchActionButton(
                    icon = Icons.Outlined.CleaningServices,
                    label = "Clear cache",
                    enabled = !batch.running,
                    onClick = { onAction(BatchAction.CLEAR_CACHE) },
                    modifier = Modifier.weight(1f),
                )
                BatchActionButton(
                    icon = Icons.Outlined.StopCircle,
                    label = "Force stop",
                    enabled = !batch.running,
                    onClick = { onAction(BatchAction.FORCE_STOP) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BatchActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PrivateShapeValues.iconTile))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

private fun batchTitle(action: BatchAction?): String = when (action) {
    BatchAction.UNINSTALL -> "Uninstall"
    BatchAction.FREEZE -> "Freeze"
    BatchAction.CLEAR_CACHE -> "Clear cache"
    BatchAction.FORCE_STOP -> "Force stop"
    null -> "Batch"
}

private fun apkDisplayName(context: Context, uri: Uri): String? = try {
    context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
} catch (_: Exception) {
    null
}

@Composable
internal fun EmptyAppsState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        ExpressiveEmptyState(
            title = title,
            body = body,
            icon = Icons.Outlined.Search,
            shape = ExpressiveBadgeShape.BURST,
            modifier = Modifier.padding(horizontal = 24.dp),
            action = if (actionLabel != null && onAction != null) {
                {
                    ExpressiveTonalButton(
                        text = actionLabel,
                        onClick = onAction,
                    )
                }
            } else {
                null
            },
        )
    }
}

@Composable
internal fun appRiskColor(riskLevel: AppRiskLevel): Color = when (riskLevel) {
    AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor
    AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor
    AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor
}

internal fun appRiskLabel(riskLevel: AppRiskLevel): String = when (riskLevel) {
    AppRiskLevel.High -> "High risk"
    AppRiskLevel.Medium -> "Medium risk"
    AppRiskLevel.Low -> "Low risk"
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

/** Quiet risk pill used on app rows and detail surfaces. */
@Composable
internal fun RiskBadge(label: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = label,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** Muted pill marking an app that is currently frozen. */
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

/**
 * One app inside a [ExpressiveRowGroup]: real launcher icon, name, permission summary
 * and a risk marker. The row draws no silhouette of its own; the group does.
 *
 * [onLongClick] lets a caller open selection; in selection mode the trailing slot
 * becomes a check mark instead of the risk marker.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppRow(
    app: AppPrivacyInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val riskColor = appRiskColor(app.riskLevel)
    val riskLabel = appRiskLabel(app.riskLevel)
    val iconPainter = rememberAppIconPainter(app.packageName)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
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
                        .clip(RoundedCornerShape(PrivateShapeValues.iconTile)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(PrivateShapeValues.iconTile))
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

            if (selectionMode) {
                Icon(
                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (selected) "Selected" else "Not selected",
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
            } else {
                if (!app.enabled) {
                    FrozenPill()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                RiskBadge(label = riskLabel, color = riskColor)
            }
        }
    }
}
