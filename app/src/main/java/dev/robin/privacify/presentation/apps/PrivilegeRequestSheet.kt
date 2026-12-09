package dev.robin.privacify.presentation.apps

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.robin.privacify.domain.apps.AppControlCapabilities
import dev.robin.privacify.ui.expressive.PetalBottomSheet
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalGroupRow
import dev.robin.privacify.ui.expressive.PetalOutlinedButton
import dev.robin.privacify.ui.expressive.PetalRowGroup

/**
 * Explains why an app action needs shell privileges and offers the two ways to
 * obtain them: granting Shizuku, or probing for root.
 */
@Composable
fun PrivilegeRequestSheet(
    reason: String,
    capabilities: AppControlCapabilities,
    onGrantShizuku: () -> Unit,
    onCheckRoot: () -> Unit,
    onOpenShellSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    PetalBottomSheet(onDismiss = onDismiss) {
        Text(
            text = "Root or Shizuku needed",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = reason,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PetalRowGroup {
            PetalGroupRow(
                icon = Icons.Outlined.Terminal,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Shizuku",
                subtitle = if (capabilities.shizukuReady) "Ready" else "Permission not granted",
                position = PetalGroupPosition.TOP,
                trailing = {
                    Text(
                        text = "Grant Shizuku",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = onGrantShizuku,
            )
            PetalGroupRow(
                icon = Icons.Outlined.Shield,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Root",
                subtitle = when (capabilities.rootReady) {
                    true -> "Ready"
                    false -> "Not granted"
                    else -> "Not checked"
                },
                position = PetalGroupPosition.BOTTOM,
                trailing = {
                    Text(
                        text = "Check root",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = onCheckRoot,
            )
        }
        PetalOutlinedButton(text = "Open shell settings", onClick = onOpenShellSettings)
    }
}
