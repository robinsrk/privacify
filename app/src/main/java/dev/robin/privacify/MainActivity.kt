package dev.robin.privacify

import android.animation.ObjectAnimator
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.robin.privacify.core.provider.PermissionAutomationProvider
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.core.theme.ThemeStateProvider
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.presentation.PrivacifyApp
import dev.robin.privacify.ui.theme.PrivacifyTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

	companion object {
		const val SHIZUKU_PERMISSION_REQUEST_CODE = 1001
		const val EXTRA_OPEN_SETTINGS = "open_settings"
		var instance: MainActivity? = null
	}

	private var isAppReady = false

	override fun onCreate(savedInstanceState: Bundle?) {
		val splashScreen = installSplashScreen()
		super.onCreate(savedInstanceState)

		splashScreen.setKeepOnScreenCondition { !isAppReady }

		splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
			try {
				val splashScreenView = splashScreenViewProvider.view

				val splashIcon = try {
					splashScreenViewProvider.iconView
				} catch (e: Exception) {
					null
				}

				if (splashIcon != null) {
					val blink = ObjectAnimator.ofFloat(
						splashIcon, "scaleY", 1f, 0.12f, 1f
					).apply {
						duration = 300
					}

					val fadeOut = ObjectAnimator.ofFloat(splashScreenView, "alpha", 1f, 0f).apply {
						duration = 350
					}
					fadeOut.doOnEnd {
						splashScreenViewProvider.remove()
					}

					blink.doOnEnd { fadeOut.start() }
					blink.start()
				} else {
					splashScreenViewProvider.remove()
				}
			} catch (e: Exception) {
				splashScreenViewProvider.remove()
			}
		}

		instance = this

		enableEdgeToEdge()

		val startDestination = if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
			"settings"
		} else {
			"home"
		}

		setContent {
			val context = this@MainActivity
			val themeRepository = remember { ThemeStateProvider.repository(context) }
			val userPreferences = remember { UserPreferencesManager.getInstance(context) }

			val mode by themeRepository.mode.collectAsState(initial = ThemeRepository.DEFAULT_MODE)
			val palette by themeRepository.palette.collectAsState(initial = ThemeRepository.DEFAULT_PALETTE)
			val amoled by themeRepository.amoled.collectAsState(initial = ThemeRepository.DEFAULT_AMOLED)
			val font by themeRepository.font.collectAsState(initial = ThemeRepository.DEFAULT_FONT)
			val colorStyle by themeRepository.colorStyle.collectAsState(initial = ThemeRepository.DEFAULT_COLOR_STYLE)
			val monet by themeRepository.monet.collectAsState(initial = ThemeRepository.DEFAULT_MONET)

			val bloom by userPreferences.bloomEnabled.collectAsState()
			val navLabels by userPreferences.navLabelsEnabled.collectAsState()
			val expressiveShapes by userPreferences.expressiveShapesEnabled.collectAsState()
			val reduceMotion by userPreferences.reduceMotion.collectAsState()
			val haptics by userPreferences.hapticsEnabled.collectAsState()
			val navSounds by userPreferences.navSoundsEnabled.collectAsState()
			val navBarStyle by userPreferences.navBarStyle.collectAsState()

			PrivacifyTheme(
				mode = mode,
				palette = palette,
				amoled = amoled,
				font = font,
				monet = monet,
				colorStyle = colorStyle,
				bloom = bloom,
				navLabels = navLabels,
				expressiveShapes = expressiveShapes,
				reduceMotion = reduceMotion,
				haptics = haptics,
				navSounds = navSounds,
				navBarStyle = navBarStyle,
			) {
				PrivacifyApp(startDestination = startDestination)
			}

			LaunchedEffect(Unit) {
				delay(100)
				isAppReady = true
			}
		}

		setupShizukuPermissionListener()
	}

	override fun onStart() {
		super.onStart()
		// Android 12+ forbids starting a foreground service from Application.onCreate
		// (the process is still background then). Start Auto Guard again whenever the
		// app reaches the foreground so it survives process death.
		try {
			if (UserPreferencesManager.getInstance(this).automationEnabled.value) {
				PermissionAutomationProvider.provide().automatePermissions(true)
			}
		} catch (e: Exception) {
			Log.e("MainActivity", "Failed to resume Auto Guard", e)
		}
	}

	private fun setupShizukuPermissionListener() {
		try {
			Shizuku.addRequestPermissionResultListener { requestCode, grantResult ->
				if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
					Log.d("MainActivity", "Shizuku permission result: $grantResult")
					if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
						Log.d("MainActivity", "Shizuku permission granted!")
						CoroutineScope(Dispatchers.IO).launch {
							try {
								dev.robin.privacify.core.root.RootManagerProvider.instance.refresh()
							} catch (_: Exception) {}
							try {
								// Lets an app-detail action that was waiting for Shizuku retry.
								dev.robin.privacify.core.provider.AppControlProvider.get(this@MainActivity)
									.refreshCapabilities(probeRoot = false)
							} catch (_: Exception) {}
						}
					} else {
						Log.d("MainActivity", "Shizuku permission denied")
					}
				}
			}
		} catch (e: Exception) {
			Log.e("MainActivity", "Failed to setup Shizuku permission listener", e)
		}
	}

	override fun onRequestPermissionsResult(
		requestCode: Int,
		permissions: Array<String>,
		grantResults: IntArray
	) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults)
		if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
			Log.d("MainActivity", "Shizuku permission result: grantResults=${grantResults.contentToString()}")
		}
	}

	fun requestShizukuPermission() {
		Log.d("MainActivity", "requestShizukuPermission called")
		try {
			if (!Shizuku.pingBinder()) {
				Log.w("MainActivity", "Shizuku not running")
				return
			}

			if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
				Log.d("MainActivity", "Already has permission")
				return
			}

			Log.d("MainActivity", "Requesting Shizuku permission with code $SHIZUKU_PERMISSION_REQUEST_CODE")
			Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
			Log.d("MainActivity", "Permission request sent")
		} catch (e: Exception) {
			Log.e("MainActivity", "Failed to request Shizuku permission", e)
		}
	}

	override fun onDestroy() {
		super.onDestroy()
		instance = null
	}
}
