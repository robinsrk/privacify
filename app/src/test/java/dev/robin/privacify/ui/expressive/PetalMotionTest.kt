package dev.robin.privacify.ui.expressive

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetalMotionTest {

    @Test
    fun reduceMotion_resolvesToSnap() {
        assertTrue(
            petalSpatial<Float>(PetalMotionKind.DEFAULT, reduceMotion = true) is SnapSpec<*>
        )
        assertTrue(
            petalEffects<Float>(PetalMotionKind.DEFAULT, reduceMotion = true) is SnapSpec<*>
        )
    }

    @Test
    fun withoutReduceMotion_spatialIsNotSnap() {
        assertFalse(
            petalSpatial<Float>(PetalMotionKind.DEFAULT, reduceMotion = false) is SnapSpec<*>
        )
    }

    @Test
    fun withoutReduceMotion_effectsIsNotSnap() {
        assertFalse(
            petalEffects<Float>(PetalMotionKind.DEFAULT, reduceMotion = false) is SnapSpec<*>
        )
    }

    @Test
    fun everyKind_respectsReduceMotion() {
        PetalMotionKind.entries.forEach { kind ->
            assertTrue(petalSpatial<Float>(kind, reduceMotion = true) is SnapSpec<*>)
            assertTrue(petalEffects<Float>(kind, reduceMotion = true) is SnapSpec<*>)
        }
    }

    @Test
    fun everyKind_usesExpressiveSpringWithoutReduceMotion() {
        PetalMotionKind.entries.forEach { kind ->
            assertTrue(petalSpatial<Float>(kind, reduceMotion = false) is SpringSpec<*>)
            assertTrue(petalEffects<Float>(kind, reduceMotion = false) is SpringSpec<*>)
        }
    }
}
