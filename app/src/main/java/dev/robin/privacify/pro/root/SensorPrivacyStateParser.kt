package dev.robin.privacify.pro.root

/**
 * Parses the output of `cmd sensor_privacy get-state`.
 *
 * Returns `true` when the sensor is blocked and `false` when it is available.
 * Returns `null` when the output cannot be interpreted: an unreadable value
 * must never be mistaken for "unblocked", otherwise the controller could adopt
 * `false` as the user's kill-switch intent and silently disable protection.
 */
internal fun parseSensorPrivacyOutput(output: String): Boolean? {
    val lower = output.trim().lowercase()
    if (lower.isEmpty()) return null

    val saysEnabled = ENABLED_PATTERN.containsMatchIn(lower)
    val saysDisabled = DISABLED_PATTERN.containsMatchIn(lower)
    return when {
        saysEnabled && !saysDisabled -> true
        saysDisabled && !saysEnabled -> false
        // Neither token, or contradictory tokens ("enabled: false"): unknown.
        else -> null
    }
}

/**
 * Parses `dumpsys sensor_privacy`, the only state source that works on every
 * Android 12+ ROM (many do not implement `cmd sensor_privacy get-state`).
 *
 * Sensor ids are stable: 1 = microphone, 2 = camera. `state_type=1` means
 * privacy is enabled (sensor blocked), `state_type=2` means allowed.
 *
 * @return true when the sensor is blocked, false when allowed, null when the
 *   sensor entry is missing or unreadable.
 */
internal fun parseSensorPrivacyDumpsysState(output: String, sensorId: Int): Boolean? {
    if (output.isBlank()) return null
    // Stop at the next `sensor=` entry: a sensor block without a state_type
    // must not borrow the following sensor's value.
    val pattern = Regex("""sensor=$sensorId(?!\d)(?:(?!sensor=\d)[\s\S])*?state_type=(\d+)""")
    val match = pattern.find(output) ?: return null
    return when (match.groupValues[1]) {
        "1" -> true
        "2" -> false
        else -> null
    }
}

/** Returns null when the output does not describe a known sensor state. */
internal fun parseSensorStateOutput(output: String): Boolean? {
    val trimmed = output.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.contains("Unknown", ignoreCase = true) ||
        trimmed.contains("error", ignoreCase = true) ||
        trimmed.contains("exception", ignoreCase = true) ||
        trimmed.contains("usage", ignoreCase = true) ||
        trimmed.contains("permission", ignoreCase = true) ||
        trimmed.contains("denied", ignoreCase = true)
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
    val cmd = cmdLocationOutput.trim().lowercase()
    return when {
        cmd.contains("false") -> true
        cmd.contains("true") -> false
        // Unreadable output is not evidence of a block.
        else -> false
    }
}

private val ENABLED_PATTERN = Regex("""\b(true|enabled|on|1)\b""")
private val DISABLED_PATTERN = Regex("""\b(false|disabled|off|0)\b""")
