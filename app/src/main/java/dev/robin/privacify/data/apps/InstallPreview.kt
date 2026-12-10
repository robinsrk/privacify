package dev.robin.privacify.data.apps

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import dev.robin.privacify.domain.apps.ShellBackend
import java.io.File

/**
 * Everything the sheet says about a package before it is installed.
 *
 * [installedVersionCode] is null for a fresh install, which is what separates
 * "Version 1.0 (1)" from "Update: 1.0 (1) → 1.1 (2)".
 */
data class InstallPreview(
	val packageName: String,
	val label: String,
	val versionName: String?,
	val versionCode: Long,
	val minSdk: Int,
	val targetSdk: Int,
	val sizeBytes: Long,
	val splitCount: Int,
	val installedVersionName: String?,
	val installedVersionCode: Long?,
	val addedPermissions: List<String> = emptyList(),
	val removedPermissions: List<String> = emptyList(),
	val ignoredObbCount: Int = 0,
	val foreignPackage: String? = null,
) {
	val isReinstall: Boolean get() = installedVersionCode != null && versionCode == installedVersionCode
	val isUpdate: Boolean get() = installedVersionCode != null && versionCode > installedVersionCode
	val isDowngrade: Boolean get() = installedVersionCode != null && versionCode < installedVersionCode
}

/** What the package manager reports for an installed package. */
data class PackageStamp(
	val versionCode: Long,
	val versionName: String?,
	val lastUpdateTime: Long,
)

/**
 * True only when the package on disk proves the install went through.
 *
 * `pm install` can print Success, and the system session can be rejected after
 * the shell already returned; neither output is trustworthy. The version code
 * alone is not enough either, because a reinstall keeps it. What always moves
 * on a real install is the package's last-update stamp.
 */
fun installLanded(
	before: PackageStamp?,
	after: PackageStamp?,
	expectedVersionCode: Long,
): Boolean = after != null &&
	after.versionCode == expectedVersionCode &&
	after.lastUpdateTime != before?.lastUpdateTime

/** `3.2.1 (30201)`, falling back to the code alone when the name is missing. */
fun versionLabel(name: String?, code: Long): String =
	if (name.isNullOrBlank()) "($code)" else "$name ($code)"

fun versionLine(preview: InstallPreview): String = when {
	preview.installedVersionCode == null ->
		"Version ${versionLabel(preview.versionName, preview.versionCode)}"

	preview.isDowngrade -> "Downgrade: " +
		versionLabel(preview.installedVersionName, preview.installedVersionCode) + " → " +
		versionLabel(preview.versionName, preview.versionCode)

	preview.isReinstall -> "Reinstall ${versionLabel(preview.versionName, preview.versionCode)}"

	else -> "Update: " +
		versionLabel(preview.installedVersionName, preview.installedVersionCode) + " → " +
		versionLabel(preview.versionName, preview.versionCode)
}

/**
 * Why the sheet must refuse this file, or null when it can install it.
 *
 * A bundle cannot be handed to the system installer at all, so it is refused
 * before the button is offered instead of failing after the user commits.
 */
fun blockedReason(preview: InstallPreview, backend: ShellBackend, isArchive: Boolean): String? = when {
	preview.foreignPackage != null ->
		"This bundle also contains ${preview.foreignPackage}, so it can't be installed as one app"

	preview.isDowngrade -> "Downgrades aren't supported"

	isArchive && backend == ShellBackend.NONE ->
		"Bundles need root or Shizuku. The system installer can only install a single APK."

	else -> null
}

fun humanSize(bytes: Long): String {
	if (bytes <= 0) return "0 B"
	val units = listOf("B", "KB", "MB", "GB")
	var value = bytes.toDouble()
	var unit = 0
	while (value >= 1024 && unit < units.lastIndex) {
		value /= 1024
		unit++
	}
	return if (unit == 0) "${bytes} B" else String.format("%.1f %s", value, units[unit])
}

/** The install method as the sheet names it. */
fun backendLabel(backend: ShellBackend): String = when (backend) {
	ShellBackend.ROOT -> "Root"
	ShellBackend.SHIZUKU -> "Shizuku"
	ShellBackend.NONE -> "System installer"
}

/**
 * Reads a package's identity, version and permission delta from its APK files.
 *
 * Metadata always comes from `base.apk`: a split alone carries no label and no
 * version the user would recognise.
 */
class PackageInspector(private val context: Context) {

	private val packageManager: PackageManager get() = context.packageManager

	fun inspect(
		apkFiles: List<File>,
		ignoredObbCount: Int = 0,
		foreignPackage: String? = null,
	): InstallPreview? {
		val base = apkFiles.firstOrNull { PackageFile.isBaseApk(it) } ?: apkFiles.firstOrNull()
			?: return null
		val archiveInfo = archiveInfo(base) ?: return null

		val packageName = archiveInfo.packageName ?: return null
		val installed = installedInfo(packageName)
		val requested = archiveInfo.requestedPermissions?.toSet().orEmpty()
		val current = installed?.requestedPermissions?.toSet().orEmpty()

		return InstallPreview(
			packageName = packageName,
			label = labelOf(archiveInfo) ?: packageName,
			versionName = archiveInfo.versionName,
			versionCode = versionCodeOf(archiveInfo),
			minSdk = archiveInfo.applicationInfo?.minSdkVersion ?: 0,
			targetSdk = archiveInfo.applicationInfo?.targetSdkVersion ?: 0,
			sizeBytes = apkFiles.sumOf { it.length() },
			splitCount = (apkFiles.size - 1).coerceAtLeast(0),
			installedVersionName = installed?.versionName,
			installedVersionCode = installed?.let { versionCodeOf(it) },
			addedPermissions = (requested - current).sorted(),
			removedPermissions = (current - requested).sorted(),
			ignoredObbCount = ignoredObbCount,
			foreignPackage = foreignPackage,
		)
	}

	/** The launcher icon of the package inside [apkFile], at [sizePx]. */
	fun icon(apkFile: File, sizePx: Int): Bitmap? = try {
		val info = archiveInfo(apkFile) ?: return null
		val application = info.applicationInfo ?: return null
		val drawable = application.loadIcon(packageManager)
		val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
		val canvas = android.graphics.Canvas(bitmap)
		drawable.setBounds(0, 0, sizePx, sizePx)
		drawable.draw(canvas)
		bitmap
	} catch (_: OutOfMemoryError) {
		null
	} catch (_: Exception) {
		null
	}

	private fun archiveInfo(apkFile: File): PackageInfo? = try {
		packageManager.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_PERMISSIONS)
	} catch (_: Exception) {
		null
	}

	private fun installedInfo(packageName: String): PackageInfo? = try {
		packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
	} catch (_: Exception) {
		null
	}

	private fun labelOf(info: PackageInfo): String? = try {
		val application = info.applicationInfo ?: return null
		application.loadLabel(packageManager).toString()
	} catch (_: Exception) {
		null
	}

	private fun versionCodeOf(info: PackageInfo): Long =
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			info.longVersionCode
		} else {
			@Suppress("DEPRECATION")
			info.versionCode.toLong()
		}
}
