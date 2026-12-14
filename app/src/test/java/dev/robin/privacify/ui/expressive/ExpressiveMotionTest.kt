package dev.robin.privacify.ui.expressive

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveMotionTest {

    @Test
    fun reduceMotion_resolvesToSnap() {
        assertTrue(
            expressiveSpatial<Float>(ExpressiveMotionKind.DEFAULT, reduceMotion = true) is SnapSpec<*>
        )
        assertTrue(
            expressiveEffects<Float>(ExpressiveMotionKind.DEFAULT, reduceMotion = true) is SnapSpec<*>
        )
    }

    @Test
    fun withoutReduceMotion_spatialIsNotSnap() {
        assertFalse(
            expressiveSpatial<Float>(ExpressiveMotionKind.DEFAULT, reduceMotion = false) is SnapSpec<*>
        )
    }

    @Test
    fun withoutReduceMotion_effectsIsNotSnap() {
        assertFalse(
            expressiveEffects<Float>(ExpressiveMotionKind.DEFAULT, reduceMotion = false) is SnapSpec<*>
        )
    }

    @Test
    fun everyKind_respectsReduceMotion() {
        ExpressiveMotionKind.entries.forEach { kind ->
            assertTrue(expressiveSpatial<Float>(kind, reduceMotion = true) is SnapSpec<*>)
            assertTrue(expressiveEffects<Float>(kind, reduceMotion = true) is SnapSpec<*>)
        }
    }

    @Test
    fun everyKind_usesExpressiveSpringWithoutReduceMotion() {
        ExpressiveMotionKind.entries.forEach { kind ->
            assertTrue(expressiveSpatial<Float>(kind, reduceMotion = false) is SpringSpec<*>)
            assertTrue(expressiveEffects<Float>(kind, reduceMotion = false) is SpringSpec<*>)
        }
    }
}
