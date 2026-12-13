package dev.robin.privacify.ui.expressive

import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Position of a row inside a vertically stacked group.
 *
 * Kept as a parameter on the row composables so existing screens describe their
 * intent, but the expressive list gives every segment its own silhouette and a
 * uniform gap, so the value no longer changes the corner radii.
 */
enum class ExpressiveGroupPosition { TOP, MIDDLE, BOTTOM, SINGLE }

/** Gap between two segmented list items (M3 `SegmentedGap`, 2dp). */
val ExpressiveGroupGap: Dp = 2.dp

/**
 * Decorative silhouettes from the M3 shape library.
 *
 * The library is for non-interactive, mostly visual elements. This app uses one
 * shape per hero surface — never on text-heavy containers — so the silhouette
 * reads as an accent rather than decoration sprinkled everywhere.
 */
enum class ExpressiveBadgeShape { PILL, COOKIE, CLOVER, FLOWER, SUNNY, BURST, GEM }

/** Resolves a decorative silhouette to an M3 shape. */
@Composable
fun badgeShape(style: ExpressiveBadgeShape): Shape = when (style) {
    ExpressiveBadgeShape.PILL -> MaterialShapes.Pill.toShape()
    ExpressiveBadgeShape.COOKIE -> MaterialShapes.Cookie9Sided.toShape()
    ExpressiveBadgeShape.CLOVER -> MaterialShapes.Clover4Leaf.toShape()
    ExpressiveBadgeShape.FLOWER -> MaterialShapes.Flower.toShape()
    ExpressiveBadgeShape.SUNNY -> MaterialShapes.Sunny.toShape()
    ExpressiveBadgeShape.BURST -> MaterialShapes.SoftBurst.toShape()
    ExpressiveBadgeShape.GEM -> MaterialShapes.Gem.toShape()
}
