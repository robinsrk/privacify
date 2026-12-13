package dev.robin.privacify.ui.expressive

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.MotionScheme

/**
 * The three motion speeds exposed by the expressive motion scheme.
 *
 * * [FAST] is used for small, local transitions such as icon and chip changes.
 * * [DEFAULT] is used for most component transitions.
 * * [SLOW] is used for prominent, hero-like transitions.
 */
enum class ExpressiveMotionKind { FAST, DEFAULT, SLOW }

private val expressiveMotion: MotionScheme = MotionScheme.expressive()

/**
 * A spatial animation spec for animations that change shape or bounds.
 *
 * When [reduceMotion] is set, every speed collapses to [snap] so the UI changes
 * state instantly instead of animating.
 */
fun <T> expressiveSpatial(kind: ExpressiveMotionKind, reduceMotion: Boolean): FiniteAnimationSpec<T> {
    if (reduceMotion) return snap()
    return when (kind) {
        ExpressiveMotionKind.FAST -> expressiveMotion.fastSpatialSpec()
        ExpressiveMotionKind.DEFAULT -> expressiveMotion.defaultSpatialSpec()
        ExpressiveMotionKind.SLOW -> expressiveMotion.slowSpatialSpec()
    }
}

/**
 * A non-spatial animation spec for animations that only change color or alpha.
 *
 * When [reduceMotion] is set, every speed collapses to [snap] so the UI changes
 * state instantly instead of animating.
 */
fun <T> expressiveEffects(kind: ExpressiveMotionKind, reduceMotion: Boolean): FiniteAnimationSpec<T> {
    if (reduceMotion) return snap()
    return when (kind) {
        ExpressiveMotionKind.FAST -> expressiveMotion.fastEffectsSpec()
        ExpressiveMotionKind.DEFAULT -> expressiveMotion.defaultEffectsSpec()
        ExpressiveMotionKind.SLOW -> expressiveMotion.slowEffectsSpec()
    }
}
