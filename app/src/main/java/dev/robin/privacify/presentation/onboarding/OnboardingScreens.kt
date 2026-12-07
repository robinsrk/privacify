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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.robin.privacify.domain.onboarding.OnboardingStep
import dev.robin.privacify.ui.components.PrivacifyBadge
import dev.robin.privacify.ui.components.PrivacifyIconBox
import dev.robin.privacify.ui.expressive.BloomPageBackground
import dev.robin.privacify.ui.expressive.LocalBloomEnabled
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.PetalButton
import dev.robin.privacify.ui.expressive.PetalContainmentShape
import dev.robin.privacify.ui.expressive.PetalDialog
import dev.robin.privacify.ui.expressive.PetalGroupPosition
import dev.robin.privacify.ui.expressive.PetalHeader
import dev.robin.privacify.ui.expressive.PetalGroupRow
import dev.robin.privacify.ui.expressive.PetalMotionKind
import dev.robin.privacify.ui.expressive.PetalRowGroup
import dev.robin.privacify.ui.expressive.PetalSwitch
import dev.robin.privacify.ui.expressive.petalSpatial
import dev.robin.privacify.ui.theme.successColor
import kotlinx.coroutines.launch

@Composable
fun OnboardingRoute(onFinished: () -> Unit) {
    val viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Companion.factory(context = LocalContext.current))
    val state by viewModel.state.collectAsState()
    if (state.isCompleted) { onFinished(); return }
    val steps = OnboardingStep.entries
    val pagerState = rememberPagerState(initialPage = state.step.ordinal, pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(state.step) {
        if (pagerState.currentPage != state.step.ordinal) pagerState.animateScrollToPage(state.step.ordinal, animationSpec = petalSpatial(PetalMotionKind.DEFAULT, reduceMotion))
    }
    BloomPageBackground(enabled = LocalBloomEnabled.current) {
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
            Box(modifier = Modifier.size(if (isSelected) 24.dp else 8.dp, if (isSelected) 8.dp else 8.dp).clip(if (isSelected) RoundedCornerShape(16.dp) else CircleShape).background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)))
        }
    }
}

@Composable
private fun StepNavigation(showBack: Boolean, onBack: () -> Unit, buttonText: String, onContinue: () -> Unit, enabled: Boolean = true) {
    Row(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (showBack) {
            OutlinedButton(onClick = onBack, modifier = Modifier.size(56.dp), shape = PetalContainmentShape, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface), border = ButtonDefaults.outlinedButtonBorder) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        }
        Button(onClick = onContinue, enabled = enabled, modifier = Modifier.weight(1f).height(56.dp), shape = PetalContainmentShape, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)) {
            Text(text = buttonText, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun WelcomeStepContent(onContinue: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf("System", "English")
    var selectedLanguage by remember { mutableStateOf(languages[0]) }
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(PetalContainmentShape).background(Brush.linearGradient(colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primaryContainer), start = androidx.compose.ui.geometry.Offset(0f, 0f), end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(96.dp).clip(PetalContainmentShape).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(56.dp))
                    }
                    Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(text = "Stride • Expressive", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(text = "Welcome to\nPrivacify", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight(800), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(text = "by Robin", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Row(modifier = Modifier.clip(PetalContainmentShape).background(MaterialTheme.colorScheme.surfaceContainerHighest).clickable { expanded = true }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text(text = selectedLanguage, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.weight(1f))
                    Icon(imageVector = Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    languages.forEach { lang -> DropdownMenuItem(text = { Text(lang) }, onClick = { selectedLanguage = lang; expanded = false }) }
                }
            }
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(56.dp), shape = PetalContainmentShape, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)) {
            Text(text = "Let's begin", fontWeight = FontWeight.Black, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AcknowledgementStepContent(onBack: () -> Unit, onContinue: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(24.dp))
            PetalHeader(title = "Privacy Disclaimer", subtitle = "Privacify requires certain permissions to monitor and block unauthorized access to your sensors and data.")
            Spacer(Modifier.height(24.dp))
            PetalRowGroup {
                PetalGroupRow(
                    icon = null,
                    iconTint = null,
                    title = "What we need:",
                    subtitle = "• Usage Access — to detect which apps are currently active\n• Notifications — to alert you when sensors are accessed\n• Root/Shizuku — optional, for advanced system-level protection",
                    position = PetalGroupPosition.TOP,
                    trailing = {},
                )
                PetalGroupRow(
                    icon = null,
                    iconTint = null,
                    title = "Your privacy matters:",
                    subtitle = "We do not collect, store, or share any personal data. All monitoring happens locally on your device.",
                    position = PetalGroupPosition.BOTTOM,
                    trailing = {},
                )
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
        PetalDialog(onDismiss = { showRootGuide = false }) {
            Text(text = "Grant Root Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = "Root access allows Privacify to directly control hardware sensors for maximum privacy protection.\n\nTo grant root access:\n1. Install Magisk or KernelSU on your device\n2. Approve the root request when prompted\n3. Return here to verify", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                PetalButton(text = "Got it", onClick = { showRootGuide = false })
            }
        }
    }
    if (showShizukuGuide) {
        PetalDialog(onDismiss = { showShizukuGuide = false }) {
            Text(text = "Grant Shizuku Permission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = "Shizuku allows Privacify to control system sensors without full root access.\n\nTo set up Shizuku:\n1. Install Shizuku from Google Play\n2. Open Shizuku and start the service\n3. Grant permission to Privacify when prompted\n4. Return here to verify", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                PetalButton(text = "Got it", onClick = { showShizukuGuide = false })
            }
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(24.dp))
            PetalHeader(title = "Required Access", subtitle = "Grant the following permissions for full functionality.")
            Spacer(Modifier.height(24.dp))
            Column(modifier = Modifier.clip(PetalContainmentShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                PermissionToggleItem(icon = Icons.Rounded.AdminPanelSettings, title = "Usage Access", subtitle = "Detect active apps to apply privacy rules", checked = state.usageAccessGranted, onClick = { if (!state.usageAccessGranted) { val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS); context.startActivity(intent) } })
                if (Build.VERSION.SDK_INT >= 33) {
                    PermissionToggleItem(icon = Icons.Rounded.Notifications, title = "Notifications", subtitle = "Get alerts when sensors are accessed", checked = state.notificationPermissionGranted, onClick = { if (!state.notificationPermissionGranted) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) })
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                PermissionToggleItem(icon = Icons.Rounded.Shield, title = "Root Access", subtitle = if (state.rootGranted) "Root access granted" else "Requires Magisk or KernelSU", checked = state.rootGranted, isAdvanced = true, onClick = { if (!state.rootGranted) showRootGuide = true })
                PermissionToggleItem(icon = Icons.Rounded.AdminPanelSettings, title = "Shizuku", subtitle = if (state.shizukuGranted) "Shizuku permission granted" else "Grant Shizuku permission for system-level control", checked = state.shizukuGranted, isAdvanced = true, onClick = { if (!state.shizukuGranted) showShizukuGuide = true })
            }
            Spacer(Modifier.height(24.dp))
        }
        StepNavigation(showBack = true, onBack = onBack, buttonText = "All set", onContinue = onContinue, enabled = state.usageAccessGranted)
    }
}

@Composable
private fun PermissionToggleItem(icon: ImageVector, title: String, subtitle: String, checked: Boolean, isAdvanced: Boolean = false, onClick: () -> Unit) {
    val iconTint = if (checked) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurfaceVariant
    val iconBg = if (checked) MaterialTheme.colorScheme.successColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceBright
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        PrivacifyIconBox(icon = icon, tint = iconTint, background = iconBg)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                if (isAdvanced) { Spacer(Modifier.width(8.dp)); PrivacifyBadge(text = "ADVANCED", color = MaterialTheme.colorScheme.tertiary) }
            }
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(16.dp))
        PetalSwitch(checked = checked, onCheckedChange = { onClick() })
    }
}

private data class FeatureItem(val title: String, val description: String, val icon: ImageVector, val color: Color)

@Composable
private fun FeatureIntroStepContent(onBack: () -> Unit, onContinue: () -> Unit) {
    val features = listOf(
        FeatureItem(title = "Monitor Sensors", description = "Track mic, camera and location access in real-time.", icon = Icons.Rounded.VideocamOff, color = MaterialTheme.colorScheme.tertiary),
        FeatureItem(title = "Block Trackers", description = "Restrict internet access and stop data tracking.", icon = Icons.Rounded.WifiOff, color = MaterialTheme.colorScheme.secondary),
        FeatureItem(title = "Lockdown Mode", description = "One-tap system-wide sensor deactivation.", icon = Icons.Rounded.Lock, color = MaterialTheme.colorScheme.error),
        FeatureItem(title = "Auto-Guard", description = "Smart protection that adapts to your usage.", icon = Icons.Rounded.AutoAwesome, color = MaterialTheme.colorScheme.primary)
    )
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(24.dp))
            PetalHeader(title = "Feature\nIntroduction", subtitle = "Protect your digital life with our comprehensive suite of privacy tools.")
            Spacer(Modifier.height(24.dp))
            PetalRowGroup {
                features.forEachIndexed { index, feature ->
                    PetalGroupRow(
                        icon = feature.icon,
                        iconTint = feature.color,
                        title = feature.title,
                        subtitle = feature.description,
                        position = when {
                            features.size == 1 -> PetalGroupPosition.SINGLE
                            index == 0 -> PetalGroupPosition.TOP
                            index == features.lastIndex -> PetalGroupPosition.BOTTOM
                            else -> PetalGroupPosition.MIDDLE
                        },
                        trailing = {},
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        StepNavigation(showBack = true, onBack = onBack, buttonText = "Let me in", onContinue = onContinue)
    }
}
