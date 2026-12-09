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
}

class ShellUtilsRunner : ShellRunner {
	override fun preference(): String = ShellUtils.shellTypePreference
	override fun isRootAvailable(): Boolean = try { ShellUtils.isRootAvailable() } catch (_: Exception) { false }
	override fun isShizukuReady(): Boolean = try { ShellUtils.isShizukuReady() } catch (_: Exception) { false }
	override fun run(command: String): String = try { ShellUtils.runCommandWithFallbackOutput(command) } catch (_: Exception) { "" }
}
