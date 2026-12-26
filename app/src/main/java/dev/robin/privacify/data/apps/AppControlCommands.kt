package dev.robin.privacify.data.apps

object AppControlCommands {

	private val SENSOR_OPS = listOf(
		"CAMERA",
		"RECORD_AUDIO",
		"COARSE_LOCATION",
		"FINE_LOCATION",
		"BODY_SENSORS"
	)

	/**
	 * Quotes one argument for a POSIX shell.
	 *
	 * Every dynamic argument (package name, permission, APK path) passes through
	 * here so a name containing spaces, quotes, `$()` or backticks is data, never
	 * shell syntax.
	 */
	fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

	fun uninstall(packageName: String): String =
		"pm uninstall --user 0 ${shellQuote(packageName)}"

	fun freeze(packageName: String): String =
		"pm disable-user --user 0 ${shellQuote(packageName)}"

	fun unfreeze(packageName: String): String =
		"pm enable --user 0 ${shellQuote(packageName)}"

	fun clearCache(packageName: String, sdkInt: Int): String =
		if (sdkInt >= 30) {
			"pm clear --cache-only ${shellQuote(packageName)}"
		} else {
			"rm -rf ${shellQuote("/data/user/0/$packageName/cache")}/*"
		}

	fun clearData(packageName: String): String =
		"pm clear ${shellQuote(packageName)}"

	fun forceStop(packageName: String): String =
		"am force-stop ${shellQuote(packageName)}"

	fun install(apkPath: String): String =
		"pm install -r ${shellQuote(apkPath)}"

	fun installMultiple(apkPaths: List<String>): String =
		"pm install-multiple -r " + apkPaths.joinToString(" ") { shellQuote(it) }

	fun sensorAccess(packageName: String, blocked: Boolean): String {
		val mode = if (blocked) "ignore" else "allow"
		val quotedPackage = shellQuote(packageName)
		return SENSOR_OPS.joinToString("; ") { op ->
			"appops set $quotedPackage $op $mode"
		}
	}

	fun sensorAccessState(packageName: String): String =
		"appops get ${shellQuote(packageName)} CAMERA"

	fun revoke(packageName: String, permission: String): String =
		"pm revoke --user 0 ${shellQuote(packageName)} ${shellQuote(permission)}"
}

sealed interface PmOutcome {
	data object Success : PmOutcome
	data class Failure(val reason: String) : PmOutcome
	data object Unknown : PmOutcome
}

fun parsePmOutcome(output: String): PmOutcome {
	val line = output.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
		?: return PmOutcome.Unknown

	return when {
		line.startsWith("Success") -> PmOutcome.Success
		line.startsWith("Failure") -> {
			val reason = line.removePrefix("Failure").trim().removeSurrounding("[", "]").trim()
			PmOutcome.Failure(reason)
		}
		else -> PmOutcome.Unknown
	}
}

enum class AppOpsMode { IGNORE, ALLOW, DEFAULT, UNKNOWN }

fun parseAppOpsMode(output: String): AppOpsMode {
	val line = output.lineSequence().firstOrNull { it.isNotBlank() }
		?: return AppOpsMode.UNKNOWN

	val colon = line.indexOf(':')
	if (colon < 0) return AppOpsMode.UNKNOWN

	return when (line.substring(colon + 1).substringBefore(';').trim().lowercase()) {
		"ignore" -> AppOpsMode.IGNORE
		"allow" -> AppOpsMode.ALLOW
		"default" -> AppOpsMode.DEFAULT
		else -> AppOpsMode.UNKNOWN
	}
}
