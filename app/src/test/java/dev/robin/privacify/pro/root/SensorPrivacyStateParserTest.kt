package dev.robin.privacify.pro.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorPrivacyStateParserTest {

    @Test
    fun sensorPrivacyEnabledOutputIsBlocked() {
        assertEquals(true, parseSensorPrivacyOutput("Sensors: enabled"))
        assertEquals(true, parseSensorPrivacyOutput("true"))
        assertEquals(true, parseSensorPrivacyOutput("ENABLED"))
    }

    @Test
    fun sensorPrivacyDisabledOutputIsNotBlocked() {
        assertEquals(false, parseSensorPrivacyOutput("Sensors: disabled"))
        assertEquals(false, parseSensorPrivacyOutput("false"))
    }

    @Test
    fun blankOutputIsUnknown() {
        assertNull(parseSensorPrivacyOutput(""))
        assertNull(parseSensorPrivacyOutput("   "))
    }

    @Test
    fun unrecognizedOutputIsUnknownNotUnblocked() {
        // Regression: unknown output used to parse as `false`, which the
        // controller adopted as "the user turned the kill switch off".
        assertNull(parseSensorPrivacyOutput("unrecognized rom output"))
        assertNull(parseSensorStateOutput("unrecognized rom output"))
        assertNull(parseSensorStateOutput("garbage"))
    }

    @Test
    fun contradictoryOutputIsUnknown() {
        // "enabled: false" appears on some ROMs; guessing would flip intent.
        assertNull(parseSensorPrivacyOutput("enabled: false"))
        assertNull(parseSensorPrivacyOutput("disabled: true"))
    }

    @Test
    fun unknownSensorStateIsTriState() {
        assertNull(parseSensorStateOutput(""))
        assertNull(parseSensorStateOutput("Unknown sensor microphone"))
        assertNull(parseSensorStateOutput("Error: permission denied"))
        assertEquals(true, parseSensorStateOutput("Sensors: enabled"))
        assertEquals(false, parseSensorStateOutput("Sensors: disabled"))
    }

    @Test
    fun dumpsysSensorPrivacyState() {
        val bothBlocked = """
            sensors=[
              { sensor=1
                toggles={ toggle_type=1 state_type=1 } }
              { sensor=2
                toggles={ toggle_type=1 state_type=1 } }
            ]
        """.trimIndent()

        assertEquals(true, parseSensorPrivacyDumpsysState(bothBlocked, 1))
        assertEquals(true, parseSensorPrivacyDumpsysState(bothBlocked, 2))

        val micBlocked = """
            sensors=[
              { sensor=1
                toggles={ toggle_type=1 state_type=1 } }
              { sensor=2
                toggles={ toggle_type=1 state_type=2 } }
            ]
        """.trimIndent()

        assertEquals(true, parseSensorPrivacyDumpsysState(micBlocked, 1))
        assertEquals(false, parseSensorPrivacyDumpsysState(micBlocked, 2))
    }

    @Test
    fun dumpsysUnknownOrMissingSensorIsNull() {
        assertNull(parseSensorPrivacyDumpsysState("", 1))
        assertNull(parseSensorPrivacyDumpsysState("sensor=2 state_type=1", 1))
        assertNull(parseSensorPrivacyDumpsysState("sensor=1 state_type=3", 1))
    }

    @Test
    fun dumpsysDoesNotBorrowNextSensorState() {
        // A block without state_type must not take the next sensor's value.
        val oneMissing = """
            sensors=[
              { sensor=1 toggles={ toggle_type=1 } }
              { sensor=2 toggles={ toggle_type=1 state_type=2 } }
            ]
        """.trimIndent()
        assertNull(parseSensorPrivacyDumpsysState(oneMissing, 1))
        assertEquals(false, parseSensorPrivacyDumpsysState(oneMissing, 2))
    }

    @Test
    fun locationBlockedWhenModeOff() {
        assertTrue(parseLocationBlockedState("0", "false"))
    }

    @Test
    fun locationNotBlockedWhenModeOn() {
        assertFalse(parseLocationBlockedState("3", "false"))
        assertFalse(parseLocationBlockedState("2", "false"))
        assertFalse(parseLocationBlockedState("1", "false"))
    }

    @Test
    fun modeOffWinsEvenWhenCmdOutputDisagrees() {
        // Regression: an empty/failed `cmd location` used to hide a real
        // location_mode=0 block, so Auto Guard forgot the user's intent.
        assertTrue(parseLocationBlockedState("0", "true"))
        assertTrue(parseLocationBlockedState("0", ""))
    }

    @Test
    fun locationModeParsing() {
        assertEquals(true, parseLocationModeBlocked("0"))
        assertEquals(false, parseLocationModeBlocked("1"))
        assertEquals(false, parseLocationModeBlocked("2"))
        assertEquals(false, parseLocationModeBlocked("3"))
        assertNull(parseLocationModeBlocked("unknown"))
        assertNull(parseLocationModeBlocked(""))
    }

    @Test
    fun locationNotBlockedWhenModeUnknown() {
        assertFalse(parseLocationBlockedState("", ""))
    }

    @Test
    fun unreadableCmdLocationOutputIsNotBlocked() {
        // Regression: any output without "true" used to mean "blocked".
        assertFalse(parseLocationBlockedState("", "Error: permission denied"))
        assertFalse(parseLocationBlockedState("unknown", "garbage"))
    }
}
