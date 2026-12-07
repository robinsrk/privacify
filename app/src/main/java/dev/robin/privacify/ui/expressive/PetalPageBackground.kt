package dev.robin.privacify.ui.expressive

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import kotlin.math.min

/** Horizontal page padding applied by [BloomPageBackground]. */
val PetalPageHorizontalPadding: Dp = 16.dp

/** Vertical page padding applied by [BloomPageBackground]. */
val PetalPageVerticalPadding: Dp = 14.dp

/** Spacing between page sections applied by [BloomPageBackground]; pairs with [PetalSection]. */
val PetalSectionSpacing: Dp = 18.dp

/** Period, in milliseconds, of one full bloom morph cycle. */
private const val BLOOM_PERIOD_MS = 9000

/** Morph progress used when motion is reduced or animation is disabled. */
private const val STATIC_BLOOM_PROGRESS = 0.5f

/** Peak opacity of the accent bloom shapes drawn behind page content. */
private const val BLOOM_ALPHA = 0.16f

/** Relative size of the smaller secondary bloom. */
private const val SECONDARY_BLOOM_SCALE = 0.55f

private val BloomShapeA: RoundedPolygon = RoundedPolygon.circle(numVertices = 12, radius = 1f)
private val BloomShapeB: RoundedPolygon = RoundedPolygon.star(
    numVerticesPerRadius = 8,
    radius = 1f,
    innerRadius = 0.72f,
    rounding = CornerRounding(0.12f),
)

/**
 * Full-page scaffold for expressive screens.
 *
 * Wraps [content] in a themed surface. When [enabled] *and* [LocalBloomEnabled] are both true a
 * soft accent "bloom" is drawn behind the content: a [Morph] between a circle and an eight-lobed
 * star that slowly animates. When motion is reduced ([LocalReduceMotion]) the same [Morph] is
 * rendered once at a fixed progress as a **static fallback**; when bloom is disabled (via [enabled]
 * or [LocalBloomEnabled]) only the content is rendered.
 *
 * Applies [PetalPageHorizontalPadding] / [PetalPageVerticalPadding] page padding and
 * [PetalSectionSpacing] between top-level sections.
 */
@Composable
fun BloomPageBackground(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val bloomEnabled = enabled && LocalBloomEnabled.current
    val reduceMotion = LocalReduceMotion.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.surface),
    ) {
        if (bloomEnabled) {
            BloomCanvas(
                animate = !reduceMotion,
                primary = colorScheme.primary,
                secondary = colorScheme.tertiary,
                modifier = Modifier.matchParentSize(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PetalPageHorizontalPadding, vertical = PetalPageVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
        ) {
            content()
        }
    }
}

@Composable
private fun BloomCanvas(
    animate: Boolean,
    primary: Color,
    secondary: Color,
    modifier: Modifier,
) {
    val morph = remember { Morph(BloomShapeA, BloomShapeB) }

    val progress = if (animate) {
        val transition = rememberInfiniteTransition(label = "petalBloom")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = BLOOM_PERIOD_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "petalBloomProgress",
        ).value
    } else {
        STATIC_BLOOM_PROGRESS
    }

    Canvas(modifier = modifier) {
        drawBloom(
            morph = morph,
            progress = progress,
            primary = primary,
            secondary = secondary,
            canvasSize = size,
        )
    }
}

private fun DrawScope.drawBloom(
    morph: Morph,
    progress: Float,
    primary: Color,
    secondary: Color,
    canvasSize: Size,
) {
    // A morph can slightly overshoot its bounds; render it at a fraction of the canvas.
    val primaryDiameter = min(canvasSize.width, canvasSize.height) * 0.9f
    drawMorph(
        morph = morph,
        progress = progress,
        center = Offset(canvasSize.width * 0.82f, canvasSize.height * 0.12f),
        diameter = primaryDiameter,
        color = primary.copy(alpha = BLOOM_ALPHA),
    )
    drawMorph(
        morph = morph,
        progress = (progress + 0.5f) % 1f,
        center = Offset(canvasSize.width * 0.12f, canvasSize.height * 0.88f),
        diameter = primaryDiameter * SECONDARY_BLOOM_SCALE,
        color = secondary.copy(alpha = BLOOM_ALPHA),
    )
}

private fun DrawScope.drawMorph(
    morph: Morph,
    progress: Float,
    center: Offset,
    diameter: Float,
    color: Color,
) {
    if (diameter <= 0f) return
    val scale = diameter / 2f // shapes live in a 2x2 box centred on the origin
    drawPath(path = morphToPath(morph, progress, center, scale), color = color)
}

/** Converts a [Morph] at [progress] into a Compose [Path], scaled and centred. */
private fun morphToPath(morph: Morph, progress: Float, center: Offset, scale: Float): Path {
    val path = Path()
    val cubics: List<Cubic> = morph.asCubics(progress)
    if (cubics.isEmpty()) return path

    val first = cubics.first()
    path.moveTo(center.x + first.anchor0X * scale, center.y + first.anchor0Y * scale)
    for (cubic in cubics) {
        path.cubicTo(
            center.x + cubic.control0X * scale,
            center.y + cubic.control0Y * scale,
            center.x + cubic.control1X * scale,
            center.y + cubic.control1Y * scale,
            center.x + cubic.anchor1X * scale,
            center.y + cubic.anchor1Y * scale,
        )
    }
    path.close()
    return path
}
