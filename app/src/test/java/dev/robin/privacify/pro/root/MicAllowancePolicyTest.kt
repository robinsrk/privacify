package dev.robin.privacify.pro.root

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A call must never be mistaken for an idle recorder.
 *
 * `READ_PHONE_STATE` is intentionally not requested, so telephony can never
 * answer this question: [MicAllowancePolicy] reads the audio stack instead.
 */
class MicAllowancePolicyTest {

    @Test
    fun `telephony call mode counts as a call without a recording client`() {
        assertTrue(
            MicAllowancePolicy.isCallInProgress(
                audioMode = AudioManager.MODE_IN_CALL,
                recordingActive = false,
            ),
        )
    }

    @Test
    fun `voip call mode counts only while a recording client exists`() {
        assertTrue(
            MicAllowancePolicy.isCallInProgress(
                audioMode = AudioManager.MODE_IN_COMMUNICATION,
                recordingActive = true,
            ),
        )
        // The mode can stay stuck after a VoIP call ends; without a recorder it
        // must not keep the microphone released.
        assertFalse(
            MicAllowancePolicy.isCallInProgress(
                audioMode = AudioManager.MODE_IN_COMMUNICATION,
                recordingActive = false,
            ),
        )
    }

    @Test
    fun `normal and ringtone modes are never calls`() {
        assertFalse(MicAllowancePolicy.isCallInProgress(AudioManager.MODE_NORMAL, false))
        assertFalse(MicAllowancePolicy.isCallInProgress(AudioManager.MODE_RINGTONE, false))
        assertFalse(MicAllowancePolicy.isCallInProgress(null, false))
    }

    @Test
    fun `a call suspends both the idle debounce and the hard cap`() {
        assertEquals(
            MicAllowancePolicy.Expiry.NONE,
            MicAllowancePolicy.expiry(
                idleMs = 30_000,
                allowanceMs = 10 * 60_000,
                callActive = true,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `a recorder that is not a call still hits the hard cap`() {
        assertEquals(
            MicAllowancePolicy.Expiry.HARD_CAP,
            MicAllowancePolicy.expiry(
                idleMs = 0,
                allowanceMs = 61_000,
                callActive = false,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `a recorder that stopped is restored after the idle debounce`() {
        assertEquals(
            MicAllowancePolicy.Expiry.IDLE,
            MicAllowancePolicy.expiry(
                idleMs = 5_001,
                allowanceMs = 10_000,
                callActive = false,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `an active recorder below both limits keeps its allowance`() {
        assertEquals(
            MicAllowancePolicy.Expiry.NONE,
            MicAllowancePolicy.expiry(
                idleMs = 1_000,
                allowanceMs = 20_000,
                callActive = false,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `only a call survives the screen going off`() {
        assertTrue(MicAllowancePolicy.survivesScreenOff(callActive = true))
        assertFalse(MicAllowancePolicy.survivesScreenOff(callActive = false))
    }
}
