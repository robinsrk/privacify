package dev.robin.privacify.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomNavDestinationTest {

    @Test
    fun itemsAreNeverNullAfterColdClassInit() {
        // Regression: touching a destination before the sealed parent finished
        // initializing produced a list of nulls (CircularInitialization), which
        // crashed ExpressiveFloatingNavBar with an NPE.
        @Suppress("UNUSED_VARIABLE")
        val route = BottomNavDestination.HomeDestination.route

        val items = BottomNavDestination.items
        assertEquals(4, items.size)
        assertTrue(items.all { it.route.isNotBlank() })
        assertEquals(
            listOf("home", "apps", "analytics", "settings"),
            items.map { it.route }
        )
    }

    @Test
    fun itemsAreStableAcrossCalls() {
        assertEquals(
            BottomNavDestination.items.map { it.route },
            BottomNavDestination.items.map { it.route }
        )
    }
}
