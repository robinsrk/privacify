package dev.robin.privacify.presentation.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MotionPhotosOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.core.theme.ThemeStateProvider
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.PrivacifyBadge
import dev.robin.privacify.ui.components.PrivacifyChip
import dev.robin.privacify.ui.components.PrivacifyProDialog
import dev.robin.privacify.ui.components.PrivacifyStatusIndicator
import dev.robin.privacify.ui.components.PrivacifyWarningBanner
import dev.robin.privacify.ui.expressive.BloomPageBackground
import dev.robin.privacify.ui.expressive.LocalBloomEnabled
import dev.robin.privacify.ui.expressive.PetalActionRow
import dev.robin.privacify.ui.expressive.PetalChip
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalGroupRow
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSection
import dev.robin.privacify.ui.expressive.PetalSectionSpacing
import dev.robin.privacify.ui.expressive.PetalToggleRow
import dev.robin.privacify.ui.theme.EmberSeed
import dev.robin.privacify.ui.theme.ExpressiveLargeIncreased
import dev.robin.privacify.ui.theme.ForestSeed
import dev.robin.privacify.ui.theme.TideSeed
import dev.robin.privacify.ui.theme.ZenSeed
import dev.robin.privacify.ui.theme.successColor
import kotlinx.coroutines.launch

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
    BloomPageBackground(enabled = LocalBloomEnabled.current) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing)
        ) {
            PetalHeader(title = "Settings", subtitle = null)
            ProtectionSection(enabled = state.automationEnabled, onToggle = viewModel::onAutomationChanged, autostartEnabled = state.autostartEnabled, onAutostartToggle = viewModel::onAutostartChanged, onNavigateToExemptions = onNavigateToExemptions)
            AppearanceSection()
            GeneralSection(state = state, onNotificationsChanged = viewModel::onNotificationsChanged, onScanFrequencyClick = viewModel::onScanFrequencyClicked, onThemeClick = viewModel::onThemeClicked)
            AdvancedSection(context = context, state = state, onShellTypeChange = viewModel::setShellType, onRefreshRuntimeStatus = { viewModel.refreshRuntimeStatus() }, onRequestShizukuPermission = { viewModel.requestShizukuPermission() })
            AboutSection()
            Footer()
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPro = ProFeature.isAutoGuardAvailable()
    var showProDialog by remember { mutableStateOf(false) }
    var proLockedFeature by remember { mutableStateOf("") }
    val repository = remember(context) { ThemeStateProvider.repository(context) }
    val userPreferences = remember(context) { UserPreferencesManager.getInstance(context) }
    val palette by repository.palette.collectAsState(initial = ThemeRepository.DEFAULT_PALETTE)
    val font by repository.font.collectAsState(initial = ThemeRepository.DEFAULT_FONT)
    val amoled by repository.amoled.collectAsState(initial = ThemeRepository.DEFAULT_AMOLED)
    val mode by repository.mode.collectAsState(initial = ThemeRepository.DEFAULT_MODE)
    val colorStyle by repository.colorStyle.collectAsState(initial = ThemeRepository.DEFAULT_COLOR_STYLE)
    val monet by repository.monet.collectAsState(initial = ThemeRepository.DEFAULT_MONET)
    val bloom by userPreferences.bloomEnabled.collectAsState()
    val expressiveShapes by userPreferences.expressiveShapesEnabled.collectAsState()
    val navLabels by userPreferences.navLabelsEnabled.collectAsState()
    val reduceMotion by userPreferences.reduceMotion.collectAsState()
    val haptics by userPreferences.hapticsEnabled.collectAsState()
    val navSounds by userPreferences.navSoundsEnabled.collectAsState()
    val supportsMonet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    PetalSection(title = "Appearance") {
        GroupLabel(text = "Theme Mode")
        ThemeModePicker(selected = mode, onSelect = { chosen -> scope.launch { repository.setMode(chosen) } })
        Spacer(modifier = Modifier.height(8.dp))
        GroupLabel(text = "Palette")
        PaletteGrid(selected = palette, isPro = isPro, onSelect = { chosen ->
            val locked = (chosen == "Ember" || chosen == "Forest") && !isPro
            if (locked) { proLockedFeature = chosen; showProDialog = true } else scope.launch { repository.setPalette(chosen) }
        })
        Spacer(modifier = Modifier.height(8.dp))
        GroupLabel(text = "Color Style")
        ColorStylePicker(selected = colorStyle, onSelect = { chosen -> scope.launch { repository.setColorStyle(chosen) } })
        Spacer(modifier = Modifier.height(8.dp))
        PetalRowGroup {
            FontDropdown(selectedFont = font, onSelect = { chosen -> scope.launch { repository.setFont(chosen) } }, position = PetalGroupPosition.TOP)
            PetalToggleRow(icon = Icons.Outlined.Wallpaper, iconTint = MaterialTheme.colorScheme.primary, title = "Monet Colors", subtitle = if (supportsMonet) "Use wallpaper-based colors (Android 12+)" else "Requires Android 12 or newer", checked = monet, onCheckedChange = { v -> scope.launch { repository.setMonet(v) } }, position = PetalGroupPosition.MIDDLE, enabled = supportsMonet)
            PetalToggleRow(icon = Icons.Outlined.Brightness4, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "AMOLED Black", subtitle = "Pure black background in dark mode", checked = amoled, onCheckedChange = { v -> scope.launch { repository.setAmoled(v) } }, position = PetalGroupPosition.MIDDLE)
            PetalToggleRow(icon = Icons.Outlined.BlurOn, iconTint = MaterialTheme.colorScheme.tertiary, title = "Bloom Background", subtitle = "Animated accent shapes behind pages", checked = bloom, onCheckedChange = { v -> userPreferences.setBloomEnabled(v) }, position = PetalGroupPosition.MIDDLE)
            PetalToggleRow(icon = Icons.Outlined.AutoAwesome, iconTint = MaterialTheme.colorScheme.secondary, title = "Expressive Shapes", subtitle = "Morphing shapes and expressive styling", checked = expressiveShapes, onCheckedChange = { v -> userPreferences.setExpressiveShapesEnabled(v) }, position = PetalGroupPosition.MIDDLE)
            PetalToggleRow(icon = Icons.Outlined.Label, iconTint = MaterialTheme.colorScheme.primary, title = "Navigation Labels", subtitle = "Show text labels in the bottom bar", checked = navLabels, onCheckedChange = { v -> userPreferences.setNavLabelsEnabled(v) }, position = PetalGroupPosition.MIDDLE)
            PetalToggleRow(icon = Icons.Outlined.MotionPhotosOff, iconTint = MaterialTheme.colorScheme.tertiary, title = "Reduce Motion", subtitle = "Collapse animations to instant snaps", checked = reduceMotion, onCheckedChange = { v -> userPreferences.setReduceMotion(v) }, position = PetalGroupPosition.MIDDLE)
            PetalToggleRow(icon = Icons.Outlined.Vibration, iconTint = MaterialTheme.colorScheme.secondary, title = "Haptics", subtitle = "Vibration feedback on touch", checked = haptics, onCheckedChange = { v -> userPreferences.setHapticsEnabled(v) }, position = PetalGroupPosition.MIDDLE)
            PetalToggleRow(icon = Icons.Outlined.MusicNote, iconTint = MaterialTheme.colorScheme.primary, title = "Navigation Sounds", subtitle = "Play sounds when switching tabs", checked = navSounds, onCheckedChange = { v -> userPreferences.setNavSoundsEnabled(v) }, position = PetalGroupPosition.BOTTOM)
        }
    }
    if (showProDialog) {
        PrivacifyProDialog(featureName = "$proLockedFeature Palette", description = "Unlock $proLockedFeature and Forest palettes with Privacify Pro for premium theming.", onDismiss = { showProDialog = false })
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeModePicker(selected: String, onSelect: (String) -> Unit) {
    val modes = listOf("Light", "Dark", "System")
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.forEach { m ->
            PetalChip(label = m, selected = selected == m, onClick = { onSelect(m) })
        }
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
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.clip(MaterialTheme.shapes.large).border(width = if (selected) 2.dp else 1.dp, color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.4f), shape = MaterialTheme.shapes.large).background(scheme.surfaceBright).clickable { onClick() }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(color).border(width = if (selected) 3.dp else 0.dp, color = if (selected) scheme.primary else Color.Transparent, shape = CircleShape), contentAlignment = Alignment.Center) {
            if (locked) Box(modifier = Modifier.fillMaxSize().background(scheme.scrim.copy(alpha = 0.35f), CircleShape), contentAlignment = Alignment.Center) { Icon(imageVector = Icons.Outlined.Lock, contentDescription = null, tint = scheme.inverseOnSurface, modifier = Modifier.size(18.dp)) }
            else if (selected) Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(scheme.surface)) {}
        }
        Text(text = name, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Black else FontWeight.Bold, color = if (selected) scheme.primary else scheme.onSurface)
        if (locked) Text(text = "PRO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = scheme.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorStylePicker(selected: String, onSelect: (String) -> Unit) {
    val styles = listOf("Tonal Spot", "Expressive", "Vibrant", "Muted")
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        styles.forEach { style ->
            PetalChip(label = style, selected = selected.equals(style, ignoreCase = true), onClick = { onSelect(style) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontDropdown(selectedFont: String, onSelect: (String) -> Unit, position: PetalGroupPosition) {
    val fonts = listOf("GoogleSansFlex", "Inter", "Nunito", "Outfit", "Lexend", "Manrope", "SpaceGrotesk")
    var expanded by remember { mutableStateOf(false) }
    PetalGroupRow(
        icon = Icons.Outlined.TextFields,
        iconTint = MaterialTheme.colorScheme.tertiary,
        title = "Font",
        subtitle = null,
        position = position,
        trailing = {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(value = selectedFont, onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.menuAnchor().width(160.dp), textStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), shape = ExpressiveLargeIncreased, singleLine = true)
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    fonts.forEach { f ->
                        DropdownMenuItem(text = { Text(text = f, fontWeight = if (f == selectedFont) FontWeight.Black else FontWeight.Medium) }, onClick = { onSelect(f); expanded = false })
                    }
                }
            }
        }
    )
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
    var faceUnlockEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_face_unlock_enabled", true)) }
    var toastEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_toast_enabled", true)) }
    PetalSection(title = "Protection") {
        PrivacifyBadge(text = "FEATURED", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
        PrivacifyAutoGuardCard(enabled = enabled, onToggle = onToggle)
        if (enabled && isPro) {
            PetalRowGroup {
                PetalToggleRow(icon = Icons.Outlined.Mic, iconTint = MaterialTheme.colorScheme.error, title = "Microphone", subtitle = "Block mic when apps are listening", checked = micEnabled, onCheckedChange = { micEnabled = it; prefs.edit().putBoolean("auto_guard_mic_enabled", it).apply() }, position = PetalGroupPosition.TOP)
                PetalToggleRow(icon = Icons.Outlined.Videocam, iconTint = MaterialTheme.colorScheme.primary, title = "Camera", subtitle = "Block camera when apps are recording", checked = cameraEnabled, onCheckedChange = { cameraEnabled = it; prefs.edit().putBoolean("auto_guard_camera_enabled", it).apply() }, position = PetalGroupPosition.MIDDLE)
                PetalToggleRow(icon = Icons.Outlined.LocationOn, iconTint = MaterialTheme.colorScheme.tertiary, title = "Location", subtitle = "Block location when apps are tracking", checked = locationEnabled, onCheckedChange = { locationEnabled = it; prefs.edit().putBoolean("auto_guard_location_enabled", it).apply() }, position = PetalGroupPosition.MIDDLE)
                PetalToggleRow(icon = Icons.Outlined.Lock, iconTint = MaterialTheme.colorScheme.secondary, title = "Face Unlock", subtitle = "Unblock camera briefly when screen turns on for face unlock", checked = faceUnlockEnabled, onCheckedChange = { faceUnlockEnabled = it; prefs.edit().putBoolean("auto_guard_face_unlock_enabled", it).apply() }, position = PetalGroupPosition.BOTTOM)
            }
            PetalRowGroup {
                PetalToggleRow(icon = Icons.Outlined.Notifications, iconTint = MaterialTheme.colorScheme.primary, title = "Toast Notifications", subtitle = "Show toast when sensors are blocked or unblocked", checked = toastEnabled, onCheckedChange = { toastEnabled = it; prefs.edit().putBoolean("auto_guard_toast_enabled", it).apply() }, position = PetalGroupPosition.SINGLE)
            }
            PetalRowGroup {
                PetalActionRow(icon = Icons.Outlined.Shield, iconTint = MaterialTheme.colorScheme.tertiary, title = "Exempted Apps", subtitle = "Apps that bypass Auto Guard sensor blocking", position = PetalGroupPosition.SINGLE, onClick = onNavigateToExemptions)
            }
        }
        PetalRowGroup {
            PetalToggleRow(icon = Icons.Outlined.PowerSettingsNew, iconTint = MaterialTheme.colorScheme.primary, title = "App Autostart", subtitle = "Automatically start at boot", checked = autostartEnabled, onCheckedChange = { if (isPro) onAutostartToggle(it) else showAutostartProDialog = true }, position = PetalGroupPosition.SINGLE)
        }
    }
    if (showAutostartProDialog) {
        PrivacifyProDialog(featureName = "App Autostart", description = "Automatically start the app at boot for persistent protection.", onDismiss = { showAutostartProDialog = false })
    }
}

@Composable
private fun GeneralSection(state: SettingsUiState, onNotificationsChanged: (Boolean) -> Unit, onScanFrequencyClick: () -> Unit, onThemeClick: () -> Unit) {
    PetalSection(title = "General") {
        PetalRowGroup {
            PetalToggleRow(icon = Icons.Outlined.Notifications, iconTint = MaterialTheme.colorScheme.secondary, title = "Notifications", subtitle = "Receive alerts when sensors are accessed", checked = state.notificationsEnabled, onCheckedChange = onNotificationsChanged, position = PetalGroupPosition.TOP)
            PetalActionRow(icon = Icons.Outlined.Radar, iconTint = MaterialTheme.colorScheme.tertiary, title = "Scan Frequency", subtitle = state.scanFrequencyLabel, position = PetalGroupPosition.MIDDLE, onClick = onScanFrequencyClick)
            PetalActionRow(icon = Icons.Outlined.DarkMode, iconTint = MaterialTheme.colorScheme.tertiary, title = "App Theme", subtitle = state.themeLabel, position = PetalGroupPosition.BOTTOM, onClick = onThemeClick)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedSection(context: Context, state: SettingsUiState, onShellTypeChange: (String) -> Unit, onRefreshRuntimeStatus: () -> Unit, onRequestShizukuPermission: () -> Unit) {
    val shellOptions = listOf("Auto", "Root", "Shizuku")
    PetalSection(title = "Advanced") {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrivacifyStatusIndicator(status = if (state.rootAvailable) "Root" else "No Root", color = if (state.rootAvailable) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.error)
                if (state.shizukuStatus.isNotEmpty()) {
                    val shizukuColor = when { state.shizukuReady -> MaterialTheme.colorScheme.successColor; state.shizukuStatus == "Unknown" -> MaterialTheme.colorScheme.onSurfaceVariant; else -> MaterialTheme.colorScheme.error }
                    PrivacifyStatusIndicator(status = if (state.shizukuReady) "Shizuku" else state.shizukuStatus, color = shizukuColor)
                }
                PrivacifyChip(text = "Root/Shizuku", color = MaterialTheme.colorScheme.tertiary)
            }
        }
        PetalRowGroup {
            PetalGroupRow(
                icon = Icons.Outlined.Terminal,
                iconTint = MaterialTheme.colorScheme.tertiary,
                title = "Shell Type",
                subtitle = if (state.activeShellMethod.isNotEmpty()) "Active: ${state.activeShellMethod}" else null,
                position = PetalGroupPosition.SINGLE,
                trailing = {}
            )
        }
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shellOptions.forEach { option ->
                val isSelected = option == state.shellTypeLabel
                PetalChip(label = option, selected = isSelected, onClick = { val newValue = when (option) { "Root" -> "root"; "Shizuku" -> "shizuku"; else -> "auto" }; onShellTypeChange(newValue); if (option == "Shizuku" && state.shizukuStatus != "Ready") onRequestShizukuPermission(); onRefreshRuntimeStatus() })
            }
        }
        PrivacifyWarningBanner(text = "Root or Shizuku privileges required for advanced features.")
        if (state.automationEnabled) {
            PetalRowGroup {
                PetalActionRow(icon = Icons.Outlined.Shield, iconTint = if (state.batteryOptimizationGranted) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary, title = "Battery Optimization", subtitle = if (state.batteryOptimizationGranted) "Already unrestricted" else "Disable for reliable background operation", position = PetalGroupPosition.SINGLE, onClick = {
                    try { val intent = Intent().apply { action = android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS; data = android.net.Uri.parse("package:${context.packageName}") }; context.startActivity(intent) } catch (e: Exception) { try { val intent = Intent().apply { action = android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS }; context.startActivity(intent) } catch (e2: Exception) { android.util.Log.e("SettingsScreen", "Failed to open battery settings", e2) } }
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
    PetalSection(title = "About") {
        PetalRowGroup {
            PetalActionRow(icon = Icons.Outlined.Code, iconTint = MaterialTheme.colorScheme.primary, title = "Open Source", subtitle = "View source on GitHub", position = PetalGroupPosition.TOP, onClick = { try { uriHandler.openUri("https://github.com/robinsrk/privacify") } catch (_: Exception) {} })
            PetalActionRow(icon = Icons.Outlined.CloudDownload, iconTint = MaterialTheme.colorScheme.primary, title = "Check for Updates", subtitle = "Check for new version on Patreon", position = PetalGroupPosition.MIDDLE, onClick = { if (ProFeature.isAutoGuardAvailable()) { try { val intent = Intent().apply { setClassName(context, "dev.robin.privacify.pro.update.UpdateActivity"); putExtra("manual_check", true); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }; context.startActivity(intent) } catch (_: Exception) {} } else showUpdateProDialog = true })
            PetalGroupRow(icon = Icons.Outlined.Info, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Version", subtitle = versionName, position = PetalGroupPosition.BOTTOM, trailing = {})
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

