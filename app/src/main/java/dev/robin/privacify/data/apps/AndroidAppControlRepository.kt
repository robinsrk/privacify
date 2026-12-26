package dev.robin.privacify.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.content.FileProvider
import dev.robin.privacify.domain.apps.AppAction
import dev.robin.privacify.domain.apps.AppActionResult
import dev.robin.privacify.domain.apps.AppCapabilities
import dev.robin.privacify.domain.apps.AppControlCapabilities
import dev.robin.privacify.domain.apps.AppControlPolicy
import dev.robin.privacify.domain.apps.AppControlRepository
import dev.robin.privacify.domain.apps.ExportedApk
import dev.robin.privacify.domain.apps.ProtectionContext
import dev.robin.privacify.domain.apps.ShellBackend
import dev.robin.privacify.domain.apps.UninstallMode
import dev.robin.privacify.domain.apps.isActionBlocked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * App control backed by the privileged shell for everything the platform does
 * not allow directly.
 *
 * Mutating actions are serialised through one [Mutex] and each one is verified
 * by re-reading the resulting state instead of trusting the command output;
 * force-stop is the exception the platform forces, so it is reported as
 * requested.
 */
class AndroidAppControlRepository(
	context: Context,
	private val shell: ShellRunner = ShellUtilsRunner(),
) : AppControlRepository {

	private val appContext = context.applicationContext
	private val packageManager: PackageManager = appContext.packageManager
	private val mutex = Mutex()

	private val mutableCapabilities = MutableStateFlow(
		AppCapabilities.resolve(
			preference = shell.preference(),
			rootReady = null,
			shizukuReady = shell.isShizukuReady(),
			sdkInt = Build.VERSION.SDK_INT,
		)
	)
	override val capabilities: StateFlow<AppControlCapabilities> = mutableCapabilities.asStateFlow()

	private val protectionContext = ProtectionContext(
		selfPackage = appContext.packageName,
		launcherPackage = packageManager.resolveActivity(
			Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
			PackageManager.MATCH_DEFAULT_ONLY,
		)?.activityInfo?.packageName,
	)

	override suspend fun refreshCapabilities(probeRoot: Boolean) = withContext(Dispatchers.IO) {
		val preference = shell.preference()
		val shizukuReady = shell.isShizukuReady()
		// An explicit request ("check root", or a privileged action) must see the
		// current state, not the answer cached before the user granted access.
		if (probeRoot) shell.invalidateRootCache()
		val rootReady = if (probeRoot) shell.isRootAvailable() else mutableCapabilities.value.rootReady
		mutableCapabilities.value = AppCapabilities.resolve(
			preference = preference,
			rootReady = rootReady,
			shizukuReady = shizukuReady,
			sdkInt = Build.VERSION.SDK_INT,
		)
	}

	override suspend fun ensurePrivileged(): AppActionResult {
		refreshCapabilities(probeRoot = true)
		return if (mutableCapabilities.value.effectiveBackend != ShellBackend.NONE) {
			AppActionResult.Success("")
		} else {
			AppActionResult.NeedsPrivilege("This action needs root or Shizuku")
		}
	}

	override suspend fun uninstall(packageName: String): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.UNINSTALL, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				if (!isPackageInstalled(packageName)) {
					return@withLock AppActionResult.Failure("App not installed")
				}
				refreshCapabilities(probeRoot = true)
				if (AppControlPolicy.uninstallMode(mutableCapabilities.value) == UninstallMode.DIALOG) {
					return@withLock requestSystemUninstall(packageName)
				}

				// OEM ROMs disagree on uninstalling disabled packages: when the first
				// attempt fails on a frozen app, unfreeze it and retry once.
				val wasEnabled = isPackageEnabled(packageName)
				var output = shell.run(AppControlCommands.uninstall(packageName))
				if (parsePmOutcome(output) !is PmOutcome.Success && wasEnabled == false) {
					shell.run(AppControlCommands.unfreeze(packageName))
					output = shell.run(AppControlCommands.uninstall(packageName))
				}

				if (!isPackageInstalled(packageName)) {
					AppActionResult.Success("App uninstalled")
				} else {
					// Leave the app frozen if the retry failed as well.
					if (wasEnabled == false) shell.run(AppControlCommands.freeze(packageName))
					failureOrUnknown("Could not uninstall the app", output)
				}
			}
		}

	override suspend fun freeze(packageName: String, freeze: Boolean): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.FREEZE, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				if (!isPackageInstalled(packageName)) {
					return@withLock AppActionResult.Failure("App not installed")
				}
				val privilege = ensurePrivileged()
				if (privilege is AppActionResult.NeedsPrivilege) return@withLock privilege

				val command = if (freeze) {
					AppControlCommands.freeze(packageName)
				} else {
					AppControlCommands.unfreeze(packageName)
				}
				val output = shell.run(command)
				val enabled = isPackageEnabled(packageName)
				if (enabled != null && enabled == !freeze) {
					AppActionResult.Success(if (freeze) "App frozen" else "App unfrozen")
				} else {
					failureOrUnknown(
						if (freeze) "Could not freeze the app" else "Could not unfreeze the app",
						output,
					)
				}
			}
		}

	override suspend fun clearCache(packageName: String): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.CLEAR_CACHE, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				if (!isPackageInstalled(packageName)) {
					return@withLock AppActionResult.Failure("App not installed")
				}
				val privilege = ensurePrivileged()
				if (privilege is AppActionResult.NeedsPrivilege) return@withLock privilege
				if (!mutableCapabilities.value.canClearCache) {
					return@withLock AppActionResult.Unsupported("Clearing cache needs root on this Android version")
				}

				val output = shell.run(AppControlCommands.clearCache(packageName, Build.VERSION.SDK_INT))
				if (Build.VERSION.SDK_INT >= 30) {
					if (parsePmOutcome(output) is PmOutcome.Success) {
						AppActionResult.Success("Cache cleared")
					} else {
						failureOrUnknown("Could not clear the cache", output)
					}
				} else {
					// The API 26–29 root path is `rm -rf`, which prints nothing on success,
					// so any output at all is the error to report.
					val reason = output.trim()
					if (reason.isEmpty()) {
						AppActionResult.Success("Cache cleared")
					} else {
						AppActionResult.Failure("Could not clear the cache: $reason")
					}
				}
			}
		}

	override suspend fun clearData(packageName: String): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.CLEAR_DATA, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				if (!isPackageInstalled(packageName)) {
					return@withLock AppActionResult.Failure("App not installed")
				}
				val privilege = ensurePrivileged()
				if (privilege is AppActionResult.NeedsPrivilege) return@withLock privilege

				val output = shell.run(AppControlCommands.clearData(packageName))
				if (parsePmOutcome(output) is PmOutcome.Success) {
					AppActionResult.Success("App data cleared")
				} else {
					failureOrUnknown("Could not clear app data", output)
				}
			}
		}

	override suspend fun forceStop(packageName: String): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.FORCE_STOP, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				if (!isPackageInstalled(packageName)) {
					return@withLock AppActionResult.Failure("App not installed")
				}
				val privilege = ensurePrivileged()
				if (privilege is AppActionResult.NeedsPrivilege) return@withLock privilege

				// `am force-stop` prints nothing on success and the platform offers no
				// read-back, so only a reported failure counts against it.
				val output = shell.run(AppControlCommands.forceStop(packageName))
				if (parsePmOutcome(output) is PmOutcome.Failure) {
					failureOrUnknown("Could not force-stop the app", output)
				} else {
					AppActionResult.Success("Force-stop requested")
				}
			}
		}

	override suspend fun installApk(uri: Uri, silent: Boolean): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				val name = displayName(uri)
				if (name == null || !name.endsWith(".apk", ignoreCase = true)) {
					return@withLock AppActionResult.Unsupported(
						"Split APK bundles aren't supported yet. Pick a single .apk file."
					)
				}

				val dir = File(appContext.cacheDir, "install").apply { mkdirs() }
				val apk = File(dir, "picked.apk")
				try {
					appContext.contentResolver.openInputStream(uri)?.use { input ->
						apk.outputStream().use { output -> input.copyTo(output) }
					} ?: return@withLock AppActionResult.Failure("Not a valid APK")
				} catch (_: Exception) {
					return@withLock AppActionResult.Failure("Not a valid APK")
				}

				val packageName = packageManager.getPackageArchiveInfo(apk.absolutePath, 0)?.packageName
					?: return@withLock AppActionResult.Failure("Not a valid APK")
				if (packageName == appContext.packageName) {
					return@withLock AppActionResult.Failure("Not a valid APK")
				}
				if (isActionBlocked(packageName, AppAction.INSTALL, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}

				if (silent) refreshCapabilities(probeRoot = true)
				if (!silent || !AppControlPolicy.isSilentInstallAvailable(mutableCapabilities.value)) {
					// The installer reads the cache copy after this call returns, so
					// the file is replaced rather than deleted between installs.
					return@withLock openInstaller(apk)
				}

				try {
					if (mutableCapabilities.value.effectiveBackend == ShellBackend.ROOT) {
						installSilently(apk, packageName)
					} else {
						installViaShizuku(apk, packageName)
					}
				} finally {
					apk.delete()
				}
			}
		}

	override suspend fun exportApk(packageName: String): Result<ExportedApk> =
		ApkExporter(appContext).export(packageName)

	override fun appInfoIntent(packageName: String): Intent =
		Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
			.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

	override suspend fun sensorAccess(packageName: String): Boolean? = withContext(Dispatchers.IO) {
		// A cheap read must not probe root: the sheet may ask for it on open.
		if (mutableCapabilities.value.effectiveBackend == ShellBackend.NONE) {
			return@withContext null
		}
		readSensorBlocked(packageName)
	}

	override suspend fun setSensorAccess(packageName: String, blocked: Boolean): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.SENSOR, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				val privilege = ensurePrivileged()
				if (privilege is AppActionResult.NeedsPrivilege) return@withLock privilege

				val output = shell.run(AppControlCommands.sensorAccess(packageName, blocked))
				val readBack = readSensorBlocked(packageName)
				when {
					readBack == blocked -> AppActionResult.Success(
						if (blocked) "Sensor access blocked" else "Sensor access restored"
					)
					readBack == null -> AppActionResult.Failure("Sensor access could not be verified")
					else -> failureOrUnknown("Could not change sensor access", output)
				}
			}
		}

	override suspend fun revokePermissions(packageName: String): AppActionResult =
		withContext(Dispatchers.IO) {
			mutex.withLock {
				if (isActionBlocked(packageName, AppAction.REVOKE, protectionContext)) {
					return@withLock AppActionResult.Unsupported("Protected app")
				}
				val privilege = ensurePrivileged()
				if (privilege is AppActionResult.NeedsPrivilege) return@withLock privilege

				val granted = grantedDangerousPermissions(packageName)
					?: return@withLock AppActionResult.Failure("App not found")
				granted.forEach { permission ->
					shell.run(AppControlCommands.revoke(packageName, permission))
				}

				val remaining = grantedDangerousPermissions(packageName)
				if (remaining.isNullOrEmpty()) {
					AppActionResult.Success("Revoked ${granted.size} permissions")
				} else {
					AppActionResult.Failure("Could not revoke ${remaining.joinToString()}")
				}
			}
		}

	private fun requestSystemUninstall(packageName: String): AppActionResult =
		try {
			appContext.startActivity(
				Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
					.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
			)
			AppActionResult.Requested("Uninstall requested")
		} catch (_: Exception) {
			AppActionResult.Failure("No system uninstaller available")
		}

	private fun displayName(uri: Uri): String? =
		try {
			appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
				?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
		} catch (_: Exception) {
			null
		}

	private fun openInstaller(apk: File): AppActionResult =
		try {
			val uri = FileProvider.getUriForFile(
				appContext,
				"${appContext.packageName}.fileprovider",
				apk,
			)
			appContext.startActivity(
				Intent(Intent.ACTION_VIEW)
					.setDataAndType(uri, APK_MIME)
					.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
			)
			AppActionResult.Requested("Installer opened")
		} catch (_: Exception) {
			AppActionResult.Failure("No installer available")
		}

	private fun installSilently(apk: File, packageName: String): AppActionResult {
		val previousVersion = installedVersionCode(packageName)
		val output = shell.run(AppControlCommands.install(apk.absolutePath))
		val installedVersion = installedVersionCode(packageName)
		return if (installedVersion != null && installedVersion != previousVersion) {
			AppActionResult.Success("App installed")
		} else {
			failureOrUnknown("Could not install the app", output)
		}
	}

	private fun installViaShizuku(apk: File, packageName: String): AppActionResult {
		// Shizuku's shell runs as the app's uid and cannot read app-private
		// storage, so the APK is staged on external storage for the install.
		val dir = appContext.getExternalFilesDir("install-tmp")
			?: return AppActionResult.Failure("Could not stage the APK for installation")
		val staged = File(dir, "picked.apk")
		return try {
			apk.copyTo(staged, overwrite = true)
			installSilently(staged, packageName)
		} catch (_: Exception) {
			AppActionResult.Failure("Could not stage the APK for installation")
		} finally {
			staged.delete()
		}
	}

	@Suppress("DEPRECATION")
	private fun installedVersionCode(packageName: String): Long? =
		try {
			val info = packageManager.getPackageInfo(packageName, 0)
			if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
		} catch (_: PackageManager.NameNotFoundException) {
			null
		}

	private fun readSensorBlocked(packageName: String): Boolean? =
		when (parseAppOpsMode(shell.run(AppControlCommands.sensorAccessState(packageName)))) {
			AppOpsMode.IGNORE -> true
			AppOpsMode.ALLOW, AppOpsMode.DEFAULT -> false
			AppOpsMode.UNKNOWN -> null
		}

	private fun isPackageInstalled(packageName: String): Boolean =
		try {
			packageManager.getPackageInfo(packageName, 0)
			true
		} catch (_: PackageManager.NameNotFoundException) {
			false
		}

	private fun isPackageEnabled(packageName: String): Boolean? =
		try {
			packageManager.getApplicationInfo(packageName, 0).enabled
		} catch (_: PackageManager.NameNotFoundException) {
			null
		}

	private fun grantedDangerousPermissions(packageName: String): List<String>? =
		try {
			val info: PackageInfo =
				packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
			val requested: Array<String> = info.requestedPermissions ?: emptyArray()
			val flags = info.requestedPermissionsFlags ?: IntArray(0)
			requested.zip(flags.asList())
				.filter { (_, flag) -> flag and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 }
				.map { (permission, _) -> permission }
				.filter { permission -> isDangerousPermission(permission) }
		} catch (_: PackageManager.NameNotFoundException) {
			null
		}

	@Suppress("DEPRECATION")
	private fun isDangerousPermission(permission: String): Boolean =
		try {
			packageManager.getPermissionInfo(permission, 0).protectionLevel and
				PermissionInfo.PROTECTION_DANGEROUS != 0
		} catch (_: PackageManager.NameNotFoundException) {
			false
		}

	private fun failureOrUnknown(prefix: String, output: String): AppActionResult.Failure =
		when (val outcome = parsePmOutcome(output)) {
			is PmOutcome.Failure -> AppActionResult.Failure("$prefix: ${outcome.reason}")
			else -> AppActionResult.Failure("$prefix: no response")
		}

	private companion object {
		const val APK_MIME = "application/vnd.android.package-archive"
	}
}
