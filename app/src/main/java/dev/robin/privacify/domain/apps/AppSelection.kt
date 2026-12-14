package dev.robin.privacify.domain.apps

data class FreezePlan(val freeze: Boolean, val packages: List<String>)

/**
 * Decides what a freeze request over [selected] apps should actually do.
 *
 * A mixed selection freezes only the apps that are still enabled; a selection where every
 * app is already frozen unfreezes all of them. An empty or unknown selection produces no plan.
 */
fun freezePlan(apps: List<AppPrivacyInfo>, selected: Set<String>): FreezePlan? {
	val targets = apps.filter { it.packageName in selected }
	if (targets.isEmpty()) return null
	return if (targets.all { !it.enabled }) {
		FreezePlan(freeze = false, packages = targets.map { it.packageName })
	} else {
		val enabled = targets.filter { it.enabled }.map { it.packageName }
		if (enabled.isEmpty()) null else FreezePlan(freeze = true, packages = enabled)
	}
}
