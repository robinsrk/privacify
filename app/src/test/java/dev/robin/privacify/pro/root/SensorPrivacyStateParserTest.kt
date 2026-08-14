package dev.robin.privacify.pro.root

import org.junit.Assert.assertFalse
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
    fun locationBlockedWhenModeOffAndCmdOff() {
        assertTrue(parseLocationBlockedState("0", "false"))
    }

    @Test
    fun locationNotBlockedWhenModeOn() {
        assertFalse(parseLocationBlockedState("3", "false"))
        assertFalse(parseLocationBlockedState("2", "false"))
        assertFalse(parseLocationBlockedState("1", "false"))
    }

    @Test
    fun locationNotBlockedWhenCmdSaysOn() {
        assertFalse(parseLocationBlockedState("0", "true"))
    }

    @Test
    fun locationNotBlockedWhenModeUnknown() {
        assertFalse(parseLocationBlockedState("", ""))
    }
}