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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityStylizedWordmark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.NeonGradientActionPill
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

internal data class WizardFocusEntry(
    val key: String,
    val row: Int,
    val col: Int,
    val action: () -> Unit
)

internal class WizardFocusScope(
    private val entries: MutableList<WizardFocusEntry>,
    val focusedIndex: Int,
    val isControllerMode: Boolean,
    val onSelectIndex: (Int) -> Unit
) {
    fun register(key: String, row: Int, col: Int, action: () -> Unit): Pair<Int, Boolean> {
        val entry = WizardFocusEntry(key = key, row = row, col = col, action = action)
        val existingIdx = entries.indexOfFirst { it.key == key }
        val index = if (existingIdx >= 0) {
            entries[existingIdx] = entry
            existingIdx
        } else {
            entries += entry
            entries.lastIndex
        }
        return index to (index == focusedIndex)
    }
}

private class WizardActionsHolder(
    var actions: List<() -> Unit> = emptyList()
)

internal data class WizardStepMeta(
    val step: Int,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector
)

internal fun wizardStepMetaFor(
    step: Int,
    accent: Color = InfinityColors.DefaultAccent
): WizardStepMeta = when (step.coerceIn(1, 7)) {
    1 -> WizardStepMeta(1, "Welcome", "Easy Console Setup", accent, Icons.Rounded.AllInclusive)
    2 -> WizardStepMeta(2, "Screens & Home", "How your screens and home bar work", accent, Icons.Rounded.DisplaySettings)
    3 -> WizardStepMeta(3, "Permissions", "Needed folder access & helpful extras", accent, Icons.Rounded.Security)
    4 -> WizardStepMeta(4, "Game Folders", "Where your games and artwork live", accent, Icons.Rounded.FolderCopy)
    5 -> WizardStepMeta(5, "Game Players", "Found consoles & installed game players", accent, Icons.Rounded.SportsEsports)
    6 -> WizardStepMeta(6, "Online Accounts", "Optional RomM & RetroAchievements", accent, Icons.Rounded.CloudDone)
    else -> WizardStepMeta(7, "Ready to Play", "Check your choices & open your library", accent, Icons.Rounded.RocketLaunch)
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
    val step = wiz.currentStep.coerceIn(1, 7)
    val meta = wizardStepMetaFor(step, accent)
    val glyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
    val canSkipStep = (step in setOf(2, 4, 5, 6) || (step == 3 && uiState.systemPermissions.allFilesAccess)) &&
        wiz.editingPlatformId == null &&
        wiz.editingOnlineService == null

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

    BackHandler(enabled = uiState.coordinator.activeTextEditId == null) {
        viewModel.stepBackWizard()
    }

    val latestActionsHolder = remember { WizardActionsHolder() }
    var lastHandledActivateNonce by remember { mutableIntStateOf(wiz.activateNonce) }

    LaunchedEffect(wiz.activateNonce) {
        if (wiz.activateNonce > lastHandledActivateNonce) {
            lastHandledActivateNonce = wiz.activateNonce
            latestActionsHolder.actions.getOrNull(wiz.focusedIndex)?.invoke()
        }
    }

    var previousStep by remember { mutableIntStateOf(step) }
    val forwardTransition = step >= previousStep
    LaunchedEffect(step) {
        previousStep = step
    }

    val prompts = remember(step, canSkipStep, wiz.editingPlatformId, wiz.editingOnlineService, glyphs) {
        buildList {
            if (wiz.editingPlatformId != null || wiz.editingOnlineService != null) {
                add(ButtonPrompt("D-Pad", "Navigate"))
                add(ButtonPrompt(glyphs.back, "Close"))
                add(ButtonPrompt(glyphs.confirm, "Select", highlighted = true))
            } else {
                add(ButtonPrompt("D-Pad", "Navigate"))
                if (canSkipStep) {
                    add(ButtonPrompt(glyphs.start, "Skip"))
                }
                if (step > 1) {
                    add(ButtonPrompt(glyphs.back, "Back"))
                }
                add(
                    ButtonPrompt(
                        glyphs.confirm,
                        if (step == 1) "Start" else if (step == 7) "Launch" else "Select",
                        highlighted = true
                    )
                )
            }
        }
    }

    Box(
        modifier = modifier
            .testTag("setup_wizard_screen")
            .fillMaxSize()
            .neonAmbientBackdrop(accent = accent)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SetupWizardTopBar(
                step = step,
                meta = meta,
                uiState = uiState,
                compactWidth = compactWidth,
                compact = compact,
                canSkip = canSkipStep,
                onSkip = {
                    viewModel.onTouchInput()
                    viewModel.advanceWizardStep(skipOptional = true)
                }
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
                            onStart = { viewModel.advanceWizardStep() }
                        )
                        2 -> WizardDisplayAndHomeStep(
                            scope = scope,
                            uiState = uiState,
                            compactWidth = compactWidth,
                            compact = compact,
                            glyphConfirm = glyphs.confirm,
                            onTouchInput = viewModel::onTouchInput,
                            onSelectMode = { mode -> viewModel.setScreenMode(mode) },
                            onToggleAutoHideDock = { enabled -> viewModel.setAutoHideBottomDock(enabled) },
                            onRequestHomeRole = callbacks.onRequestDefaultHomeRole,
                            onContinue = { viewModel.advanceWizardStep() }
                        )
                        3 -> WizardPermissionsStep(
                            scope = scope,
                            uiState = uiState,
                            compactWidth = compactWidth,
                            compact = compact,
                            glyphConfirm = glyphs.confirm,
                            onTouchInput = viewModel::onTouchInput,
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
                            viewModel.setWizardLayout(snapshotEntries.size, gridMap)
                        }
                    }
                }
            }

            ButtonPromptBar(prompts = prompts)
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
    compact: Boolean,
    canSkip: Boolean,
    onSkip: () -> Unit
) {
    val telemetry = uiState.telemetry
    val secondaryAccent = InfinityColors.HolographicViolet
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
                                text = "STEP $step / 7",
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
                // Segmented 7-step holographic progress indicator
                if (step > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 1..7) {
                            val reached = idx <= step
                            val current = idx == step
                            val w = if (current) (if (compact) 18.dp else 24.dp) else (if (compact) 7.dp else 9.dp)
                            val segmentBrush = when {
                                current -> Brush.horizontalGradient(listOf(meta.accent, secondaryAccent))
                                reached -> Brush.horizontalGradient(
                                    listOf(meta.accent.copy(alpha = 0.55f), meta.accent.copy(alpha = 0.42f))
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

                if (canSkip) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.GlassSurfaceTop,
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(meta.accent.copy(alpha = 0.55f), secondaryAccent.copy(alpha = 0.35f))
                            )
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .focusProperties { canFocus = false }
                            .clickable(onClick = onSkip)
                            .testTag("wizard_skip_chip")
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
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

@Composable
internal fun WizardStepScaffold(
    compact: Boolean,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(UiTokens.wizardFooterGap(compact))
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact)),
            content = content
        )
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
    onStart: () -> Unit
) {
    val accent = LocalAccentColor.current
    val (idx, focused) = scope.register("welcome_start", row = 0, col = 0, action = onStart)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(4.dp)
    ) {
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            cornerRadius = 16.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = if (compact) 18.dp else 34.dp,
                vertical = if (compact) 18.dp else 26.dp
            ),
            modifier = Modifier
                .fillMaxWidth(if (compact) 0.94f else 0.72f)
                .wrapContentHeight()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = InfinityColors.OledBlack,
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(
                            horizontal = if (compact) 18.dp else 24.dp,
                            vertical = if (compact) 12.dp else 16.dp
                        )
                    ) {
                        InfinityBrandMark(
                            width = if (compact) 76.dp else 96.dp,
                            height = if (compact) 42.dp else 54.dp,
                            accent = accent,
                            showAmbientHalo = true,
                            contentDescriptionText = "Infinity Dual-Screen Emblem"
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Welcome to Infinity",
                        style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "A dual-screen console home for your game collection, achievements, and online library. Let's set up your device in 7 easy steps.",
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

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
    onToggleAutoHideDock: (Boolean) -> Unit,
    onRequestHomeRole: () -> Unit,
    onContinue: () -> Unit
) {
    val accent = LocalAccentColor.current
    val isDualSelected = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val isHomeActive = uiState.isDefaultHomeLauncher
    val autoHideDock = uiState.settings.autoHideBottomDock
    val modeCardMinHeight = UiTokens.wizardDisplayModeMinHeight(compact)
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val continueRowIndex = if (compactWidth) 3 else 2

    WizardStepScaffold(
        compact = compact,
        footer = {
            val (idxNext, focusNext) = scope.register("disp_continue", row = continueRowIndex, col = 0) {
                onContinue()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleFocusItem(
                    focusKey = "wiz_disp_next",
                    isSelected = focusNext,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(idxNext) }
                ) {
                    NeonGradientActionPill(
                        label = "Continue to Permissions",
                        buttonGlyph = glyphConfirm,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        accent = accent,
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxNext)
                            onContinue()
                        }
                    )
                }
            }
        }
    ) {
        // Row 0: Dual-Screen Mode & Single-Screen Mode cards side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
            verticalAlignment = Alignment.Top
        ) {
            val (idxDual, focusDual) = scope.register("disp_dual", row = 0, col = 0) {
                onSelectMode(ScreenMode.AUTO_DUAL)
            }
            DisplayModeOptionCard(
                focusKey = "wiz_disp_dual",
                title = "Dual-Screen Mode",
                description = "Top 6.0\" game showcase + Bottom 3.92\" touch guide",
                isDual = true,
                active = isDualSelected,
                isFocused = focusDual,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                compactWidth = compactWidth,
                compact = compact,
                minHeight = modeCardMinHeight,
                onFocused = { scope.onSelectIndex(idxDual) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxDual)
                    onSelectMode(ScreenMode.AUTO_DUAL)
                },
                modifier = Modifier.weight(1f)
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
                compactWidth = compactWidth,
                compact = compact,
                minHeight = modeCardMinHeight,
                onFocused = { scope.onSelectIndex(idxSingle) },
                onClick = {
                    onTouchInput()
                    scope.onSelectIndex(idxSingle)
                    onSelectMode(ScreenMode.FORCE_SINGLE)
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Row 1 (or Rows 1 & 2 stacked full-width on 3.92"): Auto-Hide Bottom Bar + Default Home App
        if (compactWidth) {
            val (idxDock, focusDock) = scope.register("disp_autohide_dock", row = 1, col = 0) {
                onToggleAutoHideDock(!autoHideDock)
            }
            WizardCompactToggleCard(
                focusKey = "wiz_autohide_dock",
                title = "Auto-Hide Bottom Bar In-Game",
                subtitle = "Fades away the bottom shortcut bar while you play",
                icon = Icons.Rounded.Layers,
                checked = autoHideDock,
                isFocused = focusDock,
                isControllerMode = scope.isControllerMode,
                accent = accent,
                compact = compact,
                onFocused = { scope.onSelectIndex(idxDock) },
                onToggle = {
                    onTouchInput()
                    scope.onSelectIndex(idxDock)
                    onToggleAutoHideDock(!autoHideDock)
                }
            )

            val (idxHome, focusHome) = scope.register("disp_home_role", row = 2, col = 0) {
                onRequestHomeRole()
            }
            DefaultHomeLauncherOptionCard(
                focusKey = "wiz_home_role",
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
                }
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                verticalAlignment = Alignment.Top
            ) {
                val (idxDock, focusDock) = scope.register("disp_autohide_dock", row = 1, col = 0) {
                    onToggleAutoHideDock(!autoHideDock)
                }
                WizardCompactToggleCard(
                    focusKey = "wiz_autohide_dock",
                    title = "Auto-Hide Bottom Bar In-Game",
                    subtitle = "Fades away the bottom shortcut bar while you play",
                    icon = Icons.Rounded.Layers,
                    checked = autoHideDock,
                    isFocused = focusDock,
                    isControllerMode = scope.isControllerMode,
                    accent = accent,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxDock) },
                    onToggle = {
                        onTouchInput()
                        scope.onSelectIndex(idxDock)
                        onToggleAutoHideDock(!autoHideDock)
                    },
                    modifier = Modifier.weight(1f)
                )

                val (idxHome, focusHome) = scope.register("disp_home_role", row = 1, col = 1) {
                    onRequestHomeRole()
                }
                DefaultHomeLauncherOptionCard(
                    focusKey = "wiz_home_role",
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
                    modifier = Modifier.weight(1f)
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
    compactWidth: Boolean,
    compact: Boolean,
    minHeight: Dp,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        focusedScale = 1.03f,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .defaultMinSize(minHeight = minHeight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = if (compact) 8.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DualDisplaySchematicGraphic(isDual = isDual, active = active, compact = compact)
                InfinityPillBadge(
                    text = if (active) "ACTIVE" else "SELECT",
                    accent = if (active) InfinityColors.Success else InfinityColors.TextMuted,
                    filled = active,
                    compact = true
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = if (compact) 14.sp else 15.sp
                    ),
                    color = InfinityColors.TextSecondary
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
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = if (isHomeActive) InfinityColors.Success else accent,
        focusedScale = 1.02f,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .defaultMinSize(minHeight = UiTokens.wizardOptionMinHeight(compact))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = UiTokens.wizardCardVerticalPadding(compact)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = Icons.Rounded.Home,
                accent = if (isHomeActive) InfinityColors.Success else accent,
                isFocused = isFocused,
                size = if (compact) 28.dp else 32.dp,
                iconSize = 15.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Default Home App",
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = if (compact) 15.sp else 16.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = "Pressing Home brings you back to Infinity-FE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    color = InfinityColors.TextSecondary
                )
            }
            InfinityPillBadge(
                text = if (isHomeActive) "ACTIVE" else "NOT SET",
                accent = if (isHomeActive) InfinityColors.Success else InfinityColors.Warning,
                filled = isHomeActive,
                compact = true
            )
        }
    }
}

@Composable
private fun DualDisplaySchematicGraphic(
    isDual: Boolean,
    active: Boolean,
    compact: Boolean
) {
    val accent = LocalAccentColor.current
    val strokeColor = if (active) accent else InfinityColors.TextMuted
    val fillTop = if (active) accent.copy(alpha = 0.22f) else InfinityColors.ObsidianElevated
    Canvas(modifier = Modifier.size(width = if (compact) 48.dp else 56.dp, height = if (compact) 36.dp else 42.dp)) {
        val w = size.width
        val h = size.height
        if (isDual) {
            val topH = h * 0.48f
            drawRoundRect(
                color = fillTop,
                topLeft = Offset(0f, 0f),
                size = Size(w, topH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(0f, 0f),
                size = Size(w, topH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.6.dp.toPx())
            )
            val botW = w * 0.65f
            val botLeft = (w - botW) / 2f
            val botTop = topH + h * 0.12f
            val botH = h - botTop
            drawRoundRect(
                color = fillTop,
                topLeft = Offset(botLeft, botTop),
                size = Size(botW, botH),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(botLeft, botTop),
                size = Size(botW, botH),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 1.6.dp.toPx())
            )
        } else {
            val padY = h * 0.14f
            drawRoundRect(
                color = fillTop,
                topLeft = Offset(0f, padY),
                size = Size(w, h - padY * 2f),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(0f, padY),
                size = Size(w, h - padY * 2f),
                cornerRadius = CornerRadius(7f, 7f),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawLine(
                color = strokeColor.copy(alpha = 0.6f),
                start = Offset(w * 0.38f, padY + 3f),
                end = Offset(w * 0.38f, h - padY - 3f),
                strokeWidth = 1.2.dp.toPx()
            )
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
    callbacks: ActivityCallbacks,
    onContinue: () -> Unit
) {
    val accent = LocalAccentColor.current
    val perms = uiState.systemPermissions
    val allFilesGranted = perms.allFilesAccess
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val continueRowIndex = if (compactWidth) 5 else 3

    WizardStepScaffold(
        compact = compact,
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
                        "Needed permissions ready (${perms.grantedCount}/${perms.totalCount} allowed)"
                    } else {
                        "Full Folder Access is needed before continuing"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                    color = if (allFilesGranted) InfinityColors.Success else InfinityColors.TextMuted,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                ConsoleFocusItem(
                    focusKey = "wiz_perm_next",
                    isSelected = focusNext,
                    isControllerMode = scope.isControllerMode,
                    accent = if (allFilesGranted) accent else InfinityColors.Warning,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(idxNext) }
                ) {
                    NeonGradientActionPill(
                        label = if (allFilesGranted) "Continue to Folders" else "Allow Folder Access First",
                        buttonGlyph = glyphConfirm,
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        accent = if (allFilesGranted) accent else InfinityColors.Warning,
                        enabled = allFilesGranted,
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxNext)
                            onContinue()
                        }
                    )
                }
            }
        }
    ) {
        // Group 1: Required (1)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfinityPillBadge(
                    text = "NEEDED (1)",
                    accent = if (allFilesGranted) InfinityColors.Success else InfinityColors.Warning,
                    filled = true,
                    compact = true
                )
                Text(
                    text = if (allFilesGranted) {
                        "Infinity FE folders created at /storage/emulated/0/Infinity FE"
                    } else {
                        "Allow Full Folder Access so Infinity FE can create your game folders"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.5.sp),
                    color = if (allFilesGranted) InfinityColors.Success else InfinityColors.Warning,
                    modifier = Modifier.weight(1f)
                )
            }

            val (idxReq, focusReq) = scope.register("perm_all_files", row = 0, col = 0) {
                callbacks.onRequestAllFilesAccess()
            }
            PermissionDetailCard(
                focusKey = "wiz_perm_all_files",
                title = "Full Folder Access",
                whyLine = "Why: Lets the app find your games, save files, and cover art anywhere on storage.",
                whenEnabledLine = "When allowed: Creates your Games, Art, Saves, System, and Backup folders.",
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
                }
            )
        }

        // Group 2: Optional Helpful Extras (4) — 2x2 on 6.0" wide, stacked full-width on 3.92" compact
        Column(verticalArrangement = Arrangement.spacedBy(UiTokens.wizardSectionSpacing(compact))) {
            InfinityPillBadge(
                text = "OPTIONAL EXTRAS (4)",
                accent = accent,
                compact = true
            )
            if (compactWidth) {
                val (idxOverlay, focusOverlay) = scope.register("perm_overlay", row = 1, col = 0) {
                    callbacks.onRequestOverlayPermission()
                }
                PermissionDetailCard(
                    focusKey = "wiz_perm_overlay",
                    title = "Show Over Other Apps",
                    whyLine = "Why: Lets quick controls appear neatly over running games.",
                    whenEnabledLine = "When allowed: Unlocks quick in-game shortcuts & alerts.",
                    icon = Icons.Rounded.TouchApp,
                    granted = perms.displayOverOtherApps,
                    isFocused = focusOverlay,
                    isControllerMode = scope.isControllerMode,
                    required = false,
                    compactWidth = true,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxOverlay) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(idxOverlay)
                        callbacks.onRequestOverlayPermission()
                    }
                )

                val (idxUsage, focusUsage) = scope.register("perm_usage", row = 2, col = 0) {
                    callbacks.onRequestUsageStatsPermission()
                }
                PermissionDetailCard(
                    focusKey = "wiz_perm_usage",
                    title = "Playtime Tracking Access",
                    whyLine = "Why: Sees which game player is open on your screen.",
                    whenEnabledLine = "When allowed: Tracks playtime accurately & shares screens cleanly.",
                    icon = Icons.Rounded.QueryStats,
                    granted = perms.usageStatsAccess,
                    isFocused = focusUsage,
                    isControllerMode = scope.isControllerMode,
                    required = false,
                    compactWidth = true,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxUsage) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(idxUsage)
                        callbacks.onRequestUsageStatsPermission()
                    }
                )

                val (idxNotif, focusNotif) = scope.register("perm_notif", row = 3, col = 0) {
                    callbacks.onRequestNotificationPermission()
                }
                PermissionDetailCard(
                    focusKey = "wiz_perm_notif",
                    title = "Notifications",
                    whyLine = "Why: Shows progress bars while downloading games & artwork.",
                    whenEnabledLine = "When allowed: Live game download & artwork alerts.",
                    icon = Icons.Rounded.Notifications,
                    granted = perms.notifications,
                    isFocused = focusNotif,
                    isControllerMode = scope.isControllerMode,
                    required = false,
                    compactWidth = true,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxNotif) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(idxNotif)
                        callbacks.onRequestNotificationPermission()
                    }
                )

                val (idxBatt, focusBatt) = scope.register("perm_battery", row = 4, col = 0) {
                    callbacks.onRequestUnrestrictedBattery()
                }
                PermissionDetailCard(
                    focusKey = "wiz_perm_battery",
                    title = "Keep Downloads Running",
                    whyLine = "Why: Stops battery-saving pauses during background work.",
                    whenEnabledLine = "When allowed: Smooth large game downloads & art searches.",
                    icon = Icons.Rounded.BatteryChargingFull,
                    granted = perms.unrestrictedBattery,
                    isFocused = focusBatt,
                    isControllerMode = scope.isControllerMode,
                    required = false,
                    compactWidth = true,
                    compact = compact,
                    onFocused = { scope.onSelectIndex(idxBatt) },
                    onClick = {
                        onTouchInput()
                        scope.onSelectIndex(idxBatt)
                        callbacks.onRequestUnrestrictedBattery()
                    }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                    verticalAlignment = Alignment.Top
                ) {
                    val (idxOverlay, focusOverlay) = scope.register("perm_overlay", row = 1, col = 0) {
                        callbacks.onRequestOverlayPermission()
                    }
                    PermissionDetailCard(
                        focusKey = "wiz_perm_overlay",
                        title = "Show Over Other Apps",
                        whyLine = "Why: Lets quick controls appear neatly over running games.",
                        whenEnabledLine = "When allowed: Unlocks quick in-game shortcuts & alerts.",
                        icon = Icons.Rounded.TouchApp,
                        granted = perms.displayOverOtherApps,
                        isFocused = focusOverlay,
                        isControllerMode = scope.isControllerMode,
                        required = false,
                        compactWidth = false,
                        compact = compact,
                        onFocused = { scope.onSelectIndex(idxOverlay) },
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxOverlay)
                            callbacks.onRequestOverlayPermission()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    val (idxUsage, focusUsage) = scope.register("perm_usage", row = 1, col = 1) {
                        callbacks.onRequestUsageStatsPermission()
                    }
                    PermissionDetailCard(
                        focusKey = "wiz_perm_usage",
                        title = "Playtime Tracking Access",
                        whyLine = "Why: Sees which game player is open on your screen.",
                        whenEnabledLine = "When allowed: Tracks playtime accurately & shares screens cleanly.",
                        icon = Icons.Rounded.QueryStats,
                        granted = perms.usageStatsAccess,
                        isFocused = focusUsage,
                        isControllerMode = scope.isControllerMode,
                        required = false,
                        compactWidth = false,
                        compact = compact,
                        onFocused = { scope.onSelectIndex(idxUsage) },
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxUsage)
                            callbacks.onRequestUsageStatsPermission()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                    verticalAlignment = Alignment.Top
                ) {
                    val (idxNotif, focusNotif) = scope.register("perm_notif", row = 2, col = 0) {
                        callbacks.onRequestNotificationPermission()
                    }
                    PermissionDetailCard(
                        focusKey = "wiz_perm_notif",
                        title = "Notifications",
                        whyLine = "Why: Shows progress bars while downloading games & artwork.",
                        whenEnabledLine = "When allowed: Live game download & artwork alerts.",
                        icon = Icons.Rounded.Notifications,
                        granted = perms.notifications,
                        isFocused = focusNotif,
                        isControllerMode = scope.isControllerMode,
                        required = false,
                        compactWidth = false,
                        compact = compact,
                        onFocused = { scope.onSelectIndex(idxNotif) },
                        onClick = {
                            onTouchInput()
                            scope.onSelectIndex(idxNotif)
                            callbacks.onRequestNotificationPermission()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    val (idxBatt, focusBatt) = scope.register("perm_battery", row = 2, col = 1) {
                        callbacks.onRequestUnrestrictedBattery()
                    }
                    PermissionDetailCard(
                        focusKey = "wiz_perm_battery",
                        title = "Keep Downloads Running",
                        whyLine = "Why: Stops battery-saving pauses during background work.",
                        whenEnabledLine = "When allowed: Smooth large game downloads & art searches.",
                        icon = Icons.Rounded.BatteryChargingFull,
                        granted = perms.unrestrictedBattery,
                        isFocused = focusBatt,
                        isControllerMode = scope.isControllerMode,
                        required = false,
                        compactWidth = false,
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
    }
}

@Composable
private fun PermissionDetailCard(
    focusKey: String,
    title: String,
    whyLine: String,
    whenEnabledLine: String,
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
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .defaultMinSize(minHeight = UiTokens.wizardPermissionMinHeight(required, compact))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = UiTokens.wizardCardVerticalPadding(compact)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = if (granted) Icons.Rounded.CheckCircle else icon,
                accent = accent,
                isFocused = isFocused,
                size = if (compact) 28.dp else 32.dp,
                iconSize = 15.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            lineHeight = if (compact) 15.sp else 16.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    InfinityPillBadge(
                        text = if (granted) "ALLOWED" else "NOT ALLOWED",
                        accent = if (granted) InfinityColors.Success else if (required) InfinityColors.Warning else InfinityColors.TextMuted,
                        filled = granted,
                        compact = true
                    )
                }
                Text(
                    text = whyLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.sp else 10.5.sp,
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    color = InfinityColors.TextSecondary
                )
                Text(
                    text = whenEnabledLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.sp else 10.5.sp,
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    color = if (granted) InfinityColors.Success.copy(alpha = 0.92f) else InfinityColors.TextMuted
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
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .defaultMinSize(minHeight = UiTokens.wizardToggleMinHeight(compact))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .focusProperties { canFocus = false }
                .clickable(onClick = onToggle)
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compact),
                    vertical = UiTokens.wizardCardVerticalPadding(compact)
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = icon,
                accent = if (checked) accent else InfinityColors.TextMuted,
                isFocused = isFocused,
                size = if (compact) 28.dp else 32.dp,
                iconSize = 15.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 2.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = if (compact) 15.sp else 16.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = if (compact) 13.5.sp else 14.5.sp
                    ),
                    color = InfinityColors.TextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accent,
                    uncheckedThumbColor = InfinityColors.TextSecondary,
                    uncheckedTrackColor = InfinityColors.ObsidianElevated
                )
            )
        }
    }
}
