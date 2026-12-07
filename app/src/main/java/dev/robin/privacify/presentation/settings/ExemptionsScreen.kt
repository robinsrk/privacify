package dev.robin.privacify.presentation.settings

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.expressive.PetalPage
import dev.robin.privacify.ui.expressive.PetalCard
import dev.robin.privacify.ui.expressive.PetalButton
import dev.robin.privacify.ui.expressive.PetalChip
import dev.robin.privacify.ui.expressive.PetalDialog
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalIconTile
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSearchField
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.theme.successColor

private const val PREFS_NAME = "privacify_prefs"

private fun exemptionKey(sensorType: String) = "auto_guard_exemption_$sensorType"

private fun getExemptionSet(context: Context, sensorType: String): Set<String> {
	val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
	return prefs.getStringSet(exemptionKey(sensorType), emptySet()) ?: emptySet()
}

private fun addExemption(context: Context, sensorType: String, pkg: String) {
	val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
	val current = prefs.getStringSet(exemptionKey(sensorType), emptySet())?.toMutableSet() ?: mutableSetOf()
	current.add(pkg)
	prefs.edit().putStringSet(exemptionKey(sensorType), current).apply()
}

private fun removeExemption(context: Context, sensorType: String, pkg: String) {
	val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
	val current = prefs.getStringSet(exemptionKey(sensorType), emptySet())?.toMutableSet() ?: mutableSetOf()
	current.remove(pkg)
	prefs.edit().putStringSet(exemptionKey(sensorType), current).apply()
}

private data class SensorTab(val type: String, val label: String, val icon: ImageVector)

private val sensorTabs = listOf(
	SensorTab("MIC", "Microphone", Icons.Outlined.Mic),
	SensorTab("CAMERA", "Camera", Icons.Outlined.Videocam),
	SensorTab("LOCATION", "Location", Icons.Outlined.LocationOn),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExemptionsScreen() {
	val context = LocalContext.current
	var selectedTabIndex by remember { mutableIntStateOf(0) }
	var showAppPicker by remember { mutableStateOf(false) }
	var refreshTrigger by remember { mutableIntStateOf(0) }

	val currentSensor = sensorTabs[selectedTabIndex].type
	val exemptions = remember(currentSensor, refreshTrigger) {
		getExemptionSet(context, currentSensor)
	}

	PetalPage {
		Column(modifier = Modifier.fillMaxSize()) {
			PetalHeader(
				title = "Exemptions",
				subtitle = "Apps that bypass Auto Guard",
				actions = {
					IconButton(onClick = { showAppPicker = true }) {
						Icon(Icons.Filled.Add, contentDescription = "Add app")
					}
				},
			)

			FlowRow(
				modifier = Modifier.padding(top = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				sensorTabs.forEachIndexed { index, tab ->
					PetalChip(
						label = tab.label,
						selected = selectedTabIndex == index,
						onClick = { selectedTabIndex = index },
					)
				}
			}

			LazyColumn(
				modifier = Modifier
					.weight(1f)
					.fillMaxWidth(),
				contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
				verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
			) {
				if (exemptions.isEmpty()) {
					item {
						EmptyExemptions(
							sensorLabel = sensorTabs[selectedTabIndex].label,
							onAdd = { showAppPicker = true },
						)
					}
				} else {
					item {
						PetalSection(title = sensorTabs[selectedTabIndex].label) {
							PetalRowGroup {
								exemptions.toList().forEach { pkg ->
									ExemptionRow(
										packageName = pkg,
										onRemove = {
											removeExemption(context, currentSensor, pkg)
											refreshTrigger++
										},
									)
								}
							}
						}
					}
				}
			}
		}
	}

	if (showAppPicker) {
		AppPickerDialog(
			currentExemptions = getExemptionSet(context, currentSensor),
			onSelect = { pkg ->
				addExemption(context, currentSensor, pkg)
				refreshTrigger++
				showAppPicker = false
			},
			onDismiss = { showAppPicker = false },
		)
	}
}

@Composable
private fun EmptyExemptions(sensorLabel: String, onAdd: () -> Unit) {
	val colorScheme = MaterialTheme.colorScheme
	PetalCard {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 24.dp, vertical = 28.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			PetalIconTile(
				icon = Icons.Outlined.Shield,
				tint = colorScheme.successColor,
				size = 52.dp,
			)
			Text(
				text = "No exemptions yet",
				style = MaterialTheme.typography.titleMedium,
				color = colorScheme.onSurface,
			)
			Text(
				text = "Apps you exempt will keep using the ${sensorLabel.lowercase()} while Auto Guard is protecting the rest.",
				style = MaterialTheme.typography.bodySmall,
				color = colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)
			Spacer(modifier = Modifier.size(2.dp))
			PetalButton(text = "Add app", onClick = onAdd)
		}
	}
}

@Composable
private fun ExemptionRow(packageName: String, onRemove: () -> Unit) {
	val context = LocalContext.current
	val appDisplayName = remember(packageName) {
		try {
			val pm = context.packageManager
			val ai = pm.getApplicationInfo(packageName, 0)
			pm.getApplicationLabel(ai).toString()
		} catch (_: Exception) {
			packageName
		}
	}
	val iconPainter = remember(packageName) {
		try {
			val pm = context.packageManager
			val ai = pm.getApplicationInfo(packageName, 0)
			val drawable = pm.getApplicationIcon(ai)
			val w = drawable.intrinsicWidth.coerceAtLeast(1)
			val h = drawable.intrinsicHeight.coerceAtLeast(1)
			val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
			val canvas = Canvas(bitmap)
			drawable.setBounds(0, 0, w, h)
			drawable.draw(canvas)
			BitmapPainter(bitmap.asImageBitmap())
		} catch (_: Exception) {
			null
		}
	}

	Row(
		modifier = Modifier
			.fillMaxWidth()
			.background(MaterialTheme.colorScheme.surfaceContainer, RectangleShape)
			.heightIn(min = 68.dp)
			.padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		if (iconPainter != null) {
			Image(
				painter = iconPainter,
				contentDescription = null,
				modifier = Modifier
					.size(42.dp)
					.clip(RoundedCornerShape(13.dp)),
			)
		} else {
			Box(
				modifier = Modifier
					.size(42.dp)
					.clip(RoundedCornerShape(13.dp))
					.background(MaterialTheme.colorScheme.surfaceContainerHighest),
				contentAlignment = Alignment.Center,
			) {
				Text(
					text = appDisplayName.take(1).uppercase(),
					style = MaterialTheme.typography.titleMedium,
					color = MaterialTheme.colorScheme.onSurface,
				)
			}
		}
		Spacer(modifier = Modifier.width(14.dp))
		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = appDisplayName,
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				text = packageName,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
		IconButton(onClick = onRemove) {
			Icon(
				imageVector = Icons.Filled.Close,
				contentDescription = "Remove exemption",
				tint = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

private data class PickerAppInfo(
	val packageName: String,
	val displayName: String,
	val iconPainter: androidx.compose.ui.graphics.painter.Painter?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppPickerDialog(
	currentExemptions: Set<String>,
	onSelect: (String) -> Unit,
	onDismiss: () -> Unit,
) {
	val context = LocalContext.current
	var searchQuery by remember { mutableStateOf("") }

	val allApps = remember {
		try {
			val pm = context.packageManager
			val intent = Intent(Intent.ACTION_MAIN).apply {
				addCategory(Intent.CATEGORY_LAUNCHER)
			}
			val packages = pm.queryIntentActivities(intent, 0)
				.map { it.activityInfo.packageName }
				.distinct()
				.sorted()
			packages.mapNotNull { pkg ->
				if (pkg in currentExemptions) return@mapNotNull null
				try {
					val ai = pm.getApplicationInfo(pkg, 0)
					val name = pm.getApplicationLabel(ai).toString()
					val drawable = pm.getApplicationIcon(ai)
					val w = drawable.intrinsicWidth.coerceAtLeast(1)
					val h = drawable.intrinsicHeight.coerceAtLeast(1)
					val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
					val canvas = Canvas(bitmap)
					drawable.setBounds(0, 0, w, h)
					drawable.draw(canvas)
					PickerAppInfo(pkg, name, BitmapPainter(bitmap.asImageBitmap()))
				} catch (_: Exception) {
					PickerAppInfo(pkg, pkg, null)
				}
			}
		} catch (_: Exception) {
			emptyList()
		}
	}

	val filteredApps = remember(searchQuery, allApps) {
		if (searchQuery.isBlank()) allApps
		else allApps.filter {
			it.displayName.contains(searchQuery, ignoreCase = true) ||
				it.packageName.contains(searchQuery, ignoreCase = true)
		}
	}

	PetalDialog(onDismiss = onDismiss) {
		Text(
			text = "Add app",
			style = MaterialTheme.typography.titleLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)

		PetalSearchField(
			value = searchQuery,
			onValueChange = { searchQuery = it },
			placeholder = "Search apps",
			onSubmit = {},
		)

		if (filteredApps.isEmpty()) {
			Text(
				text = "No apps found",
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(vertical = 8.dp),
			)
		} else {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(max = 360.dp)
					.verticalScroll(rememberScrollState()),
			) {
				filteredApps.forEach { app ->
					PickerRow(
						displayName = app.displayName,
						packageName = app.packageName,
						iconPainter = app.iconPainter,
						onClick = { onSelect(app.packageName) },
					)
				}
			}
		}
	}
}

@Composable
private fun PickerRow(
	displayName: String,
	packageName: String,
	iconPainter: androidx.compose.ui.graphics.painter.Painter?,
	onClick: () -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.clickable(onClick = onClick)
			.padding(vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		if (iconPainter != null) {
			Image(
				painter = iconPainter,
				contentDescription = null,
				modifier = Modifier
					.size(32.dp)
					.clip(RoundedCornerShape(9.dp)),
			)
		} else {
			Box(
				modifier = Modifier
					.size(32.dp)
					.clip(RoundedCornerShape(9.dp))
					.background(MaterialTheme.colorScheme.surfaceContainerHighest),
				contentAlignment = Alignment.Center,
			) {
				Text(
					text = displayName.take(1).uppercase(),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurface,
				)
			}
		}
		Spacer(modifier = Modifier.width(12.dp))
		Column {
			Text(
				text = displayName,
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurface,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				text = packageName,
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}
