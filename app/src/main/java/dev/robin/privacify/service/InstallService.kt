package dev.robin.privacify.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.robin.privacify.MainActivity
import dev.robin.privacify.R
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.data.apps.InstallOutcome
import dev.robin.privacify.data.apps.InstallProgressStore
import dev.robin.privacify.data.apps.InstallStage
import dev.robin.privacify.data.apps.InstallState
import dev.robin.privacify.data.apps.PackageInstaller
import dev.robin.privacify.domain.apps.ShellBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

/**
 * Runs one APK install away from the sheet.
 *
 * The sheet only prepares the files and hands them over: everything that takes
 * time — staging, `pm install`, verification — happens here, so closing the
 * sheet (or the activity being reclaimed) cannot interrupt an install. Progress
 * is published to [InstallProgressStore] for the sheet and to a notification for
 * the user, and the outcome is posted as a result notification.
 */
class InstallService : Service() {

	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	private var job: Job? = null

	override fun onBind(intent: Intent?): IBinder? = null

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		val requestId = intent?.getStringExtra(EXTRA_REQUEST_ID)
		val files = intent?.getStringArrayListExtra(EXTRA_APK_PATHS).orEmpty().map(::File)
		val packageName = intent?.getStringExtra(EXTRA_PACKAGE_NAME)
		val label = intent?.getStringExtra(EXTRA_LABEL).orEmpty()
		val versionName = intent?.getStringExtra(EXTRA_VERSION_NAME)
		val versionCode = intent?.getLongExtra(EXTRA_VERSION_CODE, -1L) ?: -1L
		val backend = intent?.getStringExtra(EXTRA_BACKEND)
			?.let { runCatching { ShellBackend.valueOf(it) }.getOrNull() }
			?: ShellBackend.NONE

		if (requestId == null || packageName == null || files.isEmpty()) {
			stopSelf(startId)
			return START_NOT_STICKY
		}

		createChannel()
		startForegroundCompat(progressNotification(label, InstallStage.INSTALLING))

		job = scope.launch {
			InstallProgressStore.put(requestId, InstallState.Running(InstallStage.INSTALLING))
			val outcome = try {
				PackageInstaller(applicationContext).install(
					backend = backend,
					apkFiles = files,
					packageName = packageName,
					expectedVersionCode = versionCode,
				) { stage ->
					InstallProgressStore.put(requestId, InstallState.Running(stage))
					notify(progressNotification(label, stage))
				}
			} catch (e: Exception) {
				InstallOutcome.Failed(e.message ?: e.javaClass.simpleName)
			}

			when (outcome) {
				is InstallOutcome.Installed -> {
					InstallProgressStore.put(
						requestId,
						InstallState.Installed(packageName, label, outcome.versionName),
					)
					postResult(label, outcome.versionName, null)
					cleanUp(files)
				}

				is InstallOutcome.Failed -> {
					InstallProgressStore.put(requestId, InstallState.Failed(outcome.reason))
					postResult(label, null, outcome.reason)
					// Kept so the sheet can still retry the same files with the
					// system installer; stale copies are swept by the next request.
				}
			}

			stopForegroundCompat()
			stopSelf(startId)
		}

		return START_NOT_STICKY
	}

	override fun onDestroy() {
		job?.cancel()
		scope.cancel()
		super.onDestroy()
	}

	private fun cleanUp(files: List<File>) {
		try {
			// Every file sits in cache/install/<requestId>/; remove that request.
			files.firstOrNull()?.parentFile?.deleteRecursively()
		} catch (_: Exception) {
		}
	}

	private fun createChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
		val manager = getSystemService(NotificationManager::class.java) ?: return
		if (manager.getNotificationChannel(CHANNEL_ID) != null) return
		val channel = NotificationChannel(
			CHANNEL_ID,
			"App installs",
			NotificationManager.IMPORTANCE_DEFAULT,
		).apply {
			description = "Progress and results of APK installs started from another app"
			setShowBadge(false)
		}
		manager.createNotificationChannel(channel)
	}

	private fun progressNotification(label: String, stage: InstallStage): Notification =
		baseNotification()
			.setContentTitle(if (label.isBlank()) "Installing app" else "Installing $label")
			.setContentText(
				when (stage) {
					InstallStage.EXTRACTING -> "Extracting the package"
					InstallStage.INSTALLING -> "Installing"
					InstallStage.VERIFYING -> "Finishing up"
				},
			)
			.setProgress(0, 0, true)
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.setPriority(NotificationCompat.PRIORITY_LOW)
			.build()

	private fun resultNotification(label: String, versionName: String?, failure: String?): Notification {
		val title = if (failure == null) {
			"Installed ${label.ifBlank { "app" }}"
		} else {
			"Couldn't install ${label.ifBlank { "app" }}"
		}
		val text = if (failure == null) {
			versionName?.let { "Version $it" } ?: "The app is ready to use"
		} else {
			failure
		}
		return baseNotification()
			.setContentTitle(title)
			.setContentText(text)
			.setStyle(NotificationCompat.BigTextStyle().bigText(text))
			.setOngoing(false)
			.setAutoCancel(true)
			.build()
	}

	private fun baseNotification(): NotificationCompat.Builder =
		NotificationCompat.Builder(this, CHANNEL_ID)
			.setSmallIcon(R.drawable.ic_launcher_monochrome)
			.setContentIntent(contentIntent())

	private fun contentIntent(): PendingIntent {
		val intent = Intent(this, MainActivity::class.java)
			.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
		return PendingIntent.getActivity(
			this,
			0,
			intent,
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
		)
	}

	private fun postResult(label: String, versionName: String?, failure: String?) {
		val prefs = UserPreferencesManager.getInstance(applicationContext)
		if (!prefs.installNotifications.value) return
		if (!notificationsAllowed()) return
		try {
			NotificationManagerCompat.from(this)
				.notify(RESULT_NOTIFICATION_ID, resultNotification(label, versionName, failure))
		} catch (_: SecurityException) {
		}
	}

	private fun notificationsAllowed(): Boolean =
		NotificationManagerCompat.from(this).areNotificationsEnabled()

	private fun notify(notification: Notification) {
		try {
			NotificationManagerCompat.from(this).notify(PROGRESS_NOTIFICATION_ID, notification)
		} catch (_: SecurityException) {
		}
	}

	private fun startForegroundCompat(notification: Notification) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			startForeground(
				PROGRESS_NOTIFICATION_ID,
				notification,
				ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
			)
		} else {
			startForeground(PROGRESS_NOTIFICATION_ID, notification)
		}
	}

	private fun stopForegroundCompat() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
			stopForeground(STOP_FOREGROUND_REMOVE)
		} else {
			@Suppress("DEPRECATION")
			stopForeground(true)
		}
	}

	companion object {
		private const val CHANNEL_ID = "installs"
		private const val PROGRESS_NOTIFICATION_ID = 4201
		private const val RESULT_NOTIFICATION_ID = 4202

		const val EXTRA_REQUEST_ID = "install_request_id"
		const val EXTRA_APK_PATHS = "install_apk_paths"
		const val EXTRA_PACKAGE_NAME = "install_package_name"
		const val EXTRA_LABEL = "install_label"
		const val EXTRA_VERSION_NAME = "install_version_name"
		const val EXTRA_VERSION_CODE = "install_version_code"
		const val EXTRA_BACKEND = "install_backend"

		fun start(
			context: Context,
			requestId: String,
			apkFiles: List<File>,
			packageName: String,
			label: String,
			versionName: String?,
			versionCode: Long,
			backend: ShellBackend,
		) {
			val intent = Intent(context, InstallService::class.java)
				.putExtra(EXTRA_REQUEST_ID, requestId)
				.putStringArrayListExtra(EXTRA_APK_PATHS, ArrayList(apkFiles.map { it.absolutePath }))
				.putExtra(EXTRA_PACKAGE_NAME, packageName)
				.putExtra(EXTRA_LABEL, label)
				.putExtra(EXTRA_VERSION_NAME, versionName)
				.putExtra(EXTRA_VERSION_CODE, versionCode)
				.putExtra(EXTRA_BACKEND, backend.name)
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				context.startForegroundService(intent)
			} else {
				context.startService(intent)
			}
		}
	}
}
