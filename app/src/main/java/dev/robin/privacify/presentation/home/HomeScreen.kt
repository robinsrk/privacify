package dev.robin.privacify.presentation.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.components.MonthlyHeatmap
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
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
				.padding(24.dp),
			verticalArrangement = Arrangement.spacedBy(20.dp)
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
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
			.clickable { onClick() },
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		tonalElevation = 1.dp
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp)
			) {
				Box(
					modifier = Modifier
						.size(40.dp)
						.clip(CircleShape)
						.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
					contentAlignment = Alignment.Center
				) {
					Icon(imageVector = Icons.Outlined.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
				}
				Column(modifier = Modifier.weight(1f)) {
					Text(text = "Weekly Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
					Text(text = "Sensor access · last 7 days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
				Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
			}
			Surface(
				modifier = Modifier.fillMaxWidth(),
				shape = RoundedCornerShape(24.dp),
				color = MaterialTheme.colorScheme.surfaceContainer,
				tonalElevation = 0.dp
			) {
				Box(modifier = Modifier.padding(14.dp)) {
					WeeklyBarChartInt(values = hits)
				}
			}
		}
	}
}

@Composable
private fun MonthlyHeatmapCard(
	scores: List<Int>,
	onDayClick: (Int) -> Unit
) {
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		tonalElevation = 1.dp
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp)
			) {
				Box(
					modifier = Modifier
						.size(40.dp)
						.clip(CircleShape)
						.background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)),
					contentAlignment = Alignment.Center
				) {
					Icon(imageVector = Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
				}
				Column(modifier = Modifier.weight(1f)) {
					Text(text = "Monthly Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
					Text(text = "Daily risk · 5 weeks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
				}
				Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
			}
			Surface(
				modifier = Modifier.fillMaxWidth(),
				shape = RoundedCornerShape(24.dp),
				color = MaterialTheme.colorScheme.surfaceContainer,
				tonalElevation = 0.dp
			) {
				Box(modifier = Modifier.padding(14.dp)) {
					MonthlyHeatmap(scores = scores, onDayClick = onDayClick, modifier = Modifier.fillMaxWidth().height(180.dp))
				}
			}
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
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		tonalElevation = 0.dp
	) {
		Column(
			modifier = Modifier.padding(24.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp)
			) {
				Text(
					text = "Protection",
					style = MaterialTheme.typography.titleMedium,
					fontWeight = FontWeight.Bold,
					color = MaterialTheme.colorScheme.onSurface,
					modifier = Modifier.semantics { heading() }
				)
				Box(
					modifier = Modifier
						.size(28.dp)
						.clip(CircleShape)
						.background(MaterialTheme.colorScheme.primaryContainer),
					contentAlignment = Alignment.Center
				) {
					Icon(
						imageVector = Icons.Outlined.Shield,
						contentDescription = null,
						tint = MaterialTheme.colorScheme.onPrimaryContainer,
						modifier = Modifier.size(16.dp)
					)
				}
			}
			LockdownRow(
				hasAccess = hasAccess,
				isActive = lockdownActive,
				shellType = shellType,
				onToggle = onLockdownToggle
			)
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(12.dp)
			) {
				ExpressiveSensorTile(
					icon = Icons.Outlined.MicOff,
					title = "Mic",
					active = micActive,
					activeColor = MaterialTheme.colorScheme.micColor,
					enabled = hasAccess,
					onClick = onMicToggle,
					modifier = Modifier.weight(1f)
				)
				ExpressiveSensorTile(
					icon = Icons.Outlined.CameraAlt,
					title = "Camera",
					active = cameraActive,
					activeColor = MaterialTheme.colorScheme.cameraColor,
					enabled = hasAccess,
					onClick = onCameraToggle,
					modifier = Modifier.weight(1f)
				)
				ExpressiveSensorTile(
					icon = Icons.Outlined.LocationOn,
					title = "Location",
					active = locationActive,
					activeColor = MaterialTheme.colorScheme.locationColor,
					enabled = hasAccess,
					onClick = onLocationToggle,
					modifier = Modifier.weight(1f)
				)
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
	val lockdown = MaterialTheme.colorScheme.lockdownColor
	val haptics = LocalHapticFeedback.current
	val infinite = rememberInfiniteTransition(label = "lockdown_pulse")
	val pulse by infinite.animateFloat(
		initialValue = 0.96f,
		targetValue = 1.06f,
		animationSpec = infiniteRepeatable(animation = tween(durationMillis = 900)),
		label = "pulse"
	)
	val iconSize by animateDpAsState(
		targetValue = if (isActive) 48.dp else 36.dp,
		animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
		label = "lockdown_icon_size"
	)
	val iconCorner by animateDpAsState(
		targetValue = if (isActive) 16.dp else 999.dp,
		animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
		label = "lockdown_icon_corner"
	)
	val borderAlpha by animateFloatAsState(
		targetValue = if (isActive) 0.35f else 0f,
		animationSpec = spring(stiffness = Spring.StiffnessLow),
		label = "border_alpha"
	)
	Card(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
			.semantics {
				contentDescription = "Lockdown Mode, ${if (isActive) "Active" else "Inactive"}"
				stateDescription = if (isActive) "Active" else "Inactive"
			}
			.clickable(enabled = hasAccess) {
				haptics.performHapticFeedback(HapticFeedbackType.LongPress)
				onToggle()
			}
			.then(
				if (isActive && hasAccess) Modifier.border(
					width = 2.dp,
					color = lockdown.copy(alpha = borderAlpha),
					shape = RoundedCornerShape(32.dp)
				) else Modifier
			),
		shape = RoundedCornerShape(32.dp),
		colors = CardDefaults.cardColors(
			containerColor = if (isActive) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHighest
		),
		elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 6.dp else 0.dp)
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.background(
					if (isActive) Brush.linearGradient(listOf(lockdown, lockdown.copy(alpha = 0.88f)))
					else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
				)
				.padding(16.dp)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically
			) {
				Box(
					modifier = Modifier
						.size(iconSize)
						.scale(if (isActive) pulse else 1f)
						.clip(RoundedCornerShape(iconCorner))
						.background(if (isActive) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
					contentAlignment = Alignment.Center
				) {
					Icon(
						imageVector = if (isActive) Icons.Filled.Security else Icons.Outlined.Lock,
						contentDescription = null,
						tint = if (isActive) Color.White else MaterialTheme.colorScheme.primary,
						modifier = Modifier.size(22.dp)
					)
					if (isActive) {
						Box(
							modifier = Modifier
								.align(Alignment.TopEnd)
								.size(10.dp)
								.clip(CircleShape)
								.background(Color.White)
								.border(1.5.dp, lockdown, CircleShape)
						)
					}
				}
				Spacer(modifier = Modifier.width(14.dp))
				Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						Text(
							text = "Lockdown Mode",
							style = MaterialTheme.typography.titleSmall,
							fontWeight = FontWeight.Bold,
							color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface
						)
						if (isActive) {
							Box(
								modifier = Modifier
									.size(8.dp)
									.clip(CircleShape)
									.background(Color.White)
							)
						}
					}
					Text(
						text = when {
							isActive -> "All sensors blocked · DND enabled"
							hasAccess -> "Instantly block all sensors"
							else -> "Requires ${if (shellType == "shizuku") "Shizuku" else "Root"} access"
						},
						style = MaterialTheme.typography.bodySmall,
						color = if (isActive) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
					)
					if (hasAccess) {
						Box(
							modifier = Modifier
								.clip(RoundedCornerShape(999.dp))
								.background(if (isActive) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh)
								.padding(horizontal = 8.dp, vertical = 2.dp)
						) {
							Text(
								text = shellType.uppercase(),
								style = MaterialTheme.typography.labelSmall,
								fontWeight = FontWeight.Black,
								color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
					}
				}
				if (isActive) {
					Icon(
						imageVector = Icons.Outlined.FlashOn,
						contentDescription = null,
						tint = Color.White.copy(alpha = 0.9f),
						modifier = Modifier.size(20.dp)
					)
				}
			}
		}
	}
}

@Composable
private fun ExpressiveSensorTile(
	icon: ImageVector,
	title: String,
	active: Boolean,
	activeColor: Color,
	enabled: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier
) {
	val haptics = LocalHapticFeedback.current
	val bgColor by androidx.compose.animation.animateColorAsState(
		targetValue = if (active) activeColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceContainerHighest,
		animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
		label = "tile_bg"
	)
	val iconCorner by animateDpAsState(
		targetValue = if (active) 14.dp else 999.dp,
		animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
		label = "tile_icon_corner"
	)
	val iconBg by androidx.compose.animation.animateColorAsState(
		targetValue = if (active) activeColor.copy(alpha = 0.22f) else activeColor.copy(alpha = 0.12f),
		animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
		label = "tile_icon_bg"
	)
	val checkScale by animateFloatAsState(
		targetValue = if (active) 1f else 0f,
		animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
		label = "tile_check"
	)
	Card(
		modifier = modifier
			.aspectRatio(1f)
			.alpha(if (enabled) 1f else 0.6f)
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
			.semantics {
				contentDescription = "$title, ${if (active) "Blocked" else "Monitoring"}"
				stateDescription = if (active) "ON" else "OFF"
			}
			.clickable(enabled = enabled) {
				haptics.performHapticFeedback(HapticFeedbackType.LongPress)
				onClick()
			},
		shape = RoundedCornerShape(32.dp),
		colors = CardDefaults.cardColors(containerColor = bgColor),
		elevation = CardDefaults.cardElevation(defaultElevation = if (active) 2.dp else 0.dp)
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(12.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.Center
		) {
			Box(
				modifier = Modifier
					.size(48.dp)
					.clip(RoundedCornerShape(iconCorner))
					.background(iconBg),
				contentAlignment = Alignment.Center
			) {
				Icon(
					imageVector = icon,
					contentDescription = null,
					tint = activeColor,
					modifier = Modifier.size(24.dp)
				)
				if (active) {
					Box(
						modifier = Modifier
							.align(Alignment.TopEnd)
							.size(16.dp)
							.scale(checkScale)
							.clip(CircleShape)
							.background(activeColor),
						contentAlignment = Alignment.Center
					) {
						Icon(
							imageVector = Icons.Filled.Check,
							contentDescription = null,
							tint = Color.White,
							modifier = Modifier.size(10.dp)
						)
					}
					Box(
						modifier = Modifier
							.align(Alignment.BottomEnd)
							.size(8.dp)
							.clip(CircleShape)
							.background(activeColor)
							.border(1.5.dp, Color.White, CircleShape)
					)
				}
			}
			Spacer(modifier = Modifier.height(10.dp))
			Text(
				text = title,
				style = MaterialTheme.typography.labelMedium,
				fontWeight = FontWeight.Bold,
				color = MaterialTheme.colorScheme.onSurface
			)
			Text(
				text = if (active) "ON" else "OFF",
				style = MaterialTheme.typography.labelSmall,
				fontWeight = FontWeight.Black,
				color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
			)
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
	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)),
		shape = RoundedCornerShape(32.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		tonalElevation = 1.dp
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp),
			horizontalArrangement = Arrangement.spacedBy(12.dp)
		) {
			ExpressiveStatTile(icon = Icons.Outlined.Shield, value = totalApps, label = "Apps", color = MaterialTheme.colorScheme.primary, onClick = onAppsClick, modifier = Modifier.weight(1f))
			ExpressiveStatTile(icon = Icons.Outlined.Shield, value = totalPermissions, label = "Permissions", color = MaterialTheme.colorScheme.tertiary, onClick = onPermissionsClick, modifier = Modifier.weight(1f))
			ExpressiveStatTile(icon = Icons.Outlined.Warning, value = highRiskCount, label = "At Risk", color = if (highRiskCount > 0) MaterialTheme.colorScheme.riskHighColor else MaterialTheme.colorScheme.riskLowColor, onClick = onAtRiskClick, modifier = Modifier.weight(1f))
		}
	}
}

@Composable
private fun ExpressiveStatTile(
	icon: ImageVector,
	value: Int,
	label: String,
	color: Color,
	onClick: () -> Unit,
	modifier: Modifier = Modifier
) {
	val active = value > 0
	val iconCorner by animateDpAsState(targetValue = if (active) 16.dp else 999.dp, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "stat_corner")
	val iconBg by animateColorAsState(targetValue = if (active) color.copy(alpha = 0.2f) else color.copy(alpha = 0.11f), animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "stat_icon_bg")
	Card(
		modifier = modifier
			.animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
			.clickable { onClick() },
		shape = RoundedCornerShape(32.dp),
		colors = CardDefaults.cardColors(containerColor = if (active) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHighest),
		elevation = CardDefaults.cardElevation(defaultElevation = if (active) 2.dp else 0.dp)
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.background(if (active) Brush.linearGradient(listOf(color.copy(alpha = 0.18f), color.copy(alpha = 0.07f))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
				.padding(vertical = 14.dp, horizontal = 8.dp)
		) {
			Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
				Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(iconCorner)).background(iconBg), contentAlignment = Alignment.Center) {
					Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
				}
				Text(text = value.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
				Text(text = label.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.6.sp)
			}
		}
	}
}
