package dev.robin.privacify.ui.expressive

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * How a navigation route should be presented by the floating navigation bar.
 *
 * * [Tabs] — one of the four top-level tab routes; the bar shows its moving-pill tab row.
 * * [Detail] — a secondary screen; the bar morphs into a back arrow plus a marquee [Detail.title].
 * * [Hidden] — no bar at all (full-screen onboarding, unknown or missing routes).
 */
sealed interface ExpressiveNavPresentation {
    /** Full-screen route or top-level tab: the bar shows the tab row. */
    data object Tabs : ExpressiveNavPresentation

    /** Secondary route: the bar shows a back arrow and the human-readable [title]. */
    data class Detail(val title: String) : ExpressiveNavPresentation

    /** Route gets no bar (onboarding, unknown, or `null`). */
    data object Hidden : ExpressiveNavPresentation
}

/** Route of the apps tab. */
const val AppsRoute: String = "apps"

/** Query-parameter name carried by [AppsQueryRoutePattern]. */
const val AppsQueryParameter: String = "query"

/** Registered route pattern for `apps?query={query}`. */
const val AppsQueryRoutePattern: String = "apps?query={query}"

/** Top-level tab routes rendered by the floating bar. */
private val TabRoutes = setOf("home", AppsRoute, "analytics", "settings")

/** Static detail routes mapped to their human-readable bar titles. */
private val DetailTitles = mapOf(
    "lockdown" to "Lockdown",
    "hosts_editor" to "Hosts editor",
    "sensor_history" to "Sensor history",
    "exemptions" to "Exemptions",
)

/** Prefix of parameterized app-list routes such as `app_list/risk/high`. */
private const val AppListRoutePrefix = "app_list"

/** Human-readable title for [AppListRoutePrefix] routes. */
const val AppListTitle: String = "Apps"

/** Route rendered full-screen with no floating bar. */
const val OnboardingRouteName: String = "onboarding"

/**
 * Maps a navigation [route] to its [ExpressiveNavPresentation].
 *
 * Accepts both concrete routes (`apps?query=camera`, `app_list/risk/high`) and registered
 * route patterns (`apps?query={query}`); query strings are stripped before matching.
 * Unknown or `null` routes map to [ExpressiveNavPresentation.Hidden].
 */
fun navPresentation(route: String?): ExpressiveNavPresentation {
    if (route.isNullOrBlank()) return ExpressiveNavPresentation.Hidden

    val path = route.substringBefore('?')

    return when {
        path in TabRoutes -> ExpressiveNavPresentation.Tabs
        path == OnboardingRouteName -> ExpressiveNavPresentation.Hidden
        path in DetailTitles -> ExpressiveNavPresentation.Detail(DetailTitles.getValue(path))
        path == AppListRoutePrefix || path.startsWith("$AppListRoutePrefix/") ->
            ExpressiveNavPresentation.Detail(AppListTitle)
        else -> ExpressiveNavPresentation.Hidden
    }
}

/**
 * Extracts the `query` parameter from an `apps?query=...` [route].
 *
 * Returns `null` when [route] is `null`, is not the apps route, has no `query` parameter,
 * or has an empty value. URL-encoded values are decoded (see [appsRoute]).
 */
fun parseAppsQuery(route: String?): String? {
    if (route.isNullOrBlank()) return null

    val path = route.substringBefore('?')
    if (path != AppsRoute) return null

    val querySection = route.substringAfter('?', missingDelimiterValue = "")
    if (querySection.isEmpty()) return null

    val rawValue = querySection
        .split('&')
        .firstOrNull { it.substringBefore('=') == AppsQueryParameter }
        ?.substringAfter('=', missingDelimiterValue = "")
        ?: return null

    if (rawValue.isEmpty()) return null
    return urlDecode(rawValue)
}

/**
 * Builds the apps route for an optional [query].
 *
 * `null` or blank [query] produces `"apps"`; a non-blank value produces
 * `"apps?query=<query>"` with the value URL-encoded so spaces and special characters
 * round-trip through [parseAppsQuery]. [AppsQueryRoutePattern] is the registered pattern.
 */
fun appsRoute(query: String?): String {
    if (query.isNullOrBlank()) return AppsRoute
    return "$AppsRoute?$AppsQueryParameter=${urlEncode(query)}"
}

/** UTF-8 URL-encodes [value], emitting `%20` for spaces so decoding never confuses `+`. */
private fun urlEncode(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

/** Lenient UTF-8 URL-decode; malformed sequences are returned verbatim. */
private fun urlDecode(value: String): String =
    try {
        URLDecoder.decode(value, Charsets.UTF_8.name())
    } catch (_: IllegalArgumentException) {
        value
    }
