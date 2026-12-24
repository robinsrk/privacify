package dev.robin.privacify.presentation.analytics

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsInsightTest {

    @Test
    fun `no apps scanned`() {
        assertEquals(
            AnalyticsInsight(
                title = "No apps scanned yet",
                subtitle = "Installed apps will appear here after the first scan.",
                actionLabel = null,
                action = null,
            ),
            analyticsInsight(totalApps = 0, highRiskCount = 0, mediumRiskCount = 0, lowRiskCount = 0),
        )
    }

    @Test
    fun `one high risk app uses singular copy`() {
        assertEquals(
            AnalyticsInsight(
                title = "1 high-risk app needs a closer look",
                subtitle = "Review which sensitive permissions they can access.",
                actionLabel = "Review high-risk apps",
                action = AnalyticsInsightAction.HIGH_RISK,
            ),
            analyticsInsight(totalApps = 10, highRiskCount = 1, mediumRiskCount = 4, lowRiskCount = 5),
        )
    }

    @Test
    fun `multiple high risk apps use plural copy and win over medium risk`() {
        assertEquals(
            AnalyticsInsight(
                title = "6 high-risk apps need a closer look",
                subtitle = "Review which sensitive permissions they can access.",
                actionLabel = "Review high-risk apps",
                action = AnalyticsInsightAction.HIGH_RISK,
            ),
            analyticsInsight(totalApps = 117, highRiskCount = 6, mediumRiskCount = 5, lowRiskCount = 106),
        )
    }

    @Test
    fun `medium risk is reviewed when no high risk apps exist`() {
        assertEquals(
            AnalyticsInsight(
                title = "No high-risk apps found",
                subtitle = "5 medium-risk apps worth reviewing.",
                actionLabel = "Review medium-risk apps",
                action = AnalyticsInsightAction.MEDIUM_RISK,
            ),
            analyticsInsight(totalApps = 117, highRiskCount = 0, mediumRiskCount = 5, lowRiskCount = 112),
        )
    }

    @Test
    fun `one medium risk app uses singular copy`() {
        assertEquals(
            "1 medium-risk app worth reviewing.",
            analyticsInsight(totalApps = 3, highRiskCount = 0, mediumRiskCount = 1, lowRiskCount = 2).subtitle,
        )
    }

    @Test
    fun `all low risk needs no action`() {
        assertEquals(
            AnalyticsInsight(
                title = "Every app is low risk",
                subtitle = "106 apps checked. No high or medium risk apps found.",
                actionLabel = null,
                action = null,
            ),
            analyticsInsight(totalApps = 106, highRiskCount = 0, mediumRiskCount = 0, lowRiskCount = 106),
        )
    }
}
