package dev.robin.privacify.pro.root

import android.media.AudioManager
import android.telephony.TelephonyManager

/**
 * Call detection and allowance expiry for the microphone kill switch.
 *
 * `READ_PHONE_STATE` is deliberately not requested — a privacy app asking to
 * read call state to mute a microphone would be a poor trade — so
 * `TelephonyManager.callState` throws and the `PHONE_STATE` broadcast is never
 * delivered. Auto Guard therefore recognises a call from the audio stack:
 *
 *  - `MODE_IN_CALL` is set by telecom for the whole of a telephony call and
 *    cleared when it ends. Call audio is captured by the modem, so no
 *    `AudioRecord` client is guaranteed to exist and this mode alone has to be
 *    enough.
 *  - `MODE_IN_COMMUNICATION` is what VoIP apps set, but it can linger after
 *    they stop capturing. It only counts while a recording client is still
 *    attached, so a stuck mode cannot keep the microphone released.
 *
 * A live call suspends both expiry rules. That matters because a call turns the
 * screen off (proximity), drops its recording configurations when it switches
 * to the earpiece, and easily outlives the [MAX_TEMP_DISABLE_DURATION] cap.
 */
object MicAllowancePolicy {

    /** Why an active microphone allowance no longer applies. */
    enum class Expiry { NONE, IDLE, HARD_CAP }

    /**
     * True while a telephony or VoIP call owns the microphone.
     *
     * @param audioMode [AudioManager.getMode] or null when it could not be read.
     * @param recordingActive whether an app currently holds a recording client.
     */
    fun isCallInProgress(audioMode: Int?, recordingActive: Boolean): Boolean = when (audioMode) {
        AudioManager.MODE_IN_CALL -> true
        AudioManager.MODE_IN_COMMUNICATION -> recordingActive
        else -> false
    }

    /**
     * Decides whether a temporary microphone release has to end.
     *
     * A call outranks both limits: cutting the uplink in the middle of a call
     * is worse than holding the release open, and the allowance still ends when
     * the call does.
     */
    fun expiry(
        idleMs: Long,
        allowanceMs: Long,
        callActive: Boolean,
        debounceMs: Long,
        hardCapMs: Long,
    ): Expiry {
        if (callActive) return Expiry.NONE
        return when {
            allowanceMs > hardCapMs -> Expiry.HARD_CAP
            idleMs > debounceMs -> Expiry.IDLE
            else -> Expiry.NONE
        }
    }

    /**
     * The screen going off ends an allowance — a recorder that only starts once
     * the screen is off is exactly what Auto Guard is for — unless the release
     * is keeping a call audible.
     */
    fun survivesScreenOff(callActive: Boolean): Boolean = callActive

    /**
     * Whether a release may be *attempted* while the keyguard is secure.
     *
     * Android refuses every mic/camera privacy change while locked
     * (`SensorPrivacyServiceImpl.canChangeToggleSensorPrivacy` returns false and
     * the command still exits 0), so a write while locked normally cannot land.
     * A call is the one case worth trying: it is the moment the microphone has
     * to work and the moment the user cannot unlock to allow it. The Pro Xposed
     * bridge lifts exactly that guard for the microphone while a call is ringing
     * or in progress; without the bridge the attempt is a verified no-op that
     * leaves the state untouched.
     */
    fun canAttemptReleaseWhileLocked(callActive: Boolean): Boolean = callActive

    /**
     * Telephony call state, parsed from the root backend's `dumpsys` read.
     *
     * The audio stack cannot answer this question: while a call is *ringing* it
     * reports [AudioManager.MODE_NORMAL], and it only switches to
     * [AudioManager.MODE_IN_CALL] once the call is answered. An incoming call on
     * a locked phone is therefore invisible to [isCallInProgress] until it is
     * too late — SystemUI's "unblock microphone" prompt is already up and the
     * user is being asked to unlock to answer a call.
     *
     * `READ_PHONE_STATE` is still not requested; Auto Guard already runs a root
     * backend, and reading the call state through it costs one `dumpsys` line
     * instead of a telephony permission in a privacy app.
     */
    fun isTelephonyCallActive(callState: Int?): Boolean = when (callState) {
        TelephonyManager.CALL_STATE_RINGING,
        TelephonyManager.CALL_STATE_OFFHOOK,
        -> true

        else -> false
    }

    /** Every `mCallState` reported by `dumpsys telephony.registry`, one per SIM. */
    fun parseCallStates(dump: String): List<Int> =
        CALL_STATE_PATTERN.findAll(dump).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()

    private val CALL_STATE_PATTERN = Regex("""mCallState=(?:(\d+)|null)""")
}
