package dev.robin.privacify.presentation.lockdown

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.components.SensorCard
import dev.robin.privacify.ui.theme.MdSpacing
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.lockdownColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.successColor

@Composable
fun LockdownScreen(
	onBack: () -> Unit = {}
) {
	val viewModel: LockdownViewModel = viewModel(factory = LockdownViewModel.Factory)
	val state by viewModel.state.collectAsState()

	Surface(
		modifier = Modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.background
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(horizontal = 16.dp, vertical = 16.dp)
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically
			) {
				IconButton(onClick = onBack) {
					Icon(
						imageVector = Icons.AutoMirrored.Filled.ArrowBack,
						contentDescription = "Back"
					)
				}
				Spacer(modifier = Modifier.width(8.dp))
				Text(
					text = "Lockdown Mode",
					style = MaterialTheme.typography.titleLarge,
					fontWeight = FontWeight.Black,
					modifier = Modifier.semantics { heading() }
				)
			}

			Spacer(modifier = Modifier.height(MdSpacing.sm))

			PanicButton(
				activated = state.lockdownActive,
				onToggle = { viewModel.toggleLockdown() }
			)

			Spacer(modifier = Modifier.height(MdSpacing.sm))

			StatusBanner(active = state.lockdownActive)

			Spacer(modifier = Modifier.height(MdSpacing.sm))

			Text(
				text = "SENSOR CONTROLS",
				style = MaterialTheme.typography.labelMedium,
				fontWeight = FontWeight.Black,
				color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
				modifier = Modifier
					.padding(horizontal = 4.dp)
					.semantics { heading() }
			)

			Spacer(modifier = Modifier.height(MdSpacing.xs))

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
			) {
				SensorCard(
					icon = Icons.Outlined.Mic,
					title = "Mic",
					active = state.micKilled,
					activeColor = MaterialTheme.colorScheme.micColor,
					onClick = { viewModel.toggleMic() }
				)
				SensorCard(
					icon = Icons.Outlined.CameraAlt,
					title = "Camera",
					active = state.cameraKilled,
					activeColor = MaterialTheme.colorScheme.cameraColor,
					onClick = { viewModel.toggleCamera() }
				)
				SensorCard(
					icon = Icons.Outlined.LocationOn,
					title = "Location",
					active = state.locationKilled,
					activeColor = MaterialTheme.colorScheme.locationColor,
					onClick = { viewModel.toggleLocation() }
				)
			}

			Spacer(modifier = Modifier.height(MdSpacing.sm))

			Box(
				modifier = Modifier
					.fillMaxWidth()
					.clip(MaterialTheme.shapes.large)
					.background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
					.padding(MdSpacing.sm)
					.semantics {
						contentDescription = "Important: Lockdown mode will disable active communications. Emergency calls may be affected."
					}
			) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(12.dp),
					verticalAlignment = Alignment.Top
				) {
					Box(
						modifier = Modifier
							.size(24.dp)
							.clip(CircleShape)
							.background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
						contentAlignment = Alignment.Center
					) {
						Icon(
							imageVector = Icons.AutoMirrored.Filled.Help,
							contentDescription = null,
							tint = MaterialTheme.colorScheme.error,
							modifier = Modifier.size(14.dp)
						)
					}
					Column {
						Text(
							text = "Important",
							style = MaterialTheme.typography.titleSmall,
							fontWeight = FontWeight.Black,
							color = MaterialTheme.colorScheme.error
						)
						Spacer(modifier = Modifier.height(4.dp))
						Text(
							text = "Lockdown mode will disable active communications. Emergency calls may be affected. Use with caution.",
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
						)
					}
				}
			}

			Spacer(modifier = Modifier.height(MdSpacing.sm))
		}
	}
}

@Composable
private fun PanicButton(
	activated: Boolean,
	onToggle: () -> Unit
) {
	val bgColor by animateColorAsState(
		targetValue = if (activated) MaterialTheme.colorScheme.lockdownColor else MaterialTheme.colorScheme.primary,
		animationSpec = spring(
			stiffness = Spring.StiffnessMedium,
			dampingRatio = Spring.DampingRatioMediumBouncy
		), label = "panic_bg"
	)
	val scale by animateFloatAsState(
		targetValue = if (activated) 1.05f else 1f,
		animationSpec = spring(
			stiffness = Spring.StiffnessMediumLow,
			dampingRatio = Spring.DampingRatioMediumBouncy
		),
		label = "panic_scale"
	)

	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Box(
			modifier = Modifier
				.size(200.dp)
				.scale(scale)
				.clip(CircleShape)
				.background(
					Brush.radialGradient(
						colors = listOf(
							bgColor,
							bgColor.copy(alpha = 0.6f)
						)
					)
				)
				.clickable { onToggle() }
				.semantics {
					contentDescription = if (activated) "Deactivate lockdown" else "Activate lockdown mode"
					stateDescription = if (activated) "Active" else "Inactive"
				},
			contentAlignment = Alignment.Center
		) {
			Column(
				horizontalAlignment = Alignment.CenterHorizontally
			) {
				Icon(
					imageVector = if (activated) Icons.Outlined.GppGood else Icons.Outlined.Lock,
					contentDescription = null,
					tint = Color.White,
					modifier = Modifier.size(56.dp)
				)
				Spacer(modifier = Modifier.height(8.dp))
				Text(
					text = if (activated) "ACTIVE" else "LOCKDOWN",
					style = MaterialTheme.typography.titleMedium,
					fontWeight = FontWeight.Black,
					color = Color.White
				)
			}
		}
		Spacer(modifier = Modifier.height(12.dp))
		Text(
			text = if (activated) "Tap to deactivate lockdown" else "Tap to activate lockdown mode",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
			textAlign = TextAlign.Center
		)
	}
}

@Composable
private fun StatusBanner(active: Boolean) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clip(MaterialTheme.shapes.extraLarge)
			.background(
				if (active) MaterialTheme.colorScheme.successColor.copy(alpha = 0.12f)
				else MaterialTheme.colorScheme.surfaceBright
			)
			.padding(MdSpacing.sm)
			.semantics {
				contentDescription = if (active) "Lockdown active: all sensors disabled" else "Standard mode: privacy controls at normal levels"
			},
		horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
		verticalAlignment = Alignment.CenterVertically
	) {
		Icon(
			imageVector = Icons.Outlined.Security,
			contentDescription = null,
			tint = if (active) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.size(24.dp)
		)
		Column {
			Text(
				text = if (active) "All sensors disabled" else "Standard mode",
				style = MaterialTheme.typography.titleSmall,
				fontWeight = FontWeight.Black,
				color = if (active) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurface
			)
			Text(
				text = if (active) "Lockdown is active — device is secured"
				else "Privacy controls are at normal levels",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}
