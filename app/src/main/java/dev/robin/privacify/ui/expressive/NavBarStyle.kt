package dev.robin.privacify.ui.expressive

/**
 * Visual treatment of the bottom navigation bar.
 *
 * * [STANDARD] is the full-width Material 3 flexible navigation bar.
 * * [IOS] is a floating translucent glass capsule with a sliding selection pill
 *   and spring-animated icons.
 */
enum class NavBarStyle(val prefValue: String, val label: String) {
    STANDARD("standard", "Standard"),
    IOS("ios", "iOS"),
}

/**
 * Parses a persisted navigation-bar style string.
 *
 * Case-insensitive and trimmed; missing, blank or unknown values fall back to
 * [NavBarStyle.STANDARD].
 */
fun parseNavBarStyle(value: String?): NavBarStyle {
    val normalized = value?.trim()?.lowercase().orEmpty()
    return NavBarStyle.entries.firstOrNull { it.prefValue == normalized } ?: NavBarStyle.STANDARD
}
