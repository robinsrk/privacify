package dev.robin.privacify.pro.utils

/**
 * Extracts the text between a start marker line and an end marker line.
 *
 * Used by [ShellUtils.runCommandsWithFallbackOutput] to split the output of a
 * single shell invocation into per-command results. Lines before the start
 * marker (e.g. stale output from a previously timed-out command) are ignored.
 *
 * Visible for testing.
 */
internal fun extractMarkedSection(output: String, startMarker: String, endMarker: String): String {
    if (output.isEmpty()) return ""
    val result = StringBuilder()
    var collecting = false
    output.lineSequence().forEach { line ->
        val trimmed = line.trim()
        if (!collecting) {
            if (trimmed == startMarker) collecting = true
            return@forEach
        }
        if (trimmed == endMarker) return result.toString().trim('\n')
        result.append(line).append('\n')
    }
    return result.toString().trim('\n')
}
