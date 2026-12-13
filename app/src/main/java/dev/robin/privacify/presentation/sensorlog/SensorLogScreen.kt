package dev.robin.privacify.presentation.sensorlog

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.data.sensorlog.SensorEvent
import dev.robin.privacify.ui.components.rememberAppIcon
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveChip
import dev.robin.privacify.ui.expressive.ExpressiveDialog
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveIconTile
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.successColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedTitleLarge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SensorLogScreen() {
    val isPro = ProFeature.isAutoGuardAvailable()

    if (!isPro) {
        ExpressivePage {
            Column(modifier = Modifier.fillMaxSize()) {
                ExpressiveHeader(title = "Sensor history", subtitle = null)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ExpressiveIconTile(
                                icon = Icons.Outlined.Lock,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 56.dp,
                            )
                            Spacer(modifier = Modifier.size(16.dp))
                            Text(
                                text = "Sensor history is a Pro feature",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = "Upgrade to see when microphone, camera and location were used.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val viewModel: SensorLogViewModel = viewModel(factory = SensorLogViewModel.factory(context))
    val events by viewModel.events.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") }

    ExpressivePage {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(showClear = events.isNotEmpty(), onClear = { viewModel.clearEvents() })

            if (events.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ExpressiveCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ExpressiveIconTile(
                                icon = Icons.Outlined.History,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 56.dp,
                            )
                            Spacer(modifier = Modifier.size(16.dp))
                            Text(
                                text = "No sensor usage recorded yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = "Entries appear here after Auto Guard detects activity.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("All", "Mic", "Camera", "Location").forEach { f ->
                        ExpressiveChip(label = f, selected = selectedFilter == f, onClick = { selectedFilter = f })
                    }
                }

                val sessions = remember(events, selectedFilter) {
                    pairIntoSessions(events).filter { s -> selectedFilter == "All" || sensorLabel(s.type) == selectedFilter }
                }
                val grouped = remember(sessions) { groupSessionsByDate(sessions) }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    grouped.forEach { (dateLabel, dateSessions) ->
                        item(key = "date_$dateLabel") {
                            ExpressiveSection(title = dateLabel) {
                                ExpressiveRowGroup {
                                    dateSessions.forEach { session ->
                                        SessionRow(session = session)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(showClear: Boolean, onClear: () -> Unit) {
    var showConfirm by remember { mutableStateOf(false) }
    ExpressiveHeader(
        title = "Sensor history",
        subtitle = null,
        actions = {
            if (showClear) {
                IconButton(onClick = { showConfirm = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear history",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
    if (showConfirm) {
        ClearConfirmDialog(onConfirm = { onClear(); showConfirm = false }, onDismiss = { showConfirm = false })
    }
}

@Composable
private fun ClearConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ExpressiveDialog(onDismiss = onDismiss) {
        Text(
            text = "Clear history?",
            style = MaterialTheme.typography.emphasizedTitleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "This permanently deletes all sensor usage logs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                Text(text = "Clear", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

data class SensorSession(val type: String, val appPackage: String?, val startTime: Long, val stopTime: Long?, val startEvent: SensorEvent, val stopEvent: SensorEvent?)

/**
 * One sensor session inside a date group. The launcher icon carries the app, the
 * tinted tile carries the sensor, and the times read left to right.
 */
@Composable
private fun SessionRow(session: SensorSession) {
    val sensorIcon = sensorIcon(session.type)
    val sensorColor = sensorColor(session.type)
    val sensorLabel = sensorLabel(session.type)
    val appIcon = rememberAppIcon(session.appPackage)
    val stopped = session.stopTime != null

    ExpressiveGroupRow(
        title = appIcon.name ?: sensorLabel,
        leading = {
            if (appIcon.painter != null) {
                Image(
                    painter = appIcon.painter,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(PrivateShapeValues.iconTile)),
                )
            } else {
                ExpressiveIconTile(icon = sensorIcon, tint = sensorColor, size = 40.dp)
            }
        },
        subtitleContent = {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = sensorColor)) { append(sensorLabel) }
                    append(" · ")
                    append(timeFormat.format(Date(session.startTime)))
                    if (stopped) {
                        append(" – ")
                        append(timeFormat.format(Date(session.stopTime!!)))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        },
        trailing = {
            Text(
                text = if (stopped) formatDuration(session.startTime, session.stopTime) else "Active",
                style = MaterialTheme.typography.labelMedium,
                color = if (stopped) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.successColor
                },
            )
        },
    )
}

private fun formatDuration(start: Long, stop: Long?): String {
    if (stop == null) return "Running"
    val diffMs = stop - start
    val seconds = diffMs / 1000
    if (seconds < 60) return "${seconds}s"
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    if (minutes < 60) return "${minutes}m ${remainingSeconds}s"
    val hours = minutes / 60
    val remMin = minutes % 60
    return "${hours}h ${remMin}m"
}

fun pairIntoSessions(events: List<SensorEvent>): List<SensorSession> {
    val chrono = events.reversed()
    val sessions = mutableListOf<SensorSession>()
    val pending = mutableMapOf<String, SensorEvent>()
    for (event in chrono) {
        val key = "${event.type}|${event.appPackage ?: "unknown"}"
        if (event.isStart) pending[key] = event else {
            val started = pending.remove(key)
            if (started != null) sessions.add(SensorSession(type = event.type, appPackage = event.appPackage, startTime = started.timestamp, stopTime = event.timestamp, startEvent = started, stopEvent = event))
        }
    }
    for ((_, started) in pending) sessions.add(SensorSession(type = started.type, appPackage = started.appPackage, startTime = started.timestamp, stopTime = null, startEvent = started, stopEvent = null))
    return sessions.sortedByDescending { it.startTime }
}

private fun sensorIcon(type: String): ImageVector = when (type) {
    SensorEvent.TYPE_MIC -> Icons.Outlined.MicOff
    SensorEvent.TYPE_CAMERA -> Icons.Outlined.CameraAlt
    SensorEvent.TYPE_LOCATION -> Icons.Outlined.LocationOn
    else -> Icons.Outlined.History
}

@Composable
private fun sensorColor(type: String): Color = when (type) {
    SensorEvent.TYPE_MIC -> MaterialTheme.colorScheme.micColor
    SensorEvent.TYPE_CAMERA -> MaterialTheme.colorScheme.cameraColor
    SensorEvent.TYPE_LOCATION -> MaterialTheme.colorScheme.locationColor
    else -> MaterialTheme.colorScheme.primary
}

private fun sensorLabel(type: String): String = when (type) {
    SensorEvent.TYPE_MIC -> "Mic"
    SensorEvent.TYPE_CAMERA -> "Camera"
    SensorEvent.TYPE_LOCATION -> "Location"
    else -> type
}

private data class DateGroup(val label: String, val sessions: List<SensorSession>)

private fun groupSessionsByDate(sessions: List<SensorSession>): List<DateGroup> {
    if (sessions.isEmpty()) return emptyList()
    val todayStart = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val yesterdayStart = todayStart - 86_400_000L
    val groups = mutableListOf<DateGroup>()
    var currentLabel: String? = null
    var currentSessions = mutableListOf<SensorSession>()
    for (session in sessions) {
        val label = when {
            session.startTime >= todayStart -> "Today"
            session.startTime >= yesterdayStart -> "Yesterday"
            else -> dateGroupFormat.format(Date(session.startTime))
        }
        if (currentLabel != label) {
            if (currentLabel != null) groups.add(DateGroup(currentLabel, currentSessions.toList()))
            currentLabel = label; currentSessions = mutableListOf()
        }
        currentSessions.add(session)
    }
    if (currentLabel != null) groups.add(DateGroup(currentLabel, currentSessions.toList()))
    return groups
}

private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
private val dateGroupFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
