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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.theme.tileContainer

/** Outer corner radius for grouped rows and containment surfaces. */
val PetalGroupCornerRadius: Dp = 24.dp

/** Size of the rounded icon tile that leads a row. */
val PetalIconTileSize: Dp = 42.dp

private val IconTileShape = RoundedCornerShape(13.dp)

/** Shape used for sheets, dialogs and hero cards. */
val PetalContainmentShape: RoundedCornerShape = RoundedCornerShape(24.dp)

/** Top-only shape for [PetalBottomSheet]. */
private val PetalSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Shape for [PetalDialog]. */
private val PetalDialogShape = RoundedCornerShape(28.dp)

/** Colour of the 1 dp separator between rows inside a group. */
@Composable
private fun groupDividerColor(): Color =
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

/**
 * A plain card surface used to group arbitrary content.
 *
 * Matches the row groups: 24 dp radius, neutral container colour and no outline.
 */
@Composable
fun PetalCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PetalGroupCornerRadius),
        color = color,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Vertically stacked, visually connected group of rows.
 *
 * The group paints one card and uses a 1 dp gutter between rows as a hairline
 * separator, so lists read as a single object instead of a stack of cards.
 */
@Composable
fun PetalRowGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PetalGroupCornerRadius),
        color = groupDividerColor(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            content()
        }
    }
}

/**
 * A single row inside a [PetalRowGroup].
 *
 * Optional rounded icon tile ([icon], tinted with [iconTint] when non-null),
 * [title], optional [subtitle], a [trailing] slot and an optional [onClick].
 * Rows are 68 dp tall by default and never draw their own rounded corners: the
 * enclosing group owns the silhouette and the separators.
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
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .alpha(if (enabled) 1f else 0.45f),
        shape = RectangleShape,
        color = colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                PetalIconTile(icon = icon, tint = iconTint ?: colorScheme.primary)
                Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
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
 * A clickable [PetalGroupRow] with a trailing chevron and no other trailing content.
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        },
        onClick = onClick,
    )
}

/**
 * Prominent status card.
 *
 * Draws [title] and [subtitle] on the scheme's primary container with an optional
 * tonal action. [accent] is used for the small status dot; [decorativeShape] is
 * accepted for source compatibility and no longer rendered.
 */
@Suppress("UNUSED_PARAMETER")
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PetalContainmentShape,
        color = colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(accent),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onPrimaryContainer,
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.size(6.dp))
                PetalTonalButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

/**
 * Modal bottom sheet with the standard rounded top and neutral container.
 *
 * [skipPartiallyExpanded] opens the sheet at full height, for content that is
 * taller than the partial sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PetalBottomSheet(
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = PetalSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
 * Dialog container with a rounded, neutral surface.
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

/**
 * Rounded icon tile used at the start of a row.
 *
 * The background is a low-emphasis tint of [tint] so each row keeps its category
 * colour without painting the whole card.
 */
@Composable
fun PetalIconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = PetalIconTileSize,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(IconTileShape)
            .background(tint.tileContainer(), IconTileShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}
