package dev.robin.privacify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.expressive.ExpressiveBadgeShape
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveDialog
import dev.robin.privacify.ui.expressive.ExpressiveOutlinedButton
import dev.robin.privacify.ui.expressive.ExpressiveStatusHeroCard
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedTitleLarge

@Composable
fun ProDiscountCard(onGetOffer: () -> Unit) {
    ExpressiveStatusHeroCard(
        title = "50% off Privacify Pro",
        subtitle = "Limited-time offer — unlock Auto Guard, sensor history and app control.",
        accent = MaterialTheme.colorScheme.primary,
        actionLabel = "Get 50% off",
        onAction = onGetOffer,
        decorativeShape = ExpressiveBadgeShape.BURST,
    )
}

@Composable
fun ProDiscountDialog(
    onDismiss: () -> Unit,
    onGetOffer: () -> Unit,
) {
    ExpressiveDialog(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(PrivateShapeValues.iconTile))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalOffer,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "50% off Privacify Pro",
                style = MaterialTheme.typography.emphasizedTitleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = "For a limited time, get Privacify Pro for half price on Patreon. " +
                "Unlock Auto Guard, sensor history, app control and more.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ExpressiveButton(
            text = "Get 50% off",
            onClick = onGetOffer,
            modifier = Modifier.fillMaxWidth(),
        )

        ExpressiveOutlinedButton(
            text = "Maybe later",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
