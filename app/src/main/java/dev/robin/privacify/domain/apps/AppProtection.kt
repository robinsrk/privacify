package dev.robin.privacify.domain.apps

enum class AppAction { UNINSTALL, FREEZE, CLEAR_DATA, CLEAR_CACHE, FORCE_STOP, SENSOR, REVOKE, INSTALL, EXPORT, OPEN_INFO }

data class ProtectionContext(
	val selfPackage: String,
	val launcherPackage: String?,
	val criticalPackages: Set<String> = DEFAULT_CRITICAL,
) {
	companion object {
		val DEFAULT_CRITICAL = setOf(
			"android",
			"com.android.systemui",
			"com.android.settings",
			"com.android.phone",
			"com.android.permissioncontroller",
		)
	}
}

fun isActionBlocked(packageName: String, action: AppAction, context: ProtectionContext): Boolean {
	val mutating = action != AppAction.EXPORT && action != AppAction.OPEN_INFO
	if (!mutating) return false
	return packageName == context.selfPackage ||
		packageName == context.launcherPackage ||
		packageName in context.criticalPackages
}
