package dev.robin.privacify.presentation.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.components.MonthlyHeatmap
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.WavyPrivacyRing
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.expressive.BloomPageBackground
import dev.robin.privacify.ui.expressive.LocalBloomEnabled
import dev.robin.privacify.ui.expressive.PetalActionRow
import dev.robin.privacify.ui.expressive.PetalBadgeShape
import dev.robin.privacify.ui.expressive.PetalButton
import dev.robin.privacify.ui.expressive.PetalChip
import dev.robin.privacify.ui.expressive.PetalContainmentShape
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalGroupRow
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.expressive.PetalStatusHeroCard
import dev.robin.privacify.ui.expressive.PetalToggleRow
import dev.robin.privacify.ui.theme.MdSpacing
import dev.robin.privacify.ui.theme.cameraColor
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
	onNavigateToAppsSearch: (String) -> Unit = {}
) {
	val context = LocalContext.current
	val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(context))
	val state by viewModel.state.collectAsState()
	val weeklyHits by viewModel.weeklyHits.collectAsState()
	val monthlyScores by viewModel.monthlyScores.collectAsState()

	val bloomEnabled = LocalBloomEnabled.current
	var searchQuery by rememberSaveable { mutableStateOf("") }

	BloomPageBackground(enabled = bloomEnabled) {
		Scaffold(
			modifier = Modifier.fillMaxSize(),
			containerColor = Color.Transparent,
			topBar = {
				PetalHeader(
					title = "Privacy",
					subtitle = state.statusSubtitle,
					search = {
						OutlinedTextField(
							value = searchQuery,
							onValueChange = { searchQuery = it },
							modifier = Modifier.fillMaxWidth(),
							singleLine = true,
							shape = MaterialTheme.shapes.large,
							placeholder = { Text(text = "Search apps or permissions") },
							leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
							trailingIcon = {
								IconButton(onClick = { onNavigateToAppsSearch(searchQuery) }) {
									Icon(imageVector = Icons.Filled.Search, contentDescription = "Search apps")
								}
							},
							keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
							keyboardActions = KeyboardActions(onSearch = { onNavigateToAppsSearch(searchQuery) })
						)
					}
				)
			}
		) { innerPadding ->
			Column(
				modifier = Modifier
					.fillMaxSize()
					.padding(innerPadding)
					.verticalScroll(rememberScrollState()),
				verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing)
			) {
				PrivacyScoreCard(
					score = state.privacyScore,
					highRiskCount = state.highRiskCount,
					mediumRiskCount = state.mediumRiskCount,
					micToday = state.micToday,
					cameraToday = state.cameraToday,
					locationToday = state.locationToday,
					onClick = {
						when {
							state.highRiskCount > 0 -> onNavigateToHighRisk()
							state.mediumRiskCount > 0 -> onNavigateToMediumRisk()
							else -> onNavigateToHighRisk()
						}
					},
					onSensorClick = onNavigateToSensorHistory
				)

				PrivacifyAutoGuardCard(
					enabled = state.automationEnabled,
					onToggle = { viewModel.onAutoGuardToggled(it) }
				)

				PetalSection(title = "Protection") {
					ProtectionSection(
						hasAccess = state.isRooted,
						lockdownActive = state.lockdownEnabled,
						shellType = state.shellType,
						micActive = state.micDisabled,
						cameraActive = state.cameraDisabled,
						locationActive = state.locationDisabled,
						onLockdownToggle = { viewModel.onQuickActionToggled(QuickAction.Lockdown) },
						onMicToggle = { viewModel.onQuickActionToggled(QuickAction.MicKill) },
						onCameraToggle = { viewModel.onQuickActionToggled(QuickAction.CameraKill) },
						onLocationToggle = { viewModel.onQuickActionToggled(QuickAction.LocationKill) }
					)
				}

				PetalSection(title = "Overview") {
					QuickStatsCard(
						totalApps = state.totalApps,
						totalPermissions = state.totalPermissions,
						highRiskCount = state.highRiskCount,
						onAppsClick = onNavigateToApps,
						onPermissionsClick = onNavigateToPermissions,
						onAtRiskClick = onNavigateToHighRisk
					)
				}

				PetalSection(title = "Weekly Activity") {
					WeeklyChartCard(
						hits = weeklyHits,
						onClick = onNavigateToSensorHistory
					)
				}

				PetalSection(title = "Monthly Overview") {
					MonthlyHeatmapCard(
						scores = monthlyScores,
						onDayClick = { onNavigateToSensorHistory() }
					)
				}

				Row(
					modifier = Modifier
						.fillMaxWidth()
						.padding(vertical = MdSpacing.xs),
					horizontalArrangement = Arrangement.End,
					verticalAlignment = Alignment.CenterVertically
				) {
					if (state.isScanning) {
						CircularProgressIndicator(
							modifier = Modifier.size(20.dp),
							strokeWidth = 2.dp,
							color = MaterialTheme.colorScheme.primary
						)
						Spacer(modifier = Modifier.width(12.dp))
					}
					PetalButton(text = "Scan Now", onClick = { viewModel.onScanNowClicked() })
				}
			}
		}
	}
}

@Composable
private fun PrivacyScoreCard(
	score: Int,
	highRiskCount: Int,
	mediumRiskCount: Int,
	micToday: Int,
	cameraToday: Int,
	locationToday: Int,
	onClick: () -> Unit,
	onSensorClick: () -> Unit
) {
	val statusText = when {
		highRiskCount > 0 -> "At Risk"
		mediumRiskCount > 0 -> "Moderate"
		else -> "Secure"
	}
	val statusColor = when {
		highRiskCount > 0 -> MaterialTheme.colorScheme.riskHighColor
		mediumRiskCount > 0 -> MaterialTheme.colorScheme.riskMediumColor
		else -> MaterialTheme.colorScheme.riskLowColor
	}
	val subtitle = when {
		highRiskCount > 0 -> "$highRiskCount app(s) have elevated risk permissions"
		mediumRiskCount > 0 -> "$mediumRiskCount app(s) have moderate risk permissions"
		else -> "No risky permissions found"
	}

	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(12.dp)
	) {
		// Score ring (keeps WavyPrivacyRing + OdometerText), clickable.
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.clip(PetalContainmentShape)
				.clickable { onClick() },
			contentAlignment = Alignment.Center
		) {
			WavyPrivacyRing(score = score)
		}

		// Expressive containment hero for the current status, clickable.
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.clip(PetalContainmentShape)
				.clickable { onClick() }
		) {
			PetalStatusHeroCard(
				title = statusText,
				subtitle = subtitle,
				accent = statusColor,
				actionLabel = null,
				onAction = null,
				decorativeShape = PetalBadgeShape.FLOWER
			)
		}

		// Sensor stat tiles rendered as expressive chips.
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(10.dp)
		) {
			PetalChip(
				label = "Mic · $micToday",
				selected = micToday > 0,
				onClick = onSensorClick,
				modifier = Modifier.weight(1f)
			)
			PetalChip(
				label = "Camera · $cameraToday",
				selected = cameraToday > 0,
				onClick = onSensorClick,
				modifier = Modifier.weight(1f)
			)
			PetalChip(
				label = "Location · $locationToday",
				selected = locationToday > 0,
				onClick = onSensorClick,
				modifier = Modifier.weight(1f)
			)
		}
	}
}

@Composable
private fun WeeklyChartCard(
	hits: List<Int>,
	onClick: () -> Unit
) {
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(16.dp))
			.clickable { onClick() },
		shape = RoundedCornerShape(16.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		tonalElevation = 0.dp
	) {
		Box(modifier = Modifier.padding(14.dp)) {
			WeeklyBarChartInt(values = hits)
		}
	}
}

@Composable
private fun MonthlyHeatmapCard(
	scores: List<Int>,
	onDayClick: (Int) -> Unit
) {
	Surface(
		modifier = Modifier.fillMaxWidth(),
		shape = RoundedCornerShape(16.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		tonalElevation = 0.dp
	) {
		Box(modifier = Modifier.padding(14.dp)) {
			MonthlyHeatmap(scores = scores, onDayClick = onDayClick, modifier = Modifier.fillMaxWidth().height(180.dp))
		}
	}
}

@Composable
private fun ProtectionSection(
	hasAccess: Boolean,
	lockdownActive: Boolean,
	shellType: String,
	micActive: Boolean,
	cameraActive: Boolean,
	locationActive: Boolean,
	onLockdownToggle: () -> Unit,
	onMicToggle: () -> Unit,
	onCameraToggle: () -> Unit,
	onLocationToggle: () -> Unit
) {
	PetalRowGroup {
		PetalGroupRow(
			icon = if (lockdownActive) Icons.Filled.Security else Icons.Outlined.Lock,
			iconTint = null,
			title = "Lockdown Mode",
			subtitle = lockdownSubtitle(
				isActive = lockdownActive,
				hasAccess = hasAccess,
				shellType = shellType
			),
			position = PetalGroupPosition.TOP,
			trailing = {
				Icon(
					imageVector = Icons.Filled.ChevronRight,
					contentDescription = null,
					tint = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.size(20.dp)
				)
			},
			onClick = { if (hasAccess) onLockdownToggle() },
			enabled = hasAccess
		)
		PetalToggleRow(
			icon = Icons.Outlined.MicOff,
			iconTint = MaterialTheme.colorScheme.micColor,
			title = "Mic",
			subtitle = if (micActive) "Blocked" else "Monitoring",
			checked = micActive,
			onCheckedChange = { if (hasAccess) onMicToggle() },
			enabled = hasAccess,
			position = PetalGroupPosition.MIDDLE
		)
		PetalToggleRow(
			icon = Icons.Outlined.CameraAlt,
			iconTint = MaterialTheme.colorScheme.cameraColor,
			title = "Camera",
			subtitle = if (cameraActive) "Blocked" else "Monitoring",
			checked = cameraActive,
			onCheckedChange = { if (hasAccess) onCameraToggle() },
			enabled = hasAccess,
			position = PetalGroupPosition.MIDDLE
		)
		PetalToggleRow(
			icon = Icons.Outlined.LocationOn,
			iconTint = MaterialTheme.colorScheme.locationColor,
			title = "Location",
			subtitle = if (locationActive) "Blocked" else "Monitoring",
			checked = locationActive,
			onCheckedChange = { if (hasAccess) onLocationToggle() },
			enabled = hasAccess,
			position = PetalGroupPosition.BOTTOM
		)
	}
}

private fun lockdownSubtitle(isActive: Boolean, hasAccess: Boolean, shellType: String): String {
	val base = when {
		isActive -> "All sensors blocked · DND enabled"
		hasAccess -> "Instantly block all sensors"
		else -> "Requires ${if (shellType == "shizuku") "Shizuku" else "Root"} access"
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
	onAtRiskClick: () -> Unit
) {
	PetalRowGroup {
		PetalActionRow(
			icon = Icons.Outlined.Shield,
			iconTint = null,
			title = "Apps",
			subtitle = totalApps.toString(),
			position = PetalGroupPosition.TOP,
			onClick = onAppsClick
		)
		PetalActionRow(
			icon = Icons.Outlined.Shield,
			iconTint = null,
			title = "Permissions",
			subtitle = totalPermissions.toString(),
			position = PetalGroupPosition.MIDDLE,
			onClick = onPermissionsClick
		)
		PetalActionRow(
			icon = Icons.Outlined.Warning,
			iconTint = if (highRiskCount > 0) MaterialTheme.colorScheme.riskHighColor else MaterialTheme.colorScheme.riskLowColor,
			title = "At Risk",
			subtitle = highRiskCount.toString(),
			position = PetalGroupPosition.BOTTOM,
			onClick = onAtRiskClick
		)
	}
}
