package dev.robin.privacify.ui.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.toShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedBodyMedium
import dev.robin.privacify.ui.theme.emphasizedHeadlineSmall
import dev.robin.privacify.ui.theme.emphasizedTitleLarge
import dev.robin.privacify.ui.theme.emphasizedLabelLarge
import dev.robin.privacify.ui.theme.emphasizedTitleMedium
import dev.robin.privacify.ui.theme.tileContainer

/** Radius of a grouped card surface: the 20dp large-increased step. */
val ExpressiveGroupCornerRadius: Dp = PrivateShapeValues.card

/** Size of the shaped icon tile that leads a row. */
val ExpressiveIconTileSize: Dp = 48.dp

/** Shape used for sheets, dialogs and hero cards. */
val ExpressiveContainmentShape: RoundedCornerShape = RoundedCornerShape(PrivateShapeValues.sheet)

/** Top-only shape for [ExpressiveBottomSheet]. */
private val ExpressiveSheetShape = RoundedCornerShape(
    topStart = PrivateShapeValues.sheet,
    topEnd = PrivateShapeValues.sheet,
)

/** Shape for [ExpressiveDialog]. */
private val ExpressiveDialogShape = RoundedCornerShape(PrivateShapeValues.dialog)

/**
 * A filled card used to group arbitrary content.
 *
 * M3 cards are `surface container low` with a large corner and no outline. The
 * page background provides the separation; the card does not need a stroke.
 */
@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveGroupCornerRadius),
        color = color,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Vertically stacked segmented list (M3 expressive list).
 *
 * Each row is its own filled segment with a 2dp gap, so a group reads as a set of
 * related objects rather than one slab with hairlines. The gap also gives every
 * row a full-size touch target and its own pressed shape.
 */
@Composable
fun ExpressiveRowGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ExpressiveGroupGap),
    ) {
        content()
    }
}

/**
 * A single segmented row inside an [ExpressiveRowGroup].
 *
 * The container morphs from 4dp at rest to 16dp while pressed (M3 expressive
 * list), which is a spatial change and therefore uses the fast spatial spring.
 * Optional leading icon tile, title, subtitle and a trailing slot.
 */
@Composable
fun ExpressiveGroupRow(
    icon: ImageVector? = null,
    iconTint: Color? = null,
    title: String,
    subtitle: String? = null,
    position: ExpressiveGroupPosition = ExpressiveGroupPosition.SINGLE,
    trailing: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val targetCorner = when {
        selected || pressed -> PrivateShapeValues.listItemActive
        else -> PrivateShapeValues.listItem
    }
    val corner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
        label = "expressiveRowCorner",
    )

    val container by animateColorAsState(
        targetValue = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = expressiveEffects(ExpressiveMotionKind.FAST, reduceMotion),
        label = "expressiveRowContainer",
    )

    val rowShape = RoundedCornerShape(corner)
    val rowModifier = modifier
        .fillMaxWidth()
        .alpha(if (enabled) 1f else 0.38f)

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                leading != null -> {
                    leading()
                    Spacer(modifier = Modifier.width(16.dp))
                }

                icon != null -> {
                    ExpressiveIconTile(icon = icon, tint = iconTint ?: colorScheme.primary)
                    Spacer(modifier = Modifier.width(16.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.emphasizedTitleMedium,
                    color = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                )
                if (subtitleContent != null) {
                    subtitleContent()
                } else if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) {
                            colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = rowModifier,
            enabled = enabled,
            shape = rowShape,
            color = container,
            interactionSource = interactionSource,
        ) {
            rowContent()
        }
    } else {
        Surface(
            modifier = rowModifier,
            shape = rowShape,
            color = container,
        ) {
            rowContent()
        }
    }
}

/** A [ExpressiveGroupRow] whose trailing content is an [ExpressiveSwitch]. */
@Composable
fun ExpressiveToggleRow(
    icon: ImageVector?,
    iconTint: Color?,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: ExpressiveGroupPosition = ExpressiveGroupPosition.SINGLE,
    enabled: Boolean = true,
) {
    ExpressiveGroupRow(
        icon = icon,
        iconTint = iconTint,
        title = title,
        subtitle = subtitle,
        position = position,
        enabled = enabled,
        trailing = {
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/** A clickable [ExpressiveGroupRow] with a trailing chevron. */
@Composable
fun ExpressiveActionRow(
    icon: ImageVector?,
    iconTint: Color?,
    title: String,
    subtitle: String?,
    position: ExpressiveGroupPosition = ExpressiveGroupPosition.SINGLE,
    onClick: () -> Unit,
) {
    ExpressiveGroupRow(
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
 * The container uses `primary container`, the brightest surface mapping, so the
 * most important status on a screen wins attention without extra size. [accent]
 * colours the status dot; [decorativeShape] is accepted for source compatibility.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressiveStatusHeroCard(
    title: String,
    subtitle: String?,
    accent: Color,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    decorativeShape: ExpressiveBadgeShape,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveGroupCornerRadius),
        color = colorScheme.primaryContainer,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // A silhouette from the shape library sits behind the copy as a
            // decorative accent. It is clipped, low-contrast and never carries
            // text, so the card still reads as a normal container.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .size(132.dp)
                    .rotate(-14f)
                    .clip(MaterialShapes.Sunny.toShape())
                    .background(colorScheme.onPrimaryContainer.copy(alpha = 0.10f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(accent),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.emphasizedHeadlineSmall,
                        color = colorScheme.onPrimaryContainer,
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.size(6.dp))
                    ExpressiveTonalButton(text = actionLabel, onClick = onAction)
                }
            }
        }
    }
}

/**
 * Modal bottom sheet with M3 sheet tokens: 28dp top corners, `surface container
 * low`, a 32x4 drag handle, and a 24dp content gutter.
 *
 * [skipPartiallyExpanded] opens the sheet at full height for content that is
 * taller than the partial sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveBottomSheet(
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = false,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ExpressiveSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                width = 32.dp,
                height = 4.dp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.emphasizedLabelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            content()
        }
    }
}

/** Dialog container: 28dp corners on `surface container high`, 24dp gutter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.padding(24.dp),
    ) {
        Surface(
            shape = ExpressiveDialogShape,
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
 * Shaped icon tile used at the start of a row.
 *
 * The tile is a cookie silhouette from the M3 shape library rather than a plain
 * rounded square: shape is the cheapest expressive accent, and the icon inside
 * stays a normal glyph. The tint fills the tile at low emphasis so the row is
 * not painted by a category colour.
 */
@Composable
fun ExpressiveIconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = ExpressiveIconTileSize,
) {
    val shape = MaterialShapes.Cookie9Sided.toShape()
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(tint.tileContainer(), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.46f),
        )
    }
}

/**
 * Empty state built around a silhouette from the shape library.
 *
 * An empty list is a dead end unless it explains itself, so the shape acts as a
 * single decorative focus point, not as a container: title, one sentence and an
 * optional action sit directly on the page.
 */
@Composable
fun ExpressiveEmptyState(
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    shape: ExpressiveBadgeShape = ExpressiveBadgeShape.CLOVER,
    tint: Color = MaterialTheme.colorScheme.primary,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .rotate(-8f)
                .clip(badgeShape(shape))
                .background(tint.tileContainer()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(48.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.emphasizedTitleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.emphasizedBodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.size(2.dp))
            action()
        }
    }
}
