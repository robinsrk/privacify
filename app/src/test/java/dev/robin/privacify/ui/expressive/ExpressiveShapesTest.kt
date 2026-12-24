package dev.robin.privacify.ui.expressive

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.innerCorner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveShapesTest {

    @Test
    fun groupGap_matchesListGap() {
        assertEquals(6.dp, ExpressiveGroupGap)
        assertEquals(PrivateShapeValues.listGap, ExpressiveGroupGap)
    }

    @Test
    fun groupPositions_coverEverySegment() {
        // Every row in a group needs a position: top, middle(s), bottom or single.
        assertEquals(
            listOf("TOP", "MIDDLE", "BOTTOM", "SINGLE"),
            ExpressiveGroupPosition.entries.map { it.name },
        )
    }

    @Test
    fun badgeShapes_areDistinct() {
        val shapes = ExpressiveBadgeShape.entries
        assertEquals(shapes.size, shapes.toSet().size)
        assertTrue(shapes.size >= 5)
    }

    @Test
    fun listItems_haveSoftVibrantRounding() {
        assertTrue(PrivateShapeValues.listItem < PrivateShapeValues.card)
        assertTrue(PrivateShapeValues.listItem < PrivateShapeValues.listItemActive)
        assertEquals(20.dp, PrivateShapeValues.listItem)
        assertEquals(28.dp, PrivateShapeValues.listItemActive)
    }

    @Test
    fun cards_sheetsAndTiles_useRoundedGeometry() {
        assertEquals(24.dp, PrivateShapeValues.card)
        assertEquals(32.dp, PrivateShapeValues.sheet)
        assertEquals(32.dp, PrivateShapeValues.dialog)
        assertEquals(16.dp, PrivateShapeValues.iconTile)
    }

    @Test
    fun innerCorner_subtractsThePadding() {
        val shape = innerCorner(PrivateShapeValues.card, 4.dp)
        assertEquals(CornerSize(20.dp), shape.topStart)
        assertEquals(CornerSize(20.dp), shape.bottomEnd)
    }

    @Test
    fun innerCorner_neverGoesNegative() {
        val shape = innerCorner(4.dp, 12.dp)
        assertEquals(CornerSize(0.dp), shape.topStart)
        assertEquals(CornerSize(0.dp), shape.bottomEnd)
    }
}
