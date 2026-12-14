package dev.robin.privacify.data.apps

import dev.robin.privacify.pro.utils.ShellUtils

/**
 * The privileged backend as the app-control engine sees it.
 *
 * Everything that runs a command goes through `ShellUtils`, so the user's shell
 * preference, the root/Shizuku fallback and the per-command timeouts are never
 * re-implemented here.
 */
interface ShellRunner {
	fun preference(): String
	fun isRootAvailable(): Boolean
	fun isShizukuReady(): Boolean
	fun run(command: String): String

	/**
	 * Drops the cached root answer so the next [isRootAvailable] really probes.
	 *
	 * Used when the user explicitly asks to check root: a grant that arrived after
	 * a failed probe must not be masked by the cache.
	 */
	fun invalidateRootCache() = Unit
}

class ShellUtilsRunner : ShellRunner {
	override fun preference(): String = ShellUtils.shellTypePreference
	override fun isRootAvailable(): Boolean = try { ShellUtils.isRootAvailable() } catch (_: Exception) { false }
	override fun invalidateRootCache() {
		try {
			ShellUtils.invalidateRootCache()
		} catch (_: Exception) {
			// Nothing cached to drop.
		}
	}
	override fun isShizukuReady(): Boolean = try { ShellUtils.isShizukuReady() } catch (_: Exception) { false }
	override fun run(command: String): String = try { ShellUtils.runCommandWithFallbackOutput(command) } catch (_: Exception) { "" }
}
