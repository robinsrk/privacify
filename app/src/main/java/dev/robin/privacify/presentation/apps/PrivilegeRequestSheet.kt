package dev.robin.privacify.presentation.apps

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.robin.privacify.domain.apps.AppControlCapabilities
import dev.robin.privacify.ui.expressive.ExpressiveBottomSheet
import dev.robin.privacify.ui.expressive.ExpressiveGroupPosition
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveOutlinedButton
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.theme.emphasizedTitleLarge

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
    ExpressiveBottomSheet(onDismiss = onDismiss) {
        Text(
            text = "Root or Shizuku needed",
            style = MaterialTheme.typography.emphasizedTitleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = reason,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ExpressiveRowGroup {
            ExpressiveGroupRow(
                icon = Icons.Outlined.Terminal,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Shizuku",
                subtitle = if (capabilities.shizukuReady) "Ready" else "Permission not granted",
                position = ExpressiveGroupPosition.TOP,
                trailing = {
                    Text(
                        text = "Grant Shizuku",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = onGrantShizuku,
            )
            ExpressiveGroupRow(
                icon = Icons.Outlined.Shield,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Root",
                subtitle = when (capabilities.rootReady) {
                    true -> "Ready"
                    false -> "Not granted"
                    else -> "Not checked"
                },
                position = ExpressiveGroupPosition.BOTTOM,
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
        ExpressiveOutlinedButton(text = "Open shell settings", onClick = onOpenShellSettings)
    }
}
