package dev.robin.privacify.core.discount

import java.time.LocalDate

object ProDiscount {
    const val ID = "pro_50_2026_12"
    const val PERCENT = 50
    const val URL = "https://www.patreon.com/posts/privacify-159119797"
    val ENDS_ON: LocalDate = LocalDate.of(2027, 1, 13)

    fun isActive(today: LocalDate = LocalDate.now()): Boolean = !today.isAfter(ENDS_ON)

    fun shouldShowPopup(
        isPro: Boolean,
        onboardingCompleted: Boolean,
        onOnboardingRoute: Boolean,
        seen: Boolean,
        today: LocalDate = LocalDate.now(),
    ): Boolean = !isPro && onboardingCompleted && !onOnboardingRoute && !seen && isActive(today)
}
