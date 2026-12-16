package dev.robin.privacify.pro.root

import android.media.AudioManager
import android.telephony.TelephonyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A call must never be mistaken for an idle recorder.
 *
 * `READ_PHONE_STATE` is intentionally not requested, so the audio stack is the
 * in-process signal and the call state comes from Auto Guard's root backend.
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

    @Test
    fun `a release is attempted while locked only during a call`() {
        // The platform refuses mic toggles while the keyguard is secure, so a
        // locked release is only worth attempting when the Xposed bridge can
        // let it through — that is, during a call.
        assertTrue(MicAllowancePolicy.canAttemptReleaseWhileLocked(callActive = true))
        assertFalse(MicAllowancePolicy.canAttemptReleaseWhileLocked(callActive = false))
    }

    @Test
    fun `a ringing call counts as a telephony call`() {
        // The ring is the moment that matters: the microphone has to work and
        // the user cannot unlock to allow it. Audio mode is still MODE_NORMAL
        // here, so this is the only signal that sees the call.
        assertTrue(
            MicAllowancePolicy.isTelephonyCallActive(TelephonyManager.CALL_STATE_RINGING),
        )
        assertTrue(
            MicAllowancePolicy.isTelephonyCallActive(TelephonyManager.CALL_STATE_OFFHOOK),
        )
    }

    @Test
    fun `no call is not a telephony call`() {
        assertFalse(MicAllowancePolicy.isTelephonyCallActive(TelephonyManager.CALL_STATE_IDLE))
        assertFalse(MicAllowancePolicy.isTelephonyCallActive(null))
    }

    @Test
    fun `call states are read from a dual SIM registry dump`() {
        val dump = """
                Phone: 0
                    mCallState=0
                Phone: 1
                    mCallState=1
        """.trimIndent()
        assertEquals(listOf(0, 1), MicAllowancePolicy.parseCallStates(dump))
    }

    @Test
    fun `a registry dump without states yields nothing`() {
        assertEquals(emptyList<Int>(), MicAllowancePolicy.parseCallStates(""))
        assertEquals(emptyList<Int>(), MicAllowancePolicy.parseCallStates("mCallState=null"))
    }
}
