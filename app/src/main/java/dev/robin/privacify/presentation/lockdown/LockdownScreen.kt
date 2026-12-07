package dev.robin.privacify.presentation.lockdown

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.expressive.PetalPage
import dev.robin.privacify.ui.expressive.PetalButton
import dev.robin.privacify.ui.expressive.PetalCard
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalIconTile
import dev.robin.privacify.ui.expressive.PetalOutlinedButton
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.expressive.PetalToggleRow
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.riskHighColor

@Composable
fun LockdownScreen() {
    val viewModel: LockdownViewModel = viewModel(factory = LockdownViewModel.Factory)
    val state by viewModel.state.collectAsState()

    PetalPage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
        ) {
            PetalHeader(
                title = "Lockdown",
                subtitle = "One switch that silences every sensor",
            )

            LockdownHero(
                active = state.lockdownActive,
                onToggle = { viewModel.toggleLockdown() },
            )

            PetalSection(title = "Sensors") {
                PetalRowGroup {
                    PetalToggleRow(
                        icon = Icons.Outlined.Mic,
                        iconTint = MaterialTheme.colorScheme.micColor,
                        title = "Microphone",
                        subtitle = if (state.micKilled) "Blocked for every app" else "Allowed",
                        checked = state.micKilled,
                        onCheckedChange = { viewModel.toggleMic() },
                        position = PetalGroupPosition.TOP,
                    )
                    PetalToggleRow(
                        icon = Icons.Outlined.CameraAlt,
                        iconTint = MaterialTheme.colorScheme.cameraColor,
                        title = "Camera",
                        subtitle = if (state.cameraKilled) "Blocked for every app" else "Allowed",
                        checked = state.cameraKilled,
                        onCheckedChange = { viewModel.toggleCamera() },
                        position = PetalGroupPosition.MIDDLE,
                    )
                    PetalToggleRow(
                        icon = Icons.Outlined.LocationOn,
                        iconTint = MaterialTheme.colorScheme.locationColor,
                        title = "Location",
                        subtitle = if (state.locationKilled) "Blocked for every app" else "Allowed",
                        checked = state.locationKilled,
                        onCheckedChange = { viewModel.toggleLocation() },
                        position = PetalGroupPosition.BOTTOM,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PetalButton(
                        text = if (state.micKilled && state.cameraKilled && state.locationKilled) "Restore all" else "Block all",
                        onClick = {
                            viewModel.toggleMic()
                            viewModel.toggleCamera()
                            viewModel.toggleLocation()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PetalOutlinedButton(
                        text = "Reset",
                        onClick = { if (state.lockdownActive) viewModel.toggleLockdown() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            PetalCard(color = MaterialTheme.colorScheme.riskHighColor.copy(alpha = 0.10f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    PetalIconTile(
                        icon = Icons.Outlined.WarningAmber,
                        tint = MaterialTheme.colorScheme.riskHighColor,
                        size = 36.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Heads up",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.riskHighColor,
                        )
                        Text(
                            text = "Lockdown disables active communications. Emergency calls may be affected. Use with caution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockdownHero(active: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            PetalIconTile(
                icon = if (active) Icons.Outlined.GppGood else Icons.Outlined.Lock,
                tint = if (active) scheme.riskHighColor else scheme.primary,
                size = 52.dp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (active) "Lockdown active" else "Standard protection",
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
            )
            Text(
                text = if (active) {
                    "Every sensor is blocked and the device stays quiet until you turn it off."
                } else {
                    "Block the microphone, camera and location in a single step."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(18.dp))

            PetalButton(
                text = if (active) "Deactivate lockdown" else "Activate lockdown",
                onClick = onToggle,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = if (active) "Deactivate lockdown" else "Activate lockdown mode"
                        stateDescription = if (active) "Active" else "Inactive"
                    },
            )
        }
    }
}
