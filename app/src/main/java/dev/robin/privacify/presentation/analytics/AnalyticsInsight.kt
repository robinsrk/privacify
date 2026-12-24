package dev.robin.privacify.presentation.analytics

enum class AnalyticsInsightAction {
    HIGH_RISK,
    MEDIUM_RISK,
}

data class AnalyticsInsight(
    val title: String,
    val subtitle: String,
    val actionLabel: String?,
    val action: AnalyticsInsightAction?,
)

fun analyticsInsight(
    totalApps: Int,
    highRiskCount: Int,
    mediumRiskCount: Int,
    lowRiskCount: Int,
): AnalyticsInsight = when {
    totalApps == 0 -> AnalyticsInsight(
        title = "No apps scanned yet",
        subtitle = "Installed apps will appear here after the first scan.",
        actionLabel = null,
        action = null,
    )
    highRiskCount > 0 -> AnalyticsInsight(
        title = if (highRiskCount == 1) {
            "1 high-risk app needs a closer look"
        } else {
            "$highRiskCount high-risk apps need a closer look"
        },
        subtitle = "Review which sensitive permissions they can access.",
        actionLabel = "Review high-risk apps",
        action = AnalyticsInsightAction.HIGH_RISK,
    )
    mediumRiskCount > 0 -> AnalyticsInsight(
        title = "No high-risk apps found",
        subtitle = if (mediumRiskCount == 1) {
            "1 medium-risk app worth reviewing."
        } else {
            "$mediumRiskCount medium-risk apps worth reviewing."
        },
        actionLabel = "Review medium-risk apps",
        action = AnalyticsInsightAction.MEDIUM_RISK,
    )
    else -> AnalyticsInsight(
        title = "Every app is low risk",
        subtitle = if (lowRiskCount == 1) {
            "1 app checked. No high or medium risk apps found."
        } else {
            "$lowRiskCount apps checked. No high or medium risk apps found."
        },
        actionLabel = null,
        action = null,
    )
}
