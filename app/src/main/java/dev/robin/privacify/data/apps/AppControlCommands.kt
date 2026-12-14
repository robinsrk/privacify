package dev.robin.privacify.data.apps

object AppControlCommands {

	private val SENSOR_OPS = listOf(
		"CAMERA",
		"RECORD_AUDIO",
		"COARSE_LOCATION",
		"FINE_LOCATION",
		"BODY_SENSORS"
	)

	fun uninstall(packageName: String): String = "pm uninstall --user 0 $packageName"

	fun freeze(packageName: String): String = "pm disable-user --user 0 $packageName"

	fun unfreeze(packageName: String): String = "pm enable --user 0 $packageName"

	fun clearCache(packageName: String, sdkInt: Int): String =
		if (sdkInt >= 30) {
			"pm clear --cache-only $packageName"
		} else {
			"rm -rf /data/user/0/$packageName/cache/*"
		}

	fun clearData(packageName: String): String = "pm clear $packageName"

	fun forceStop(packageName: String): String = "am force-stop $packageName"

	fun install(apkPath: String): String = "pm install -r \"$apkPath\""

	fun installMultiple(apkPaths: List<String>): String =
		"pm install-multiple -r " + apkPaths.joinToString(" ") { "\"$it\"" }

	fun sensorAccess(packageName: String, blocked: Boolean): String {
		val mode = if (blocked) "ignore" else "allow"
		return SENSOR_OPS.joinToString("; ") { op ->
			"appops set $packageName $op $mode"
		}
	}

	fun revoke(packageName: String, permission: String): String =
		"pm revoke --user 0 $packageName $permission"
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
