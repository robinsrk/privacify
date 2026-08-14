package dev.robin.privacify.pro.root

internal fun parseSensorPrivacyOutput(output: String): Boolean =
    output.contains("enabled", ignoreCase = true) || output.contains("true", ignoreCase = true)

internal fun parseLocationBlockedState(locationModeOutput: String, cmdLocationOutput: String): Boolean {
    if (locationModeOutput.isBlank() || cmdLocationOutput.isBlank()) return false
    val isLocationOn = locationModeOutput == "3" || locationModeOutput == "2" || locationModeOutput == "1"
    val cmdSaysOn = cmdLocationOutput.contains("true", ignoreCase = true)
    return !isLocationOn && !cmdSaysOn
}