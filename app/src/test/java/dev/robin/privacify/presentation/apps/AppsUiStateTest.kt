package dev.robin.privacify.presentation.apps

import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsUiStateTest {

    private val bank = AppPrivacyInfo(
        packageName = "com.bank",
        appName = "Bank",
        riskLevel = AppRiskLevel.High,
        permissionsSummary = "Camera",
        permissionIcons = listOf("photo_camera"),
    )
    private val messenger = AppPrivacyInfo(
        packageName = "com.messenger",
        appName = "Messenger",
        riskLevel = AppRiskLevel.High,
        permissionsSummary = "Mic",
        permissionIcons = listOf("mic"),
    )
    private val notes = AppPrivacyInfo(
        packageName = "com.notes",
        appName = "Notes",
        riskLevel = AppRiskLevel.Low,
        permissionsSummary = "No sensitive permissions granted",
        permissionIcons = emptyList(),
    )
    private val apps = listOf(bank, messenger, notes)

    @Test
    fun `counts cover all apps when query is blank`() {
        val state = AppsUiState(apps = apps)
        assertEquals(3, state.countFor(RiskFilter.All))
        assertEquals(2, state.countFor(RiskFilter.High))
        assertEquals(0, state.countFor(RiskFilter.Medium))
        assertEquals(1, state.countFor(RiskFilter.Low))
    }

    @Test
    fun `counts follow the query before applying the active filter`() {
        val state = AppsUiState(apps = apps, query = "messenger", filter = RiskFilter.Medium)
        assertEquals(1, state.countFor(RiskFilter.All))
        assertEquals(1, state.countFor(RiskFilter.High))
        assertEquals(0, state.countFor(RiskFilter.Medium))
        assertEquals(0, state.countFor(RiskFilter.Low))
        assertTrue(state.filteredApps.isEmpty())
    }

    @Test
    fun `search also matches permission summary`() {
        val state = AppsUiState(apps = apps, query = "camera")
        assertEquals(listOf(bank), state.queryMatchedApps)
        assertEquals(1, state.countFor(RiskFilter.High))
        assertEquals(1, state.countFor(RiskFilter.All))
    }

    @Test
    fun `filtered apps apply risk filter after query matching`() {
        assertEquals(
            listOf(bank, messenger),
            AppsUiState(apps = apps, filter = RiskFilter.High).filteredApps,
        )
    }
}
