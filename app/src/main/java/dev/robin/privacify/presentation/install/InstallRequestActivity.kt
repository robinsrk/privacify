package dev.robin.privacify.presentation.install

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.core.theme.ThemeStateProvider
import dev.robin.privacify.ui.theme.PrivacifyTheme
import kotlinx.coroutines.delay

/**
 * The entry point when another app opens an APK, `.apks`, `.apkm` or `.xapk`
 * with Privacify.
 *
 * The activity exists only to show the confirmation sheet. The install itself
 * runs in `InstallService`, so closing the sheet never cancels one.
 */
class InstallRequestActivity : ComponentActivity() {

	private val viewModel: InstallRequestViewModel by viewModels {
		val uri = intent?.data
		requireNotNull(uri) { "InstallRequestActivity needs a file URI" }
		InstallRequestViewModel.factory(this, InstallRequest(uri, intent?.type))
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		if (intent?.data == null) {
			finish()
			return
		}
		enableEdgeToEdge()

		setContent {
			val context = LocalContext.current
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
			val sheetState by viewModel.state.collectAsState()

			PrivacifyTheme(
				mode = mode,
				palette = palette,
				amoled = amoled,
				font = font,
				monet = monet,
				colorStyle = colorStyle,
				bloom = false,
				navLabels = navLabels,
				expressiveShapes = expressiveShapes,
				reduceMotion = reduceMotion,
				haptics = haptics,
				navSounds = navSounds,
				navBarStyle = navBarStyle,
			) {
				BackHandler { viewModel.dismissRequested() }

				InstallSheet(
					state = sheetState,
					showUpdateChanges = viewModel.showUpdateChanges,
					onInstall = viewModel::install,
					onUseSystemInstaller = viewModel::useSystemInstaller,
					onMoveToBackground = viewModel::moveToBackground,
					onDismiss = viewModel::dismissRequested,
				)

				LaunchedEffect(Unit) {
					viewModel.finish.collect { finish() }
				}

				// A successful install is already confirmed by the result
				// notification when the sheet is gone; when it is still on screen,
				// show it briefly and close.
				LaunchedEffect(sheetState) {
					// The result notification is the durable confirmation; the sheet
					// only lingers long enough to show the success state.
					if (sheetState is InstallSheetState.Installed) {
						delay(1200)
						finish()
					}
				}
			}
		}
	}

	override fun onStart() {
		super.onStart()
		// A sheet left open while the user installed from somewhere else must not
		// stay behind the launcher; closing it is always safe because the install
		// is owned by the service.
		if (viewModel.state.value is InstallSheetState.Installed) finish()
	}
}
