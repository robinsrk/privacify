package dev.robin.privacify.pro.root

import android.media.AudioManager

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
}
