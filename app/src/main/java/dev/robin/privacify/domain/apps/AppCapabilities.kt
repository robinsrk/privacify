package dev.robin.privacify.domain.apps

object AppCapabilities {
	fun resolve(
		preference: String,
		rootReady: Boolean?,
		shizukuReady: Boolean,
		sdkInt: Int,
	): AppControlCapabilities {
		val pref = preference.lowercase()
		val effective = when (pref) {
			"root" -> if (rootReady == true) ShellBackend.ROOT else ShellBackend.NONE
			"shizuku" -> if (shizukuReady) ShellBackend.SHIZUKU else ShellBackend.NONE
			else -> when {
				rootReady == true -> ShellBackend.ROOT
				shizukuReady -> ShellBackend.SHIZUKU
				else -> ShellBackend.NONE
			}
		}
		return AppControlCapabilities(
			preference = pref,
			rootReady = rootReady,
			shizukuReady = shizukuReady,
			effectiveBackend = effective,
			canClearCache = effective == ShellBackend.ROOT ||
				(effective == ShellBackend.SHIZUKU && sdkInt >= 30),
		)
	}
}
