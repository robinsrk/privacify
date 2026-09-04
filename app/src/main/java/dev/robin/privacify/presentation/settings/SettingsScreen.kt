package dev.robin.privacify.presentation.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.PrivacifyBadge
import dev.robin.privacify.ui.components.PrivacifyChip
import dev.robin.privacify.ui.components.PrivacifyDivider
import dev.robin.privacify.ui.components.PrivacifyExpressiveCard
import dev.robin.privacify.ui.components.PrivacifyIconBox
import dev.robin.privacify.ui.components.PrivacifyProDialog
import dev.robin.privacify.ui.components.PrivacifySectionHeader
import dev.robin.privacify.ui.components.PrivacifyStatusIndicator
import dev.robin.privacify.ui.components.PrivacifySwitch
import dev.robin.privacify.ui.components.PrivacifyWarningBanner
import dev.robin.privacify.ui.theme.EmberSeed
import dev.robin.privacify.ui.theme.ExpressiveLargeIncreased
import dev.robin.privacify.ui.theme.ForestSeed
import dev.robin.privacify.ui.theme.MdSpacing
import dev.robin.privacify.ui.theme.TideSeed
import dev.robin.privacify.ui.theme.ZenSeed
import dev.robin.privacify.ui.theme.successColor
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.themeDataStore by preferencesDataStore(name = "theme_prefs")

@Composable
fun SettingsScreen(onNavigateToExemptions: () -> Unit = {}) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(context))
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshRuntimeStatus() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(MdSpacing.md)) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 4.dp))
            ProtectionSection(enabled = state.automationEnabled, onToggle = viewModel::onAutomationChanged, autostartEnabled = state.autostartEnabled, onAutostartToggle = viewModel::onAutostartChanged, onNavigateToExemptions = onNavigateToExemptions)
            ThemingSection()
            GeneralSection(state = state, onNotificationsChanged = viewModel::onNotificationsChanged, onScanFrequencyClick = viewModel::onScanFrequencyClicked, onThemeClick = viewModel::onThemeClicked)
            AdvancedSection(context = context, state = state, onShellTypeChange = viewModel::setShellType, onRefreshRuntimeStatus = { viewModel.refreshRuntimeStatus() }, onRequestShizukuPermission = { viewModel.requestShizukuPermission() })
            AboutSection()
            Footer()
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThemingSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPro = ProFeature.isAutoGuardAvailable()
    var showProDialog by remember { mutableStateOf(false) }
    var proLockedFeature by remember { mutableStateOf("") }
    val paletteFlow = remember { context.themeDataStore.data.map { it[stringPreferencesKey("theme_palette")] ?: ThemeRepository.DEFAULT_PALETTE } }
    val fontFlow = remember { context.themeDataStore.data.map { it[stringPreferencesKey("theme_font")] ?: ThemeRepository.DEFAULT_FONT } }
    val amoledFlow = remember { context.themeDataStore.data.map { it[booleanPreferencesKey("theme_amoled")] ?: ThemeRepository.DEFAULT_AMOLED } }
    val modeFlow = remember { context.themeDataStore.data.map { it[stringPreferencesKey("theme_mode")] ?: ThemeRepository.DEFAULT_MODE } }
    val palette by paletteFlow.collectAsState(initial = ThemeRepository.DEFAULT_PALETTE)
    val font by fontFlow.collectAsState(initial = ThemeRepository.DEFAULT_FONT)
    val amoled by amoledFlow.collectAsState(initial = ThemeRepository.DEFAULT_AMOLED)
    val mode by modeFlow.collectAsState(initial = ThemeRepository.DEFAULT_MODE)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrivacifySectionHeader(title = "Theming")
        Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(MdSpacing.md), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = "Palette", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                PaletteGrid(selected = palette, isPro = isPro, onSelect = { chosen ->
                    val locked = (chosen == "Ember" || chosen == "Forest") && !isPro
                    if (locked) { proLockedFeature = chosen; showProDialog = true } else scope.launch { context.themeDataStore.edit { it[stringPreferencesKey("theme_palette")] = chosen } }
                })
                PrivacifyDivider()
                Text(text = "Color Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                ColorStylePicker()
                PrivacifyDivider()
                FontDropdown(selectedFont = font, onSelect = { chosen -> scope.launch { context.themeDataStore.edit { it[stringPreferencesKey("theme_font")] = chosen } } })
                PrivacifyDivider()
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrivacifyIconBox(icon = Icons.Outlined.DarkMode, tint = MaterialTheme.colorScheme.primary, background = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        Column {
                            Text(text = "AMOLED Black", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(text = "Pure black background in dark mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PrivacifySwitch(checked = amoled, onCheckedChange = { v -> scope.launch { context.themeDataStore.edit { it[booleanPreferencesKey("theme_amoled")] = v } } })
                }
                PrivacifyDivider()
                Text(text = "Theme Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                ThemeModePicker(selected = mode, onSelect = { chosen -> scope.launch { context.themeDataStore.edit { it[stringPreferencesKey("theme_mode")] = chosen } } })
            }
        }
    }
    if (showProDialog) {
        PrivacifyProDialog(featureName = "$proLockedFeature Palette", description = "Unlock $proLockedFeature and Forest palettes with Privacify Pro for premium theming.", onDismiss = { showProDialog = false })
    }
}

@Composable
private fun PaletteGrid(selected: String, isPro: Boolean, onSelect: (String) -> Unit) {
    val palettes = listOf(
        "Tide" to TideSeed,
        "Zen" to ZenSeed,
        "Ember" to EmberSeed,
        "Forest" to ForestSeed
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            palettes.take(2).forEach { (name, color) -> PaletteCell(name = name, color = color, selected = selected == name, locked = (name == "Ember" || name == "Forest") && !isPro, onClick = { onSelect(name) }, modifier = Modifier.weight(1f)) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            palettes.drop(2).forEach { (name, color) -> PaletteCell(name = name, color = color, selected = selected == name, locked = !isPro, onClick = { onSelect(name) }, modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PaletteCell(name: String, color: Color, selected: Boolean, locked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clip(MaterialTheme.shapes.large).border(width = if (selected) 2.dp else 1.dp, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), shape = MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceBright).clickable { onClick() }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(color).border(width = if (selected) 3.dp else 0.dp, color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape = CircleShape), contentAlignment = Alignment.Center) {
            if (locked) Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f), CircleShape), contentAlignment = Alignment.Center) { Icon(imageVector = Icons.Outlined.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
            else if (selected) Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color.White)) {}
        }
        Text(text = name, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Black else FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        if (locked) Text(text = "PRO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ColorStylePicker() {
    val styles = listOf("Tonal Spot", "Vibrant", "Expressive", "Neutral", "Monochrome")
    var selected by remember { mutableStateOf(styles[0]) }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        styles.forEach { style ->
            FilterChip(
                selected = selected == style,
                onClick = { selected = style },
                label = { Text(text = style, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected == style) FontWeight.Black else FontWeight.SemiBold) },
                shape = ExpressiveLargeIncreased,
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontDropdown(selectedFont: String, onSelect: (String) -> Unit) {
    val fonts = listOf("GoogleSansFlex", "Inter", "Nunito", "Outfit", "Lexend", "Manrope", "SpaceGrotesk")
    var expanded by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrivacifyIconBox(icon = Icons.Outlined.TextFields, tint = MaterialTheme.colorScheme.tertiary, background = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f))
            Text(text = "Font", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(value = selectedFont, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.menuAnchor().width(160.dp), textStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), shape = ExpressiveLargeIncreased)
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                fonts.forEach { f ->
                    DropdownMenuItem(text = { Text(text = f, fontWeight = if (f == selectedFont) FontWeight.Black else FontWeight.Medium) }, onClick = { onSelect(f); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun ThemeModePicker(selected: String, onSelect: (String) -> Unit) {
    val modes = listOf("Light", "Dark", "System")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.forEach { m ->
            val isSelected = selected == m
            Box(modifier = Modifier.weight(1f).clip(ExpressiveLargeIncreased).background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceBright).border(width = if (isSelected) 2.dp else 1.dp, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), shape = ExpressiveLargeIncreased).clickable { onSelect(m) }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(text = m, style = MaterialTheme.typography.labelLarge, fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ProtectionSection(enabled: Boolean, onToggle: (Boolean) -> Unit, autostartEnabled: Boolean, onAutostartToggle: (Boolean) -> Unit, onNavigateToExemptions: () -> Unit) {
    var showAutostartProDialog by remember { mutableStateOf(false) }
    val isPro = ProFeature.isAutoGuardAvailable()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("privacify_prefs", Context.MODE_PRIVATE) }
    var micEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_mic_enabled", true)) }
    var cameraEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_camera_enabled", true)) }
    var locationEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_location_enabled", false)) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = "PROTECTION", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            PrivacifyBadge(text = "FEATURED", color = MaterialTheme.colorScheme.primary)
        }
        PrivacifyAutoGuardCard(enabled = enabled, onToggle = onToggle)
        if (enabled && isPro) {
            PrivacifyExpressiveCard {
                Column {
                    SettingsRow(title = "Microphone", subtitle = "Block mic when apps are listening", icon = Icons.Outlined.Mic, iconTint = MaterialTheme.colorScheme.error, iconBackground = MaterialTheme.colorScheme.error.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = micEnabled, onCheckedChange = { micEnabled = it; prefs.edit().putBoolean("auto_guard_mic_enabled", it).apply() }) })
                    PrivacifyDivider()
                    SettingsRow(title = "Camera", subtitle = "Block camera when apps are recording", icon = Icons.Outlined.Videocam, iconTint = MaterialTheme.colorScheme.primary, iconBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = cameraEnabled, onCheckedChange = { cameraEnabled = it; prefs.edit().putBoolean("auto_guard_camera_enabled", it).apply() }) })
                    PrivacifyDivider()
                    SettingsRow(title = "Location", subtitle = "Block location when apps are tracking", icon = Icons.Outlined.LocationOn, iconTint = MaterialTheme.colorScheme.tertiary, iconBackground = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = locationEnabled, onCheckedChange = { locationEnabled = it; prefs.edit().putBoolean("auto_guard_location_enabled", it).apply() }) })
                    PrivacifyDivider()
                    SettingsRow(title = "Face Unlock", subtitle = "Unblock camera briefly when screen turns on for face unlock", icon = Icons.Outlined.Lock, iconTint = MaterialTheme.colorScheme.secondary, iconBackground = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = prefs.getBoolean("auto_guard_face_unlock_enabled", true), onCheckedChange = { prefs.edit().putBoolean("auto_guard_face_unlock_enabled", it).apply() }) })
                }
            }
            PrivacifyExpressiveCard {
                SettingsRow(title = "Toast Notifications", subtitle = "Show toast when sensors are blocked or unblocked", icon = Icons.Outlined.Notifications, iconTint = MaterialTheme.colorScheme.primary, iconBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = prefs.getBoolean("auto_guard_toast_enabled", true), onCheckedChange = { prefs.edit().putBoolean("auto_guard_toast_enabled", it).apply() }) })
            }
            PrivacifyExpressiveCard {
                SettingsRow(title = "Exempted Apps", subtitle = "Apps that bypass Auto Guard sensor blocking", icon = Icons.Outlined.Shield, iconTint = MaterialTheme.colorScheme.tertiary, iconBackground = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f), onClick = onNavigateToExemptions, trailing = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(20.dp)) })
            }
        }
        PrivacifyExpressiveCard {
            SettingsRow(title = "App Autostart", subtitle = "Automatically start at boot", icon = Icons.Outlined.PowerSettingsNew, iconTint = MaterialTheme.colorScheme.primary, iconBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = autostartEnabled, onCheckedChange = { if (isPro) onAutostartToggle(it) else showAutostartProDialog = true }) })
        }
    }
    if (showAutostartProDialog) {
        PrivacifyProDialog(featureName = "App Autostart", description = "Automatically start the app at boot for persistent protection.", onDismiss = { showAutostartProDialog = false })
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String? = null, icon: ImageVector, iconTint: Color, iconBackground: Color, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        PrivacifyIconBox(icon = icon, tint = iconTint, background = iconBackground)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) { Spacer(modifier = Modifier.height(2.dp)); Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (trailing != null) { Spacer(modifier = Modifier.width(12.dp)); trailing() }
    }
}

@Composable
private fun GeneralSection(state: SettingsUiState, onNotificationsChanged: (Boolean) -> Unit, onScanFrequencyClick: () -> Unit, onThemeClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrivacifySectionHeader(title = "General")
        PrivacifyExpressiveCard {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsRow(title = "Notifications", subtitle = "Receive alerts when sensors are accessed", icon = Icons.Outlined.Notifications, iconTint = MaterialTheme.colorScheme.secondary, iconBackground = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), trailing = { PrivacifySwitch(checked = state.notificationsEnabled, onCheckedChange = onNotificationsChanged) })
                PrivacifyDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsRow(title = "Scan Frequency", subtitle = state.scanFrequencyLabel, icon = Icons.Outlined.Radar, iconTint = MaterialTheme.colorScheme.tertiary, iconBackground = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f), onClick = onScanFrequencyClick)
                PrivacifyDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsRow(title = "App Theme", subtitle = state.themeLabel, icon = Icons.Outlined.DarkMode, iconTint = MaterialTheme.colorScheme.tertiary, iconBackground = MaterialTheme.colorScheme.tertiaryContainer, onClick = onThemeClick)
            }
        }
    }
}

@Composable
private fun AdvancedSection(context: android.content.Context, state: SettingsUiState, onShellTypeChange: (String) -> Unit, onRefreshRuntimeStatus: () -> Unit, onRequestShizukuPermission: () -> Unit) {
    val shellOptions = listOf("Auto", "Root", "Shizuku")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = "ADVANCED", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrivacifyStatusIndicator(status = if (state.rootAvailable) "Root" else "No Root", color = if (state.rootAvailable) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.error)
                if (state.shizukuStatus.isNotEmpty()) {
                    val shizukuColor = when { state.shizukuReady -> MaterialTheme.colorScheme.successColor; state.shizukuStatus == "Unknown" -> MaterialTheme.colorScheme.onSurfaceVariant; else -> MaterialTheme.colorScheme.error }
                    PrivacifyStatusIndicator(status = if (state.shizukuReady) "Shizuku" else state.shizukuStatus, color = shizukuColor)
                }
                PrivacifyChip(text = "Root/Shizuku", color = MaterialTheme.colorScheme.tertiary)
            }
        }
        PrivacifyExpressiveCard {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrivacifyIconBox(icon = Icons.Outlined.Terminal, tint = MaterialTheme.colorScheme.tertiary, background = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Shell Type", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                shellOptions.forEach { option ->
                                    val isSelected = option == state.shellTypeLabel
                                    Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceBright).clickable { val newValue = when (option) { "Root" -> "root"; "Shizuku" -> "shizuku"; else -> "auto" }; onShellTypeChange(newValue); if (option == "Shizuku" && state.shizukuStatus != "Ready") onRequestShizukuPermission(); onRefreshRuntimeStatus() }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        Text(text = option, style = MaterialTheme.typography.labelLarge, fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (state.activeShellMethod.isNotEmpty()) { Spacer(modifier = Modifier.height(4.dp)); Text(text = "Active: ${state.activeShellMethod}", style = MaterialTheme.typography.bodySmall, color = if (state.activeShellMethod == "Root") MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Medium) }
                        }
                    }
                }
            }
        }
        PrivacifyWarningBanner(text = "Root or Shizuku privileges required for advanced features.")
        if (state.automationEnabled) {
            PrivacifyExpressiveCard {
                SettingsRow(title = "Battery Optimization", subtitle = if (state.batteryOptimizationGranted) "Already unrestricted" else "Disable for reliable background operation", icon = Icons.Outlined.Shield, iconTint = if (state.batteryOptimizationGranted) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary, iconBackground = (if (state.batteryOptimizationGranted) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary).copy(alpha = 0.12f), onClick = {
                    try { val intent = android.content.Intent().apply { action = android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS; data = android.net.Uri.parse("package:${context.packageName}") }; context.startActivity(intent) } catch (e: Exception) { try { val intent = android.content.Intent().apply { action = android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS }; context.startActivity(intent) } catch (e2: Exception) { android.util.Log.e("SettingsScreen", "Failed to open battery settings", e2) } }
                })
            }
        }
    }
}

@Composable
private fun AboutSection() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showUpdateProDialog by remember { mutableStateOf(false) }
    val versionName = remember { try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0" } catch (_: Exception) { "1.0.0" } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrivacifySectionHeader(title = "About")
        PrivacifyExpressiveCard {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                SettingsRow(title = "Open Source", subtitle = "View source on GitHub", icon = Icons.Outlined.Code, iconTint = MaterialTheme.colorScheme.primary, iconBackground = MaterialTheme.colorScheme.primaryContainer, onClick = { try { uriHandler.openUri("https://github.com/robinsrk/privacify") } catch (_: Exception) {} })
                PrivacifyDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsRow(title = "Check for Updates", subtitle = "Check for new version on Patreon", icon = Icons.Outlined.CloudDownload, iconTint = MaterialTheme.colorScheme.primary, iconBackground = MaterialTheme.colorScheme.primaryContainer, onClick = { if (ProFeature.isAutoGuardAvailable()) { try { val intent = Intent().apply { setClassName(context, "dev.robin.privacify.pro.update.UpdateActivity"); putExtra("manual_check", true); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }; context.startActivity(intent) } catch (_: Exception) {} } else showUpdateProDialog = true })
                PrivacifyDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsRow(title = "Version", subtitle = versionName, icon = Icons.Outlined.Info, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, iconBackground = MaterialTheme.colorScheme.surfaceBright)
            }
        }
    }
    if (showUpdateProDialog) { PrivacifyProDialog(featureName = "Automatic Update Check", description = "Get the latest Privacify Pro version directly from Patreon with one tap.", onDismiss = { showUpdateProDialog = false }) }
}

@Composable
private fun Footer() {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "Privacify Control Center", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}
