package dev.robin.privacify.ui.expressive

import androidx.compose.runtime.Applier
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.coroutines.EmptyCoroutineContext

class PetalThemeLocalsTest {

    private class UnitApplier : Applier<Unit> {
        override val current: Unit = Unit
        override fun down(node: Unit) {}
        override fun up() {}
        override fun insertTopDown(index: Int, instance: Unit) {}
        override fun insertBottomUp(index: Int, instance: Unit) {}
        override fun remove(index: Int, count: Int) {}
        override fun move(from: Int, to: Int, count: Int) {}
        override fun clear() {}
    }

    private fun readInComposition(read: @androidx.compose.runtime.Composable () -> Boolean): Boolean? {
        var value: Boolean? = null
        val composition = Composition(UnitApplier(), Recomposer(EmptyCoroutineContext))
        // Composition.dispose() calls android.os.Trace, which is not mocked in
        // local JVM tests; the captured value is all this test needs.
        composition.setContent { value = read() }
        return value
    }

    @Test
    fun bloomDefaultsToTrue() {
        assertEquals(true, readInComposition { LocalBloomEnabled.current })
    }

    @Test
    fun navLabelsDefaultsToTrue() {
        assertEquals(true, readInComposition { LocalNavLabelsEnabled.current })
    }

    @Test
    fun expressiveShapesDefaultsToTrue() {
        assertEquals(true, readInComposition { LocalExpressiveShapesEnabled.current })
    }

    @Test
    fun reduceMotionDefaultsToFalse() {
        assertEquals(false, readInComposition { LocalReduceMotion.current })
    }

    @Test
    fun hapticsDefaultsToTrue() {
        assertEquals(true, readInComposition { LocalHapticsEnabled.current })
    }

    @Test
    fun navSoundsDefaultsToFalse() {
        assertEquals(false, readInComposition { LocalNavSoundsEnabled.current })
    }
}
