package dev.robin.privacify.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.WeeklyBarChartInt
import dev.robin.privacify.ui.expressive.ExpressiveMotionKind
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.expressiveEffects
import dev.robin.privacify.ui.expressive.expressiveSpatial
import dev.robin.privacify.ui.expressive.ExpressiveActionRow
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveGroupPosition
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSearchField
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.expressive.ExpressiveToggleRow
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.infoColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.emphasizedDisplayLarge
import dev.robin.privacify.ui.theme.emphasizedDisplaySmall
import dev.robin.privacify.ui.theme.emphasizedHeadlineMedium
import dev.robin.privacify.ui.theme.emphasizedTitleMedium
import dev.robin.privacify.ui.theme.emphasizedLabelLarge
import dev.robin.privacify.ui.theme.emphasizedTitleLarge
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.tabular
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor
import dev.robin.privacify.ui.theme.PrivateShapeValues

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

	ExpressivePage {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing),
		) {
			ExpressiveHeader(
				title = "Privacy",
				subtitle = state.statusSubtitle,
				search = {
					ExpressiveSearchField(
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

			ExpressiveSection(title = "Protection") {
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

			ExpressiveSection(title = "Overview") {
				QuickStatsCard(
					totalApps = state.totalApps,
					totalPermissions = state.totalPermissions,
					highRiskCount = state.highRiskCount,
					onAppsClick = onNavigateToApps,
					onPermissionsClick = onNavigateToPermissions,
					onAtRiskClick = onNavigateToHighRisk,
				)
			}

			ExpressiveSection(title = "Activity") {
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
					LoadingIndicator(
						modifier = Modifier.size(24.dp),
					)
					Spacer(modifier = Modifier.width(12.dp))
				}
				dev.robin.privacify.ui.expressive.ExpressiveButton(
					text = if (state.isScanning) "Scanning…" else "Scan now",
					onClick = { viewModel.onScanNowClicked() },
					enabled = !state.isScanning,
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
	val reduceMotion = LocalReduceMotion.current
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

	val interactionSource = remember { MutableInteractionSource() }
	val pressed by interactionSource.collectIsPressedAsState()
	val pressScale by animateFloatAsState(
		targetValue = if (pressed) 0.985f else 1f,
		animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
		label = "homeHeroPress",
	)

	Surface(
		modifier = Modifier
			.fillMaxWidth()
			.graphicsLayer {
				scaleX = pressScale
				scaleY = pressScale
			}
			.clickable(
				interactionSource = interactionSource,
				indication = null,
				role = Role.Button,
				onClick = onClick,
			),
		shape = RoundedCornerShape(PrivateShapeValues.sheet),
		color = MaterialTheme.colorScheme.secondaryContainer,
	) {
		Box {
			// One decorative moment per screen: a large silhouette from the shape
			// library behind the score, cropped by the card. Everything inside it
			// is text, so the shape is decoration only.
			Box(
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(top = 8.dp, end = 4.dp)
					.size(196.dp)
					.rotate(18f)
					.clip(MaterialShapes.Sunny.toShape())
					.background(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.06f)),
			)
			Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					ScoreRing(
						score = score,
						size = 128.dp,
						contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
					)
					Spacer(modifier = Modifier.width(20.dp))
					Column(modifier = Modifier.weight(1f)) {
						Row(verticalAlignment = Alignment.CenterVertically) {
							Box(
								modifier = Modifier
									.size(10.dp)
									.background(statusColor, CircleShape),
							)
							Spacer(modifier = Modifier.width(8.dp))
							AnimatedContent(
								targetState = statusText,
								transitionSpec = {
									(scaleIn(
										initialScale = 0.9f,
										animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
									) + fadeIn(expressiveEffects(ExpressiveMotionKind.FAST, reduceMotion)))
										.togetherWith(
											scaleOut(
												targetScale = 0.9f,
												animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
											) + fadeOut(expressiveEffects(ExpressiveMotionKind.FAST, reduceMotion)),
										)
								},
								label = "homeStatus",
							) { text ->
								Text(
									text = text,
									style = MaterialTheme.typography.emphasizedHeadlineMedium,
									color = MaterialTheme.colorScheme.onSecondaryContainer,
								)
							}
						}
						Spacer(modifier = Modifier.height(6.dp))
						Text(
							text = subtitle,
							style = MaterialTheme.typography.bodyLarge,
							color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
						)
						Spacer(modifier = Modifier.height(16.dp))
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

				Spacer(modifier = Modifier.height(18.dp))

				Row(verticalAlignment = Alignment.CenterVertically) {
					Text(
						text = "Review permissions",
						style = MaterialTheme.typography.emphasizedTitleMedium,
						color = MaterialTheme.colorScheme.onSecondaryContainer,
					)
					Spacer(modifier = Modifier.weight(1f))
					FilledTonalIconButton(
						onClick = onClick,
						modifier = Modifier.size(52.dp),
						colors = IconButtonDefaults.filledTonalIconButtonColors(
							containerColor = MaterialTheme.colorScheme.onSecondaryContainer,
							contentColor = MaterialTheme.colorScheme.secondaryContainer,
						),
					) {
						Icon(
							imageVector = Icons.Filled.ChevronRight,
							contentDescription = null,
							modifier = Modifier.size(26.dp),
						)
					}
				}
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
		color = MaterialTheme.colorScheme.surface,
	) {
		Row(
			modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(modifier = Modifier.size(7.dp).background(dotColor, CircleShape))
			Spacer(modifier = Modifier.width(6.dp))
			Text(
				text = label,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Spacer(modifier = Modifier.width(4.dp))
			Text(
				text = value.toString(),
				style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
				color = MaterialTheme.colorScheme.onSurface,
			)
		}
	}
}

/** Animated circular score gauge; the sweep settles on the expressive spring. */
@Composable
private fun ScoreRing(
	score: Int,
	size: Dp,
	contentColor: Color,
) {
	val reduceMotion = LocalReduceMotion.current
	val clamped = score.coerceIn(0, 100)
	val sweepTarget = clamped / 100f
	val sweep by animateFloatAsState(
		targetValue = sweepTarget,
		animationSpec = expressiveSpatial(ExpressiveMotionKind.SLOW, reduceMotion),
		label = "homeScoreSweep",
	)
	Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
		Canvas(modifier = Modifier.fillMaxSize()) {
			val strokeWidth = 9.dp.toPx()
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
				sweepAngle = 360f * sweep,
				useCenter = false,
				topLeft = topLeft,
				size = arcSize,
				style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
			)
		}
		Column(horizontalAlignment = Alignment.CenterHorizontally) {
			Text(
				text = clamped.toString(),
				style = MaterialTheme.typography.emphasizedDisplayLarge.tabular(),
				color = contentColor,
			)
			Text(
				text = "score",
				style = MaterialTheme.typography.labelMedium,
				color = contentColor.copy(alpha = 0.75f),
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
	ExpressiveCard(modifier = Modifier.clickable(onClick = onClick)) {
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

	ExpressiveRowGroup {
		ExpressiveGroupRow(
			icon = if (lockdownActive) Icons.Filled.Security else Icons.Outlined.Lock,
			iconTint = colorScheme.onSurface,
			title = "Lockdown mode",
			subtitle = lockdownSubtitle(
				isActive = lockdownActive,
				hasAccess = hasAccess,
				shellType = shellType,
			),
			position = ExpressiveGroupPosition.TOP,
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
		ExpressiveToggleRow(
			icon = Icons.Outlined.MicOff,
			iconTint = colorScheme.micColor,
			title = "Microphone",
			subtitle = if (micActive) "Blocked for every app" else "Allowed while sensors are in use",
			checked = micActive,
			onCheckedChange = { if (hasAccess) onMicToggle() },
			enabled = hasAccess,
			position = ExpressiveGroupPosition.MIDDLE,
		)
		ExpressiveToggleRow(
			icon = Icons.Outlined.CameraAlt,
			iconTint = colorScheme.cameraColor,
			title = "Camera",
			subtitle = if (cameraActive) "Blocked for every app" else "Allowed while sensors are in use",
			checked = cameraActive,
			onCheckedChange = { if (hasAccess) onCameraToggle() },
			enabled = hasAccess,
			position = ExpressiveGroupPosition.MIDDLE,
		)
		ExpressiveToggleRow(
			icon = Icons.Outlined.LocationOn,
			iconTint = colorScheme.locationColor,
			title = "Location",
			subtitle = if (locationActive) "Blocked for every app" else "Allowed while sensors are in use",
			checked = locationActive,
			onCheckedChange = { if (hasAccess) onLocationToggle() },
			enabled = hasAccess,
			position = ExpressiveGroupPosition.BOTTOM,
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

	ExpressiveRowGroup {
		ExpressiveActionRow(
			icon = Icons.Outlined.Apps,
			iconTint = colorScheme.primary,
			title = "Installed apps",
			subtitle = "$totalApps apps scanned",
			position = ExpressiveGroupPosition.TOP,
			onClick = onAppsClick,
		)
		ExpressiveActionRow(
			icon = Icons.Outlined.Key,
			iconTint = colorScheme.infoColor,
			title = "Permission grants",
			subtitle = "$totalPermissions active grants",
			position = ExpressiveGroupPosition.MIDDLE,
			onClick = onPermissionsClick,
		)
		ExpressiveActionRow(
			icon = Icons.Outlined.Warning,
			iconTint = if (highRiskCount > 0) colorScheme.riskHighColor else colorScheme.riskLowColor,
			title = "High risk apps",
			subtitle = if (highRiskCount > 0) "$highRiskCount need attention" else "Nothing to review",
			position = ExpressiveGroupPosition.BOTTOM,
			onClick = onAtRiskClick,
		)
	}
}
