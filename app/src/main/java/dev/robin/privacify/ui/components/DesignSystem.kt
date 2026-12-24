package dev.robin.privacify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import dev.robin.privacify.core.discount.ProDiscount
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveDialog
import dev.robin.privacify.ui.expressive.ExpressiveGroupPosition
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveOutlinedButton
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSwitch
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.PrivateShapes

/**
 * Small caps badge used to mark an optional or premium capability.
 *
 * Kept intentionally quiet: a tinted capsule with label typography, no shadow
 * and no gradient, so it reads as metadata rather than a call to action.
 */
@Composable
fun PrivacifyBadge(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(PrivateShapes.small)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun PrivacifyAutoGuardCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPro = ProFeature.isAutoGuardAvailable()
    val showProDialog = remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme

    ExpressiveRowGroup {
        ExpressiveGroupRow(
            icon = Icons.Outlined.Shield,
            iconTint = colorScheme.primary,
            title = "Auto Guard",
            subtitle = if (enabled) {
                "Releases kill switches while sensors are in use"
            } else {
                "Off — sensors stay blocked"
            },
            position = ExpressiveGroupPosition.SINGLE,
            trailing = {
                ExpressiveSwitch(
                    checked = enabled,
                    onCheckedChange = { newValue ->
                        if (isPro) {
                            onToggle(newValue)
                        } else {
                            showProDialog.value = true
                        }
                    },
                )
            },
            onClick = {
                if (isPro) {
                    onToggle(!enabled)
                } else {
                    showProDialog.value = true
                }
            },
            modifier = modifier,
        )
    }

    if (showProDialog.value) {
        PrivacifyProDialog(
            featureName = "Auto Guard",
            description = "Automatically manage kill switches when sensors are in use.",
            onDismiss = { showProDialog.value = false }
        )
    }
}

private val PRO_URL = ProDiscount.URL

@Composable
fun PrivacifyProDialog(
    featureName: String,
    description: String,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    ExpressiveDialog(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(PrivateShapeValues.iconTile))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pro feature",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = featureName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "Upgrade to Pro to unlock this and other premium features.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ExpressiveButton(
            text = "Support on Patreon",
            onClick = {
                try {
                    uriHandler.openUri(PRO_URL)
                } catch (_: Exception) {
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        ExpressiveOutlinedButton(
            text = "Maybe later",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
