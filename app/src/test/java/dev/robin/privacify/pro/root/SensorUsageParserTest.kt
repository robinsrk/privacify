package dev.robin.privacify.pro.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorUsageParserTest {

    @Test
    fun inactiveLocationRequestsAreNotUsage() {
        val dump = """
            Location Manager State:
            Emergency Bypass Allow Packages:
              com.google.android.gms[.thunderbird]
            passive provider:
              service: unregistered
              listeners:
                10270/com.google.android.gms[fused_location_provider]/47B5FA79 Request[@+24855d3h14m7s806ms BALANCED] (inactive)
                1000/android[SensorNotificationService]/1988E2CF Request[PASSIVE] (inactive)
        """.trimIndent()

        assertTrue(extractActiveLocationPackages(dump).isEmpty())
    }

    @Test
    fun onlyActiveUserLocationRequestsAreUsage() {
        val dump = """
            passive provider:
              listeners:
                1000/android[SensorNotificationService]/1988E2CF Request[PASSIVE] (inactive)
                10270/com.google.android.gms[fused_location_provider]/47B Request[BALANCED] (inactive)
                10345/com.example.maps/MapsLocationListener/1A2B Request[+1m0s0ms HIGH_ACCURACY]
        """.trimIndent()

        assertEquals(listOf("com.example.maps"), extractActiveLocationPackages(dump))
    }

    @Test
    fun systemPackagesAreIgnoredEvenWhenActive() {
        val dump = """
            gps provider:
              listeners:
                1000/android[GnssService]/7F0F Request[PASSIVE]
                10270/com.google.android.gms[fused_location_provider]/47B Request[BALANCED]
                10123/com.whatsapp/ProviderRequest/1 Request[PASSIVE]
        """.trimIndent()

        assertEquals(listOf("com.whatsapp"), extractActiveLocationPackages(dump))
    }

    @Test
    fun emptyCameraClientListIsNotUsage() {
        val dump = """
            Active Camera Clients:
            []
            Allowed user IDs: 0
        """.trimIndent()

        assertTrue(extractActiveCameraPackages(dump).isEmpty())
    }

    @Test
    fun activeCameraClientsExcludeSystemCameraServices() {
        val dump = """
            Active Camera Clients:
            [Client[com.example.camera#0], Client[co.aospa.sense#1]]
            Active Client listener PIDs: 1847, 29810

            == Camera service events log (most recent at top): ==
              11-26 21:40:49 : DISCONNECT device 1 client for package co.aospa.sense (PID 4809)
        """.trimIndent()

        val pkgs = extractActiveCameraPackages(dump)
        assertTrue(pkgs.contains("com.example.camera"))
        assertFalse(pkgs.contains("co.aospa.sense"))
        assertFalse(pkgs.any { it.contains("sense") })
    }

    @Test
    fun bareNamesAreNotCameraClientPackages() {
        val dump = """
            Active Camera Clients:
            [Camera, Client[com.example.camera#0]]
        """.trimIndent()

        assertEquals(listOf("com.example.camera"), extractActiveCameraPackages(dump))
    }

    @Test
    fun recentCameraConnectRequestsAreExtracted() {
        val now = System.currentTimeMillis()
        val fmt = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US)
        val recent = fmt.format(java.util.Date(now - 2_000))
        val old = fmt.format(java.util.Date(now - 120_000))
        val dump = """
            Active Camera Clients:
            []

            == Camera service events log (most recent at top): ==
              $recent : CONNECT device 4 client for package com.android.camera (PID 21256)
              $old : CONNECT device 1 client for package co.aospa.sense (PID 4809)
        """.trimIndent()

        assertEquals(listOf("com.android.camera"), extractRecentCameraRequesters(dump, now))
    }

    @Test
    fun staleCameraConnectRequestsAreIgnored() {
        val now = System.currentTimeMillis()
        val fmt = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US)
        val old = fmt.format(java.util.Date(now - 120_000))
        val dump = """
            == Camera service events log (most recent at top): ==
              $old : CONNECT device 4 client for package com.android.camera (PID 21256)
        """.trimIndent()

        assertTrue(extractRecentCameraRequesters(dump, now).isEmpty())
    }

    @Test
    fun malformedForegroundPackagesAreRejected() {
        assertFalse(isValidForegroundPackage("NotificationShade}"))
        assertFalse(isValidForegroundPackage("com.android.camera/"))
        assertFalse(isValidForegroundPackage(null))
        assertTrue(isValidForegroundPackage("com.android.camera"))
        assertTrue(isValidForegroundPackage(".thunderbird"))
    }
}
