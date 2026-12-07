package dev.robin.privacify.pro.root

internal fun parseSensorPrivacyOutput(output: String): Boolean =
    output.contains("enabled", ignoreCase = true) || output.contains("true", ignoreCase = true)

/** Returns null when the output does not describe a known sensor state. */
internal fun parseSensorStateOutput(output: String): Boolean? {
    val trimmed = output.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.contains("Unknown", ignoreCase = true) ||
        trimmed.contains("error", ignoreCase = true) ||
        trimmed.contains("exception", ignoreCase = true) ||
        trimmed.contains("usage", ignoreCase = true)
    ) {
        return null
    }
    return parseSensorPrivacyOutput(trimmed)
}

/**
 * `settings get secure location_mode` is authoritative: 0 means location is off.
 * Returns null when the value is not a known mode.
 */
internal fun parseLocationModeBlocked(locationModeOutput: String): Boolean? =
    when (locationModeOutput.trim()) {
        "0" -> true
        "1", "2", "3" -> false
        else -> null
    }

internal fun parseLocationBlockedState(locationModeOutput: String, cmdLocationOutput: String): Boolean {
    parseLocationModeBlocked(locationModeOutput)?.let { return it }
    val cmd = cmdLocationOutput.trim()
    if (cmd.isEmpty()) return false
    return !cmd.contains("true", ignoreCase = true)
}
