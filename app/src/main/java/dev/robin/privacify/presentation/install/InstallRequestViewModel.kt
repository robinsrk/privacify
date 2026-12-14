package dev.robin.privacify.presentation.install

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.data.apps.BundleExtractionException
import dev.robin.privacify.data.apps.BundleExtractor
import dev.robin.privacify.data.apps.ExtractedBundle
import dev.robin.privacify.data.apps.InstallPreview
import dev.robin.privacify.data.apps.InstallProgressStore
import dev.robin.privacify.data.apps.InstallStage
import dev.robin.privacify.data.apps.InstallState
import dev.robin.privacify.data.apps.PackageFile
import dev.robin.privacify.data.apps.PackageFileKind
import dev.robin.privacify.data.apps.PackageInspector
import dev.robin.privacify.data.apps.PackageInstaller
import dev.robin.privacify.data.apps.blockedReason
import dev.robin.privacify.domain.apps.AppAction
import dev.robin.privacify.domain.apps.ProtectionContext
import dev.robin.privacify.domain.apps.ShellBackend
import dev.robin.privacify.domain.apps.isActionBlocked
import dev.robin.privacify.service.InstallService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class InstallRequest(
	val uri: Uri,
	val mimeType: String?,
)

sealed interface InstallSheetState {
	data class Preparing(val fileName: String?) : InstallSheetState

	data class Ready(
		val preview: InstallPreview,
		val backend: ShellBackend,
		val blocked: String?,
		val icon: Bitmap?,
		val isArchive: Boolean,
	) : InstallSheetState

	data class Running(
		val preview: InstallPreview,
		val stage: InstallStage,
		val icon: Bitmap?,
	) : InstallSheetState

	data class Installed(
		val preview: InstallPreview,
		val versionName: String?,
	) : InstallSheetState

	data class Failed(
		val preview: InstallPreview?,
		val reason: String,
		val canUseSystemInstaller: Boolean,
		val icon: Bitmap?,
	) : InstallSheetState

	data class Error(val message: String) : InstallSheetState
}

/**
 * Prepares the file and hands the install to [InstallService].
 *
 * Everything the sheet shows is computed here, before the install starts: the
 * archive is unpacked, the metadata read and the backend probed while the user
 * still sees a "Preparing" state. Once the service has the paths, the sheet can
 * be closed without interrupting anything.
 */
class InstallRequestViewModel(
	private val context: Context,
	private val request: InstallRequest,
	private val prefs: UserPreferencesManager,
	private val installer: PackageInstaller,
	private val inspector: PackageInspector,
) : ViewModel() {

	val requestId: String = UUID.randomUUID().toString()

	private val mutableState = MutableStateFlow<InstallSheetState>(InstallSheetState.Preparing(null))
	val state: StateFlow<InstallSheetState> = mutableState.asStateFlow()

	/** Emits when the sheet should close without further interaction. */
	private val mutableFinish = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
	val finish: SharedFlow<Unit> = mutableFinish

	private val requestDir by lazy { File(File(context.cacheDir, "install"), requestId) }

	private var apkFiles: List<File> = emptyList()
	private var isArchive = false
	private var preview: InstallPreview? = null
	private var backend: ShellBackend = ShellBackend.NONE
	private var installStarted = false

	/**
	 * True once the files were handed to the system installer or kept for a
	 * retry. Deleting them here would pull the URI out from under the installer
	 * that is still reading it, so stale copies are removed by [cleanStale]
	 * instead.
	 */
	private var keepFiles = false

	val showUpdateChanges: Boolean get() = prefs.installShowChanges.value

	init {
		viewModelScope.launch {
			cleanStale(File(context.cacheDir, "install"))
			prepare()
		}
	}

	private suspend fun prepare() = withContext(Dispatchers.IO) {
		try {
			val displayName = displayNameOf(context, request.uri)
			mutableState.value = InstallSheetState.Preparing(displayName)
			val source = File(requestDir, "source").apply { parentFile?.mkdirs() }
			context.contentResolver.openInputStream(request.uri)?.use { input ->
				source.outputStream().use { output -> input.copyTo(output) }
			} ?: return@withContext fail("Couldn't read this file")

			val kind = PackageFile.classify(displayName, request.mimeType)
				?: return@withContext fail("This file isn't an APK or a bundle")
			isArchive = kind == PackageFileKind.ARCHIVE

			val extracted = if (isArchive) {
				BundleExtractor().extract(source, File(requestDir, "apk"))
			} else {
				val apk = File(requestDir, "picked.apk")
				source.copyTo(apk, overwrite = true)
				source.delete()
				ExtractedBundle(apkFiles = listOf(apk))
			}
			apkFiles = extracted.apkFiles

			val inspected = inspector.inspect(
				apkFiles = apkFiles,
				ignoredObbCount = extracted.ignoredObbCount,
			) ?: return@withContext fail("Couldn't read the package details")

			val protection = ProtectionContext(
				selfPackage = context.packageName,
				launcherPackage = context.packageManager.resolveActivity(
					Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
					PackageManager.MATCH_DEFAULT_ONLY,
				)?.activityInfo?.packageName,
			)
			if (inspected.packageName == context.packageName ||
				isActionBlocked(inspected.packageName, AppAction.INSTALL, protection)
			) {
				return@withContext fail("Privacify can't install this package")
			}

			backend = installer.resolveBackend()
			preview = inspected

			val icon = inspector.icon(apkFiles.first(), ICON_PX)
			mutableState.value = InstallSheetState.Ready(
				preview = inspected,
				backend = backend,
				blocked = blockedReason(inspected, backend, isArchive),
				icon = icon,
				isArchive = isArchive,
			)
		} catch (e: BundleExtractionException) {
			fail(e.message ?: "Couldn't read this archive")
		} catch (e: Exception) {
			fail(e.message ?: "Couldn't read this file")
		}
	}

	private fun fail(message: String) {
		mutableState.value = InstallSheetState.Error(message)
	}

	/** Starts the install, or hands a single APK to the system installer. */
	fun install() {
		val ready = mutableState.value as? InstallSheetState.Ready ?: return
		if (ready.blocked != null || installStarted) return

		if (ready.backend == ShellBackend.NONE) {
			handOffToSystemInstaller(ready)
			return
		}

		installStarted = true
		mutableState.value = InstallSheetState.Running(
			preview = ready.preview,
			stage = InstallStage.INSTALLING,
			icon = ready.icon,
		)
		observeProgress()
		InstallService.start(
			context = context,
			requestId = requestId,
			apkFiles = apkFiles,
			packageName = ready.preview.packageName,
			label = ready.preview.label,
			versionName = ready.preview.versionName,
			versionCode = ready.preview.versionCode,
			backend = ready.backend,
		)
		if (prefs.installAutoBackground.value) moveToBackground()
	}

	/** Retries the hand-off for a failure that the system installer may handle. */
	fun useSystemInstaller() {
		val failure = mutableState.value as? InstallSheetState.Failed ?: return
		val preview = failure.preview ?: return
		handOffToSystemInstaller(
			InstallSheetState.Ready(
				preview = preview,
				backend = ShellBackend.NONE,
				blocked = null,
				icon = failure.icon,
				isArchive = false,
			),
		)
	}

	private fun handOffToSystemInstaller(ready: InstallSheetState.Ready) {
		val apk = apkFiles.firstOrNull()
		val intent = apk?.let { installer.systemInstallerIntent(it) }
		if (intent == null) {
			mutableState.value = InstallSheetState.Failed(
				preview = ready.preview,
				reason = "No system installer available",
				canUseSystemInstaller = false,
				icon = ready.icon,
			)
			return
		}
		try {
			keepFiles = true
			context.startActivity(intent)
			moveToBackground()
		} catch (_: Exception) {
			mutableState.value = InstallSheetState.Failed(
				preview = ready.preview,
				reason = "No system installer available",
				canUseSystemInstaller = false,
				icon = ready.icon,
			)
		}
	}

	private fun observeProgress() {
		viewModelScope.launch {
			InstallProgressStore.states.collect { states ->
				val current = states[requestId] ?: return@collect
				val currentPreview = preview ?: return@collect
				val icon = (mutableState.value as? InstallSheetState.Running)?.icon
				when (current) {
					is InstallState.Running -> mutableState.value = InstallSheetState.Running(
						preview = currentPreview,
						stage = current.stage,
						icon = icon,
					)

					is InstallState.Installed -> mutableState.value = InstallSheetState.Installed(
						preview = currentPreview,
						versionName = current.versionName,
					)

					is InstallState.Failed -> mutableState.value = InstallSheetState.Failed(
						preview = currentPreview,
						reason = current.reason,
						canUseSystemInstaller = !isArchive,
						icon = icon,
					)
				}
			}
		}
	}

	fun moveToBackground() {
		mutableFinish.tryEmit(Unit)
	}

	/** Called by the activity when its back gesture means "keep going". */
	fun dismissRequested() {
		if (mutableState.value is InstallSheetState.Running) {
			moveToBackground()
		} else {
			mutableFinish.tryEmit(Unit)
		}
	}

	override fun onCleared() {
		if (!installStarted && !keepFiles) {
			try {
				requestDir.deleteRecursively()
			} catch (_: Exception) {
			}
		}
		InstallProgressStore.clearFinished()
		super.onCleared()
	}

	companion object {
		private const val ICON_PX = 144

		/** How long a finished request's files may sit in the cache. */
		private const val STALE_AFTER_MS = 60 * 60 * 1000L

		/**
		 * Drops request folders left behind by hand-offs and failed installs.
		 *
		 * They cannot be deleted at the moment the request ends (the system
		 * installer may still be reading), so the next request sweeps them.
		 */
		fun cleanStale(root: File) {
			val cutoff = System.currentTimeMillis() - STALE_AFTER_MS
			root.listFiles()?.forEach { entry ->
				try {
					if (entry.lastModified() < cutoff) entry.deleteRecursively()
				} catch (_: Exception) {
				}
			}
		}

		fun factory(context: Context, request: InstallRequest): ViewModelProvider.Factory {
			val appContext = context.applicationContext
			return object : ViewModelProvider.Factory {
				@Suppress("UNCHECKED_CAST")
				override fun <T : ViewModel> create(modelClass: Class<T>): T = InstallRequestViewModel(
					context = appContext,
					request = request,
					prefs = UserPreferencesManager.getInstance(appContext),
					installer = PackageInstaller(appContext),
					inspector = PackageInspector(appContext),
				) as T
			}
		}

		fun displayNameOf(context: Context, uri: Uri): String? = try {
			context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
				?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
		} catch (_: Exception) {
			null
		}
	}
}
