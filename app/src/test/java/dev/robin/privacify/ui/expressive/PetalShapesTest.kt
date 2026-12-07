package dev.robin.privacify.ui.expressive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PetalShapesTest {

    @Test
    fun groupCornerRadii_top() {
        assertEquals(28.dp to 3.dp, groupCornerRadii(PetalGroupPosition.TOP, 28.dp))
    }

    @Test
    fun groupCornerRadii_middle() {
        assertEquals(3.dp to 3.dp, groupCornerRadii(PetalGroupPosition.MIDDLE, 28.dp))
    }

    @Test
    fun groupCornerRadii_bottom() {
        assertEquals(3.dp to 28.dp, groupCornerRadii(PetalGroupPosition.BOTTOM, 28.dp))
    }

    @Test
    fun groupCornerRadii_single() {
        assertEquals(28.dp to 28.dp, groupCornerRadii(PetalGroupPosition.SINGLE, 28.dp))
    }

    @Test
    fun groupGap_isThreeDp() {
        assertEquals(3.dp, PetalGroupGap)
    }

    @Test
    fun badgeShapes_areDistinct() {
        val shapes = PetalBadgeShape.entries.map(::badgeShape)
        assertEquals(PetalBadgeShape.entries.size, shapes.toSet().size)
    }

    @Test
    fun badgeShapes_areStable() {
        PetalBadgeShape.entries.forEach { style ->
            assertSame(badgeShape(style), badgeShape(style))
        }
    }
}
