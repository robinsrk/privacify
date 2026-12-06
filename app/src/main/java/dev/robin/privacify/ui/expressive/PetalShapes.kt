package dev.robin.privacify.ui.expressive

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Position of a row inside a vertically stacked, visually connected group. */
enum class PetalGroupPosition { TOP, MIDDLE, BOTTOM, SINGLE }

/**
 * Gap between two adjacent rows of a petal group.
 *
 * Kotlin only permits `const val` for primitive and [String] types; [Dp] is a value
 * class, so this is a regular immutable `val`.
 */
val PetalGroupGap: Dp = 3.dp

/**
 * Corner radii for a group row, as `(top, bottom)`.
 *
 * Rows in the same group share [PetalGroupGap] on the sides that touch a
 * neighbour, while the outer edges of the first and last row use [radius]. This
 * produces the "containment" look where a group reads as one rounded surface.
 */
fun groupCornerRadii(position: PetalGroupPosition, radius: Dp): Pair<Dp, Dp> = when (position) {
    PetalGroupPosition.TOP -> radius to PetalGroupGap
    PetalGroupPosition.MIDDLE -> PetalGroupGap to PetalGroupGap
    PetalGroupPosition.BOTTOM -> PetalGroupGap to radius
    PetalGroupPosition.SINGLE -> radius to radius
}

/** Decorative silhouettes used behind grouped badges and status hero cards. */
enum class PetalBadgeShape { PILL, COOKIE, CLOVER, FLOWER }

private val PillBadgeShape: Shape = RoundedCornerShape(percent = 50)
private val CookieBadgeShape: Shape = SuperellipseShape(squareness = 3.5f)
private val CloverBadgeShape: Shape = PetalLobeShape(lobes = 4, amplitude = 0.28f)
private val FlowerBadgeShape: Shape = PetalLobeShape(lobes = 8, amplitude = 0.20f)

/**
 * Returns the [Shape] for a decorative badge silhouette.
 *
 * The returned instances are shared and immutable, so they can be used directly in
 * composition without remembering them.
 */
fun badgeShape(style: PetalBadgeShape): Shape = when (style) {
    PetalBadgeShape.PILL -> PillBadgeShape
    PetalBadgeShape.COOKIE -> CookieBadgeShape
    PetalBadgeShape.CLOVER -> CloverBadgeShape
    PetalBadgeShape.FLOWER -> FlowerBadgeShape
}

private const val OUTLINE_STEPS = 240
private const val TWO_PI = 6.2831855f

/**
 * A rounded square ("squircle") whose corners are slightly softer than a circle's
 * arc and whose edges are convex. The path is parametric so it fills the whole
 * outline size on both axes.
 */
private class SuperellipseShape(private val squareness: Float) : Shape {

    private val power = 2f / squareness

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Generic(Path())

        val path = Path()

        val halfWidth = size.width / 2f
        val halfHeight = size.height / 2f
        for (step in 0 until OUTLINE_STEPS) {
            val angle = TWO_PI * step / OUTLINE_STEPS
            val cosAngle = cos(angle)
            val sinAngle = sin(angle)
            val x = halfWidth + halfWidth * signedPow(cosAngle, power)
            val y = halfHeight + halfHeight * signedPow(sinAngle, power)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }

    private fun signedPow(value: Float, exponent: Float): Float {
        val magnitude = abs(value).pow(exponent)
        return if (value < 0f) -magnitude else magnitude
    }
}

/**
 * A flower-like silhouette built from a radial cosine: [lobes] rounded petals with
 * shallow notches in between.
 */
private class PetalLobeShape(
    private val lobes: Int,
    private val amplitude: Float,
) : Shape {

    private val meanRadius = 1f - amplitude

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Generic(Path())

        val path = Path()

        val halfWidth = size.width / 2f
        val halfHeight = size.height / 2f
        for (step in 0 until OUTLINE_STEPS) {
            val angle = TWO_PI * step / OUTLINE_STEPS
            val radius = meanRadius + amplitude * cos(lobes * angle)
            val x = halfWidth + halfWidth * radius * cos(angle)
            val y = halfHeight + halfHeight * radius * sin(angle)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
