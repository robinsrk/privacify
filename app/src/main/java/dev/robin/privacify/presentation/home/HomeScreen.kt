package dev.robin.privacify.presentation.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.components.MonthlyHeatmap
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.SensorCard
import dev.robin.privacify.ui.components.WavyPrivacyRing
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.theme.MdSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.lockdownColor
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
	onNavigateToSensorHistory: () -> Unit = {}
) {
	val context = LocalContext.current
	val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(context))
	val state by viewModel.state.collectAsState()
	val weeklyHits by viewModel.weeklyHits.collectAsState()
	val monthlyScores by viewModel.monthlyScores.collectAsState()

	Surface(
		modifier = Modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.background
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(horizontal = 20.dp, vertical = MdSpacing.md),
			verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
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

			QuickStatsCard(
				totalApps = state.totalApps,
				totalPermissions = state.totalPermissions,
				highRiskCount = state.highRiskCount,
				onAppsClick = onNavigateToApps,
				onPermissionsClick = onNavigateToPermissions,
				onAtRiskClick = onNavigateToHighRisk
			)

			WeeklyChartCard(
				hits = weeklyHits,
				onClick = onNavigateToSensorHistory
			)

			MonthlyHeatmapCard(
				scores = monthlyScores,
				onDayClick = { onNavigateToSensorHistory() }
			)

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
				ExpressiveScanFab(onClick = { viewModel.onScanNowClicked() })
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

	Card(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
			.clickable { onClick() },
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(MdSpacing.md),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
		) {
			WavyPrivacyRing(score = score)
			Column(horizontalAlignment = Alignment.CenterHorizontally) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					Text(
						text = statusText,
						style = MaterialTheme.typography.titleMedium,
						fontWeight = FontWeight.Bold,
						color = MaterialTheme.colorScheme.onSurface
					)
					Spacer(modifier = Modifier.width(8.dp))
					Box(
						modifier = Modifier
							.size(8.dp)
							.clip(CircleShape)
							.background(statusColor)
					)
				}
				Spacer(modifier = Modifier.height(4.dp))
				Text(
					text = subtitle,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(10.dp)
			) {
				SensorStatBlock(
					icon = Icons.Outlined.Mic,
					label = "Mic",
					count = micToday,
					color = MaterialTheme.colorScheme.micColor,
					modifier = Modifier.weight(1f),
					onClick = onSensorClick
				)
				SensorStatBlock(
					icon = Icons.Outlined.CameraAlt,
					label = "Camera",
					count = cameraToday,
					color = MaterialTheme.colorScheme.cameraColor,
					modifier = Modifier.weight(1f),
					onClick = onSensorClick
				)
				SensorStatBlock(
					icon = Icons.Outlined.LocationOn,
					label = "Location",
					count = locationToday,
					color = MaterialTheme.colorScheme.locationColor,
					modifier = Modifier.weight(1f),
					onClick = onSensorClick
				)
			}
		}
	}
}

@Composable
private fun SensorStatBlock(
	icon: ImageVector,
	label: String,
	count: Int,
	color: Color,
	modifier: Modifier = Modifier,
	onClick: () -> Unit
) {
	Surface(
		modifier = modifier.clickable { onClick() },
		shape = MaterialTheme.shapes.large,
		color = color.copy(alpha = 0.12f)
	) {
		Column(
			modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(4.dp)
		) {
			Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
			Text(text = count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
			Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
}

@Composable
private fun WeeklyChartCard(
	hits: List<Int>,
	onClick: () -> Unit
) {
	Card(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize()
			.clickable { onClick() },
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
	) {
		Column(
			modifier = Modifier.padding(MdSpacing.md),
			verticalArrangement = Arrangement.spacedBy(12.dp)
		) {
			Text(text = "Weekly Activity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
			WeeklyBarChartInt(values = hits)
		}
	}
}

@Composable
private fun MonthlyHeatmapCard(
	scores: List<Int>,
	onDayClick: (Int) -> Unit
) {
	Card(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(),
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
	) {
		Column(
			modifier = Modifier.padding(MdSpacing.md),
			verticalArrangement = Arrangement.spacedBy(12.dp)
		) {
			Text(text = "Monthly Overview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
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
	Card(
		modifier = Modifier.fillMaxWidth().animateContentSize(),
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
	) {
		Column(
			modifier = Modifier.padding(MdSpacing.sm),
			verticalArrangement = Arrangement.spacedBy(14.dp)
		) {
			Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
				Text(text = "PROTECTION", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.semantics { heading() })
			}
			LockdownRow(hasAccess = hasAccess, isActive = lockdownActive, shellType = shellType, onToggle = onLockdownToggle)
			Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
				SensorCard(icon = Icons.Outlined.MicOff, title = "Mic", active = micActive, activeColor = MaterialTheme.colorScheme.micColor, onClick = { if (hasAccess) onMicToggle() })
				Spacer(modifier = Modifier.width(10.dp))
				SensorCard(icon = Icons.Outlined.CameraAlt, title = "Camera", active = cameraActive, activeColor = MaterialTheme.colorScheme.cameraColor, onClick = { if (hasAccess) onCameraToggle() })
				Spacer(modifier = Modifier.width(10.dp))
				SensorCard(icon = Icons.Outlined.LocationOn, title = "Location", active = locationActive, activeColor = MaterialTheme.colorScheme.locationColor, onClick = { if (hasAccess) onLocationToggle() })
			}
		}
	}
}

@Composable
private fun LockdownRow(
	hasAccess: Boolean,
	isActive: Boolean,
	shellType: String,
	onToggle: () -> Unit
) {
	Surface(
		modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Lockdown Mode, ${if (isActive) "Active" else "Inactive"}"; stateDescription = if (isActive) "Active" else "Inactive" }.clickable(enabled = hasAccess) { onToggle() },
		shape = MaterialTheme.shapes.large,
		color = when {
			isActive -> MaterialTheme.colorScheme.lockdownColor
			hasAccess -> MaterialTheme.colorScheme.surfaceBright
			else -> MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.6f)
		}
	) {
		Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
			Icon(imageVector = if (isActive) Icons.Filled.Security else Icons.Outlined.Lock, contentDescription = null, tint = if (isActive) Color.White else MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
			Spacer(modifier = Modifier.width(12.dp))
			Column(modifier = Modifier.weight(1f)) {
				Text(text = "Lockdown Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface)
				Text(text = when { isActive -> "All sensors blocked · DND enabled"; hasAccess -> "Instantly block all sensors"; else -> "Requires ${if (shellType == "shizuku") "Shizuku" else "Root"} access" }, style = MaterialTheme.typography.bodySmall, color = if (isActive) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
			}
			if (isActive) {
				Icon(imageVector = Icons.Outlined.FlashOn, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
			}
		}
	}
}

@Composable
private fun ExpressiveScanFab(onClick: () -> Unit) {
	ExtendedFloatingActionButton(
		onClick = onClick,
		shape = MaterialTheme.shapes.large,
		containerColor = MaterialTheme.colorScheme.primary,
		contentColor = MaterialTheme.colorScheme.onPrimary
	) {
		Icon(imageVector = Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
		Spacer(modifier = Modifier.width(8.dp))
		Text(text = "Scan Now", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
	}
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
	Card(
		modifier = Modifier.fillMaxWidth().animateContentSize(),
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
	) {
		Row(modifier = Modifier.fillMaxWidth().padding(MdSpacing.sm), horizontalArrangement = Arrangement.SpaceEvenly) {
			StatItem(icon = Icons.Outlined.Shield, value = "$totalApps", label = "Apps", color = MaterialTheme.colorScheme.primary, onClick = onAppsClick)
			StatItem(icon = Icons.Outlined.Shield, value = "$totalPermissions", label = "Permissions", color = MaterialTheme.colorScheme.tertiary, onClick = onPermissionsClick)
			StatItem(icon = Icons.Outlined.Warning, value = "$highRiskCount", label = "At Risk", color = if (highRiskCount > 0) MaterialTheme.colorScheme.riskHighColor else MaterialTheme.colorScheme.riskLowColor, onClick = onAtRiskClick)
		}
	}
}

@Composable
private fun StatItem(
	icon: ImageVector,
	value: String,
	label: String,
	color: Color,
	onClick: () -> Unit
) {
	Column(modifier = Modifier.clickable { onClick() }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
		Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
			Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
		}
		Spacer(modifier = Modifier.height(MdSpacing.xxs))
		Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
		Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
	}
}
