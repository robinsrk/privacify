package dev.robin.privacify.core.discount

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProDiscountTest {

    private val offerDay = LocalDate.of(2026, 12, 24)
    private val lastDay = LocalDate.of(2027, 1, 13)
    private val dayAfter = LocalDate.of(2027, 1, 14)

    @Test
    fun `offer is active from today through the end date`() {
        assertTrue(ProDiscount.isActive(offerDay))
        assertTrue(ProDiscount.isActive(lastDay))
    }

    @Test
    fun `offer is inactive the day after the end date`() {
        assertFalse(ProDiscount.isActive(dayAfter))
    }

    @Test
    fun `offer constants identify the promotion and link`() {
        assertEquals("pro_50_2026_12", ProDiscount.ID)
        assertEquals(50, ProDiscount.PERCENT)
        assertEquals("https://www.patreon.com/posts/privacify-159119797", ProDiscount.URL)
        assertEquals(LocalDate.of(2027, 1, 13), ProDiscount.ENDS_ON)
    }

    @Test
    fun `popup shows to a free user with completed onboarding`() {
        assertTrue(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = false,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup is hidden in pro builds`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = true,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = false,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup waits for onboarding to finish and leave the onboarding route`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = false,
                onOnboardingRoute = false,
                seen = false,
                today = offerDay,
            ),
        )
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = true,
                seen = false,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup is never repeated once seen`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = true,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup disappears after the offer expires`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = false,
                today = dayAfter,
            ),
        )
    }
}
