package dev.robin.privacify.presentation.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LocalFireDepartment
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
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.core.discount.ProDiscount
import dev.robin.privacify.core.icon.AppIcon
import dev.robin.privacify.core.icon.AppIconManager
import dev.robin.privacify.core.icon.IconSwapActivity
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.core.theme.ThemeStateProvider
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.ui.components.PrivacifyAutoGuardCard
import dev.robin.privacify.ui.components.PrivacifyProDialog
import dev.robin.privacify.ui.components.ProDiscountCard
import dev.robin.privacify.ui.expressive.ExpressiveActionRow
import dev.robin.privacify.ui.expressive.ExpressiveBottomSheet
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveChip
import dev.robin.privacify.ui.expressive.ExpressiveGroupPosition
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveMotionKind
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSection
import dev.robin.privacify.ui.expressive.ExpressiveSectionSpacing
import dev.robin.privacify.ui.expressive.ExpressiveToggleRow
import dev.robin.privacify.ui.expressive.NavBarStyle
import dev.robin.privacify.ui.expressive.expressiveEffects
import dev.robin.privacify.ui.expressive.expressiveSpatial
import dev.robin.privacify.ui.expressive.parseNavBarStyle
import dev.robin.privacify.ui.theme.EmberSeed
import dev.robin.privacify.ui.theme.ForestSeed
import dev.robin.privacify.ui.theme.TideSeed
import dev.robin.privacify.ui.theme.ZenSeed
import dev.robin.privacify.ui.theme.cameraColor
import dev.robin.privacify.ui.theme.locationColor
import dev.robin.privacify.ui.theme.micColor
import dev.robin.privacify.ui.theme.successColor
import kotlinx.coroutines.launch
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedLabelLarge

@Composable
fun SettingsScreen(onNavigateToExemptions: () -> Unit = {}) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(context))
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshRuntimeStatus() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    ExpressivePage {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing)
        ) {
            ExpressiveHeader(title = "Settings", subtitle = null)
            if (!ProFeature.isAutoGuardAvailable() && ProDiscount.isActive()) {
                ProDiscountCard(
                    onGetOffer = {
                        try {
                            uriHandler.openUri(ProDiscount.URL)
                        } catch (_: Exception) {
                        }
                    },
                )
            }
            ProtectionSection(
                enabled = state.automationEnabled,
                onToggle = viewModel::onAutomationChanged,
                autostartEnabled = state.autostartEnabled,
                onAutostartToggle = viewModel::onAutostartChanged,
                onNavigateToExemptions = onNavigateToExemptions,
            )
            AppearanceSection()
            GeneralSection(
                state = state,
                onNotificationsChanged = viewModel::onNotificationsChanged,
                onScanFrequencyClick = viewModel::onScanFrequencyClicked,
            )
            InstallationSection(state = state)
            AdvancedSection(
                context = context,
                state = state,
                onShellTypeChange = viewModel::setShellType,
                onRefreshRuntimeStatus = { viewModel.refreshRuntimeStatus() },
                onRequestShizukuPermission = { viewModel.requestShizukuPermission() },
            )
            AboutSection()
            Footer()
            Spacer(modifier = Modifier.height(16.dp))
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
    val navLabels by userPreferences.navLabelsEnabled.collectAsState()
    val navBarStyle by userPreferences.navBarStyle.collectAsState()
    val reduceMotion by userPreferences.reduceMotion.collectAsState()
    val haptics by userPreferences.hapticsEnabled.collectAsState()
    val navSounds by userPreferences.navSoundsEnabled.collectAsState()
    val appIcon by userPreferences.appIcon.collectAsState()
    val supportsMonet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var showIconSheet by remember { mutableStateOf(false) }

    ExpressiveSection(title = "Appearance") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ControlLabel("Theme")
            ThemeModePicker(selected = mode, onSelect = { chosen -> scope.launch { repository.setMode(chosen) } })

            // Wallpaper colors and the palette are two ways of picking the same
            // accent, so they live together: the palette only matters while the
            // wallpaper scheme is not in charge, and it expands into view when
            // the scheme is switched off instead of popping in.
            val monetActive = monet && supportsMonet
            val paletteSpatial = expressiveSpatial<IntSize>(ExpressiveMotionKind.DEFAULT, reduceMotion)
            val paletteEffects = expressiveEffects<Float>(ExpressiveMotionKind.DEFAULT, reduceMotion)
            Column {
                ControlLabel("Colors")
                Spacer(modifier = Modifier.height(12.dp))
                ExpressiveRowGroup {
                    ExpressiveToggleRow(
                        icon = Icons.Outlined.Wallpaper,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = "Wallpaper colors",
                        subtitle = if (supportsMonet) "Match the system palette (Android 12+)" else "Requires Android 12 or newer",
                        checked = monet,
                        onCheckedChange = { v -> scope.launch { repository.setMonet(v) } },
                        position = ExpressiveGroupPosition.SINGLE,
                        enabled = supportsMonet,
                    )
                }

                AnimatedVisibility(
                    visible = !monetActive,
                    enter = expandVertically(animationSpec = paletteSpatial, expandFrom = Alignment.Top) +
                        fadeIn(animationSpec = paletteEffects),
                    exit = shrinkVertically(animationSpec = paletteSpatial, shrinkTowards = Alignment.Top) +
                        fadeOut(animationSpec = paletteEffects),
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        ControlLabel("Palette")
                        Spacer(modifier = Modifier.height(12.dp))
                        PaletteGrid(
                            selected = palette,
                            isPro = isPro,
                            onSelect = { chosen ->
                                val locked = (chosen == "Ember" || chosen == "Forest") && !isPro
                                if (locked) {
                                    proLockedFeature = "the $chosen palette"
                                    showProDialog = true
                                } else {
                                    scope.launch { repository.setPalette(chosen) }
                                }
                            },
                        )
                    }
                }
            }

            ControlLabel("Color style")
            ColorStylePicker(selected = colorStyle, onSelect = { chosen -> scope.launch { repository.setColorStyle(chosen) } })

            ControlLabel("Navigation bar")
            NavBarStylePicker(
                selected = navBarStyle,
                onSelect = { style -> userPreferences.setNavBarStyle(style.prefValue) },
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        ExpressiveRowGroup {
            AppIconRow(
                selected = AppIcon.fromId(appIcon),
                position = ExpressiveGroupPosition.TOP,
                onClick = { showIconSheet = true },
            )
            FontRow(
                selectedFont = font,
                onSelect = { chosen -> scope.launch { repository.setFont(chosen) } },
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.Brightness4,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "AMOLED black",
                subtitle = "Pure black background in dark mode",
                checked = amoled,
                onCheckedChange = { v -> scope.launch { repository.setAmoled(v) } },
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.Label,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Navigation labels",
                subtitle = "Show the active tab name",
                checked = navLabels,
                onCheckedChange = { v -> userPreferences.setNavLabelsEnabled(v) },
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.MotionPhotosOff,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Reduce motion",
                subtitle = "Collapse animations to instant snaps",
                checked = reduceMotion,
                onCheckedChange = { v -> userPreferences.setReduceMotion(v) },
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.Vibration,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Haptics",
                subtitle = "Vibrate on touch",
                checked = haptics,
                onCheckedChange = { v -> userPreferences.setHapticsEnabled(v) },
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.MusicNote,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Navigation sounds",
                subtitle = "Play a sound when switching tabs",
                checked = navSounds,
                onCheckedChange = { v -> userPreferences.setNavSoundsEnabled(v) },
                position = ExpressiveGroupPosition.BOTTOM,
            )
        }
    }
    if (showIconSheet) {
        AppIconSheet(
            selected = AppIcon.fromId(appIcon),
            isPro = isPro,
            onDismiss = { showIconSheet = false },
            onSelect = { icon ->
                showIconSheet = false
                if (icon != AppIcon.fromId(appIcon)) {
                    // Disabling the launcher entry this task was started from tears
                    // the task down. The swap runs from its own activity, and this
                    // task is removed first so the restarted app gets a task rooted
                    // at MainActivity, which is never disabled.
                    context.startActivity(
                        Intent(context, IconSwapActivity::class.java)
                            .putExtra(IconSwapActivity.EXTRA_ICON, icon.id)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    (context as? Activity)?.finishAndRemoveTask()
                }
            },
            onLocked = { icon ->
                showIconSheet = false
                proLockedFeature = "the ${icon.label} icon"
                showProDialog = true
            },
        )
    }
    if (showProDialog) {
        PrivacifyProDialog(
            featureName = proLockedFeature,
            description = "Unlock the full set of palettes and launcher icons with Privacify Pro.",
            onDismiss = { showProDialog = false },
        )
    }
}

@Composable
private fun ControlLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeModePicker(selected: String, onSelect: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("Light", "Dark", "System").forEach { mode ->
            ExpressiveChip(label = mode, selected = selected == mode, onClick = { onSelect(mode) })
        }
    }
}

@Composable
private fun PaletteGrid(selected: String, isPro: Boolean, onSelect: (String) -> Unit) {
    val palettes = listOf(
        "Tide" to TideSeed,
        "Zen" to ZenSeed,
        "Ember" to EmberSeed,
        "Forest" to ForestSeed,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        palettes.forEach { (name, color) ->
            PaletteCell(
                name = name,
                color = color,
                selected = selected == name,
                locked = (name == "Ember" || name == "Forest") && !isPro,
                onClick = { onSelect(name) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PaletteCell(
    name: String,
    color: Color,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(PrivateShapeValues.card),
        color = if (selected) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, color) else null,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    locked -> Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    selected -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppIconRow(
    selected: AppIcon,
    position: ExpressiveGroupPosition,
    onClick: () -> Unit,
) {
    ExpressiveGroupRow(
        title = "App icon",
        subtitle = "Launcher icon",
        position = position,
        leading = {
            Image(
                painter = painterResource(selected.preview),
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(PrivateShapeValues.iconTile)),
            )
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selected.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun AppIconSheet(
    selected: AppIcon,
    isPro: Boolean,
    onSelect: (AppIcon) -> Unit,
    onLocked: (AppIcon) -> Unit,
    onDismiss: () -> Unit,
) {
    ExpressiveBottomSheet(onDismiss = onDismiss, title = "App icon") {
        Text(
            text = "Pick how Privacify appears on your home screen and in the app drawer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon.entries.chunked(2).forEach { rowIcons ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowIcons.forEach { icon ->
                        AppIconCell(
                            icon = icon,
                            selected = icon == selected,
                            locked = icon.proOnly && !isPro,
                            onClick = { if (icon.proOnly && !isPro) onLocked(icon) else onSelect(icon) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowIcons.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Text(
            text = "Your launcher may need a moment, or ask you to add the icon again, after it changes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AppIconCell(
    icon: AppIcon,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(PrivateShapeValues.card),
        color = if (selected) scheme.surfaceContainerHigh else scheme.surfaceContainer,
        border = if (selected) BorderStroke(1.5.dp, scheme.primary) else null,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box {
                Image(
                    painter = painterResource(icon.preview),
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                if (selected || locked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (locked) scheme.surfaceContainerHighest else scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (locked) Icons.Outlined.Lock else Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (locked) scheme.onSurfaceVariant else scheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Text(
                text = icon.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorStylePicker(selected: String, onSelect: (String) -> Unit) {
    val styles = listOf("Tonal Spot", "Expressive", "Vibrant", "Muted")
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        styles.forEach { style ->
            ExpressiveChip(
                label = style,
                selected = selected.equals(style, ignoreCase = true),
                onClick = { onSelect(style) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NavBarStylePicker(selected: String, onSelect: (NavBarStyle) -> Unit) {
    val current = parseNavBarStyle(selected)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NavBarStyle.entries.forEach { style ->
            ExpressiveChip(
                label = style.label,
                selected = current == style,
                onClick = { onSelect(style) },
            )
        }
    }
}

@Composable
private fun FontRow(selectedFont: String, onSelect: (String) -> Unit, position: ExpressiveGroupPosition) {
    val fonts = listOf("GoogleSansFlex", "Inter", "Nunito", "Outfit", "Lexend", "Manrope", "SpaceGrotesk")
    var expanded by remember { mutableStateOf(false) }

    Box {
        ExpressiveGroupRow(
            icon = Icons.Outlined.TextFields,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            title = "Font",
            subtitle = null,
            position = position,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = selectedFont,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            onClick = { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(PrivateShapeValues.card),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
        ) {
            fonts.forEach { fontName ->
                val isSelected = selectedFont.equals(fontName, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = fontName,
                            style = if (isSelected) {
                                MaterialTheme.typography.emphasizedLabelLarge
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        onSelect(fontName)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ProtectionSection(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    autostartEnabled: Boolean,
    onAutostartToggle: (Boolean) -> Unit,
    onNavigateToExemptions: () -> Unit,
) {
    var showAutostartProDialog by remember { mutableStateOf(false) }
    val isPro = ProFeature.isAutoGuardAvailable()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("privacify_prefs", Context.MODE_PRIVATE) }
    var micEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_mic_enabled", true)) }
    var cameraEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_camera_enabled", true)) }
    var locationEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_location_enabled", false)) }
    var toastEnabled by remember { mutableStateOf(prefs.getBoolean("auto_guard_toast_enabled", true)) }

    ExpressiveSection(title = "Protection") {
        PrivacifyAutoGuardCard(enabled = enabled, onToggle = onToggle)

        if (enabled && isPro) {
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveRowGroup {
                ExpressiveToggleRow(icon = Icons.Outlined.Mic, iconTint = MaterialTheme.colorScheme.micColor, title = "Microphone", subtitle = "Block the mic while apps are listening", checked = micEnabled, onCheckedChange = { micEnabled = it; prefs.edit().putBoolean("auto_guard_mic_enabled", it).apply() }, position = ExpressiveGroupPosition.TOP)
                ExpressiveToggleRow(icon = Icons.Outlined.Videocam, iconTint = MaterialTheme.colorScheme.cameraColor, title = "Camera", subtitle = "Block the camera while apps are recording", checked = cameraEnabled, onCheckedChange = { cameraEnabled = it; prefs.edit().putBoolean("auto_guard_camera_enabled", it).apply() }, position = ExpressiveGroupPosition.MIDDLE)
                ExpressiveToggleRow(icon = Icons.Outlined.LocationOn, iconTint = MaterialTheme.colorScheme.locationColor, title = "Location", subtitle = "Block location while apps are tracking", checked = locationEnabled, onCheckedChange = { locationEnabled = it; prefs.edit().putBoolean("auto_guard_location_enabled", it).apply() }, position = ExpressiveGroupPosition.MIDDLE)
                ExpressiveToggleRow(icon = Icons.Outlined.Notifications, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Notifications", subtitle = "Toast when sensors are blocked or released", checked = toastEnabled, onCheckedChange = { toastEnabled = it; prefs.edit().putBoolean("auto_guard_toast_enabled", it).apply() }, position = ExpressiveGroupPosition.BOTTOM)
            }
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveRowGroup {
                ExpressiveActionRow(icon = Icons.Outlined.Shield, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Exempted apps", subtitle = "Apps that bypass Auto Guard", position = ExpressiveGroupPosition.SINGLE, onClick = onNavigateToExemptions)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        ExpressiveRowGroup {
            ExpressiveToggleRow(
                icon = Icons.Outlined.PowerSettingsNew,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "App autostart",
                subtitle = "Start automatically at boot",
                checked = autostartEnabled,
                onCheckedChange = { if (isPro) onAutostartToggle(it) else showAutostartProDialog = true },
                position = ExpressiveGroupPosition.SINGLE,
            )
        }
    }
    if (showAutostartProDialog) {
        PrivacifyProDialog(featureName = "App Autostart", description = "Automatically start the app at boot for persistent protection.", onDismiss = { showAutostartProDialog = false })
    }
}

@Composable
private fun GeneralSection(
    state: SettingsUiState,
    onNotificationsChanged: (Boolean) -> Unit,
    onScanFrequencyClick: () -> Unit,
) {
    ExpressiveSection(title = "General") {
        ExpressiveRowGroup {
            ExpressiveToggleRow(icon = Icons.Outlined.Notifications, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Notifications", subtitle = "Receive alerts when sensors are accessed", checked = state.notificationsEnabled, onCheckedChange = onNotificationsChanged, position = ExpressiveGroupPosition.TOP)
            ExpressiveActionRow(icon = Icons.Outlined.Radar, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Scan frequency", subtitle = state.scanFrequencyLabel, position = ExpressiveGroupPosition.BOTTOM, onClick = onScanFrequencyClick)
        }
    }
}


@Composable
private fun InstallationSection(state: SettingsUiState) {
    val context = LocalContext.current
    val prefs = remember(context) { UserPreferencesManager.getInstance(context) }
    val notifications by prefs.installNotifications.collectAsState()
    val autoBackground by prefs.installAutoBackground.collectAsState()
    val showChanges by prefs.installShowChanges.collectAsState()

    // The shell backend is the single install method setting; this row only
    // reports what it currently resolves to.
    val method = state.activeShellMethod.ifBlank { state.shellTypeLabel }

    ExpressiveSection(title = "Installation") {
        ExpressiveRowGroup {
            ExpressiveToggleRow(
                icon = Icons.Outlined.Notifications,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Install notifications",
                subtitle = "Tell me when a background install finishes",
                checked = notifications,
                onCheckedChange = prefs::setInstallNotifications,
                position = ExpressiveGroupPosition.TOP,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.CloudDownload,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Continue in background",
                subtitle = "Close the sheet and keep installing",
                checked = autoBackground,
                onCheckedChange = prefs::setInstallAutoBackground,
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveToggleRow(
                icon = Icons.Outlined.Info,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Show update changes",
                subtitle = "List new permissions before an update",
                checked = showChanges,
                onCheckedChange = prefs::setInstallShowChanges,
                position = ExpressiveGroupPosition.MIDDLE,
            )
            ExpressiveGroupRow(
                icon = Icons.Outlined.Terminal,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Install method",
                subtitle = method,
                position = ExpressiveGroupPosition.BOTTOM,
                trailing = {},
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedSection(
    context: Context,
    state: SettingsUiState,
    onShellTypeChange: (String) -> Unit,
    onRefreshRuntimeStatus: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
) {
    val shellOptions = listOf("Auto", "Root", "Shizuku")
    ExpressiveSection(title = "Advanced") {
        ExpressiveCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ControlLabel("Shell backend")
                StatusRow(state = state)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shellOptions.forEach { option ->
                        ExpressiveChip(
                            label = option,
                            selected = option == state.shellTypeLabel,
                            onClick = {
                                val newValue = when (option) {
                                    "Root" -> "root"
                                    "Shizuku" -> "shizuku"
                                    else -> "auto"
                                }
                                onShellTypeChange(newValue)
                                if (option == "Shizuku" && state.shizukuStatus != "Ready") onRequestShizukuPermission()
                                onRefreshRuntimeStatus()
                            },
                        )
                    }
                }
            }
        }

        if (!state.rootAvailable && !state.shizukuReady) {
            Spacer(modifier = Modifier.height(12.dp))
            ExpressiveCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Root or Shizuku access is required for sensor controls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.automationEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            ExpressiveRowGroup {
                ExpressiveActionRow(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = if (state.batteryOptimizationGranted) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    title = "Battery optimization",
                    subtitle = if (state.batteryOptimizationGranted) "Unrestricted" else "Allow reliable background operation",
                    position = ExpressiveGroupPosition.SINGLE,
                    onClick = {
                        try {
                            val intent = Intent().apply {
                                action = android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                                data = android.net.Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                val intent = Intent().apply { action = android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS }
                                context.startActivity(intent)
                            } catch (e2: Exception) {
                                android.util.Log.e("SettingsScreen", "Failed to open battery settings", e2)
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun StatusRow(state: SettingsUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusPill(
            label = if (state.rootAvailable) "Root ready" else "No root",
            color = if (state.rootAvailable) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.error,
        )
        if (state.shizukuStatus.isNotEmpty()) {
            val shizukuColor = when {
                state.shizukuReady -> MaterialTheme.colorScheme.successColor
                state.shizukuStatus == "Unknown" -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.error
            }
            StatusPill(
                label = if (state.shizukuReady) "Shizuku ready" else "Shizuku: ${state.shizukuStatus}",
                color = shizukuColor,
            )
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = color.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}

@Composable
private fun AboutSection() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showUpdateProDialog by remember { mutableStateOf(false) }
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }
    ExpressiveSection(title = "About") {
        ExpressiveRowGroup {
            ExpressiveActionRow(icon = Icons.Outlined.Code, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Open source", subtitle = "View source on GitHub", position = ExpressiveGroupPosition.TOP, onClick = { try { uriHandler.openUri("https://github.com/robinsrk/privacify") } catch (_: Exception) {} })
            ExpressiveActionRow(icon = Icons.Outlined.CloudDownload, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Check for updates", subtitle = "Get the latest release", position = ExpressiveGroupPosition.MIDDLE, onClick = { if (ProFeature.isAutoGuardAvailable()) { try { val intent = Intent().apply { setClassName(context, "dev.robin.privacify.pro.update.UpdateActivity"); putExtra("manual_check", true); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }; context.startActivity(intent) } catch (_: Exception) {} } else showUpdateProDialog = true })
            ExpressiveGroupRow(icon = Icons.Outlined.Info, iconTint = MaterialTheme.colorScheme.onSurfaceVariant, title = "Version", subtitle = versionName, position = ExpressiveGroupPosition.BOTTOM, trailing = {})
        }
    }
    if (showUpdateProDialog) {
        PrivacifyProDialog(featureName = "Automatic update check", description = "Get the latest Privacify Pro version directly from Patreon with one tap.", onDismiss = { showUpdateProDialog = false })
    }
}

@Composable
private fun Footer() {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Privacify",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    }
}
