package dev.robin.privacify.presentation.home

/**
 * Subtitle for the dashboard score.
 *
 * The score is computed from the app permissions found by the last scan and
 * the state of the local kill switches; it is not a system integrity check, so
 * the wording must not claim that.
 */
fun dashboardStatusForScore(score: Int): String = when {
	score >= 90 -> "Low risk based on scanned app permissions."
	score >= 75 -> "Moderate risk detected. Review high permission apps."
	else -> "High risk detected. Lockdown recommended."
}
