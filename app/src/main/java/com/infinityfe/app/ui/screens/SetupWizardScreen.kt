package com.infinityfe.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SetupWizardUiState
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.components.AynHandheldModeIllustration
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityStylizedWordmark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.NeonGradientActionPill
import com.infinityfe.app.ui.input.buttonGlyphsFor
import androidx.compose.runtime.CompositionLocalProvider
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

internal data class WizardFocusEntry(
    val key: String,
    val row: Int,
    val col: Int,
    val action: () -> Unit,
    val onStep: ((Int) -> Unit)? = null
)

internal class WizardFocusScope(
    private val entries: MutableList<WizardFocusEntry>,
    val focusedIndex: Int,
    val isControllerMode: Boolean,
    val onSelectIndex: (Int) -> Unit
) {
    fun register(
        key: String,
        row: Int,
        col: Int,
        onStep: ((Int) -> Unit)? = null,
        action: () -> Unit
    ): Pair<Int, Boolean> {
        val entry = WizardFocusEntry(key = key, row = row, col = col, action = action, onStep = onStep)
        val existingIdx = entries.indexOfFirst { it.key == key }
        val index = if (existingIdx >= 0) {
            entries[existingIdx] = entry
            existingIdx
        } else {
            entries += entry
            entries.lastIndex
        }
        return index to (isControllerMode && index == focusedIndex)
    }
}

private class WizardActionsHolder(
    var actions: List<() -> Unit> = emptyList(),
    var stepActions: List<((Int) -> Unit)?> = emptyList()
)

internal data class WizardStepMeta(
    val step: Int,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val secondaryAccent: Color,
    val icon: ImageVector
)

internal fun wizardStepMetaFor(
    step: Int,
    @Suppress("UNUSED_PARAMETER") accent: Color = InfinityColors.DefaultAccent
): WizardStepMeta = when (step.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)) {
    1 -> WizardStepMeta(
        step = 1,
        title = "Welcome",
        subtitle = "Easy Console Setup",
        accent = InfinityColors.NeonCyan,
        secondaryAccent = InfinityColors.CyberPurple,
        icon = Icons.Rounded.AllInclusive
    )
    2 -> WizardStepMeta(
        step = 2,
        title = "Screens & Dock",
        subtitle = "Choose your display layout and bottom apps dock",
        accent = InfinityColors.WizardSky,
        secondaryAccent = InfinityColors.CyberIndigo,
        icon = Icons.Rounded.DisplaySettings
    )
    3 -> WizardStepMeta(
        step = 3,
        title = "Permissions & Home",
        subtitle = "Required folder access, default home app & helpful extras",
        accent = InfinityColors.Success,
        secondaryAccent = Color(0xFF34D399),
        icon = Icons.Rounded.Security
    )
    4 -> WizardStepMeta(
        step = 4,
        title = "Game Folders",
        subtitle = "Storage capacity, ROM folders & ES-DE console folders",
        accent = InfinityColors.WizardTeal,
        secondaryAccent = InfinityColors.WizardRose,
        icon = Icons.Rounded.FolderCopy
    )
    5 -> WizardStepMeta(
        step = 5,
        title = "Game Players",
        subtitle = "Found consoles & installed game players",
        accent = InfinityColors.WizardCoral,
        secondaryAccent = InfinityColors.TrophyAmber,
        icon = Icons.Rounded.SportsEsports
    )
    6 -> WizardStepMeta(
        step = 6,
        title = "Online Accounts",
        subtitle = "Optional RomM & RetroAchievements",
        accent = InfinityColors.CyberPurple,
        secondaryAccent = InfinityColors.TrophyGold,
        icon = Icons.Rounded.CloudDone
    )
    7 -> WizardStepMeta(
        step = 7,
        title = "Sound & Controls",
        subtitle = "Music, menu audio, vibration & controller button icons",
        accent = InfinityColors.WizardRose,
        secondaryAccent = InfinityColors.NeonCyan,
        icon = Icons.Rounded.Tune
    )
    else -> WizardStepMeta(
        step = SetupWizardUiState.TOTAL_STEPS,
        title = "Ready to Play",
        subtitle = "Review your setup and launch your library",
        accent = InfinityColors.NeonCyan,
        secondaryAccent = InfinityColors.Success,
        icon = Icons.Rounded.RocketLaunch
    )
}

@Composable
fun SetupWizardScreen(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val compactWidth = metrics.isCompactDisplay
    val compact = metrics.isCompactDisplay || metrics.isCompactHeight
    val wiz = uiState.coordinator.setupWizard
    val accent = LocalAccentColor.current
    val step = wiz.currentStep.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
    val meta = wizardStepMetaFor(step, accent)
    val glyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isControllerMode) {
        if (!isControllerMode && uiState.coordinator.activeTextEditId == null) {
            runCatching { focusManager.clearFocus(force = true) }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(step) {
        viewModel.refreshSystemPermissions()
    }

    LaunchedEffect(step, uiState.systemPermissions) {
        if (step == 3) {
            viewModel.syncWizardStep3PermSnapshot(uiState.systemPermissions.wizardPermMask())
        }
    }

    val wizardView = androidx.compose.ui.platform.LocalView.current
    BackHandler(enabled = uiState.coordinator.activeTextEditId == null) {
        if (wiz.isAdjustingSlider) {
            viewModel.setWizardAdjustingSlider(false)
        } else {
            viewModel.stepBackWizard()
        }
    }

    val latestActionsHolder = remember { WizardActionsHolder() }
    var lastHandledActivateNonce by remember { mutableIntStateOf(wiz.activateNonce) }
    var lastHandledStepNonce by remember { mutableIntStateOf(wiz.stepNonce) }

    LaunchedEffect(wiz.activateNonce) {
        if (wiz.activateNonce > lastHandledActivateNonce) {
            lastHandledActivateNonce = wiz.activateNonce
            latestActionsHolder.actions.getOrNull(wiz.focusedIndex)?.invoke()
        }
    }

    LaunchedEffect(wiz.stepNonce) {
        if (wiz.stepNonce > lastHandledStepNonce) {
            lastHandledStepNonce = wiz.stepNonce
            val stepFn = latestActionsHolder.stepActions.getOrNull(wiz.focusedIndex)
            if (stepFn != null) {
                stepFn.invoke(wiz.stepDelta)
            } else {
                com.infinityfe.app.ui.input.ControllerFeedback.dispatchBoundaryBump(
                    view = wizardView,
                    hapticsEnabled = uiState.settings.hapticFeedbackEnabled,
                    audioTickEnabled = uiState.settings.uiSoundVolume > 0.005f
                )
            }
        }
    }

    var previousStep by remember { mutableIntStateOf(step) }
    val forwardTransition = step >= previousStep
    LaunchedEffect(step) {
        previousStep = step
    }

    val prompts = remember(step, wiz.editingPlatformId, wiz.editingOnlineService, wiz.isAdjustingSlider, glyphs) {
        buildList {
            if (wiz.editingPlatformId != null || wiz.editingOnlineService != null) {
                add(ButtonPrompt("D-Pad", "Navigate"))
                add(ButtonPrompt(glyphs.back, "Close"))
                add(ButtonPrompt(glyphs.confirm, "Select", highlighted = true))
            } else if (step == 7 && wiz.isAdjustingSlider) {
                add(ButtonPrompt("◀ / ▶", "Adjust Level", highlighted = true))
                add(ButtonPrompt("▲ / ▼", "Next Control"))
                add(ButtonPrompt(glyphs.back, "Done"))
                add(ButtonPrompt(glyphs.confirm, "Done", highlighted = true))
            } else {
                add(ButtonPrompt("D-Pad", "Navigate"))
                if (step == 7) {
                    add(ButtonPrompt(glyphs.bumpers, "Quick Adjust"))
                }
                if (step > 1) {
                    add(ButtonPrompt(glyphs.back, "Back"))
                }
                add(
                    ButtonPrompt(
                        glyphs.confirm,
                        when (step) {
                            1 -> "Start"
                            7 -> "Select / Adjust"
                            SetupWizardUiState.TOTAL_STEPS -> "Launch"
                            else -> "Select"
                        },
                        highlighted = true
                    )
                )
            }
        }
    }

    CompositionLocalProvider(
        LocalAccentColor provides meta.accent,
        LocalSecondaryAccentColor provides meta.secondaryAccent
    ) {
    Box(
        modifier = modifier
            .testTag("setup_wizard_screen")
            .fillMaxSize()
            .neonAmbientBackdrop(accent = meta.accent)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SetupWizardTopBar(
                step = step,
                meta = meta,
                uiState = uiState,
                compactWidth = compactWidth,
                compact = compact
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        horizontal = UiTokens.wizardContentHorizontalPadding(compactWidth),
                        vertical = UiTokens.wizardContentVerticalPadding(compact)
                    )
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { wizardStepTransition(forward = forwardTransition) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { clip = false },
                    label = "setupWizardStepTransition"
                ) { activeStep ->
                    val stepEntries = remember(activeStep) { mutableListOf<WizardFocusEntry>() }
                    stepEntries.clear()
                    val scope = WizardFocusScope(
                        entries = stepEntries,
                        focusedIndex = if (activeStep == step) wiz.focusedIndex else -1,
                        isControllerMode = isControllerMode,
                        onSelectIndex = viewModel::setWizardFocusedIndex
                    )

                    when (activeStep) {
                        1 -> WizardWelcomeStep(
                            scope = scope,
                            compact = compact,
                            glyphConfirm = glyphs.confirm,
                            onTouchInput = viewModel::onTouchInput,
                            onStart = { viewModel.advanceWizardStep() },
                            onDevSkipWizard = { viewModel.devSkipSetupWizardToHome() }
                        )
                        2 -> WizardDisplayAndHomeStep(
                            scope = scope,
                            uiState = uiState,
                            compactWidth = compactWidth,
                            compact = compact,
                            glyphConfirm = glyphs.confirm,
                            onTouchInput = viewModel::onTouchInput,
                            onSelectMode = { mode -> viewModel.setScreenMode(mode) },
                            onToggleBottomDockEnabled = { enabled -> viewModel.setBottomDockEnabled(enabled) },
                            onToggleAutoHideDock = { enabled -> viewModel.setAutoHideBottomDock(enabled) },
                            onContinue = { viewModel.advanceWizardStep() }
                        )
                        3 -> WizardPermissionsStep(
                            scope = scope,
                            uiState = uiState,
                            compactWidth = compactWidth,
                            compact = compact,
                            glyphConfirm = glyphs.confirm,
                            onTouchInput = viewModel::onTouchInput,
                            onRequestHomeRole = {
                                viewModel.markWizardStepEdited(3)
                                callbacks.onRequestDefaultHomeRole()
                            },
                            callbacks = callbacks,
                            onContinue = { viewModel.advanceWizardStep() }
                        )
                        4 -> WizardStorageStep(
                            scope = scope,
                            uiState = uiState,
                            viewModel = viewModel,
                            callbacks = callbacks,
                            compactWidth = compactWidth,
                            compact = compact
                        )
                        5 -> WizardEmulatorsStep(
                            scope = scope,
                            uiState = uiState,
                            viewModel = viewModel,
                            compactWidth = compactWidth,
                            compact = compact
                        )
                        6 -> WizardOnlineServicesStep(
                            scope = scope,
                            uiState = uiState,
                            viewModel = viewModel,
                            compactWidth = compactWidth,
                            compact = compact
                        )
                        7 -> WizardSoundAndControlsStep(
                            scope = scope,
                            uiState = uiState,
                            viewModel = viewModel,
                            compactWidth = compactWidth,
                            compact = compact,
                            glyphConfirm = glyphs.confirm
                        )
                        else -> WizardSummaryStep(
                            scope = scope,
                            uiState = uiState,
                            viewModel = viewModel,
                            compactWidth = compactWidth,
                            compact = compact,
                            glyphConfirm = glyphs.confirm
                        )
                    }

                    if (activeStep == step) {
                        val snapshotEntries = stepEntries.toList()
                        val layoutKey = snapshotEntries.map { Triple(it.key, it.row, it.col) }
                        val gridMap = remember(layoutKey) {
                            snapshotEntries.mapIndexed { idx, e -> idx to (e.row to e.col) }.toMap()
                        }
                        SideEffect {
                            latestActionsHolder.actions = snapshotEntries.map { it.action }
                            latestActionsHolder.stepActions = snapshotEntries.map { it.onStep }
                            viewModel.setWizardLayout(
                                itemCount = snapshotEntries.size,
                                gridPositions = gridMap,
                                allowCrossRowColumnJump = activeStep == 7
                            )
                        }
                    }
                }
            }

            ButtonPromptBar(prompts = prompts)
        }
    }
    }
}

private fun wizardStepTransition(forward: Boolean): ContentTransform {
    val anim = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 220, easing = FastOutSlowInEasing)
    val enterOffset: (Int) -> Int = { w -> if (forward) (w * 0.045f).toInt().coerceAtLeast(12) else -(w * 0.045f).toInt().coerceAtLeast(12) }
    val exitOffset: (Int) -> Int = { w -> if (forward) -(w * 0.04f).toInt().coerceAtLeast(10) else (w * 0.04f).toInt().coerceAtLeast(10) }
    return ContentTransform(
        targetContentEnter = slideInHorizontally(animationSpec = slideSpec, initialOffsetX = enterOffset) +
            fadeIn(animationSpec = anim) +
            scaleIn(initialScale = 0.98f, animationSpec = anim),
        initialContentExit = slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = exitOffset) +
            fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.98f, animationSpec = tween(160, easing = FastOutSlowInEasing)),
        sizeTransform = SizeTransform(clip = false)
    )
}

@Composable
private fun SetupWizardTopBar(
    step: Int,
    meta: WizardStepMeta,
    uiState: InfinityUiState,
    compactWidth: Boolean,
    compact: Boolean
) {
    val telemetry = uiState.telemetry
    val secondaryAccent = meta.secondaryAccent
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = UiTokens.wizardContentHorizontalPadding(compactWidth) + 4.dp,
                    vertical = UiTokens.wizardTopBarVerticalPadding(compact)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (step == 1) {
                    InfinityBrandMark(
                        width = if (compact) 30.dp else 36.dp,
                        height = if (compact) 17.dp else 20.dp,
                        accent = meta.accent
                    )
                } else {
                    InfinityIconBadge(
                        icon = meta.icon,
                        accent = meta.accent,
                        isFocused = true,
                        size = if (compact) 28.dp else 34.dp,
                        iconSize = if (compact) 15.dp else 18.dp,
                        cornerRadius = 9.dp
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (step == 1) {
                            InfinityStylizedWordmark(
                                letterHeight = if (compact) 13.dp else 15.dp,
                                glowColor = meta.accent
                            )
                        } else {
                            Text(
                                text = meta.title,
                                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (step > 1) {
                            InfinityPillBadge(
                                text = "STEP $step / ${SetupWizardUiState.TOTAL_STEPS}",
                                accent = meta.accent,
                                compact = true,
                                monospace = true
                            )
                        }
                    }
                    if (step > 1) {
                        Text(
                            text = meta.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Segmented 8-step holographic progress indicator
                if (step > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 1..SetupWizardUiState.TOTAL_STEPS) {
                            val idxMeta = wizardStepMetaFor(idx)
                            val reached = idx <= step
                            val current = idx == step
                            val w = if (current) (if (compact) 16.dp else 22.dp) else (if (compact) 6.dp else 8.dp)
                            val segmentBrush = when {
                                current -> Brush.horizontalGradient(listOf(meta.accent, secondaryAccent))
                                reached -> Brush.horizontalGradient(
                                    listOf(idxMeta.accent.copy(alpha = 0.85f), idxMeta.secondaryAccent.copy(alpha = 0.72f))
                                )
                                else -> Brush.horizontalGradient(
                                    listOf(InfinityColors.HairlineBorder, InfinityColors.HairlineBorder)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(4.dp)
                                    .width(w)
                                    .clip(CircleShape)
                                    .background(segmentBrush)
                            )
                        }
                    }
                }

                // Borderless top-HUD telemetry matching ConsoleCornerHud
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = if (telemetry.isWifiConnected) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, InfinityColors.BrushedSilverMid.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = InfinityColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = telemetry.clockText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = InfinityColors.TextPrimary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            meta.accent.copy(alpha = 0.75f),
                            secondaryAccent.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

internal val WizardSkipBlueBorder = Color(0xFF60A5FA)
private val WizardSkipBlueTop = Color(0xFF1E3A8A)
private val WizardSkipBlueBottom = Color(0xFF0F2942)
private val WizardSkipBlueText = Color(0xFFE0F2FE)
private val WizardSkipBlueIcon = Color(0xFFBAE6FD)

internal fun wizardSmartContinueAccent(
    isEdited: Boolean,
    stepAccent: Color,
    enabled: Boolean = true
): Color = when {
    !enabled -> InfinityColors.Warning
    isEdited -> stepAccent
    else -> WizardSkipBlueBorder
}

@Composable
internal fun WizardSmartContinuePill(
    isEdited: Boolean,
    buttonGlyph: String,
    onClick: () -> Unit,
    accent: Color = LocalAccentColor.current,
    enabled: Boolean = true,
    lockedLabel: String = "Allow Folder Access First",
    modifier: Modifier = Modifier
) {
    if (!enabled) {
        NeonGradientActionPill(
            label = lockedLabel,
            buttonGlyph = buttonGlyph,
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            accent = InfinityColors.Warning,
            enabled = false,
            onClick = onClick,
            modifier = modifier
        )
        return
    }
    if (isEdited) {
        NeonGradientActionPill(
            label = "Continue to Next Step",
            buttonGlyph = buttonGlyph,
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            accent = accent,
            enabled = true,
            onClick = onClick,
            modifier = modifier
        )
        return
    }

    val pillShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .drawBehind {
                val cr = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            WizardSkipBlueBorder.copy(alpha = 0.24f),
                            Color(0xFF38BDF8).copy(alpha = 0.18f)
                        )
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = 4.5.dp.toPx())
                )
            }
    ) {
        Surface(
            shape = pillShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.2.dp,
                color = WizardSkipBlueBorder.copy(alpha = 0.74f)
            ),
            modifier = Modifier
                .clip(pillShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            WizardSkipBlueTop.copy(alpha = 0.62f),
                            WizardSkipBlueBottom.copy(alpha = 0.78f)
                        )
                    )
                )
                .clickable(onClick = onClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                if (buttonGlyph.isNotBlank()) {
                    ButtonGlyphCap(
                        key = buttonGlyph,
                        accent = WizardSkipBlueBorder,
                        highlighted = true,
                        capSize = 18.dp,
                        compact = true
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = WizardSkipBlueIcon,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Skip to Continue",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = WizardSkipBlueText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun WizardStepScaffold(
    compact: Boolean,
    scrollable: Boolean = false,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(UiTokens.wizardFooterGap(compact))
    ) {
        if (scrollable) {
            val scrollState = rememberScrollState()
            ConsoleScrollIndicatorsBox(
                scrollState = scrollState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact)),
                    content = content
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact)),
                content = content
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            footer()
        }
    }
}

@Composable
private fun WizardWelcomeStep(
    scope: WizardFocusScope,
    compact: Boolean,
    glyphConfirm: String,
    onTouchInput: () -> Unit,
    onStart: () -> Unit,
    onDevSkipWizard: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var devTapCount by remember { mutableIntStateOf(0) }
    var devLastTapMs by remember { mutableLongStateOf(0L) }
    val (idx, focused) = scope.register("welcome_start", row = 0, col = 0, action = onStart)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (compact) 16.dp else 44.dp,
                vertical = if (compact) 6.dp else 14.dp
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .wrapContentHeight()
        ) {
            Box(
                modifier = Modifier
                    .testTag("wizard_welcome_brand_mark")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = SystemClock.uptimeMillis()
                        devTapCount = if (now - devLastTapMs <= 2500L) devTapCount + 1 else 1
                        devLastTapMs = now
                        if (devTapCount >= 5) {
                            devTapCount = 0
                            haptic.performHapticFeedback(
                                androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                            )
                            onDevSkipWizard()
                        }
                    }
            ) {
                InfinityBrandMark(
                    width = if (compact) 98.dp else 138.dp,
                    height = if (compact) 54.dp else 76.dp,
                    accent = accent,
                    showAmbientHalo = true,
                    contentDescriptionText = "Infinity Dual-Screen Emblem"
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Welcome to Infinity",
                    style = if (compact) {
                        MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 26.sp
                        )
                    } else {
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = 30.sp,
                            lineHeight = 35.sp
                        )
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = InfinityColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Your all-in-one home for classic and Android games. Browse your entire collection with automatic box art, view live game guides and quick shortcuts on your second screen, and earn trophies in your favorite retro classics.",
                    style = if (compact) {
                        MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.5.sp
                        )
                    } else {
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp
                        )
                    },
                    color = InfinityColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 1.dp else 4.dp))

            ConsoleFocusItem(
                focusKey = "wiz_start_setup",
                isSelected = focused,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                shape = RoundedCornerShape(999.dp),
                focusedScale = 1.06f,
                bringIntoViewOnFocus = true,
                onFocused = { scope.onSelectIndex(idx) }
            ) {
                NeonGradientActionPill(
                    label = "Start Setup",
                    buttonGlyph = glyphConfirm,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    accent = accent,
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(idx)
                        onStart()
                    },
                    modifier = Modifier.testTag("wizard_start_setup_button")
                )
            }
        }
    }
}

@Composable
private fun WizardDisplayAndHomeStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    compactWidth: Boolean,
    compact: Boolean,
    glyphConfirm: String,
    onTouchInput: () -> Unit,
    onSelectMode: (ScreenMode) -> Unit,
    onToggleBottomDockEnabled: (Boolean) -> Unit,
    onToggleAutoHideDock: (Boolean) -> Unit,
    onContinue: () -> Unit
) {
    val accent = LocalAccentColor.current
    val isDualSelected = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val bottomDockEnabled = uiState.settings.bottomDockEnabled
    val autoHideDock = uiState.settings.autoHideBottomDock
    val isStepEdited = 2 in uiState.coordinator.setupWizard.editedSteps
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val continueRowIndex = if (isDualSelected) 2 else 1

    WizardStepScaffold(
        compact = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("disp_continue", row = continueRowIndex, col = 0) {
                onContinue()
            }
            val ctaAccent = wizardSmartContinueAccent(isEdited = isStepEdited, stepAccent = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDualSelected) {
                        "Live preview above updates as you customize the bottom apps dock"
                    } else {
                        "Single-Screen Mode keeps everything side-by-side — bottom dock disabled"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                ConsoleFocusItem(
                    focusKey = "wiz_disp_next",
                    isSelected = focusNext,
                    isControllerMode = scope.isControllerMode,
                    accent = ctaAccent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(idxNext) }
                ) {
                    WizardSmartContinuePill(
                        isEdited = isStepEdited,
                        buttonGlyph = glyphConfirm,
                        accent = accent,
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxNext)
                            onContinue()
                        },
                        modifier = Modifier.testTag("wizard_step2_continue_button")
                    )
                }
            }
        }
    ) {
        // Row 0: Tall Hero Dual-Screen & Single-Screen cards with live dock preview on Dual-Screen
        Row(
            modifier = Modifier
                .weight(if (isDualSelected) 1.75f else 1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (idxDual, focusDual) = scope.register("disp_dual", row = 0, col = 0) {
                onSelectMode(ScreenMode.AUTO_DUAL)
            }
            DisplayModeOptionCard(
                focusKey = "wiz_disp_dual",
                title = "Dual-Screen Mode",
                description = "Top game showcase + Bottom touch companion deck",
                isDual = true,
                active = isDualSelected,
                isFocused = focusDual,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                showDockPreview = bottomDockEnabled,
                autoHideDockPreview = autoHideDock,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxDual) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxDual)
                    onSelectMode(ScreenMode.AUTO_DUAL)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_dual_screen_card")
            )

            val (idxSingle, focusSingle) = scope.register("disp_single", row = 0, col = 1) {
                onSelectMode(ScreenMode.FORCE_SINGLE)
            }
            DisplayModeOptionCard(
                focusKey = "wiz_disp_single",
                title = "Single-Screen Mode",
                description = "Game art & details side-by-side on one screen",
                isDual = false,
                active = !isDualSelected,
                isFocused = focusSingle,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                showDockPreview = false,
                autoHideDockPreview = false,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxSingle) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxSingle)
                    onSelectMode(ScreenMode.FORCE_SINGLE)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("wizard_single_screen_card")
            )
        }

        // Row 1: Side-by-side Show Apps Dock & Auto-Hide Dock in Dual-Screen; completely hidden in Single-Screen
        if (isDualSelected) {
            Row(
                modifier = Modifier
                    .weight(0.82f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (idxDockEnabled, focusDockEnabled) = scope.register("disp_dock_enabled", row = 1, col = 0) {
                    onToggleBottomDockEnabled(!bottomDockEnabled)
                }
                WizardCompactToggleCard(
                    focusKey = "wiz_dock_enabled",
                    title = "Show Apps Dock",
                    subtitle = if (bottomDockEnabled) {
                        "Quick app shortcuts bar along bottom of Display 1"
                    } else {
                        "Off — compact corner Apps launcher button only"
                    },
                    icon = Icons.Rounded.Layers,
                    checked = bottomDockEnabled,
                    isFocused = focusDockEnabled,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxDockEnabled) },
                    onToggle = {
                        onTouchInput()
                        scope.onSelectIndex(idxDockEnabled)
                        onToggleBottomDockEnabled(!bottomDockEnabled)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("wizard_dock_enabled_toggle")
                )

                val toggleAutoHideAction: () -> Unit = {
                    if (!bottomDockEnabled) {
                        onToggleBottomDockEnabled(true)
                        onToggleAutoHideDock(true)
                    } else {
                        onToggleAutoHideDock(!autoHideDock)
                    }
                }
                val (idxDock, focusDock) = scope.register("disp_autohide_dock", row = 1, col = 1) {
                    toggleAutoHideAction()
                }
                WizardCompactToggleCard(
                    focusKey = "wiz_autohide_dock",
                    title = "Auto-Hide Dock",
                    subtitle = when {
                        !bottomDockEnabled -> "Enable Show Apps Dock to auto-hide after 4s idle"
                        autoHideDock -> "Slides cleanly away after 4s idle for max space"
                        else -> "Pinned edge-to-edge along bottom of Display 1"
                    },
                    icon = Icons.Rounded.TouchApp,
                    checked = bottomDockEnabled && autoHideDock,
                    isFocused = focusDock,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxDock) },
                    onToggle = {
                        onTouchInput()
                        scope.onSelectIndex(idxDock)
                        toggleAutoHideAction()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("wizard_dock_autohide_toggle")
                )
            }
        }
    }
}

@Composable
private fun DisplayModeOptionCard(
    focusKey: String,
    title: String,
    description: String,
    isDual: Boolean,
    active: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    showDockPreview: Boolean,
    autoHideDockPreview: Boolean,
    compactWidth: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLit = active || isFocused
    val contentDimAlpha by animateFloatAsState(
        targetValue = if (isLit) 1f else 0.72f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "handheldCardDimAlpha"
    )

    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.025f,
        containerColor = InfinityColors.GlassSurfaceTop,
        containerBottomColor = InfinityColors.GlassSurfaceBottom,
        focusedContainerColor = InfinityColors.semanticGlassTop(accent, 0.24f),
        focusedContainerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.16f),
        restingBorderColor = if (active) InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.50f) else InfinityColors.HairlineBorder,
        restingHaloAlpha = if (active) 0.08f else 0f,
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth) + 2.dp,
                    vertical = if (compact) 8.dp else 10.dp
                )
                .graphicsLayer { alpha = contentDimAlpha },
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isDual) {
                    InfinityPillBadge(
                        text = when {
                            !showDockPreview -> "DOCK OFF"
                            autoHideDockPreview -> "AUTO-HIDE DOCK"
                            else -> "DOCK ALWAYS ON"
                        },
                        accent = if (active) accent else InfinityColors.TextMuted,
                        filled = false,
                        compact = true
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                InfinityPillBadge(
                    text = if (active) "ACTIVE" else "SELECT",
                    accent = if (active) InfinityColors.ActiveSelectionPaleYellow else InfinityColors.TextMuted,
                    filled = false,
                    compact = true
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                AynHandheldModeIllustration(
                    isDualThor = isDual,
                    isActiveOrFocused = isLit,
                    accentColor = accent,
                    showDockPreview = showDockPreview,
                    autoHideDockPreview = autoHideDockPreview,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = if (compact) 13.sp else 14.5.sp,
                        lineHeight = if (compact) 15.5.sp else 17.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (active) InfinityColors.ActiveSelectionLabelTint else InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.sp else 10.5.sp,
                        lineHeight = if (compact) 12.5.sp else 13.5.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DefaultHomeLauncherOptionCard(
    focusKey: String,
    isHomeActive: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compactWidth: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val emeraldGlow = Color(0xFF34D399)
    val cardAccent = if (isHomeActive) InfinityColors.Success else InfinityColors.NeonCyan
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = cardAccent,
        focusedScale = 1.02f,
        containerColor = if (isHomeActive) {
            InfinityColors.semanticGlassTop(InfinityColors.Success, 0.30f)
        } else {
            InfinityColors.semanticGlassTop(InfinityColors.NeonCyan, 0.16f)
        },
        containerBottomColor = if (isHomeActive) {
            InfinityColors.semanticGlassBottom(InfinityColors.Success, strength = 0.20f)
        } else {
            InfinityColors.semanticGlassBottom(InfinityColors.NeonCyan, strength = 0.09f)
        },
        focusedContainerColor = InfinityColors.semanticGlassTop(cardAccent, 0.34f),
        focusedContainerBottomColor = InfinityColors.semanticGlassBottom(cardAccent, strength = 0.22f),
        restingBorderColor = if (isHomeActive) {
            InfinityColors.Success.copy(alpha = 0.78f)
        } else {
            InfinityColors.NeonCyan.copy(alpha = 0.50f)
        },
        restingSecondaryBorderColor = if (isHomeActive) emeraldGlow.copy(alpha = 0.56f) else accent.copy(alpha = 0.30f),
        restingHaloAlpha = if (isHomeActive) 0.16f else 0.08f,
        bringIntoViewOnFocus = compact,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .testTag("wizard_default_home_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = if (compact) 4.dp else 5.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = if (isHomeActive) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                accent = cardAccent,
                isFocused = isFocused || isHomeActive,
                size = if (compact) 24.dp else 28.dp,
                iconSize = if (compact) 13.dp else 15.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Default Home App",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = if (compact) 13.5.sp else 14.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    InfinityPillBadge(
                        text = if (isHomeActive) "ACTIVE" else "RECOMMENDED",
                        accent = if (isHomeActive) InfinityColors.Success else InfinityColors.NeonCyan,
                        filled = true,
                        compact = true
                    )
                }
                Text(
                    text = "Set Infinity FE as your launcher so Home always returns cleanly and Dual-Screen & quick-resume features stay reliable.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.5.sp else 10.sp,
                        lineHeight = if (compact) 12.sp else 13.sp
                    ),
                    color = if (isHomeActive) InfinityColors.Success.copy(alpha = 0.88f) else InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WizardPermissionsStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    compactWidth: Boolean,
    compact: Boolean,
    glyphConfirm: String,
    onTouchInput: () -> Unit,
    onRequestHomeRole: () -> Unit,
    callbacks: ActivityCallbacks,
    onContinue: () -> Unit
) {
    val accent = LocalAccentColor.current
    val perms = uiState.systemPermissions
    val isHomeActive = uiState.isDefaultHomeLauncher
    val wiz = uiState.coordinator.setupWizard
    val allFilesGranted = perms.allFilesAccess
    val baselineMask = wiz.step3BaselinePermMask
    val currentMask = perms.wizardPermMask()
    val isStepEdited = (3 in wiz.editedSteps) ||
        (baselineMask != null && (currentMask and baselineMask.inv()) != 0)
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val continueRowIndex = 4

    WizardStepScaffold(
        compact = compact,
        scrollable = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("perm_continue", row = continueRowIndex, col = 0) {
                onContinue()
            }
            val ctaAccent = wizardSmartContinueAccent(
                isEdited = isStepEdited,
                stepAccent = accent,
                enabled = allFilesGranted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (allFilesGranted) {
                        "Needed permissions ready (${perms.grantedCount}/${perms.totalCount} allowed${if (isHomeActive) " • Home active" else ""})"
                    } else {
                        "Full Folder Access is needed before continuing"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                    color = if (allFilesGranted) InfinityColors.Success else InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                ConsoleFocusItem(
                    focusKey = "wiz_perm_next",
                    isSelected = focusNext,
                    isControllerMode = scope.isControllerMode,
                    accent = ctaAccent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(idxNext) }
                ) {
                    WizardSmartContinuePill(
                        isEdited = isStepEdited,
                        buttonGlyph = glyphConfirm,
                        accent = accent,
                        enabled = allFilesGranted,
                        lockedLabel = "Allow Folder Access First",
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxNext)
                            onContinue()
                        },
                        modifier = Modifier.testTag("wizard_step3_continue_button")
                    )
                }
            }
        }
    ) {
        // Group 1: Required & Recommended (Full-width stacked cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            InfinityPillBadge(
                text = "CORE ACCESS & HOME",
                accent = if (allFilesGranted) InfinityColors.Success else InfinityColors.Warning,
                filled = true,
                compact = true
            )
            Text(
                text = if (allFilesGranted) {
                    "Folders ready at /storage/emulated/0/Infinity FE"
                } else {
                    "Allow Full Folder Access so Infinity FE can create your game folders"
                },
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp),
                color = if (allFilesGranted) InfinityColors.Success else InfinityColors.Warning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        val (idxReq, focusReq) = scope.register("perm_all_files", row = 0, col = 0) {
            callbacks.onRequestAllFilesAccess()
        }
        PermissionDetailCard(
            focusKey = "wiz_perm_all_files",
            title = "Full Folder Access",
            detailLine = "Finds your games, saves, and box art and creates your Games, Art, Saves, System, and Backup folders.",
            icon = Icons.Rounded.LockOpen,
            granted = allFilesGranted,
            isFocused = focusReq,
            isControllerMode = scope.isControllerMode,
            required = true,
            compactWidth = compactWidth,
            compact = compact,
            onFocused = { scope.onSelectIndex(idxReq) },
            onClick = {
                onTouchInput()
                scope.onSelectIndex(idxReq)
                callbacks.onRequestAllFilesAccess()
            },
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 54.dp)
            } else {
                Modifier.weight(0.95f).fillMaxWidth()
            }
        )

        // Directly below Full Folder Access: Full-width Recommended Default Home App card (same width)
        val (idxHome, focusHome) = scope.register("perm_home_role", row = 1, col = 0) {
            onRequestHomeRole()
        }
        DefaultHomeLauncherOptionCard(
            focusKey = "wiz_perm_home_role",
            isHomeActive = isHomeActive,
            isFocused = focusHome,
            isControllerMode = scope.isControllerMode,
            compactWidth = compactWidth,
            compact = compact,
            onFocused = { scope.onSelectIndex(idxHome) },
            onClick = {
                onTouchInput()
                scope.onSelectIndex(idxHome)
                onRequestHomeRole()
            },
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 54.dp)
            } else {
                Modifier.weight(0.95f).fillMaxWidth()
            }
        )

        // Group 2: Optional Extras (4) — Compact 2x2 grid
        InfinityPillBadge(
            text = "OPTIONAL EXTRAS (4)",
            accent = accent,
            compact = true
        )

        Row(
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
            } else {
                Modifier.weight(0.88f).fillMaxWidth()
            },
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (idxOverlay, focusOverlay) = scope.register("perm_overlay", row = 2, col = 0) {
                callbacks.onRequestOverlayPermission()
            }
            PermissionDetailCard(
                focusKey = "wiz_perm_overlay",
                title = "Show Over Other Apps",
                detailLine = "Lets quick controls and alerts appear neatly over running games.",
                icon = Icons.Rounded.TouchApp,
                granted = perms.displayOverOtherApps,
                isFocused = focusOverlay,
                isControllerMode = scope.isControllerMode,
                required = false,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxOverlay) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxOverlay)
                    callbacks.onRequestOverlayPermission()
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            val (idxUsage, focusUsage) = scope.register("perm_usage", row = 2, col = 1) {
                callbacks.onRequestUsageStatsPermission()
            }
            PermissionDetailCard(
                focusKey = "wiz_perm_usage",
                title = "Playtime Tracking",
                detailLine = "Tracks playtime accurately and shares screens cleanly while playing.",
                icon = Icons.Rounded.QueryStats,
                granted = perms.usageStatsAccess,
                isFocused = focusUsage,
                isControllerMode = scope.isControllerMode,
                required = false,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxUsage) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxUsage)
                    callbacks.onRequestUsageStatsPermission()
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Row(
            modifier = if (compact) {
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
            } else {
                Modifier.weight(0.88f).fillMaxWidth()
            },
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (idxNotif, focusNotif) = scope.register("perm_notif", row = 3, col = 0) {
                callbacks.onRequestNotificationPermission()
            }
            PermissionDetailCard(
                focusKey = "wiz_perm_notif",
                title = "Notifications",
                detailLine = "Shows live progress bars while downloading games and artwork.",
                icon = Icons.Rounded.Notifications,
                granted = perms.notifications,
                isFocused = focusNotif,
                isControllerMode = scope.isControllerMode,
                required = false,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxNotif) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxNotif)
                    callbacks.onRequestNotificationPermission()
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            val (idxBatt, focusBatt) = scope.register("perm_battery", row = 3, col = 1) {
                callbacks.onRequestUnrestrictedBattery()
            }
            PermissionDetailCard(
                focusKey = "wiz_perm_battery",
                title = "Keep Downloads Running",
                detailLine = "Stops battery-saving pauses during large downloads and art searches.",
                icon = Icons.Rounded.BatteryChargingFull,
                granted = perms.unrestrictedBattery,
                isFocused = focusBatt,
                isControllerMode = scope.isControllerMode,
                required = false,
                compactWidth = compactWidth,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxBatt) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxBatt)
                    callbacks.onRequestUnrestrictedBattery()
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun PermissionDetailCard(
    focusKey: String,
    title: String,
    detailLine: String,
    icon: ImageVector,
    granted: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    required: Boolean,
    compactWidth: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeAccent = LocalAccentColor.current
    val emeraldGlow = Color(0xFF34D399)
    val accent = when {
        granted -> InfinityColors.Success
        required -> InfinityColors.Warning
        else -> themeAccent
    }
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.02f,
        containerColor = when {
            granted -> InfinityColors.semanticGlassTop(InfinityColors.Success, 0.30f)
            required -> InfinityColors.semanticGlassTop(InfinityColors.Warning, 0.14f)
            else -> InfinityColors.GlassSurfaceTop
        },
        containerBottomColor = when {
            granted -> InfinityColors.semanticGlassBottom(InfinityColors.Success, strength = 0.20f)
            required -> InfinityColors.semanticGlassBottom(InfinityColors.Warning, strength = 0.08f)
            else -> InfinityColors.GlassSurfaceBottom
        },
        focusedContainerColor = if (granted) {
            InfinityColors.semanticGlassTop(InfinityColors.Success, 0.40f)
        } else {
            InfinityColors.semanticGlassTop(accent, 0.28f)
        },
        focusedContainerBottomColor = if (granted) {
            InfinityColors.semanticGlassBottom(InfinityColors.Success, strength = 0.26f)
        } else {
            InfinityColors.semanticGlassBottom(accent, strength = 0.18f)
        },
        restingBorderColor = when {
            granted -> InfinityColors.Success.copy(alpha = 0.78f)
            required -> InfinityColors.Warning.copy(alpha = 0.44f)
            else -> null
        },
        restingSecondaryBorderColor = if (granted) emeraldGlow.copy(alpha = 0.56f) else null,
        restingHaloAlpha = if (granted) 0.16f else 0f,
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = if (compact) 4.dp else 5.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = if (granted) Icons.Rounded.CheckCircle else icon,
                accent = accent,
                isFocused = isFocused,
                size = if (compact) 24.dp else 28.dp,
                iconSize = if (compact) 13.dp else 15.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = if (compact) 13.5.sp else 14.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp)
                    )
                    InfinityPillBadge(
                        text = if (granted) "ALLOWED" else "OFF",
                        accent = if (granted) InfinityColors.Success else if (required) InfinityColors.Warning else InfinityColors.TextMuted,
                        filled = granted,
                        compact = true
                    )
                }
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.5.sp else 10.sp,
                        lineHeight = if (compact) 12.sp else 13.sp
                    ),
                    color = if (granted) InfinityColors.Success.copy(alpha = 0.88f) else InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun WizardCompactToggleCard(
    focusKey: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    compact: Boolean,
    onFocused: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.02f,
        containerColor = InfinityColors.GlassSurfaceTop,
        containerBottomColor = InfinityColors.GlassSurfaceBottom,
        focusedContainerColor = InfinityColors.semanticGlassTop(accent, 0.24f),
        focusedContainerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.16f),
        restingBorderColor = if (checked) InfinityColors.EnabledGreen.copy(alpha = 0.42f) else null,
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onToggle)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compact),
                    vertical = if (compact) 4.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = icon,
                accent = if (checked) InfinityColors.EnabledGreen else InfinityColors.TextMuted,
                isFocused = isFocused,
                size = if (compact) 26.dp else 30.dp,
                iconSize = if (compact) 13.dp else 16.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (compact) 11.5.sp else 12.5.sp,
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (checked) InfinityColors.EnabledLabelTint else InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.5.sp else 10.sp,
                        lineHeight = if (compact) 12.sp else 13.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (checked) {
                InfinityPillBadge(
                    text = "ON",
                    accent = InfinityColors.EnabledGreen,
                    filled = false,
                    compact = true
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = InfinityColors.EnabledGreen,
                    uncheckedThumbColor = InfinityColors.TextSecondary,
                    uncheckedTrackColor = InfinityColors.ObsidianElevated
                )
            )
        }
    }
}
