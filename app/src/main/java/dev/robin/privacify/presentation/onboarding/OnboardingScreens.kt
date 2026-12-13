package dev.robin.privacify.presentation.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.domain.onboarding.OnboardingStep
import dev.robin.privacify.ui.components.PrivacifyBadge
import dev.robin.privacify.ui.expressive.ExpressivePage
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.ExpressiveButton
import dev.robin.privacify.ui.expressive.ExpressiveButtonSize
import dev.robin.privacify.ui.expressive.ExpressiveGroupRow
import dev.robin.privacify.ui.expressive.ExpressiveCard
import dev.robin.privacify.ui.expressive.ExpressiveDialog
import dev.robin.privacify.ui.expressive.ExpressiveGroupPosition
import dev.robin.privacify.ui.expressive.ExpressiveHeader
import dev.robin.privacify.ui.expressive.ExpressiveIconTile
import dev.robin.privacify.ui.expressive.ExpressiveMotionKind
import dev.robin.privacify.ui.expressive.ExpressiveRowGroup
import dev.robin.privacify.ui.expressive.ExpressiveSwitch
import dev.robin.privacify.ui.expressive.expressiveSpatial
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedHeadlineMedium
import dev.robin.privacify.ui.theme.emphasizedLabelLarge
import dev.robin.privacify.ui.theme.emphasizedTitleLarge
import dev.robin.privacify.ui.theme.successColor
import kotlinx.coroutines.launch

@Composable
fun OnboardingRoute(onFinished: () -> Unit) {
    val viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Companion.factory(context = LocalContext.current))
    val state by viewModel.state.collectAsState()
    if (state.isCompleted) { onFinished(); return }
    val steps = OnboardingStep.entries
    val pagerState = rememberPagerState(initialPage = state.step.ordinal, pageCount = { steps.size })
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(state.step) {
        if (pagerState.currentPage != state.step.ordinal) pagerState.animateScrollToPage(state.step.ordinal, animationSpec = expressiveSpatial(ExpressiveMotionKind.DEFAULT, reduceMotion))
    }
    ExpressivePage {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f), userScrollEnabled = false) { page ->
                when (steps[page]) {
                    OnboardingStep.Welcome -> WelcomeStepContent(onContinue = viewModel::onWelcomeContinue)
                    OnboardingStep.Acknowledgement -> AcknowledgementStepContent(onBack = viewModel::onBack, onContinue = viewModel::onAcknowledgementContinue)
                    OnboardingStep.SystemCheck -> SystemCheckStepContent(state = state, onCheckPermissions = viewModel::checkPermissions, onBack = viewModel::onBack, onContinue = viewModel::onSystemCheckContinue)
                    OnboardingStep.FeatureIntro -> FeatureIntroStepContent(onBack = viewModel::onBack, onContinue = viewModel::onFeatureIntroContinue)
                }
            }
            PagerDots(current = state.step.ordinal, total = steps.size, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp))
        }
    }
}

@Composable
private fun PagerDots(current: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { index ->
            val isSelected = index == current
            Box(
                modifier = Modifier
                    .size(if (isSelected) 20.dp else 6.dp, 6.dp)
                    .clip(if (isSelected) RoundedCornerShape(percent = 50) else CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
private fun StepNavigation(showBack: Boolean, onBack: () -> Unit, buttonText: String, onContinue: () -> Unit, enabled: Boolean = true) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 16.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showBack) {
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        }
        ExpressiveButton(
            text = buttonText,
            onClick = onContinue,
            enabled = enabled,
            size = ExpressiveButtonSize.MEDIUM,
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WelcomeStepContent(onContinue: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf("System", "English")
    var selectedLanguage by remember { mutableStateOf(languages[0]) }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {

            ExpressiveCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Decorative shape from the M3 shape library: a clover
                    // silhouette marks the welcome moment without touching any
                    // text container.
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Welcome to Privacify",
                        style = MaterialTheme.typography.emphasizedHeadlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Private by default. Local by design.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            ExpressiveRowGroup {
                ExpressiveGroupRow(
                    icon = Icons.Rounded.Language,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Language",
                    subtitle = selectedLanguage,
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    onClick = { expanded = true },
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(PrivateShapeValues.card),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
            ) {
                languages.forEach { lang ->
                    val isSelected = lang == selectedLanguage
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = lang,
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
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            null
                        },
                        onClick = { selectedLanguage = lang; expanded = false },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        ExpressiveButton(
            text = "Get started",
            onClick = onContinue,
            size = ExpressiveButtonSize.LARGE,
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun AcknowledgementStepContent(onBack: () -> Unit, onContinue: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 24.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            ExpressiveHeader(title = "Before we start", subtitle = "Privacify needs a few permissions to see who is using your sensors.")
            Spacer(Modifier.height(20.dp))

            ExpressiveCard {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "What we need", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "• Usage access — shows which app is in front\n• Notifications — alerts you when a sensor is used\n• Root or Shizuku — optional, for hardware-level blocking",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            ExpressiveCard {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "Your data stays here", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "Nothing is collected, stored off-device or shared. All monitoring happens locally.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
        StepNavigation(showBack = true, onBack = onBack, buttonText = "I understand", onContinue = onContinue)
    }
}

@Composable
private fun SystemCheckStepContent(state: OnboardingUiState, onCheckPermissions: (Context) -> Unit, onBack: () -> Unit, onContinue: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showRootGuide by remember { mutableStateOf(false) }
    var showShizukuGuide by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) onCheckPermissions(context) }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) { onCheckPermissions(context) }

    if (showRootGuide) {
        ExpressiveDialog(onDismiss = { showRootGuide = false }) {
            Text(text = "Grant root access", style = MaterialTheme.typography.emphasizedTitleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Root access lets Privacify control hardware sensors directly.\n\n1. Install Magisk or KernelSU\n2. Approve the root request when prompted\n3. Return here to verify",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ExpressiveButton(text = "Got it", onClick = { showRootGuide = false })
            }
        }
    }
    if (showShizukuGuide) {
        ExpressiveDialog(onDismiss = { showShizukuGuide = false }) {
            Text(text = "Grant Shizuku permission", style = MaterialTheme.typography.emphasizedTitleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Shizuku controls system sensors without full root.\n\n1. Install Shizuku\n2. Start the service\n3. Grant permission to Privacify",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ExpressiveButton(text = "Got it", onClick = { showShizukuGuide = false })
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 24.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            ExpressiveHeader(title = "Access", subtitle = "Grant these for full protection.")
            Spacer(Modifier.height(20.dp))

            ExpressiveRowGroup {
                PermissionToggleItem(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Usage access",
                    subtitle = "Detect the app in front",
                    checked = state.usageAccessGranted,
                    position = ExpressiveGroupPosition.TOP,
                    onClick = {
                        if (!state.usageAccessGranted) {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        }
                    },
                )
                if (Build.VERSION.SDK_INT >= 33) {
                    PermissionToggleItem(
                        icon = Icons.Rounded.Notifications,
                        title = "Notifications",
                        subtitle = "Alerts when a sensor is used",
                        checked = state.notificationPermissionGranted,
                        position = ExpressiveGroupPosition.MIDDLE,
                        onClick = {
                            if (!state.notificationPermissionGranted) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                    )
                }
                PermissionToggleItem(
                    icon = Icons.Rounded.Shield,
                    title = "Root access",
                    subtitle = if (state.rootGranted) "Granted" else "Optional · Magisk or KernelSU",
                    checked = state.rootGranted,
                    isAdvanced = true,
                    position = ExpressiveGroupPosition.MIDDLE,
                    onClick = { if (!state.rootGranted) showRootGuide = true },
                )
                PermissionToggleItem(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Shizuku",
                    subtitle = if (state.shizukuGranted) "Granted" else "Optional · system-level control",
                    checked = state.shizukuGranted,
                    isAdvanced = true,
                    position = ExpressiveGroupPosition.BOTTOM,
                    onClick = { if (!state.shizukuGranted) showShizukuGuide = true },
                )
            }

            Spacer(Modifier.height(24.dp))
        }
        StepNavigation(showBack = true, onBack = onBack, buttonText = "Continue", onContinue = onContinue, enabled = state.usageAccessGranted)
    }
}

@Composable
private fun PermissionToggleItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    position: ExpressiveGroupPosition,
    isAdvanced: Boolean = false,
    onClick: () -> Unit,
) {
    val iconTint = if (checked) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurfaceVariant

    ExpressiveGroupRow(
        icon = icon,
        iconTint = iconTint,
        title = title,
        subtitle = subtitle,
        position = position,
        onClick = onClick,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isAdvanced) {
                    PrivacifyBadge(text = "ADVANCED", color = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                ExpressiveSwitch(checked = checked, onCheckedChange = { onClick() })
            }
        },
    )
}

private data class FeatureItem(val title: String, val description: String, val icon: ImageVector, val color: Color)

@Composable
private fun FeatureIntroStepContent(onBack: () -> Unit, onContinue: () -> Unit) {
    val neutralTint = MaterialTheme.colorScheme.onSurfaceVariant
    val features = listOf(
        FeatureItem(title = "Sensor monitoring", description = "See mic, camera and location use in real time.", icon = Icons.Rounded.VideocamOff, color = neutralTint),
        FeatureItem(title = "Tracker blocking", description = "Cut off internet access for apps that do not need it.", icon = Icons.Rounded.WifiOff, color = neutralTint),
        FeatureItem(title = "Lockdown", description = "Block every sensor with one switch.", icon = Icons.Rounded.Lock, color = neutralTint),
        FeatureItem(title = "Auto Guard", description = "Protection that adapts to what you are doing.", icon = Icons.Rounded.AutoAwesome, color = neutralTint),
    )
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 24.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            ExpressiveHeader(title = "What you get", subtitle = "A complete privacy toolkit, all on-device.")
            Spacer(Modifier.height(20.dp))

            ExpressiveRowGroup {
                features.forEachIndexed { index, feature ->
                    ExpressiveGroupRow(
                        icon = feature.icon,
                        iconTint = feature.color,
                        title = feature.title,
                        subtitle = feature.description,
                        position = when {
                            features.size == 1 -> ExpressiveGroupPosition.SINGLE
                            index == 0 -> ExpressiveGroupPosition.TOP
                            index == features.lastIndex -> ExpressiveGroupPosition.BOTTOM
                            else -> ExpressiveGroupPosition.MIDDLE
                        },
                        trailing = {},
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
        StepNavigation(showBack = true, onBack = onBack, buttonText = "Start using Privacify", onContinue = onContinue)
    }
}
