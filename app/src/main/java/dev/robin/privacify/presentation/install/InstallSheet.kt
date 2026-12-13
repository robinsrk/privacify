package dev.robin.privacify.presentation.install

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.robin.privacify.data.apps.InstallPreview
import dev.robin.privacify.data.apps.InstallStage
import dev.robin.privacify.data.apps.backendLabel
import dev.robin.privacify.data.apps.humanSize
import dev.robin.privacify.data.apps.versionLabel
import dev.robin.privacify.data.apps.versionLine
import dev.robin.privacify.domain.apps.ShellBackend
import dev.robin.privacify.ui.expressive.ExpressiveBottomSheet
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveOutlinedButton
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedTitleLarge
import dev.robin.privacify.ui.theme.emphasizedTitleMedium

/**
 * The bottom sheet shown over whatever app handed the file over.
 *
 * It only ever shows one decision: install this package, or not. The method is
 * not a choice — it is resolved from the shell backend and stated plainly, so
 * the user knows whether the install will be silent or land in the system
 * installer.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InstallSheet(
	state: InstallSheetState,
	showUpdateChanges: Boolean,
	onInstall: () -> Unit,
	onUseSystemInstaller: () -> Unit,
	onMoveToBackground: () -> Unit,
	onDismiss: () -> Unit,
) {
	ExpressiveBottomSheet(onDismiss = onDismiss) {
		when (state) {
			is InstallSheetState.Preparing -> PreparingContent(state.fileName)
			is InstallSheetState.Ready -> {
				Header(state.preview, state.icon)
				Details(state.preview, state.backend, state.isArchive)
				if (showUpdateChanges) Changes(state.preview)
				Warnings(state.preview)
				state.blocked?.let { BlockedNotice(it) }
				Buttons(
					primary = "Install",
					primaryEnabled = state.blocked == null,
					secondary = "Cancel",
					onPrimary = onInstall,
					onSecondary = onDismiss,
				)
			}

			is InstallSheetState.Running -> {
				Header(state.preview, state.icon)
				Details(state.preview, null, state.preview.splitCount > 0)
				RunningContent(state.stage)
				ExpressiveOutlinedButton(
					text = "Move to background",
					onClick = onMoveToBackground,
					modifier = Modifier.fillMaxWidth(),
				)
			}

			is InstallSheetState.Installed -> {
				Header(state.preview, null)
				Text(
					text = "Installed",
					style = MaterialTheme.typography.emphasizedTitleLarge,
					color = MaterialTheme.colorScheme.primary,
				)
				Text(
					text = state.versionName?.let { "Version $it is ready to use." }
						?: "The app is ready to use.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}

			is InstallSheetState.Failed -> {
				state.preview?.let { Header(it, state.icon) }
				Text(
					text = "Couldn't install",
					style = MaterialTheme.typography.emphasizedTitleLarge,
					color = MaterialTheme.colorScheme.error,
				)
				Text(
					text = state.reason,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
				if (state.canUseSystemInstaller) {
					ExpressiveButton(
						text = "Try system installer",
						onClick = onUseSystemInstaller,
						modifier = Modifier.fillMaxWidth(),
					)
				}
				ExpressiveOutlinedButton(
					text = "Close",
					onClick = onDismiss,
					modifier = Modifier.fillMaxWidth(),
				)
			}

			is InstallSheetState.Error -> {
				Text(
					text = "Can't install this file",
					style = MaterialTheme.typography.emphasizedTitleLarge,
					color = MaterialTheme.colorScheme.onSurface,
				)
				Text(
					text = state.message,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
				ExpressiveOutlinedButton(
					text = "Close",
					onClick = onDismiss,
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}

@Composable
private fun PreparingContent(fileName: String?) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		LoadingIndicator(modifier = Modifier.size(24.dp))
		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = "Preparing",
				style = MaterialTheme.typography.emphasizedTitleMedium,
				color = MaterialTheme.colorScheme.onSurface,
			)
			if (fileName != null) {
				Text(
					text = fileName,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}

@Composable
private fun Header(preview: InstallPreview, icon: android.graphics.Bitmap?) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		if (icon != null) {
			Image(
				bitmap = icon.asImageBitmap(),
				contentDescription = null,
				modifier = Modifier
					.size(52.dp)
					.clip(RoundedCornerShape(PrivateShapeValues.iconTile)),
			)
		} else {
			Column(
				modifier = Modifier
					.size(52.dp)
					.clip(RoundedCornerShape(PrivateShapeValues.iconTile))
					.background(MaterialTheme.colorScheme.surfaceContainerHighest),
				verticalArrangement = Arrangement.Center,
				horizontalAlignment = Alignment.CenterHorizontally,
			) {
				Icon(
					imageVector = Icons.Outlined.InstallMobile,
					contentDescription = null,
					tint = MaterialTheme.colorScheme.onSurfaceVariant,
					modifier = Modifier.size(26.dp),
				)
			}
		}
		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = preview.label,
				style = MaterialTheme.typography.emphasizedTitleLarge,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				text = preview.packageName,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

@Composable
private fun Details(preview: InstallPreview, backend: ShellBackend?, isArchive: Boolean) {
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Text(
			text = versionLine(preview),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		DetailLine("Size", humanSize(preview.sizeBytes))
		if (isArchive || preview.splitCount > 0) {
			DetailLine(
				"Splits",
				if (preview.splitCount == 0) "Single APK" else "${preview.splitCount} split APKs",
			)
		}
		if (preview.minSdk > 0) {
			DetailLine("Android", "minSdk ${preview.minSdk} · targetSdk ${preview.targetSdk}")
		}
		if (backend != null) {
			DetailLine("Install method", backendLabel(backend))
		}
	}
}

@Composable
private fun DetailLine(label: String, value: String) {
	Row(modifier = Modifier.fillMaxWidth()) {
		Text(
			text = label,
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier.width(110.dp),
		)
		Text(
			text = value,
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurface,
			modifier = Modifier.weight(1f),
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

@Composable
private fun Changes(preview: InstallPreview) {
	val added = preview.addedPermissions
	val removed = preview.removedPermissions
	// A reinstall has nothing to compare: the version row would only repeat
	// itself, so the block is shown for real version changes and permission deltas.
	val versionChange = preview.isUpdate || preview.isDowngrade
	if (added.isEmpty() && removed.isEmpty() && !versionChange) return

	HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
	Text(
		text = "What changes",
		style = MaterialTheme.typography.labelLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
	val installedCode = preview.installedVersionCode
	if (versionChange && installedCode != null) {
		DetailLine(
			"Version",
			versionLabel(preview.installedVersionName, installedCode) +
				" → " + versionLabel(preview.versionName, preview.versionCode),
		)
	}
	when {
		added.size > 4 -> DetailLine("New permissions", "${added.size} new")
		added.isNotEmpty() -> DetailLine("New permissions", added.joinToString { friendlyPermission(it) })
		else -> Unit
	}
	if (removed.isNotEmpty()) {
		DetailLine("Dropped", "${removed.size} no longer requested")
	}
}

@Composable
private fun Warnings(preview: InstallPreview) {
	if (preview.ignoredObbCount > 0) {
		Text(
			text = "This bundle carries OBB data that won't be installed. Some games need it.",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.error,
		)
	}
	if (preview.foreignPackage != null) {
		Text(
			text = "Contains ${preview.foreignPackage}",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.error,
		)
	}
}

@Composable
private fun BlockedNotice(reason: String) {
	Text(
		text = reason,
		style = MaterialTheme.typography.bodySmall,
		color = MaterialTheme.colorScheme.error,
	)
}

@Composable
private fun RunningContent(stage: InstallStage) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		LoadingIndicator(modifier = Modifier.size(22.dp))
		Text(
			text = when (stage) {
				InstallStage.EXTRACTING -> "Extracting"
				InstallStage.INSTALLING -> "Installing"
				InstallStage.VERIFYING -> "Finishing up"
			},
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun Buttons(
	primary: String,
	primaryEnabled: Boolean,
	secondary: String,
	onPrimary: () -> Unit,
	onSecondary: () -> Unit,
) {
	Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
		ExpressiveButton(
			text = primary,
			onClick = { if (primaryEnabled) onPrimary() },
			modifier = Modifier.fillMaxWidth(),
			enabled = primaryEnabled,
		)
		ExpressiveOutlinedButton(
			text = secondary,
			onClick = onSecondary,
			modifier = Modifier.fillMaxWidth(),
		)
	}
	Spacer(modifier = Modifier.height(2.dp))
}

/** `android.permission.CAMERA` -> `Camera`. */
internal fun friendlyPermission(permission: String): String =
	permission.substringAfterLast('.').lowercase()
		.split('_')
		.joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
