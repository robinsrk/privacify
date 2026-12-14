package dev.robin.privacify.data.apps

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import dev.robin.privacify.domain.apps.AppCapabilities
import dev.robin.privacify.domain.apps.ShellBackend
import java.io.File

sealed interface InstallOutcome {
	data class Installed(val versionName: String?, val versionCode: Long) : InstallOutcome
	data class Failed(val reason: String) : InstallOutcome
}

/**
 * Installs APK files that were handed over by another app.
 *
 * The backend is resolved the same way app control resolves it, so the shell
 * preference means one thing across the app. Execution goes through
 * [LongInstallRunner] rather than the shared shell, because an install can run
 * far longer than any interactive command.
 */
class PackageInstaller(
	private val context: Context,
	private val runner: LongInstallRunner = LongInstallRunner(),
	private val shell: ShellRunner = ShellUtilsRunner(),
) {

	/** Probes the backends and resolves which one an install would use. */
	fun resolveBackend(): ShellBackend {
		val rootReady = try {
			shell.invalidateRootCache()
			shell.isRootAvailable()
		} catch (_: Exception) {
			false
		}
		val shizukuReady = try {
			shell.isShizukuReady()
		} catch (_: Exception) {
			false
		}
		return AppCapabilities.resolve(
			preference = shell.preference(),
			rootReady = rootReady,
			shizukuReady = shizukuReady,
			sdkInt = Build.VERSION.SDK_INT,
		).effectiveBackend
	}

	fun install(
		backend: ShellBackend,
		apkFiles: List<File>,
		packageName: String,
		expectedVersionCode: Long,
		onStage: (InstallStage) -> Unit = {},
	): InstallOutcome {
		if (apkFiles.isEmpty()) return InstallOutcome.Failed("Nothing to install")
		if (backend == ShellBackend.NONE) {
			return InstallOutcome.Failed("This action needs root or Shizuku")
		}

		val before = stampOf(packageName)
		val staged: List<File>? = if (backend == ShellBackend.SHIZUKU) stage(apkFiles) else apkFiles
		if (staged == null) {
			return InstallOutcome.Failed("Could not stage the files for installation")
		}

		return try {
			onStage(InstallStage.INSTALLING)
			val command = if (staged.size == 1) {
				AppControlCommands.install(staged.first().absolutePath)
			} else {
				AppControlCommands.installMultiple(staged.map { it.absolutePath })
			}

			val result = runner.run(backend, command)
			onStage(InstallStage.VERIFYING)

			// The package on disk is the verdict, not the shell's output: a timeout
			// says nothing, and `pm` can print Success for a session the platform
			// then rejects. A reinstall keeps the version code, so the version alone
			// cannot prove anything — the last-update stamp has to move.
			val after = stampOf(packageName)
			when {
				installLanded(before, after, expectedVersionCode) ->
					InstallOutcome.Installed(after?.versionName, after?.versionCode ?: expectedVersionCode)

				result is LongInstallRunner.Result.TimedOut ->
					InstallOutcome.Failed("Install timed out")

				after != null && after.versionCode != expectedVersionCode ->
					InstallOutcome.Failed(
						"The app is still at version code ${after.versionCode}. " + reasonOf(result),
					)

				else -> InstallOutcome.Failed(reasonOf(result))
			}
		} finally {
			if (backend == ShellBackend.SHIZUKU) staged.forEach { it.delete() }
		}
	}

	fun systemInstallerIntent(apkFile: File): Intent? = try {
		val uri = FileProvider.getUriForFile(
			context,
			"${context.packageName}.fileprovider",
			apkFile,
		)
		Intent(Intent.ACTION_VIEW)
			.setDataAndType(uri, PackageFile.APK_MIME)
			.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
	} catch (_: Exception) {
		null
	}

	private fun stage(apkFiles: List<File>): List<File>? = try {
		val dir = context.getExternalFilesDir("install-tmp") ?: return null
		if (!dir.exists()) dir.mkdirs()
		apkFiles.mapIndexed { index, file ->
			val target = File(dir, "${index}-${file.name}")
			file.copyTo(target, overwrite = true)
			target
		}
	} catch (_: Exception) {
		null
	}

	private fun stampOf(packageName: String): PackageStamp? = try {
		val info = context.packageManager.getPackageInfo(packageName, 0)
		val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			info.longVersionCode
		} else {
			@Suppress("DEPRECATION")
			info.versionCode.toLong()
		}
		PackageStamp(
			versionCode = code,
			versionName = info.versionName,
			lastUpdateTime = info.lastUpdateTime,
		)
	} catch (_: Exception) {
		null
	}

	private fun reasonOf(result: LongInstallRunner.Result): String = when (result) {
		is LongInstallRunner.Result.Unavailable -> result.message
		is LongInstallRunner.Result.TimedOut -> "Install timed out"
		is LongInstallRunner.Result.Completed -> {
			val parsed = parsePmOutcome(result.output)
			when {
				parsed is PmOutcome.Failure && parsed.reason.isNotBlank() -> parsed.reason
				result.output.isNotBlank() -> result.output.lineSequence()
					.firstOrNull { it.isNotBlank() }
					?.trim()
					?: "Install failed"
				else -> "Install failed"
			}
		}
	}
}
