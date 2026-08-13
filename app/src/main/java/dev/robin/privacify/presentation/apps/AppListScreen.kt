package dev.robin.privacify.presentation.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel

@Composable
fun AppListScreen(
	kind: String,
	value: String,
	onBack: () -> Unit
) {
	val context = LocalContext.current
	val scanner = remember { SystemPermissionScanner.getInstance(context) }
	val apps by scanner.apps.collectAsState()
	var selectedApp by remember { mutableStateOf<AppPrivacyInfo?>(null) }

	val title = when (kind) {
		"risk" -> when (value) {
			"high" -> "High Risk Apps"
			"medium" -> "Moderate Risk Apps"
			else -> "Safe Apps"
		}

		"perm" -> {
			val label = when (value) {
				"location_on" -> "Location"
				"photo_camera" -> "Camera"
				"mic" -> "Microphone"
				"contacts" -> "Contacts"
				"phone" -> "SMS/Phone"
				else -> value
			}
			"Apps with $label Access"
		}

		else -> "Apps"
	}

	val filtered = remember(apps, kind, value) {
		when (kind) {
			"risk" -> when (value) {
				"high" -> apps.filter { it.riskLevel == AppRiskLevel.High }
				"medium" -> apps.filter { it.riskLevel == AppRiskLevel.Medium }
				else -> apps.filter { it.riskLevel == AppRiskLevel.Low }
			}

			"perm" -> apps.filter { it.permissionIcons.contains(value) }
			else -> apps
		}
	}

	Surface(
		modifier = Modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.background
	) {
		Column(modifier = Modifier.fillMaxSize()) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 8.dp, vertical = 8.dp),
				verticalAlignment = Alignment.CenterVertically
			) {
				IconButton(onClick = onBack) {
					Icon(
						imageVector = Icons.AutoMirrored.Filled.ArrowBack,
						contentDescription = "Back",
						tint = MaterialTheme.colorScheme.onSurface
					)
				}
				Column(modifier = Modifier.weight(1f)) {
					Text(
						text = title,
						style = MaterialTheme.typography.titleLarge,
						fontWeight = FontWeight.Black
					)
					Text(
						text = "${filtered.size} app${if (filtered.size != 1) "s" else ""}",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}

			if (filtered.isEmpty()) {
				Column(
					modifier = Modifier
						.fillMaxSize()
						.padding(32.dp),
					verticalArrangement = Arrangement.Center,
					horizontalAlignment = Alignment.CenterHorizontally
				) {
					Text(
						text = when (kind) {
							"risk" -> when (value) {
								"high" -> "No high risk apps detected"
								"medium" -> "No moderate risk apps detected"
								else -> "No safe apps found"
							}

							else -> "No apps found"
						},
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			} else {
				LazyColumn(
					modifier = Modifier.fillMaxSize(),
					contentPadding = androidx.compose.foundation.layout.PaddingValues(
						start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp
					),
					verticalArrangement = Arrangement.spacedBy(10.dp)
				) {
					items(filtered, key = { it.packageName }) { app ->
						AppRow(
							app = app,
							onClick = { selectedApp = app }
						)
					}
				}
			}
		}
	}

	selectedApp?.let { app ->
		AppDetailBottomSheet(
			packageName = app.packageName,
			onDismiss = { selectedApp = null }
		)
	}
}
