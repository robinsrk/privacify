package dev.robin.privacify.domain.lockdown

/**
 * Decides whether the hardware state actually matches the requested lockdown.
 *
 * Lockdown is only reported as active when all three sensors are verified
 * blocked, and only reported as lifted when all three are verified unblocked.
 * The device may be locked (sensor changes are deferred) or the shell may not
 * be ready, in which case the requested state is not yet real.
 */
object LockdownStatePolicy {
	fun isVerified(
		desiredActive: Boolean,
		micBlocked: Boolean,
		cameraBlocked: Boolean,
		locationBlocked: Boolean,
	): Boolean = if (desiredActive) {
		micBlocked && cameraBlocked && locationBlocked
	} else {
		!micBlocked && !cameraBlocked && !locationBlocked
	}
}
