package dev.robin.privacify.ui.expressive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpressiveNavigationModelTest {

    // ---- navPresentation: tab routes -------------------------------------

    @Test
    fun navPresentation_home_isTabs() {
        assertEquals(ExpressiveNavPresentation.Tabs, navPresentation("home"))
    }

    @Test
    fun navPresentation_apps_isTabs() {
        assertEquals(ExpressiveNavPresentation.Tabs, navPresentation("apps"))
    }

    @Test
    fun navPresentation_appsWithQuery_isTabs() {
        assertEquals(ExpressiveNavPresentation.Tabs, navPresentation("apps?query=camera"))
    }

    @Test
    fun navPresentation_appsWithEncodedQuery_isTabs() {
        assertEquals(ExpressiveNavPresentation.Tabs, navPresentation("apps?query=camera%20mode"))
    }

    @Test
    fun navPresentation_analytics_isTabs() {
        assertEquals(ExpressiveNavPresentation.Tabs, navPresentation("analytics"))
    }

    @Test
    fun navPresentation_settings_isTabs() {
        assertEquals(ExpressiveNavPresentation.Tabs, navPresentation("settings"))
    }

    // ---- navPresentation: detail routes ----------------------------------

    @Test
    fun navPresentation_lockdown_isDetail() {
        assertEquals(ExpressiveNavPresentation.Detail("Lockdown"), navPresentation("lockdown"))
    }

    @Test
    fun navPresentation_hostsEditor_isDetail() {
        assertEquals(ExpressiveNavPresentation.Detail("Hosts editor"), navPresentation("hosts_editor"))
    }

    @Test
    fun navPresentation_sensorHistory_isDetail() {
        assertEquals(ExpressiveNavPresentation.Detail("Sensor history"), navPresentation("sensor_history"))
    }

    @Test
    fun navPresentation_exemptions_isDetail() {
        assertEquals(ExpressiveNavPresentation.Detail("Exemptions"), navPresentation("exemptions"))
    }

    @Test
    fun navPresentation_appList_isDetail() {
        assertEquals(ExpressiveNavPresentation.Detail("Apps"), navPresentation("app_list/risk/high"))
    }

    @Test
    fun navPresentation_appListPerm_isDetail() {
        assertEquals(ExpressiveNavPresentation.Detail("Apps"), navPresentation("app_list/perm/CAMERA"))
    }

    // ---- navPresentation: hidden -----------------------------------------

    @Test
    fun navPresentation_onboarding_isHidden() {
        assertEquals(ExpressiveNavPresentation.Hidden, navPresentation("onboarding"))
    }

    @Test
    fun navPresentation_unknown_isHidden() {
        assertEquals(ExpressiveNavPresentation.Hidden, navPresentation("definitely_not_a_route"))
    }

    @Test
    fun navPresentation_null_isHidden() {
        assertEquals(ExpressiveNavPresentation.Hidden, navPresentation(null))
    }

    // ---- parseAppsQuery --------------------------------------------------

    @Test
    fun parseAppsQuery_appsWithQuery_returnsQuery() {
        assertEquals("camera", parseAppsQuery("apps?query=camera"))
    }

    @Test
    fun parseAppsQuery_appsWithoutQuery_returnsNull() {
        assertNull(parseAppsQuery("apps"))
    }

    @Test
    fun parseAppsQuery_null_returnsNull() {
        assertNull(parseAppsQuery(null))
    }

    @Test
    fun parseAppsQuery_decodesUrlEncodedValue() {
        assertEquals("camera mode", parseAppsQuery("apps?query=camera%20mode"))
        assertEquals("a&b=c", parseAppsQuery("apps?query=a%26b%3Dc"))
        assertEquals("café", parseAppsQuery("apps?query=caf%C3%A9"))
    }

    // ---- appsRoute -------------------------------------------------------

    @Test
    fun appsRoute_nonBlankQuery_buildsQueryRoute() {
        assertEquals("apps?query=camera", appsRoute("camera"))
    }

    @Test
    fun appsRoute_null_isApps() {
        assertEquals("apps", appsRoute(null))
    }

    @Test
    fun appsRoute_blank_isApps() {
        assertEquals("apps", appsRoute(""))
        assertEquals("apps", appsRoute("   "))
    }

    @Test
    fun appsRoute_urlEncodesValue() {
        assertEquals("apps?query=camera%20mode", appsRoute("camera mode"))
    }

    // ---- round trip ------------------------------------------------------

    @Test
    fun appsRoute_roundTripsThroughParseAppsQuery() {
        val samples = listOf("camera", "camera mode", "a&b=c", "100%", "café", "a+b", "x?y=z", "a/b")
        samples.forEach { sample ->
            assertEquals(sample, parseAppsQuery(appsRoute(sample)))
        }
    }
}
