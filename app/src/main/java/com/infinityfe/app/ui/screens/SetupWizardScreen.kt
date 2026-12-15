package com.infinityfe.app.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SetupWizardUiState
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.components.AynHandheldModeIllustration
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityFullLogoLockup
import com.infinityfe.app.ui.components.topHingeBridgedBackdrop
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityBrandWordmarkFont
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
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

private val WizardBrandViolet = Color(0xFFA855F7)
private val WizardBrandVioletSoft = Color(0xFFC084FC)
private val WizardEmeraldMint = Color(0xFF34D399)
private val WizardCoralRed = Color(0xFFFB7185)
private val WizardTrophyGold = Color(0xFFF5B82E)
private val WizardTrophyGoldSoft = Color(0xFFFDE047)

internal fun wizardStepMetaFor(
    step: Int
): WizardStepMeta = when (step.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)) {
    1 -> WizardStepMeta(
        step = 1,
        title = "Welcome",
        subtitle = "Dual-screen handheld console setup",
        accent = InfinityColors.ElectricCyan,
        secondaryAccent = WizardBrandViolet,
        icon = Icons.Rounded.AllInclusive
    )
    2 -> WizardStepMeta(
        step = 2,
        title = "Screen Mode",
        subtitle = "Choose between dual-screen handheld or single-screen layout",
        accent = InfinityColors.SteamCoolBlue,
        secondaryAccent = InfinityColors.RommAccent,
        icon = Icons.Rounded.DisplaySettings
    )
    3 -> WizardStepMeta(
        step = 3,
        title = "Permissions & Home",
        subtitle = "Required folder access, recommended home app & optional helpers",
        accent = InfinityColors.Success,
        secondaryAccent = InfinityColors.ElectricCyan,
        icon = Icons.Rounded.Security
    )
    4 -> WizardStepMeta(
        step = 4,
        title = "Game Folders",
        subtitle = "Live storage meters, ROM folders & ES-DE console folders",
        accent = Color(InfinityColors.CyberTealArgb),
        secondaryAccent = WizardEmeraldMint,
        icon = Icons.Rounded.FolderCopy
    )
    5 -> WizardStepMeta(
        step = 5,
        title = "Game Players",
        subtitle = "Detected consoles & installed emulators",
        accent = InfinityColors.RommAccent,
        secondaryAccent = InfinityColors.DownloadsAccent,
        icon = Icons.Rounded.SportsEsports
    )
    6 -> WizardStepMeta(
        step = 6,
        title = "Online Accounts",
        subtitle = "Optional RomM cloud server & RetroAchievements trophies",
        accent = WizardBrandViolet,
        secondaryAccent = WizardTrophyGold,
        icon = Icons.Rounded.CloudDone
    )
    7 -> WizardStepMeta(
        step = 7,
        title = "Sound & Controls",
        subtitle = "Volume levels, vibration & controller button icons",
        accent = InfinityColors.SettingsSecondary,
        secondaryAccent = InfinityColors.ElectricCyan,
        icon = Icons.Rounded.Tune
    )
    else -> WizardStepMeta(
        step = SetupWizardUiState.TOTAL_STEPS,
        title = "Ready to Play",
        subtitle = "Review your setup and open your library",
        accent = InfinityColors.ElectricCyan,
        secondaryAccent = WizardEmeraldMint,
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
    val step = wiz.currentStep.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
    val meta = wizardStepMetaFor(step)
    var hoveredOnlineService by remember { mutableStateOf("romm") }
    val effectiveOnlineService = wiz.editingOnlineService ?: hoveredOnlineService
    val animatedAccent by animateColorAsState(
        targetValue = meta.accent,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "wizardStepAccent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = meta.secondaryAccent,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "wizardStepSecondary"
    )
    val targetBackdropAccent = if (step == 6) {
        if (effectiveOnlineService == "ra") WizardTrophyGold else WizardBrandViolet
    } else {
        meta.accent
    }
    val targetBackdropSecondary = if (step == 6) {
        if (effectiveOnlineService == "ra") WizardTrophyGoldSoft else WizardBrandVioletSoft
    } else {
        meta.secondaryAccent
    }
    val animatedBackdropAccent by animateColorAsState(
        targetValue = targetBackdropAccent,
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "wizardBackdropGlowAccent"
    )
    val animatedBackdropSecondary by animateColorAsState(
        targetValue = targetBackdropSecondary,
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
        label = "wizardBackdropGlowSecondary"
    )
    val glyphs = buttonGlyphsFor(
        generation = LocalButtonGlyphGeneration.current,
        swapConfirmBack = LocalSwapConfirmBackButtons.current
    )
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

    val isStepSkippable = step in 2..7 && (step != 3 || uiState.systemPermissions.allFilesAccess)
    val prompts = remember(
        step,
        wiz.editingPlatformId,
        wiz.editingOnlineService,
        wiz.isAdjustingSlider,
        isStepSkippable,
        glyphs
    ) {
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
                if (isStepSkippable) {
                    add(ButtonPrompt(glyphs.start, "Continue"))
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

    val glideDistancePx = with(LocalDensity.current) { 28.dp.roundToPx() }

    CompositionLocalProvider(
        LocalAccentColor provides animatedAccent,
        LocalSecondaryAccentColor provides animatedSecondary
    ) {
        Box(
            modifier = modifier
                .testTag("setup_wizard_screen")
                .fillMaxSize()
                .topHingeBridgedBackdrop(
                    accent = animatedBackdropAccent,
                    secondaryAccent = animatedBackdropSecondary,
                    hingeGlowStrength = if (step == 6) 0.30f else 0.24f
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                SetupWizardTopBar(
                    step = step,
                    meta = meta,
                    animatedAccent = animatedAccent,
                    animatedSecondary = animatedSecondary,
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
                            vertical = if (compact) 4.dp else 8.dp
                        )
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            wizardStepTransition(
                                forward = forwardTransition,
                                glidePx = glideDistancePx
                            )
                        },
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
                                glyphStart = glyphs.start,
                                onTouchInput = viewModel::onTouchInput,
                                onSelectMode = { mode -> viewModel.setScreenMode(mode) },
                                onContinue = { viewModel.advanceWizardStep() }
                            )
                            3 -> WizardPermissionsStep(
                                scope = scope,
                                uiState = uiState,
                                compactWidth = compactWidth,
                                compact = compact,
                                glyphConfirm = glyphs.confirm,
                                glyphStart = glyphs.start,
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
                                compact = compact,
                                onHoveredServiceChange = { service ->
                                    if (hoveredOnlineService != service) {
                                        hoveredOnlineService = service
                                    }
                                }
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

private fun wizardStepTransition(forward: Boolean, glidePx: Int): ContentTransform {
    val fadeSpec = tween<Float>(durationMillis = 250, easing = ConsoleMotion.GentleEase)
    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 270, easing = ConsoleMotion.EmphasizedEase)
    val enterOffset: (Int) -> Int = { if (forward) glidePx else -glidePx }
    val exitOffset: (Int) -> Int = { if (forward) -glidePx / 2 else glidePx / 2 }
    return ContentTransform(
        targetContentEnter = slideInHorizontally(animationSpec = slideSpec, initialOffsetX = enterOffset) +
            fadeIn(animationSpec = fadeSpec),
        initialContentExit = slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = exitOffset) +
            fadeOut(animationSpec = tween(170, easing = ConsoleMotion.GentleEase)),
        sizeTransform = SizeTransform(clip = false)
    )
}

/**
 * Edge-to-edge glowing 8-segment hairline progress bar directly at the top edge,
 * above a minimalist borderless Orbitron title row with bare colored icon and a 1dp hairline.
 */
@Composable
private fun SetupWizardTopBar(
    step: Int,
    meta: WizardStepMeta,
    animatedAccent: Color,
    animatedSecondary: Color,
    uiState: InfinityUiState,
    compactWidth: Boolean,
    compact: Boolean
) {
    val telemetry = uiState.telemetry
    val hPad = UiTokens.wizardContentHorizontalPadding(compactWidth) + 4.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setup_wizard_top_bar")
    ) {
        // Edge-to-edge glowing 8-segment hairline bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_wizard_segmented_light_bar"),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 1..SetupWizardUiState.TOTAL_STEPS) {
                val idxMeta = wizardStepMetaFor(idx)
                val reached = idx < step
                val current = idx == step
                val segmentBrush = when {
                    current -> Brush.horizontalGradient(listOf(animatedAccent, animatedSecondary))
                    reached -> Brush.horizontalGradient(
                        listOf(
                            idxMeta.accent.copy(alpha = 0.72f),
                            idxMeta.secondaryAccent.copy(alpha = 0.58f)
                        )
                    )
                    else -> Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.09f),
                            Color.White.copy(alpha = 0.07f)
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(if (current) 1.35f else 1f)
                        .height(if (current) 3.dp else 2.dp)
                        .drawBehind {
                            if (current) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            animatedAccent.copy(alpha = 0.42f),
                                            Color.Transparent
                                        )
                                    ),
                                    topLeft = Offset(0f, 0f),
                                    size = Size(size.width, size.height + 6.dp.toPx())
                                )
                            }
                        }
                        .background(segmentBrush)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = hPad,
                    vertical = if (compact) 7.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (step == 1) {
                    InfinityBrandMark(
                        width = if (compact) 28.dp else 34.dp,
                        height = if (compact) 15.dp else 18.dp,
                        accent = animatedAccent,
                        showAmbientHalo = true,
                        contentDescriptionText = "Infinity Launcher"
                    )
                } else {
                    Icon(
                        imageVector = meta.icon,
                        contentDescription = null,
                        tint = animatedAccent,
                        modifier = Modifier.size(if (compact) 19.dp else 22.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (step == 1) "INFINITY" else meta.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = if (step == 1) InfinityBrandWordmarkFont else InfinityDisplayFont,
                                fontSize = if (compact) 14.5.sp else 17.sp,
                                letterSpacing = if (step == 1) 1.1.sp else (-0.1).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (step > 1) {
                            Text(
                                text = "STEP $step / ${SetupWizardUiState.TOTAL_STEPS}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.8.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = animatedAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (step > 1) {
                        Text(
                            text = meta.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (compact) 11.sp else 12.sp
                            ),
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quiet borderless telemetry strip matching the redesigned main HUD
            val wizardUse24Hour = com.infinityfe.app.ui.theme.LocalUse24HourClock.current
            val wizardClockText = remember(telemetry.clockText, wizardUse24Hour) {
                com.infinityfe.app.ui.components.formatHudClockText(telemetry.clockText, wizardUse24Hour)
            }
            val wizardBatteryTint = when {
                telemetry.isCharging -> InfinityColors.Success
                telemetry.batteryPercent < 15 -> InfinityColors.Danger
                telemetry.batteryPercent < 25 -> InfinityColors.Warning
                else -> Color.White.copy(alpha = 0.88f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = if (telemetry.isWifiConnected) Color.White.copy(alpha = 0.92f) else InfinityColors.TextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    com.infinityfe.app.ui.components.HudDrainingBatteryIcon(
                        batteryPercent = telemetry.batteryPercent,
                        isCharging = telemetry.isCharging,
                        tint = wizardBatteryTint,
                        compact = true
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = wizardBatteryTint
                    )
                }
                if (wizardClockText.isNotBlank()) {
                    Text(
                        text = wizardClockText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        ),
                        color = Color.White
                    )
                }
            }
        }

        if (step > 1) {
            FramelessHairlineDivider(accent = animatedAccent, alpha = 0.11f)
        }
    }
}

internal val WizardSkipBlueBorder = Color(0xFF60A5FA)
internal val WizardMonochromeBorder = Color(0xFF6B7280)

internal fun wizardSmartContinueAccent(
    isEdited: Boolean,
    stepAccent: Color,
    enabled: Boolean = true,
    isFocused: Boolean = false
): Color = when {
    !enabled -> WizardMonochromeBorder
    isFocused -> if (isEdited) stepAccent else WizardSkipBlueBorder
    isEdited -> stepAccent
    else -> WizardSkipBlueBorder
}

internal fun wizardContinueButtonLabel(
    isSkippable: Boolean,
    isFocused: Boolean,
    confirmGlyph: String,
    lockedLabel: String = "Start to Continue"
): String = when {
    !isSkippable -> lockedLabel
    isFocused -> "Press $confirmGlyph to Continue"
    else -> "Start to Continue"
}

/**
 * Borderless glowing footer action for Smart Continue & primary Wizard actions.
 * Uses soft tinted glass fill, subtle bottom glow line, and zero chunky rounded card borders.
 */
@Composable
internal fun WizardSmartContinuePill(
    isEdited: Boolean,
    buttonGlyph: String,
    onClick: () -> Unit,
    startGlyph: String = "Start",
    isFocused: Boolean = false,
    accent: Color = LocalAccentColor.current,
    enabled: Boolean = true,
    lockedLabel: String = "Start to Continue",
    modifier: Modifier = Modifier
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    val activeAccent = when {
        !enabled -> WizardMonochromeBorder
        isEdited -> accent
        else -> WizardSkipBlueBorder
    }
    val labelText = wizardContinueButtonLabel(
        isSkippable = enabled,
        isFocused = isFocused,
        confirmGlyph = buttonGlyph,
        lockedLabel = lockedLabel
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = if (isFocused) 0.08f else 0.04f)
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, activeAccent, 0.28f).copy(alpha = 0.88f)
            else -> activeAccent.copy(alpha = 0.14f)
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "wizardContinueBg"
    )
    val glyphToShow = when {
        !enabled -> if (isFocused) buttonGlyph else ""
        isFocused -> buttonGlyph
        else -> startGlyph
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .drawBehind {
                if (enabled) {
                    val glowH = 2.dp.toPx()
                    val glowAlpha = if (isFocused) 0.95f else 0.58f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                activeAccent.copy(alpha = glowAlpha),
                                secondaryAccent.copy(alpha = glowAlpha * 0.85f)
                            )
                        ),
                        topLeft = Offset(0f, size.height - glowH),
                        size = Size(size.width, glowH)
                    )
                    if (isFocused) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    activeAccent.copy(alpha = 0.22f)
                                )
                            ),
                            topLeft = Offset(0f, size.height * 0.35f),
                            size = Size(size.width, size.height * 0.65f)
                        )
                    }
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        if (glyphToShow.isNotBlank()) {
            ButtonGlyphCap(
                key = glyphToShow,
                accent = activeAccent,
                highlighted = enabled && isFocused,
                capSize = 21.dp,
                compact = true
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = if (enabled) {
                if (isFocused) Color.White else activeAccent
            } else {
                InfinityColors.TextMuted
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = 11.5.sp,
                letterSpacing = 0.45.sp
            ),
            fontWeight = FontWeight.Bold,
            color = if (enabled) InfinityColors.TextPrimary else InfinityColors.TextMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Shared frameless glowing hero CTA button (used on Step 1 Start Setup and Step 8 Launch).
 */
@Composable
internal fun WizardFramelessHeroAction(
    focusKey: String,
    label: String,
    buttonGlyph: String,
    icon: ImageVector,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    secondaryAccent: Color,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember(focusKey) { FocusRequester() }
    LaunchedEffect(isFocused, isControllerMode) {
        if (isControllerMode && isFocused) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) {
            lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.30f).copy(alpha = 0.92f)
        } else {
            accent.copy(alpha = 0.16f)
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "wizardHeroActionBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "wizardHeroActionScale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .drawBehind {
                val glowH = if (isFocused) 2.5.dp.toPx() else 1.8.dp.toPx()
                drawRect(
                    brush = Brush.horizontalGradient(listOf(accent, secondaryAccent)),
                    topLeft = Offset(0f, size.height - glowH),
                    size = Size(size.width, glowH)
                )
                if (isFocused) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                accent.copy(alpha = 0.24f),
                                secondaryAccent.copy(alpha = 0.20f)
                            )
                        ),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused && !isFocused && isControllerMode) onFocused() }
            .focusable()
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
            .testTag(testTag)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        if (buttonGlyph.isNotBlank()) {
            ButtonGlyphCap(
                key = buttonGlyph,
                accent = accent,
                highlighted = isFocused,
                capSize = 22.dp,
                compact = true
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color.White else accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = 13.sp,
                letterSpacing = 1.0.sp
            ),
            fontWeight = FontWeight.Bold,
            color = InfinityColors.TextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Shared frameless focusable hairline row for Wizard controls (Steps 3–8):
 * Soft borderless focus fill + slim `3dp` left vertical accent bar + `1dp` bottom hairline.
 */
@Composable
internal fun WizardFramelessRow(
    focusKey: String,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    statusBarColor: Color? = null,
    isHighlighted: Boolean = false,
    minHeight: Dp = 54.dp,
    drawBottomHairline: Boolean = true,
    onFocused: () -> Unit,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.(focused: Boolean) -> Unit
) {
    val focusRequester = remember(focusKey) { FocusRequester() }
    LaunchedEffect(isFocused, isControllerMode) {
        if (isControllerMode && isFocused) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val activeFocus = isControllerMode && isFocused
    val effectiveAccent = statusBarColor ?: accent
    val bgColor by animateColorAsState(
        targetValue = when {
            activeFocus -> lerp(InfinityColors.GlassSurfaceFocusedTop, effectiveAccent, 0.18f).copy(alpha = 0.78f)
            isHighlighted -> effectiveAccent.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "wizardRowBg"
    )
    val barHeight by animateDpAsState(
        targetValue = when {
            activeFocus -> 28.dp
            statusBarColor != null || isHighlighted -> 18.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "wizardRowBarHeight"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused && !isFocused && isControllerMode) onFocused() }
            .focusable()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clip(RoundedCornerShape(6.dp))
                .background(bgColor)
                .then(
                    if (onClick != null) {
                        Modifier.clickable {
                            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                            onClick()
                        }
                    } else Modifier
                )
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .width(3.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (activeFocus || statusBarColor != null || isHighlighted) {
                            Brush.verticalGradient(
                                listOf(
                                    effectiveAccent,
                                    if (statusBarColor != null) statusBarColor.copy(alpha = 0.75f) else secondaryAccent
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 12.dp, top = 7.dp, bottom = 7.dp)
            ) {
                content(activeFocus)
            }
        }
        if (drawBottomHairline) {
            FramelessHairlineDivider(alpha = 0.08f)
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
        verticalArrangement = Arrangement.spacedBy(0.dp)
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
                        .padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                    content = content
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 1.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
                content = content
            )
        }
        FramelessHairlineDivider(alpha = 0.09f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = if (compact) 4.dp else 6.dp)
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
    val secondary = LocalSecondaryAccentColor.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var devTapCount by remember { mutableIntStateOf(0) }
    var devLastTapMs by remember { mutableLongStateOf(0L) }
    val (idx, focused) = scope.register("welcome_start", row = 0, col = 0, action = onStart)

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (compact) 12.dp else 32.dp,
                vertical = if (compact) 2.dp else 6.dp
            )
    ) {
        val tightHeight = maxHeight < 340.dp
        val ultraTightHeight = maxHeight < 290.dp
        val logoWidth = when {
            ultraTightHeight -> 132.dp
            tightHeight -> 152.dp
            compact -> 166.dp
            else -> 196.dp
        }
        val stackSpacing = when {
            ultraTightHeight -> 6.dp
            tightHeight -> 8.dp
            compact -> 10.dp
            else -> 14.dp
        }
        val featureRowVertPad = when {
            ultraTightHeight -> 4.dp
            tightHeight -> 6.dp
            compact -> 7.dp
            else -> 10.dp
        }
        val compactFeatureCols = compact || tightHeight

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(stackSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .wrapContentHeight()
        ) {
            // Centered full Infinity Launcher logo lockup (preserves 5-tap dev skip)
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
                InfinityFullLogoLockup(
                    width = logoWidth,
                    showAmbientHalo = true,
                    haloAlpha = 0.28f,
                    contentDescriptionText = "Infinity Launcher Logo"
                )
            }

            Text(
                text = "Welcome to Infinity — your new handheld home for every classic and Android game you love. Let's get your screens, folders, and controls feeling just right in a few quick steps.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (compactFeatureCols) 11.5.sp else 13.sp,
                    lineHeight = if (compactFeatureCols) 16.sp else 19.sp
                ),
                color = InfinityColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 640.dp)
            )

            // Unboxed compact hairline feature columns
            Column(modifier = Modifier.fillMaxWidth()) {
                FramelessHairlineDivider(accent = accent, alpha = 0.11f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = featureRowVertPad),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WelcomeFeatureColumn(
                        title = "DUAL-SCREEN",
                        detail = "Top game showcase synced with bottom touch companion",
                        accent = InfinityColors.ElectricCyan,
                        compact = compactFeatureCols,
                        modifier = Modifier.weight(1f)
                    )
                    FramelessVerticalHairline(
                        alpha = 0.10f,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .fillMaxHeight()
                    )
                    WelcomeFeatureColumn(
                        title = "AUTO ARTWORK",
                        detail = "Authentic box art, screenshots & clean console shelves",
                        accent = WizardBrandViolet,
                        compact = compactFeatureCols,
                        modifier = Modifier.weight(1f)
                    )
                    FramelessVerticalHairline(
                        alpha = 0.10f,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .fillMaxHeight()
                    )
                    WelcomeFeatureColumn(
                        title = "TROPHIES & CLOUD",
                        detail = "RomM personal cloud & RetroAchievements tracking",
                        accent = WizardEmeraldMint,
                        compact = compactFeatureCols,
                        modifier = Modifier.weight(1f)
                    )
                }
                FramelessHairlineDivider(alpha = 0.08f)
            }

            WizardFramelessHeroAction(
                focusKey = "wiz_start_setup",
                label = "Start Setup",
                buttonGlyph = glyphConfirm,
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                isFocused = focused,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                secondaryAccent = secondary,
                onFocused = { scope.onSelectIndex(idx) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idx)
                    onStart()
                },
                testTag = "wizard_start_setup_button"
            )
        }
    }
}

@Composable
private fun WelcomeFeatureColumn(
    title: String,
    detail: String,
    accent: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
        modifier = modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = if (compact) 10.sp else 11.sp,
                letterSpacing = 0.9.sp
            ),
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                lineHeight = if (compact) 14.sp else 16.sp
            ),
            color = InfinityColors.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WizardDisplayAndHomeStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    compactWidth: Boolean,
    compact: Boolean,
    glyphConfirm: String,
    glyphStart: String,
    onTouchInput: () -> Unit,
    onSelectMode: (ScreenMode) -> Unit,
    onContinue: () -> Unit
) {
    val accent = LocalAccentColor.current
    val secondary = LocalSecondaryAccentColor.current
    val isDualSelected = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val isStepEdited = 2 in uiState.coordinator.setupWizard.editedSteps
    val continueRowIndex = 1

    WizardStepScaffold(
        compact = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("disp_continue", row = continueRowIndex, col = 0) {
                onContinue()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDualSelected) {
                        "Top display hosts full-bleed games while the bottom touch deck stays synced below"
                    } else {
                        "Single display keeps your library and details together on one screen"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardSmartContinuePill(
                    isEdited = isStepEdited,
                    buttonGlyph = glyphConfirm,
                    startGlyph = glyphStart,
                    isFocused = focusNext,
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
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (idxDual, focusDual) = scope.register("disp_dual", row = 0, col = 0) {
                onSelectMode(ScreenMode.AUTO_DUAL)
            }
            DisplayModeHairlinePanel(
                focusKey = "wiz_disp_dual",
                title = "Dual-Screen Mode",
                description = "Top showcase screen + bottom touch companion deck",
                isDual = true,
                active = isDualSelected,
                isFocused = focusDual,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                secondaryAccent = secondary,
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

            FramelessVerticalHairline(
                alpha = 0.10f,
                modifier = Modifier
                    .padding(horizontal = if (compactWidth) 8.dp else 14.dp, vertical = 12.dp)
                    .fillMaxHeight()
            )

            val (idxSingle, focusSingle) = scope.register("disp_single", row = 0, col = 1) {
                onSelectMode(ScreenMode.FORCE_SINGLE)
            }
            DisplayModeHairlinePanel(
                focusKey = "wiz_disp_single",
                title = "Single-Screen Mode",
                description = "Game art & details side-by-side on one screen",
                isDual = false,
                active = !isDualSelected,
                isFocused = focusSingle,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                secondaryAccent = secondary,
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
    }
}

@Composable
private fun DisplayModeHairlinePanel(
    focusKey: String,
    title: String,
    description: String,
    isDual: Boolean,
    active: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    secondaryAccent: Color,
    compactWidth: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember(focusKey) { FocusRequester() }
    val hoverInteractionSource = remember(focusKey) { MutableInteractionSource() }
    val isHovered by hoverInteractionSource.collectIsHoveredAsState()
    LaunchedEffect(isFocused, isControllerMode) {
        if (isControllerMode && isFocused) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val activeFocus = isControllerMode && isFocused
    val isLit = active || activeFocus || isHovered
    val handheldScale by animateFloatAsState(
        targetValue = if (isLit) 1.00f else 0.78f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f),
        label = "handheldPanelIconScale"
    )
    val contentDimAlpha by animateFloatAsState(
        targetValue = if (isLit) 1f else 0.68f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "handheldPanelDimAlpha"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            activeFocus || isHovered -> lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.16f).copy(alpha = 0.68f)
            active -> accent.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "handheldPanelBg"
    )

    Row(
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused && !isFocused && isControllerMode) onFocused() }
            .focusable()
            .hoverable(interactionSource = hoverInteractionSource)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
            .padding(vertical = if (compact) 8.dp else 12.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(start = 2.dp, top = 8.dp, bottom = 8.dp)
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (isLit) {
                        Brush.verticalGradient(listOf(accent, secondaryAccent))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = if (compactWidth) 10.dp else 16.dp)
                .graphicsLayer { alpha = contentDimAlpha },
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (active) "● SELECTED" else "SELECT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (active) accent else if (isLit) InfinityColors.TextPrimary else InfinityColors.TextMuted
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                AynHandheldModeIllustration(
                    isDualThor = isDual,
                    isActiveOrFocused = isLit,
                    accentColor = accent,
                    showDockPreview = false,
                    autoHideDockPreview = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = handheldScale
                            scaleY = handheldScale
                        }
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 13.sp else 14.5.sp,
                        letterSpacing = 0.35.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 11.sp else 12.sp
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
private fun WizardPermissionsStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    compactWidth: Boolean,
    compact: Boolean,
    glyphConfirm: String,
    glyphStart: String,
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
    val continueRowIndex = 3

    WizardStepScaffold(
        compact = compact,
        scrollable = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("perm_continue", row = continueRowIndex, col = 0) {
                onContinue()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (allFilesGranted) {
                        "Core folder access ready · ${perms.grantedCount}/${perms.totalCount} allowed${if (isHomeActive) " · Default Home active" else ""}"
                    } else {
                        "Allow Full Folder Access above before continuing to Game Folders"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (allFilesGranted) InfinityColors.Success else WizardCoralRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardSmartContinuePill(
                    isEdited = isStepEdited,
                    buttonGlyph = glyphConfirm,
                    startGlyph = glyphStart,
                    isFocused = focusNext,
                    accent = accent,
                    enabled = allFilesGranted,
                    lockedLabel = "Start to Continue",
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(idxNext)
                        onContinue()
                    },
                    modifier = Modifier.testTag("wizard_step3_continue_button")
                )
            }
        }
    ) {
        // Flush status headline row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (allFilesGranted) InfinityColors.Success else WizardCoralRed)
            )
            Text(
                text = if (allFilesGranted) "CORE ACCESS READY" else "REQUIRED ACCESS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp
                ),
                fontWeight = FontWeight.Bold,
                color = if (allFilesGranted) InfinityColors.Success else WizardCoralRed
            )
            Text(
                text = if (allFilesGranted) {
                    "· Folders ready at /storage/emulated/0/Infinity Launcher"
                } else {
                    "· Needed so Infinity Launcher can read and create your game folders"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        FramelessHairlineDivider(alpha = 0.08f)

        // Row 0: Full Folder Access (Required)
        val (idxReq, focusReq) = scope.register("perm_all_files", row = 0, col = 0) {
            callbacks.onRequestAllFilesAccess()
        }
        PermissionHairlineRow(
            focusKey = "wiz_perm_all_files",
            title = "Full Folder Access",
            detailLine = "Reads your games, saves, and box art and creates your Infinity Launcher folders.",
            icon = Icons.Rounded.LockOpen,
            statusLabel = if (allFilesGranted) "ALLOWED" else "REQUIRED",
            statusColor = if (allFilesGranted) InfinityColors.Success else WizardCoralRed,
            isHighlighted = !allFilesGranted,
            isFocused = focusReq,
            isControllerMode = scope.isControllerMode,
            compact = compact,
            onFocused = { scope.onSelectIndex(idxReq) },
            onClick = {
                onTouchInput()
                scope.onSelectIndex(idxReq)
                callbacks.onRequestAllFilesAccess()
            }
        )

        // Row 1: Default Home App (Highlighted Recommended Row)
        val (idxHome, focusHome) = scope.register("perm_home_role", row = 1, col = 0) {
            onRequestHomeRole()
        }
        val homeStatusColor = if (isHomeActive) InfinityColors.Success else InfinityColors.ElectricCyan
        PermissionHairlineRow(
            focusKey = "wiz_perm_home_role",
            title = "Default Home App",
            detailLine = "Keeps Home returning straight to Infinity Launcher so Dual-Screen & quick-resume stay seamless.",
            icon = if (isHomeActive) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
            statusLabel = if (isHomeActive) "ACTIVE" else "★ RECOMMENDED",
            statusColor = homeStatusColor,
            isHighlighted = true,
            glowStatusLabel = !isHomeActive,
            isFocused = focusHome,
            isControllerMode = scope.isControllerMode,
            compact = compact,
            onFocused = { scope.onSelectIndex(idxHome) },
            onClick = {
                onTouchInput()
                scope.onSelectIndex(idxHome)
                onRequestHomeRole()
            },
            modifier = Modifier.testTag("wizard_default_home_card")
        )

        Text(
            text = "OPTIONAL SYSTEM HELPERS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InfinityMonoFont,
                fontSize = 10.sp,
                letterSpacing = 0.9.sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = InfinityColors.TextMuted,
            modifier = Modifier.padding(start = 6.dp, top = if (compact) 4.dp else 8.dp, bottom = 2.dp)
        )

        // Row 2: Three Optional Helpers arranged across hairline-divided columns
        Row(
            modifier = if (compact) {
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            },
            verticalAlignment = Alignment.Top
        ) {
            val (idxUsage, focusUsage) = scope.register("perm_usage", row = 2, col = 0) {
                callbacks.onRequestUsageStatsPermission()
            }
            OptionalPermissionHairlineColumn(
                focusKey = "wiz_perm_usage",
                title = "Playtime Tracking",
                detailLine = "Tracks playtime accurately and detects running emulators.",
                icon = Icons.Rounded.QueryStats,
                granted = perms.usageStatsAccess,
                isFocused = focusUsage,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxUsage) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxUsage)
                    callbacks.onRequestUsageStatsPermission()
                },
                modifier = Modifier.weight(1f)
            )

            FramelessVerticalHairline(
                alpha = 0.08f,
                modifier = Modifier
                    .padding(horizontal = if (compactWidth) 4.dp else 8.dp, vertical = 6.dp)
                    .fillMaxHeight()
            )

            val (idxNotif, focusNotif) = scope.register("perm_notif", row = 2, col = 1) {
                callbacks.onRequestNotificationPermission()
            }
            OptionalPermissionHairlineColumn(
                focusKey = "wiz_perm_notif",
                title = "Notifications",
                detailLine = "Shows live progress bars while downloading games and art.",
                icon = Icons.Rounded.Notifications,
                granted = perms.notifications,
                isFocused = focusNotif,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxNotif) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxNotif)
                    callbacks.onRequestNotificationPermission()
                },
                modifier = Modifier.weight(1f)
            )

            FramelessVerticalHairline(
                alpha = 0.08f,
                modifier = Modifier
                    .padding(horizontal = if (compactWidth) 4.dp else 8.dp, vertical = 6.dp)
                    .fillMaxHeight()
            )

            val (idxBatt, focusBatt) = scope.register("perm_battery", row = 2, col = 2) {
                callbacks.onRequestUnrestrictedBattery()
            }
            OptionalPermissionHairlineColumn(
                focusKey = "wiz_perm_battery",
                title = "Background Power",
                detailLine = "Prevents battery-saver pauses during large ROM downloads.",
                icon = Icons.Rounded.BatteryChargingFull,
                granted = perms.unrestrictedBattery,
                isFocused = focusBatt,
                isControllerMode = scope.isControllerMode,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxBatt) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxBatt)
                    callbacks.onRequestUnrestrictedBattery()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PermissionHairlineRow(
    focusKey: String,
    title: String,
    detailLine: String,
    icon: ImageVector,
    statusLabel: String,
    statusColor: Color,
    isHighlighted: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    glowStatusLabel: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardFramelessRow(
        focusKey = focusKey,
        isFocused = isFocused,
        isControllerMode = isControllerMode,
        accent = statusColor,
        statusBarColor = statusColor,
        isHighlighted = isHighlighted,
        minHeight = if (compact) 52.dp else 60.dp,
        onFocused = onFocused,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (statusLabel == "ALLOWED" || statusLabel == "ACTIVE") {
                    Icons.Rounded.CheckCircle
                } else {
                    icon
                },
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(if (compact) 19.dp else 21.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 12.sp else 13.sp,
                        letterSpacing = 0.35.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (compact) 11.sp else 12.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp,
                    shadow = if (glowStatusLabel) {
                        androidx.compose.ui.graphics.Shadow(
                            color = statusColor.copy(alpha = 0.72f),
                            offset = Offset.Zero,
                            blurRadius = 10f
                        )
                    } else null
                ),
                fontWeight = FontWeight.Bold,
                color = statusColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun OptionalPermissionHairlineColumn(
    focusKey: String,
    title: String,
    detailLine: String,
    icon: ImageVector,
    granted: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = if (granted) InfinityColors.Success else InfinityColors.Warning
    WizardFramelessRow(
        focusKey = focusKey,
        isFocused = isFocused,
        isControllerMode = isControllerMode,
        accent = statusColor,
        statusBarColor = statusColor,
        isHighlighted = granted,
        minHeight = if (compact) 64.dp else 78.dp,
        drawBottomHairline = false,
        onFocused = onFocused,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = if (granted) "ALLOWED" else "OPTIONAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = if (compact) 11.sp else 12.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detailLine,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 13.5.sp else 15.sp
                ),
                color = InfinityColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
