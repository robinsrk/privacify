package dev.robin.privacify.domain.apps

enum class UninstallMode { DIALOG, SHELL }

object AppControlPolicy {
	fun uninstallMode(capabilities: AppControlCapabilities): UninstallMode =
		if (capabilities.effectiveBackend == ShellBackend.NONE) UninstallMode.DIALOG else UninstallMode.SHELL

	fun isSilentInstallAvailable(capabilities: AppControlCapabilities): Boolean =
		capabilities.effectiveBackend != ShellBackend.NONE
}
