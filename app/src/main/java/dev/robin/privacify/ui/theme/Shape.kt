package dev.robin.privacify.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The M3 ten-step corner scale. Values are the published token values. */
object PrivateShapes {
    val none: CornerBasedShape = RoundedCornerShape(0.dp)
    val extraSmall: CornerBasedShape = RoundedCornerShape(4.dp)
    val small: CornerBasedShape = RoundedCornerShape(8.dp)
    val medium: CornerBasedShape = RoundedCornerShape(12.dp)
    val large: CornerBasedShape = RoundedCornerShape(16.dp)
    val largeIncreased: CornerBasedShape = RoundedCornerShape(20.dp)
    val extraLarge: CornerBasedShape = RoundedCornerShape(28.dp)
    val extraLargeIncreased: CornerBasedShape = RoundedCornerShape(32.dp)
    val extraExtraLarge: CornerBasedShape = RoundedCornerShape(48.dp)
    val full: CornerBasedShape = CircleShape
}

/** Component radii used by this app, as named values rather than magic numbers. */
object PrivateShapeValues {
    /** Expressive list item at rest (M3 `ItemContainerExpressiveShape`). */
    val listItem: Dp = 4.dp
    /** Expressive list item when pressed, focused or selected. */
    val listItemActive: Dp = 16.dp
    /** Gap between segmented list items (M3 `SegmentedGap`). */
    val listGap: Dp = 2.dp
    /** Cards (M3 `ContainerShape` = CornerMedium). */
    val card: Dp = 12.dp
    /** Bottom sheet top corners. */
    val sheet: Dp = 28.dp
    /** Dialog corners. */
    val dialog: Dp = 28.dp
    /** Icon tile inside a list row. */
    val iconTile: Dp = 12.dp
    /** Button pressed-state corners for the small size. */
    val buttonPressed: Dp = 8.dp
}

/**
 * Optical roundness for a nested element: the inner radius is the outer radius
 * minus the padding between the two surfaces. Never reuse the outer radius.
 */
fun innerCorner(outer: Dp, padding: Dp): RoundedCornerShape =
    RoundedCornerShape((outer - padding).coerceAtLeast(0.dp))

val PrivacifyShapes = Shapes(
    extraSmall = PrivateShapes.extraSmall,
    small = PrivateShapes.small,
    medium = PrivateShapes.medium,
    large = PrivateShapes.large,
    extraLarge = PrivateShapes.extraLarge,
)

object MdSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 16.dp
    val md = 24.dp
    val lg = 32.dp
    val xl = 48.dp
}
