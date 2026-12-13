package dev.robin.privacify.presentation.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.theme.PrivateShapeValues

@Composable
fun HostsEditorScreen() {
	val context = LocalContext.current
	val viewModel: HostsEditorViewModel = viewModel(factory = HostsEditorViewModel.Factory)
	val state by viewModel.state.collectAsState()

	LaunchedEffect(state.statusMessage) {
		state.statusMessage?.let {
			Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
			viewModel.clearStatusMessage()
		}
	}

	ExpressivePage {
		Column(
			modifier = Modifier.fillMaxSize(),
			verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing),
		) {
			ExpressiveHeader(
				title = "Hosts editor",
				subtitle = "Block domains at the system level",
			)

			ExpressiveSection(title = "Add a rule") {
				ExpressiveCard {
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.padding(12.dp),
						horizontalArrangement = Arrangement.spacedBy(8.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						TextField(
							value = state.newDomain,
							onValueChange = { viewModel.onNewDomainChanged(it) },
							modifier = Modifier.weight(1f),
							singleLine = true,
							shape = RoundedCornerShape(PrivateShapeValues.card),
							placeholder = {
								Text(
									text = "domain.to.block",
									style = MaterialTheme.typography.bodyMedium,
									color = MaterialTheme.colorScheme.onSurfaceVariant,
								)
							},
							colors = TextFieldDefaults.colors(
								focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
								unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
								focusedIndicatorColor = Color.Transparent,
								unfocusedIndicatorColor = Color.Transparent,
							),
						)
						ExpressiveButton(
							text = "Add",
							onClick = { viewModel.addBlockRule() },
						)
					}
				}
			}

			Text(
				text = "Hosts file",
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(start = 4.dp),
			)

			TextField(
				value = state.content,
				onValueChange = { viewModel.onContentChanged(it) },
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f),
				shape = RoundedCornerShape(PrivateShapeValues.card),
				textStyle = MaterialTheme.typography.bodySmall,
				colors = TextFieldDefaults.colors(
					focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
					unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
					focusedIndicatorColor = Color.Transparent,
					unfocusedIndicatorColor = Color.Transparent,
				),
			)

			ExpressiveButton(
				text = "Save changes",
				onClick = { viewModel.saveHosts() },
				modifier = Modifier.fillMaxWidth(),
			)

			Spacer(modifier = Modifier.height(4.dp))
		}
	}
}
