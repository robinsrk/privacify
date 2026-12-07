package dev.robin.privacify.ui.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Outer corner radius for grouped rows and containment surfaces. */
val PetalGroupCornerRadius: Dp = 16.dp

/** Shape of the rounded icon badge. */
private val PetalBadgeRoundedShape = RoundedCornerShape(12.dp)

/** Size of the rounded icon badge. */
private val PetalBadgeSize: Dp = 40.dp

/** Size of the glyph inside the rounded icon badge. */
private val PetalBadgeIconSize: Dp = 22.dp

/** Shape used for sheets, dialogs, and hero cards. */
val PetalContainmentShape: RoundedCornerShape = RoundedCornerShape(24.dp)

/** Expressive top-only shape for [PetalBottomSheet]. */
private val PetalSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Expressive shape for [PetalDialog]. */
private val PetalDialogShape = RoundedCornerShape(28.dp)

/**
 * Vertically stacked, visually connected group of rows.
 *
 * Rows are separated by [PetalGroupGap]; there are no dividers. Callers assign each child a
 * [PetalGroupPosition] so [groupCornerRadii] can round only the group's outer edges.
 */
@Composable
fun PetalRowGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PetalGroupGap),
    ) {
        content()
    }
}

/**
 * A single row inside a [PetalRowGroup].
 *
 * Optional rounded [Icons] badge ([icon], tinted with [iconTint] when non-null, otherwise a
 * container/on-container role pair), a [title], optional [subtitle], a [trailing] slot, and optional
 * [onClick]. Positional shape comes from [groupCornerRadii] using [position] and
 * [PetalGroupCornerRadius]; touching sides share [PetalGroupGap], outer edges keep the outer
 * radius; no dividers.
 */
@Composable
fun PetalGroupRow(
    icon: ImageVector?,
    iconTint: Color?,
    title: String,
    subtitle: String?,
    position: PetalGroupPosition,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shape = groupedRowShape(position)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .alpha(if (enabled) 1f else 0.45f),
        shape = shape,
        color = colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                PetalIconBadge(icon = icon, iconTint = iconTint)
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

/**
 * A [PetalGroupRow] whose trailing content is a [PetalSwitch].
 */
@Composable
fun PetalToggleRow(
    icon: ImageVector?,
    iconTint: Color?,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: PetalGroupPosition,
    enabled: Boolean = true,
) {
    PetalGroupRow(
        icon = icon,
        iconTint = iconTint,
        title = title,
        subtitle = subtitle,
        position = position,
        enabled = enabled,
        trailing = {
            PetalSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/**
 * A clickable [PetalGroupRow] with no explicit trailing content besides an expressive chevron.
 */
@Composable
fun PetalActionRow(
    icon: ImageVector?,
    iconTint: Color?,
    title: String,
    subtitle: String?,
    position: PetalGroupPosition,
    onClick: () -> Unit,
) {
    PetalGroupRow(
        icon = icon,
        iconTint = iconTint,
        title = title,
        subtitle = subtitle,
        position = position,
        trailing = {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
        onClick = onClick,
    )
}

/**
 * Prominent status hero card.
 *
 * A [Surface] containing [title], optional [subtitle], and an optional [actionLabel]/[onAction]
 * tonal action. A decorative accent badge using [badgeShape] for [decorativeShape] in [accent] is
 * drawn *behind* the content.
 */
@Composable
fun PetalStatusHeroCard(
    title: String,
    subtitle: String?,
    accent: Color,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    decorativeShape: PetalBadgeShape,
) {
    val colorScheme = MaterialTheme.colorScheme
    val expressiveShapes = LocalExpressiveShapesEnabled.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PetalContainmentShape,
        color = colorScheme.surfaceContainerHigh,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Decorative accent badge silhouette behind the content.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(72.dp)
                    .clip(if (expressiveShapes) badgeShape(decorativeShape) else CircleShape)
                    .background(accent),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.size(8.dp))
                    PetalTonalButton(
                        text = actionLabel,
                        onClick = onAction,
                    )
                }
            }
        }
    }
}

/**
 * Expressive modal bottom sheet wrapping Material 3 [ModalBottomSheet] with an expressive shape.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetalBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = PetalSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PetalPageHorizontalPadding, vertical = PetalPageVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

/**
 * Expressive dialog wrapping Material 3 [BasicAlertDialog]-style container with an expressive
 * shape.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetalDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.padding(24.dp),
    ) {
        Surface(
            shape = PetalDialogShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
            }
        }
    }
}

/** Rounded [Icons] badge using container/on-container roles; [iconTint] overrides tint. */
@Composable
private fun PetalIconBadge(
    icon: ImageVector,
    iconTint: Color?,
) {
    val colorScheme = MaterialTheme.colorScheme
    val background = colorScheme.primaryContainer
    val tint = iconTint ?: colorScheme.onPrimaryContainer

    Box(
        modifier = Modifier
            .size(PetalBadgeSize)
            .clip(PetalBadgeRoundedShape)
            .background(background, PetalBadgeRoundedShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(PetalBadgeIconSize),
        )
    }
}

/**
 * Builds the grouped [RoundedCornerShape] for [position].
 *
 * With expressive shapes enabled ([LocalExpressiveShapesEnabled]) the group uses the positional
 * [groupCornerRadii] silhouette; with them disabled every row keeps one uniform rounded shape so
 * the containment still reads as a group but loses the expressive outline.
 */
@Composable
private fun groupedRowShape(position: PetalGroupPosition): RoundedCornerShape {
    if (!LocalExpressiveShapesEnabled.current) {
        return RoundedCornerShape(PetalGroupCornerRadius)
    }
    val (top, bottom) = groupCornerRadii(position, PetalGroupCornerRadius)
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}
