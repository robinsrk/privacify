package dev.robin.privacify.pro.root

/**
 * Parses `dumpsys` output to find *real, active* sensor clients.
 *
 * The service used to treat any occurrence of the foreground package name in
 * `dumpsys location` as location usage. That matched unrelated sections such as
 * "Emergency Bypass Allow Packages" and produced permanent STARTED/STOPPED
 * churn. Likewise, a camera availability callback fires whenever the camera is
 * blocked by our own kill switch (ROM face-unlock services connect and
 * disconnect), so
 * only active camera clients reported by the camera service count as usage.
 */

private val PACKAGE_REGEX = Regex("""\.?[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)*""")

/** Packages that are part of the OS or a always-on system service. */
private val SYSTEM_PACKAGES = setOf(
    "android",
    "com.android.phone",
    "com.android.shell",
    "com.android.systemui",
    "com.google.android.gms",
    "com.google.android.as",
    "com.google.android.location",
    "co.aospa.sense"
)

internal fun isValidForegroundPackage(pkg: String?): Boolean {
    if (pkg.isNullOrBlank()) return false
    return PACKAGE_REGEX.matchEntire(pkg.trim()) != null
}

private fun isUserPackage(pkg: String): Boolean {
    val lower = pkg.lowercase()
    return lower !in SYSTEM_PACKAGES &&
        !lower.startsWith("com.google.android.gsf") &&
        !lower.contains("systemui")
}

/**
 * Returns user packages that currently hold an active location request.
 * Lines marked `(inactive)` and system providers are ignored.
 */
internal fun extractActiveLocationPackages(dumpsysOutput: String): List<String> {
    val result = linkedSetOf<String>()
    for (line in dumpsysOutput.lineSequence()) {
        if (!line.contains("Request[")) continue
        if (line.contains("(inactive)", ignoreCase = true)) continue

        val uidAndPackage = Regex("""^\s*(\d+)\/([a-zA-Z0-9._]+)""").find(line) ?: continue
        val uid = uidAndPackage.groupValues[1]
        val pkg = uidAndPackage.groupValues[2]
        if (uid == "1000" || uid == "0") continue // system uid
        if (isValidForegroundPackage(pkg) && isUserPackage(pkg)) {
            result.add(pkg)
        }
    }
    return result.toList()
}

/**
 * Packages that recently tried to connect to the camera, from the camera
 * service event log. This lets Auto Guard unblock the camera immediately when
 * an app opens it, instead of waiting for the system sensor-use dialog to
 * time out.
 */
internal fun extractRecentCameraRequesters(dumpsysOutput: String, nowMillis: Long): List<String> {
    val format = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US)
    val calendar = java.util.Calendar.getInstance()
    val result = linkedSetOf<String>()
    val connectRegex = Regex("""^(\d{2}-\d{2} \d{2}:\d{2}:\d{2})\s*:\s*CONNECT device \d+ client for package ([a-zA-Z0-9._]+)""")

    for (line in dumpsysOutput.lineSequence()) {
        val match = connectRegex.find(line.trim()) ?: continue
        try {
            val parsed = format.parse(match.groupValues[1]) ?: continue
            calendar.time = parsed
            calendar.set(java.util.Calendar.YEAR, java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
            var whenMs = calendar.timeInMillis
            // Handle the year boundary: a parsed date in the future is from last year.
            if (whenMs - nowMillis > 24 * 60 * 60 * 1000L) {
                calendar.add(java.util.Calendar.YEAR, -1)
                whenMs = calendar.timeInMillis
            }
            val age = nowMillis - whenMs
            if (age in 0..15_000L) {
                val pkg = match.groupValues[2]
                if (isValidForegroundPackage(pkg) && isUserPackage(pkg)) result.add(pkg)
            }
        } catch (_: Exception) {
        }
    }
    return result.toList()
}

/**
 * Returns user packages listed in `Active Camera Clients`. The camera service
 * events log is deliberately ignored: it contains historical connect events
 * from ROM face-unlock services that are not active clients.
 */
internal fun extractActiveCameraPackages(dumpsysOutput: String): List<String> {
    val markerIndex = dumpsysOutput.indexOf("Active Camera Clients:")
    if (markerIndex < 0) return emptyList()
    val after = dumpsysOutput.substring(markerIndex + "Active Camera Clients:".length)
    val open = after.indexOf('[')
    val close = if (open >= 0) after.indexOf(']', open + 1) else -1
    if (open < 0 || close < open) return emptyList()

    val clients = after.substring(open + 1, close)
    val result = linkedSetOf<String>()
    // Client labels such as "Camera" are component names, not packages; only
    // dotted names identify an app that can be logged or exempted.
    val clientPackageRegex = Regex("""[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+""")
    clientPackageRegex.findAll(clients).forEach { match ->
        val pkg = match.value
        if (isUserPackage(pkg)) result.add(pkg)
    }
    return result.toList()
}
