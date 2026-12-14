package dev.robin.privacify.domain.apps

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.StateFlow

enum class ShellBackend { ROOT, SHIZUKU, NONE }

data class AppControlCapabilities(
	val preference: String,
	val rootReady: Boolean?,
	val shizukuReady: Boolean,
	val effectiveBackend: ShellBackend,
	val canClearCache: Boolean,
)

sealed interface AppActionResult {
	data class Success(val message: String) : AppActionResult
	data class Requested(val message: String) : AppActionResult
	data class NeedsPrivilege(val reason: String) : AppActionResult
	data class Unsupported(val message: String) : AppActionResult
	data class Failure(val message: String) : AppActionResult
}

data class ExportedApk(val uri: Uri, val splitBundle: Boolean, val appLabel: String)

interface AppControlRepository {
	val capabilities: StateFlow<AppControlCapabilities>
	suspend fun refreshCapabilities(probeRoot: Boolean = false)
	suspend fun ensurePrivileged(): AppActionResult

	suspend fun uninstall(packageName: String): AppActionResult
	suspend fun freeze(packageName: String, freeze: Boolean): AppActionResult
	suspend fun clearCache(packageName: String): AppActionResult
	suspend fun clearData(packageName: String): AppActionResult
	suspend fun forceStop(packageName: String): AppActionResult

	suspend fun installApk(uri: Uri, silent: Boolean): AppActionResult
	suspend fun exportApk(packageName: String): Result<ExportedApk>
	fun appInfoIntent(packageName: String): Intent

	suspend fun sensorAccess(packageName: String): Boolean?
	suspend fun setSensorAccess(packageName: String, blocked: Boolean): AppActionResult
	suspend fun revokePermissions(packageName: String): AppActionResult
}
