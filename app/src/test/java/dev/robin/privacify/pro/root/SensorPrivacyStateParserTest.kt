package dev.robin.privacify.pro.root

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorPrivacyStateParserTest {

    @Test
    fun sensorPrivacyEnabledOutputIsBlocked() {
        assertTrue(parseSensorPrivacyOutput("Sensors: enabled"))
        assertTrue(parseSensorPrivacyOutput("true"))
        assertTrue(parseSensorPrivacyOutput("ENABLED"))
    }

    @Test
    fun sensorPrivacyDisabledOutputIsNotBlocked() {
        assertFalse(parseSensorPrivacyOutput("Sensors: disabled"))
        assertFalse(parseSensorPrivacyOutput("false"))
        assertFalse(parseSensorPrivacyOutput(""))
    }

    @Test
    fun unknownOutputIsNotBlocked() {
        assertFalse(parseSensorPrivacyOutput("unrecognized rom output"))
    }

    @Test
    fun unknownSensorStateIsTriState() {
        assertNull(parseSensorStateOutput(""))
        assertNull(parseSensorStateOutput("Unknown sensor microphone"))
        assertNull(parseSensorStateOutput("Error: permission denied"))
        assertTrue(parseSensorStateOutput("Sensors: enabled") == true)
        assertFalse(parseSensorStateOutput("Sensors: disabled") == true)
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
        assertTrue(parseLocationModeBlocked("0") == true)
        assertFalse(parseLocationModeBlocked("1") == true)
        assertFalse(parseLocationModeBlocked("2") == true)
        assertFalse(parseLocationModeBlocked("3") == true)
        assertNull(parseLocationModeBlocked("unknown"))
        assertNull(parseLocationModeBlocked(""))
    }

    @Test
    fun locationNotBlockedWhenModeUnknown() {
        assertFalse(parseLocationBlockedState("", ""))
    }
}
