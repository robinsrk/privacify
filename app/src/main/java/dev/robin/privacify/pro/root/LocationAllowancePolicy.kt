package dev.robin.privacify.pro.root

/**
 * Allowance rules for the location kill switch.
 *
 * The microphone and camera are blocked through sensor privacy, which lets
 * Auto Guard observe an app's request while the sensor is still blocked.
 * Location has no equivalent: the only global block is the master location
 * switch, and while it is off the location service does not report the app that
 * wants location. Two consequences drive this policy:
 *
 *  - The switch coming back on (the system "turn on location" prompt or Quick
 *    Settings) *is* the request. It must open an allowance instead of being
 *    healed straight back to blocked, or an app could never get location.
 *  - A poll gap is not evidence that use stopped. The location dump is polled
 *    every few seconds and the idle debounce is shorter than a missed poll, so
 *    expiry is always decided against a fresh "is it still in use" read.
 */
object LocationAllowancePolicy {

    /** Why an active location allowance no longer applies. */
    enum class Expiry { NONE, IDLE, HARD_CAP }

    /**
     * True when location is enabled while the kill switch is armed and no
     * allowance is open. That is the only signal a fully blocked device can
     * give that something wants location back.
     */
    fun treatsExternalEnableAsRequest(
        killIntent: Boolean,
        allowanceActive: Boolean,
        hardwareBlocked: Boolean,
    ): Boolean = killIntent && !allowanceActive && !hardwareBlocked

    /** True when an observed, active location request should open an allowance. */
    fun shouldGrant(
        killIntent: Boolean,
        allowanceActive: Boolean,
        inUse: Boolean,
    ): Boolean = killIntent && !allowanceActive && inUse

    /**
     * True when a persisted allowance has to be carried across a process
     * restart. A blocked master switch hides the app that wants location, so a
     * restart that re-blocked before detection could never recover a live
     * session; instead the allowance is restored and its expiry decides.
     */
    fun shouldRestoreAfterRestart(
        storedAllowance: Boolean,
        killIntent: Boolean,
        hardwareBlocked: Boolean,
    ): Boolean = storedAllowance && killIntent && !hardwareBlocked

    /**
     * True when unlocking should re-open the allowance for the app that was
     * using location when the screen went off. The screen-off rule drops every
     * allowance, and a blocked master switch hides further requests, so without
     * this the app would silently lose location until the user toggled the
     * switch by hand.
     */
    fun shouldResumeAfterUnlock(
        resumePackage: String?,
        focusedPackage: String?,
        killIntent: Boolean,
        allowanceActive: Boolean,
        hardwareBlocked: Boolean,
    ): Boolean = killIntent &&
        !allowanceActive &&
        hardwareBlocked &&
        resumePackage != null &&
        resumePackage == focusedPackage

    /**
     * True while a stored resume candidate may still bring location back. The
     * window bounds "screen went off mid-use, turned back on" so a candidate
     * cannot auto-enable location the next time the app is opened days later.
     */
    fun isResumeCandidateValid(
        resumePackage: String?,
        untilMs: Long,
        nowMs: Long,
    ): Boolean = resumePackage != null && nowMs <= untilMs

    /**
     * Decides whether a temporary location release has to end.
     *
     * An allowance is only cut after a fresh read confirms no app is using
     * location; the hard cap only applies to an idle allowance. Navigation that
     * keeps requesting location therefore outlives both limits.
     */
    fun expiry(
        readableNow: Boolean,
        inUseNow: Boolean,
        idleMs: Long,
        allowanceMs: Long,
        debounceMs: Long,
        hardCapMs: Long,
    ): Expiry {
        if (readableNow && inUseNow) return Expiry.NONE
        // An unreadable dump is not evidence that use stopped. Keep the
        // allowance, but never past the hard cap, so a permanently broken shell
        // cannot leave location open forever.
        return when {
            allowanceMs > hardCapMs -> Expiry.HARD_CAP
            !readableNow -> Expiry.NONE
            idleMs > debounceMs -> Expiry.IDLE
            else -> Expiry.NONE
        }
    }
}
