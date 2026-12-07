package dev.robin.privacify.presentation.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.expressive.PetalPage
import dev.robin.privacify.ui.expressive.PetalActionRow
import dev.robin.privacify.ui.expressive.PetalCard
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalGroupRow
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSearchField
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.expressive.PetalToggleRow
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.infoColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor

@Composable
fun HomeScreen(
	onNavigateToApps: () -> Unit = {},
	onNavigateToHighRisk: () -> Unit = {},
	onNavigateToMediumRisk: () -> Unit = {},
	onNavigateToPermissions: () -> Unit = {},
	onNavigateToSensorHistory: () -> Unit = {},
	onNavigateToLockdown: () -> Unit = {},
	onNavigateToAppsSearch: (String) -> Unit = {}
) {
	val context = LocalContext.current
	val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(context))
	val state by viewModel.state.collectAsState()
	val weeklyHits by viewModel.weeklyHits.collectAsState()

	var searchQuery by rememberSaveable { mutableStateOf("") }

	val openRisk = {
		when {
			state.highRiskCount > 0 -> onNavigateToHighRisk()
			state.mediumRiskCount > 0 -> onNavigateToMediumRisk()
			else -> onNavigateToHighRisk()
		}
	}

	PetalPage {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
		) {
			PetalHeader(
				title = "Privacy",
				subtitle = state.statusSubtitle,
				search = {
					PetalSearchField(
						value = searchQuery,
						onValueChange = { searchQuery = it },
						placeholder = "Search apps or permissions",
						onSubmit = { onNavigateToAppsSearch(searchQuery) },
					)
				},
			)

			PrivacyOverviewCard(
				score = state.privacyScore,
				highRiskCount = state.highRiskCount,
				mediumRiskCount = state.mediumRiskCount,
				micToday = state.micToday,
				cameraToday = state.cameraToday,
				locationToday = state.locationToday,
				onClick = openRisk,
				onSensorClick = onNavigateToSensorHistory,
			)

			PrivacifyAutoGuardCard(
				enabled = state.automationEnabled,
				onToggle = { viewModel.onAutoGuardToggled(it) },
			)

			PetalSection(title = "Protection") {
				ProtectionSection(
					hasAccess = state.isRooted,
					lockdownActive = state.lockdownEnabled,
					shellType = state.shellType,
					micActive = state.micDisabled,
					cameraActive = state.cameraDisabled,
					locationActive = state.locationDisabled,
					onMicToggle = { viewModel.onQuickActionToggled(QuickAction.MicKill) },
					onCameraToggle = { viewModel.onQuickActionToggled(QuickAction.CameraKill) },
					onLocationToggle = { viewModel.onQuickActionToggled(QuickAction.LocationKill) },
					onNavigateToLockdown = onNavigateToLockdown,
				)
			}

			PetalSection(title = "Overview") {
				QuickStatsCard(
					totalApps = state.totalApps,
					totalPermissions = state.totalPermissions,
					highRiskCount = state.highRiskCount,
					onAppsClick = onNavigateToApps,
					onPermissionsClick = onNavigateToPermissions,
					onAtRiskClick = onNavigateToHighRisk,
				)
			}

			PetalSection(title = "Activity") {
				WeeklyChartCard(
					hits = weeklyHits,
					onClick = onNavigateToSensorHistory,
				)
			}

			Row(
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 4.dp, bottom = 8.dp),
				horizontalArrangement = Arrangement.End,
				verticalAlignment = Alignment.CenterVertically,
			) {
				if (state.isScanning) {
					CircularProgressIndicator(
						modifier = Modifier.size(18.dp),
						strokeWidth = 2.dp,
						color = MaterialTheme.colorScheme.primary,
					)
					Spacer(modifier = Modifier.width(12.dp))
				}
				dev.robin.privacify.ui.expressive.PetalButton(
					text = "Scan now",
					onClick = { viewModel.onScanNowClicked() },
				)
			}
		}
	}
}

/**
 * Compact status card: the score lives in a small ring on the left, the verdict
 * and the live sensor counters on the right. It replaces the previous oversized
 * hero so the first screen still fits useful content.
 */
@Composable
private fun PrivacyOverviewCard(
	score: Int,
	highRiskCount: Int,
	mediumRiskCount: Int,
	micToday: Int,
	cameraToday: Int,
	locationToday: Int,
	onClick: () -> Unit,
	onSensorClick: () -> Unit,
) {
	val statusText = when {
		highRiskCount > 0 -> "At risk"
		mediumRiskCount > 0 -> "Needs review"
		else -> "Protected"
	}
	val statusColor = when {
		highRiskCount > 0 -> MaterialTheme.colorScheme.riskHighColor
		mediumRiskCount > 0 -> MaterialTheme.colorScheme.riskMediumColor
		else -> MaterialTheme.colorScheme.riskLowColor
	}
	val subtitle = when {
		highRiskCount > 0 -> "${appCount(highRiskCount)} with elevated risk permissions"
		mediumRiskCount > 0 -> "${appCount(mediumRiskCount)} with moderate risk permissions"
		else -> "No risky permission grants found"
	}

	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.clickable(role = Role.Button, onClick = onClick),
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
	) {
		Column(modifier = Modifier.padding(18.dp)) {
			Row(verticalAlignment = Alignment.CenterVertically) {
				ScoreRing(
					score = score,
					size = 86.dp,
					contentColor = statusColor,
				)
				Spacer(modifier = Modifier.width(18.dp))
				Column(modifier = Modifier.weight(1f)) {
					Row(verticalAlignment = Alignment.CenterVertically) {
						Box(
							modifier = Modifier
								.size(8.dp)
								.background(statusColor, CircleShape),
						)
						Spacer(modifier = Modifier.width(8.dp))
						Text(
							text = statusText,
							style = MaterialTheme.typography.titleMedium,
							color = MaterialTheme.colorScheme.onSurface,
						)
					}
					Spacer(modifier = Modifier.height(4.dp))
					Text(
						text = subtitle,
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
					Spacer(modifier = Modifier.height(14.dp))
					Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						SensorCountPill(
							label = "Mic",
							value = micToday,
							dotColor = MaterialTheme.colorScheme.micColor,
							onClick = onSensorClick,
						)
						SensorCountPill(
							label = "Camera",
							value = cameraToday,
							dotColor = MaterialTheme.colorScheme.cameraColor,
							onClick = onSensorClick,
						)
						SensorCountPill(
							label = "Location",
							value = locationToday,
							dotColor = MaterialTheme.colorScheme.locationColor,
							onClick = onSensorClick,
						)
					}
				}
			}

			Spacer(modifier = Modifier.height(14.dp))

			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					text = "Review permissions",
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onSurface,
				)
				Spacer(modifier = Modifier.weight(1f))
				Icon(
					imageVector = Icons.Filled.ChevronRight,
					contentDescription = null,
					tint = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.size(20.dp),
				)
			}
		}
	}
}

@Composable
private fun SensorCountPill(
	label: String,
	value: Int,
	dotColor: Color,
	onClick: () -> Unit,
) {
	Surface(
		modifier = Modifier.clickable(onClick = onClick),
		shape = RoundedCornerShape(percent = 50),
		color = MaterialTheme.colorScheme.surfaceContainerHighest,
	) {
		Row(
			modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(modifier = Modifier.size(6.dp).background(dotColor, CircleShape))
			Spacer(modifier = Modifier.width(6.dp))
			Text(
				text = label,
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Spacer(modifier = Modifier.width(4.dp))
			Text(
				text = value.toString(),
				style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
				color = MaterialTheme.colorScheme.onSurface,
			)
		}
	}
}

/** Small circular score gauge; deliberately static to keep the page calm. */
@Composable
private fun ScoreRing(
	score: Int,
	size: Dp,
	contentColor: Color,
) {
	val clamped = score.coerceIn(0, 100)
	Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
		Canvas(modifier = Modifier.fillMaxSize()) {
			val strokeWidth = 7.dp.toPx()
			val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
			val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
			drawArc(
				color = contentColor.copy(alpha = 0.18f),
				startAngle = -90f,
				sweepAngle = 360f,
				useCenter = false,
				topLeft = topLeft,
				size = arcSize,
				style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
			)
			drawArc(
				color = contentColor,
				startAngle = -90f,
				sweepAngle = 360f * clamped / 100f,
				useCenter = false,
				topLeft = topLeft,
				size = arcSize,
				style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
			)
		}
		Column(horizontalAlignment = Alignment.CenterHorizontally) {
			Text(
				text = clamped.toString(),
				style = MaterialTheme.typography.headlineMedium,
				color = contentColor,
			)
			Text(
				text = "score",
				style = MaterialTheme.typography.labelSmall,
				color = contentColor.copy(alpha = 0.65f),
			)
		}
	}
}

@Composable
private fun WeeklyChartCard(
	hits: List<Int>,
	onClick: () -> Unit,
) {
	val hasActivity = hits.any { it > 0 }
	PetalCard(modifier = Modifier.clickable(onClick = onClick)) {
		Column(modifier = Modifier.padding(16.dp)) {
			Text(
				text = "Sensor access, last 7 days",
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			if (hasActivity) {
				Spacer(modifier = Modifier.height(12.dp))
				WeeklyBarChartInt(values = hits)
			} else {
				Spacer(modifier = Modifier.height(6.dp))
				Text(
					text = "No sensor access recorded this week",
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}

private fun appCount(count: Int): String = if (count == 1) "1 app" else "$count apps"

@Composable
private fun ProtectionSection(
	hasAccess: Boolean,
	lockdownActive: Boolean,
	shellType: String,
	micActive: Boolean,
	cameraActive: Boolean,
	locationActive: Boolean,
	onMicToggle: () -> Unit,
	onCameraToggle: () -> Unit,
	onLocationToggle: () -> Unit,
	onNavigateToLockdown: () -> Unit,
) {
	val colorScheme = MaterialTheme.colorScheme

	PetalRowGroup {
		PetalGroupRow(
			icon = if (lockdownActive) Icons.Filled.Security else Icons.Outlined.Lock,
			iconTint = colorScheme.onSurface,
			title = "Lockdown mode",
			subtitle = lockdownSubtitle(
				isActive = lockdownActive,
				hasAccess = hasAccess,
				shellType = shellType,
			),
			position = PetalGroupPosition.TOP,
			trailing = {
				Icon(
					imageVector = Icons.Filled.ChevronRight,
					contentDescription = null,
					tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
					modifier = Modifier.size(20.dp),
				)
			},
			onClick = onNavigateToLockdown,
		)
		PetalToggleRow(
			icon = Icons.Outlined.MicOff,
			iconTint = colorScheme.micColor,
			title = "Microphone",
			subtitle = if (micActive) "Blocked for every app" else "Allowed while sensors are in use",
			checked = micActive,
			onCheckedChange = { if (hasAccess) onMicToggle() },
			enabled = hasAccess,
			position = PetalGroupPosition.MIDDLE,
		)
		PetalToggleRow(
			icon = Icons.Outlined.CameraAlt,
			iconTint = colorScheme.cameraColor,
			title = "Camera",
			subtitle = if (cameraActive) "Blocked for every app" else "Allowed while sensors are in use",
			checked = cameraActive,
			onCheckedChange = { if (hasAccess) onCameraToggle() },
			enabled = hasAccess,
			position = PetalGroupPosition.MIDDLE,
		)
		PetalToggleRow(
			icon = Icons.Outlined.LocationOn,
			iconTint = colorScheme.locationColor,
			title = "Location",
			subtitle = if (locationActive) "Blocked for every app" else "Allowed while sensors are in use",
			checked = locationActive,
			onCheckedChange = { if (hasAccess) onLocationToggle() },
			enabled = hasAccess,
			position = PetalGroupPosition.BOTTOM,
		)
	}
}

private fun lockdownSubtitle(isActive: Boolean, hasAccess: Boolean, shellType: String): String {
	val base = when {
		isActive -> "All sensors blocked · DND enabled"
		hasAccess -> "Instantly block all sensors"
		else -> "Requires ${if (shellType == "shizuku") "Shizuku" else "root"} access"
	}
	return if (hasAccess && !isActive) "$base · ${shellType.uppercase()}" else base
}

@Composable
private fun QuickStatsCard(
	totalApps: Int,
	totalPermissions: Int,
	highRiskCount: Int,
	onAppsClick: () -> Unit,
	onPermissionsClick: () -> Unit,
	onAtRiskClick: () -> Unit,
) {
	val colorScheme = MaterialTheme.colorScheme

	PetalRowGroup {
		PetalActionRow(
			icon = Icons.Outlined.Apps,
			iconTint = colorScheme.primary,
			title = "Installed apps",
			subtitle = "$totalApps apps scanned",
			position = PetalGroupPosition.TOP,
			onClick = onAppsClick,
		)
		PetalActionRow(
			icon = Icons.Outlined.Key,
			iconTint = colorScheme.infoColor,
			title = "Permission grants",
			subtitle = "$totalPermissions active grants",
			position = PetalGroupPosition.MIDDLE,
			onClick = onPermissionsClick,
		)
		PetalActionRow(
			icon = Icons.Outlined.Warning,
			iconTint = if (highRiskCount > 0) colorScheme.riskHighColor else colorScheme.riskLowColor,
			title = "High risk apps",
			subtitle = if (highRiskCount > 0) "$highRiskCount need attention" else "Nothing to review",
			position = PetalGroupPosition.BOTTOM,
			onClick = onAtRiskClick,
		)
	}
}
