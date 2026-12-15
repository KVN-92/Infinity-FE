package com.infinityfe.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import kotlin.math.roundToInt

enum class QuickControlItemId {
    BRIGHTNESS,
    BRIGHTNESS_TOP,
    BRIGHTNESS_BOTTOM,
    VOLUME,
    VOLUME_TOP,
    VOLUME_BOTTOM,
    MENU_MUSIC,
    NIGHT_DIM,
    SHELF_VIEW,
    WIFI,
    BLUETOOTH,
    DIM_SCREENS;

    companion object {
        val ALL_ITEMS: List<QuickControlItemId> = listOf(
            BRIGHTNESS,
            VOLUME,
            MENU_MUSIC,
            NIGHT_DIM,
            SHELF_VIEW,
            WIFI,
            BLUETOOTH,
            DIM_SCREENS
        )
        val CHILD_SAFE_ITEMS: List<QuickControlItemId> = listOf(
            BRIGHTNESS,
            VOLUME,
            DIM_SCREENS
        )

        fun visibleItems(
            isChildModeActive: Boolean,
            isDualScreenActive: Boolean = false,
            brightnessExpanded: Boolean = false,
            volumeExpanded: Boolean = false
        ): List<QuickControlItemId> {
            val base = if (isChildModeActive) CHILD_SAFE_ITEMS else ALL_ITEMS
            if (!isDualScreenActive) return base
            return buildList {
                base.forEach { item ->
                    add(item)
                    if (item == BRIGHTNESS && brightnessExpanded) {
                        add(BRIGHTNESS_TOP)
                        add(BRIGHTNESS_BOTTOM)
                    } else if (item == VOLUME && volumeExpanded) {
                        add(VOLUME_TOP)
                        add(VOLUME_BOTTOM)
                    }
                }
            }
        }
    }
}

/**
 * Invisible 24dp right-edge horizontal drag zone that glides open the Right Quick Controls Drawer
 * on touch, mirroring [LeftEdgeDrawerSwipeZone] on the opposite edge.
 */
@Composable
fun RightEdgeQuickControlsSwipeZone(
    enabled: Boolean,
    onOpenQuickControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var triggered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(24.dp)
            .systemGestureExclusion()
            .testTag("right_edge_quick_controls_swipe_zone")
            .pointerInput(enabled) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onDragEnd = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onDragCancel = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (dragAmount < 0f && !triggered) {
                            accumulatedDrag += -dragAmount
                            if (accumulatedDrag >= 36f) {
                                triggered = true
                                change.consume()
                                InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                                onOpenQuickControls()
                            }
                        }
                    }
                )
            }
    )
}

/**
 * Flush full-height Right Slide-Out Quick Controls Drawer (~27% width, 220dp–284dp), mirroring
 * [LeftSlideOutPageDrawerOverlay] on the right display edge with identical smoked frosted glass,
 * 1dp inner hairline border, Orbitron header, and glowing 3dp focus accent bars.
 */
@Composable
fun RightQuickControlsDrawerOverlay(
    visible: Boolean,
    focusedIndex: Int,
    isControllerMode: Boolean,
    isChildModeActive: Boolean,
    brightnessFraction: Float,
    systemVolumePercent: Int,
    musicEnabled: Boolean,
    nightDimEnabled: Boolean,
    activeShelfViewMode: GameBrowseLayoutMode,
    telemetry: DeviceTelemetry,
    onFocusIndex: (Int) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onSetSystemVolumePercent: (Int) -> Unit,
    onToggleMusic: () -> Unit,
    onToggleNightDim: () -> Unit,
    onCycleShelfView: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onTriggerInstantDim: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isDualScreenActive: Boolean = false,
    topBrightnessFraction: Float = brightnessFraction,
    bottomBrightnessFraction: Float = brightnessFraction,
    topVolumePercent: Int = systemVolumePercent,
    bottomVolumePercent: Int = systemVolumePercent,
    isBrightnessExpanded: Boolean = false,
    isVolumeExpanded: Boolean = false,
    onSetTopBrightness: (Float) -> Unit = {},
    onSetBottomBrightness: (Float) -> Unit = {},
    onSetTopVolumePercent: (Int) -> Unit = {},
    onSetBottomVolumePercent: (Int) -> Unit = {},
    onToggleBrightnessExpanded: () -> Unit = {},
    onToggleVolumeExpanded: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val visibleItems = remember(isChildModeActive, isDualScreenActive, isBrightnessExpanded, isVolumeExpanded) {
        QuickControlItemId.visibleItems(
            isChildModeActive = isChildModeActive,
            isDualScreenActive = isDualScreenActive,
            brightnessExpanded = isBrightnessExpanded,
            volumeExpanded = isVolumeExpanded
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(170)),
        exit = fadeOut(animationSpec = tween(140)),
        modifier = modifier.fillMaxSize()
    ) {
        BackHandler(enabled = visible) {
            onDismiss()
        }
        val openedAtMs = remember(visible) { System.nanoTime() / 1_000_000L }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("right_quick_controls_overlay")
        ) {
            val drawerWidth = (maxWidth * 0.27f).coerceIn(220.dp, 284.dp)
            val tightHeight = maxHeight < 460.dp || metrics.isCompactHeight

            var scrimSwipeDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { scrimSwipeDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount > 0f) {
                                    scrimSwipeDrag += dragAmount
                                    if (scrimSwipeDrag >= 36f) {
                                        scrimSwipeDrag = 0f
                                        onDismiss()
                                    }
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val elapsedMs = (System.nanoTime() / 1_000_000L) - openedAtMs
                        if (elapsedMs >= 260L) {
                            onDismiss()
                        }
                    }
            )

            var sheetSwipeDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(drawerWidth)
                    .animateEnterExit(
                        enter = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 480f),
                            initialOffsetX = { it }
                        ),
                        exit = slideOutHorizontally(
                            animationSpec = tween(150),
                            targetOffsetX = { it }
                        )
                    )
                    .testTag("right_quick_controls_sheet")
                    .clip(RectangleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(InfinityColors.DrawerSheetTop, accent, 0.04f),
                                InfinityColors.DrawerSheetBottom
                            )
                        )
                    )
                    .drawBehind {
                        val strokePx = 1.dp.toPx()
                        val edgeX = strokePx * 0.5f
                        drawLine(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.11f),
                                    Color.White.copy(alpha = 0.07f)
                                )
                            ),
                            start = Offset(edgeX, 0f),
                            end = Offset(edgeX, size.height),
                            strokeWidth = strokePx
                        )
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { sheetSwipeDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount > 0f) {
                                    sheetSwipeDrag += dragAmount
                                    if (sheetSwipeDrag >= 36f) {
                                        sheetSwipeDrag = 0f
                                        onDismiss()
                                    }
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                val mainItems = remember(visibleItems) {
                    visibleItems.filter { it != QuickControlItemId.DIM_SCREENS }
                }
                val dimIndex = visibleItems.indexOf(QuickControlItemId.DIM_SCREENS)
                val listScrollState = rememberScrollState()

                androidx.compose.runtime.LaunchedEffect(focusedIndex, visible) {
                    if (visible && focusedIndex in mainItems.indices && listScrollState.maxValue > 0) {
                        val ratio = if (mainItems.size <= 1) 0f else focusedIndex.toFloat() / (mainItems.size - 1).toFloat()
                        listScrollState.animateScrollTo((listScrollState.maxValue * ratio).roundToInt())
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.End
                            )
                        )
                        .padding(
                            horizontal = if (metrics.isCompactDisplay) 9.dp else 12.dp,
                            vertical = if (tightHeight) 7.dp else 14.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (tightHeight) 4.dp else 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                .testTag("right_quick_controls_header")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(if (tightHeight) 14.dp else 16.dp)
                            )
                            Text(
                                text = "QUICK CONTROLS",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = if (tightHeight) 10.5.sp else 11.5.sp,
                                    letterSpacing = 1.0.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(if (tightHeight) 2.dp else 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(listScrollState)
                        ) {
                            mainItems.forEach { item ->
                                val idx = visibleItems.indexOf(item)
                                val isRowFocused = isControllerMode && focusedIndex == idx
                                when (item) {
                                    QuickControlItemId.BRIGHTNESS -> {
                                        val clamped = brightnessFraction.coerceIn(0f, 1f)
                                        val pct = (clamped * 100f).roundToInt()
                                        QuickControlSliderRow(
                                            icon = Icons.Rounded.Brightness6,
                                            label = if (isDualScreenActive) "Brightness · Both" else "Brightness",
                                            valueFraction = clamped,
                                            valueText = "$pct%",
                                            rowAccent = accent,
                                            rowSecondary = secondaryAccent,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                if (isDualScreenActive) {
                                                    onToggleBrightnessExpanded()
                                                } else {
                                                    val next = if (clamped >= 0.95f) 0f else (clamped + 0.20f).coerceAtMost(1f)
                                                    onSetBrightness(next)
                                                }
                                            },
                                            onDragFraction = { frac ->
                                                onFocusIndex(idx)
                                                onSetBrightness(frac.coerceIn(0f, 1f))
                                            },
                                            testTag = "quick_control_brightness",
                                            expandable = isDualScreenActive,
                                            expanded = isBrightnessExpanded,
                                            onToggleExpand = {
                                                onFocusIndex(idx)
                                                onToggleBrightnessExpanded()
                                            },
                                            expandButtonTestTag = "quick_control_brightness_expand"
                                        )
                                    }

                                    QuickControlItemId.BRIGHTNESS_TOP -> {
                                        val clamped = topBrightnessFraction.coerceIn(0f, 1f)
                                        val pct = (clamped * 100f).roundToInt()
                                        QuickControlSliderRow(
                                            icon = Icons.Rounded.Brightness6,
                                            label = "Top Screen",
                                            valueFraction = clamped,
                                            valueText = "$pct%",
                                            rowAccent = accent,
                                            rowSecondary = secondaryAccent,
                                            isFocused = isRowFocused,
                                            compact = true,
                                            indented = true,
                                            onClick = {
                                                onFocusIndex(idx)
                                                val next = if (clamped >= 0.95f) 0f else (clamped + 0.20f).coerceAtMost(1f)
                                                onSetTopBrightness(next)
                                            },
                                            onDragFraction = { frac ->
                                                onFocusIndex(idx)
                                                onSetTopBrightness(frac.coerceIn(0f, 1f))
                                            },
                                            testTag = "quick_control_brightness_top"
                                        )
                                    }

                                    QuickControlItemId.BRIGHTNESS_BOTTOM -> {
                                        val clamped = bottomBrightnessFraction.coerceIn(0f, 1f)
                                        val pct = (clamped * 100f).roundToInt()
                                        QuickControlSliderRow(
                                            icon = Icons.Rounded.Brightness6,
                                            label = "Bottom Screen",
                                            valueFraction = clamped,
                                            valueText = "$pct%",
                                            rowAccent = secondaryAccent,
                                            rowSecondary = accent,
                                            isFocused = isRowFocused,
                                            compact = true,
                                            indented = true,
                                            onClick = {
                                                onFocusIndex(idx)
                                                val next = if (clamped >= 0.95f) 0f else (clamped + 0.20f).coerceAtMost(1f)
                                                onSetBottomBrightness(next)
                                            },
                                            onDragFraction = { frac ->
                                                onFocusIndex(idx)
                                                onSetBottomBrightness(frac.coerceIn(0f, 1f))
                                            },
                                            testTag = "quick_control_brightness_bottom"
                                        )
                                    }

                                    QuickControlItemId.VOLUME -> {
                                        val volFrac = (systemVolumePercent.coerceIn(0, 100) / 100f)
                                        QuickControlSliderRow(
                                            icon = if (systemVolumePercent <= 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            label = if (isDualScreenActive) "Volume · Both" else "Volume",
                                            valueFraction = volFrac,
                                            valueText = "$systemVolumePercent%",
                                            rowAccent = InfinityColors.Success,
                                            rowSecondary = accent,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                if (isDualScreenActive) {
                                                    onToggleVolumeExpanded()
                                                } else {
                                                    val next = if (systemVolumePercent >= 95) 0 else (systemVolumePercent + 15).coerceAtMost(100)
                                                    onSetSystemVolumePercent(next)
                                                }
                                            },
                                            onDragFraction = { frac ->
                                                onFocusIndex(idx)
                                                onSetSystemVolumePercent((frac * 100f).roundToInt().coerceIn(0, 100))
                                            },
                                            testTag = "quick_control_volume",
                                            expandable = isDualScreenActive,
                                            expanded = isVolumeExpanded,
                                            onToggleExpand = {
                                                onFocusIndex(idx)
                                                onToggleVolumeExpanded()
                                            },
                                            expandButtonTestTag = "quick_control_volume_expand"
                                        )
                                    }

                                    QuickControlItemId.VOLUME_TOP -> {
                                        val volFrac = (topVolumePercent.coerceIn(0, 100) / 100f)
                                        QuickControlSliderRow(
                                            icon = if (topVolumePercent <= 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            label = "Top Screen",
                                            valueFraction = volFrac,
                                            valueText = "$topVolumePercent%",
                                            rowAccent = InfinityColors.Success,
                                            rowSecondary = accent,
                                            isFocused = isRowFocused,
                                            compact = true,
                                            indented = true,
                                            onClick = {
                                                onFocusIndex(idx)
                                                val next = if (topVolumePercent >= 95) 0 else (topVolumePercent + 15).coerceAtMost(100)
                                                onSetTopVolumePercent(next)
                                            },
                                            onDragFraction = { frac ->
                                                onFocusIndex(idx)
                                                onSetTopVolumePercent((frac * 100f).roundToInt().coerceIn(0, 100))
                                            },
                                            testTag = "quick_control_volume_top"
                                        )
                                    }

                                    QuickControlItemId.VOLUME_BOTTOM -> {
                                        val volFrac = (bottomVolumePercent.coerceIn(0, 100) / 100f)
                                        QuickControlSliderRow(
                                            icon = if (bottomVolumePercent <= 0) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            label = "Bottom Screen",
                                            valueFraction = volFrac,
                                            valueText = "$bottomVolumePercent%",
                                            rowAccent = InfinityColors.Success,
                                            rowSecondary = secondaryAccent,
                                            isFocused = isRowFocused,
                                            compact = true,
                                            indented = true,
                                            onClick = {
                                                onFocusIndex(idx)
                                                val next = if (bottomVolumePercent >= 95) 0 else (bottomVolumePercent + 15).coerceAtMost(100)
                                                onSetBottomVolumePercent(next)
                                            },
                                            onDragFraction = { frac ->
                                                onFocusIndex(idx)
                                                onSetBottomVolumePercent((frac * 100f).roundToInt().coerceIn(0, 100))
                                            },
                                            testTag = "quick_control_volume_bottom"
                                        )
                                    }

                                    QuickControlItemId.MENU_MUSIC -> {
                                        QuickControlActionRow(
                                            icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                            label = "Menu Music",
                                            valueText = if (musicEnabled) "On" else "Muted",
                                            rowAccent = if (musicEnabled) InfinityColors.Success else InfinityColors.TextMuted,
                                            rowSecondary = accent,
                                            isActive = musicEnabled,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                onToggleMusic()
                                            },
                                            testTag = "quick_control_music"
                                        )
                                    }

                                    QuickControlItemId.NIGHT_DIM -> {
                                        QuickControlActionRow(
                                            icon = Icons.Rounded.DarkMode,
                                            label = "Night Dim",
                                            valueText = if (nightDimEnabled) "On" else "Off",
                                            rowAccent = if (nightDimEnabled) InfinityColors.Warning else InfinityColors.TextSecondary,
                                            rowSecondary = accent,
                                            isActive = nightDimEnabled,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                onToggleNightDim()
                                            },
                                            testTag = "quick_control_night_dim"
                                        )
                                    }

                                    QuickControlItemId.SHELF_VIEW -> {
                                        QuickControlActionRow(
                                            icon = Icons.Rounded.ViewCarousel,
                                            label = "Shelf View",
                                            valueText = activeShelfViewMode.label,
                                            rowAccent = accent,
                                            rowSecondary = secondaryAccent,
                                            isActive = false,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                onCycleShelfView()
                                            },
                                            testTag = "quick_control_shelf_view"
                                        )
                                    }

                                    QuickControlItemId.WIFI -> {
                                        val wifiOn = telemetry.isWifiConnected
                                        QuickControlActionRow(
                                            icon = if (wifiOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                            label = "Wi-Fi",
                                            valueText = if (wifiOn) "On" else "Off",
                                            rowAccent = if (wifiOn) InfinityColors.SteamCoolBlue else InfinityColors.TextMuted,
                                            rowSecondary = accent,
                                            isActive = wifiOn,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                onOpenWifiSettings()
                                            },
                                            testTag = "quick_control_wifi"
                                        )
                                    }

                                    QuickControlItemId.BLUETOOTH -> {
                                        val btOn = telemetry.isBluetoothConnected
                                        QuickControlActionRow(
                                            icon = Icons.Rounded.Bluetooth,
                                            label = "Bluetooth",
                                            valueText = if (btOn) "Linked" else "Open",
                                            rowAccent = if (btOn) InfinityColors.SteamCoolBlue else InfinityColors.TextSecondary,
                                            rowSecondary = accent,
                                            isActive = btOn,
                                            isFocused = isRowFocused,
                                            compact = tightHeight,
                                            onClick = {
                                                onFocusIndex(idx)
                                                onOpenBluetoothSettings()
                                            },
                                            testTag = "quick_control_bluetooth"
                                        )
                                    }

                                    QuickControlItemId.DIM_SCREENS -> Unit
                                }
                            }
                        }
                    }

                    if (dimIndex >= 0) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(if (tightHeight) 3.dp else 6.dp)
                        ) {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.08f),
                                thickness = 0.75.dp,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            QuickControlActionRow(
                                icon = Icons.Rounded.Bedtime,
                                label = "Dim Screens",
                                valueText = "Sleep",
                                rowAccent = InfinityColors.SteamCoolBlue,
                                rowSecondary = secondaryAccent,
                                isActive = false,
                                isFocused = isControllerMode && focusedIndex == dimIndex,
                                compact = tightHeight,
                                onClick = {
                                    onFocusIndex(dimIndex)
                                    onTriggerInstantDim()
                                },
                                testTag = "quick_control_dim_screens"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickControlSliderRow(
    icon: ImageVector,
    label: String,
    valueFraction: Float,
    valueText: String,
    rowAccent: Color,
    rowSecondary: Color,
    isFocused: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onDragFraction: (Float) -> Unit,
    testTag: String,
    indented: Boolean = false,
    expandable: Boolean = false,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    expandButtonTestTag: String? = null
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, rowAccent, 0.18f).copy(alpha = 0.74f)
            indented -> Color.White.copy(alpha = 0.035f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "qcSliderBg"
    )
    val barHeight by animateDpAsState(
        targetValue = if (isFocused) (if (compact) 18.dp else 22.dp) else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "qcSliderAccentBar"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (indented) 6.dp else 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 14.dp else 0.dp)
            .heightIn(min = if (indented) 32.dp else if (compact) 36.dp else 42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .testTag(testTag)
            .semantics {
                role = Role.Button
                contentDescription = "$label $valueText"
            }
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(if (expandable) UiSoundKind.CONFIRM else UiSoundKind.MOVE_RIGHT)
                onClick()
            }
            .padding(
                start = 5.dp,
                end = 9.dp,
                top = if (compact) 3.dp else 5.dp,
                bottom = if (compact) 3.dp else 5.dp
            )
    ) {
        Box(
            modifier = Modifier
                .width(if (indented) 2.5.dp else 3.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (isFocused) {
                        Brush.verticalGradient(listOf(rowAccent, rowSecondary))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isFocused) rowAccent else rowAccent.copy(alpha = if (indented) 0.72f else 0.84f),
                    modifier = Modifier.size(if (indented) 13.dp else if (compact) 15.dp else 16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (indented) 10.5.sp else if (compact) 11.5.sp else 12.5.sp,
                        letterSpacing = (-0.05).sp
                    ),
                    fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (indented) 9.5.sp else if (compact) 10.sp else 11.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFocused) rowAccent else InfinityColors.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 38.dp)
                )
                if (expandable) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = if (expanded) 0.14f else 0.07f))
                            .then(
                                if (expandButtonTestTag != null) Modifier.testTag(expandButtonTestTag) else Modifier
                            )
                            .clickable {
                                InfinityAudioBridge.playUiSound(
                                    if (expanded) UiSoundKind.BACK else UiSoundKind.CONFIRM
                                )
                                onToggleExpand()
                            }
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse $label" else "Expand $label",
                            tint = if (expanded || isFocused) rowAccent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Thin glowing hairline track
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 7.dp else 8.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val frac = (change.position.x / w).coerceIn(0f, 1f)
                            change.consume()
                            onDragFraction(frac)
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                )
                val fillFrac = if (valueFraction <= 0.005f) 0f else valueFraction.coerceIn(0.02f, 1f)
                if (fillFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFrac)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(listOf(rowAccent, rowSecondary))
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickControlActionRow(
    icon: ImageVector,
    label: String,
    valueText: String,
    rowAccent: Color,
    rowSecondary: Color,
    isActive: Boolean,
    isFocused: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val highlighted = isFocused || isActive
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, rowAccent, 0.18f).copy(alpha = 0.74f)
            isActive -> rowAccent.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "qcRowBg"
    )
    val barHeight by animateDpAsState(
        targetValue = when {
            isFocused -> if (compact) 16.dp else 18.dp
            isActive -> if (compact) 10.dp else 12.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "qcRowBar"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 30.dp else 35.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .testTag(testTag)
            .semantics {
                role = Role.Button
                selected = isActive
                contentDescription = "$label $valueText"
            }
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
            .padding(
                start = 5.dp,
                end = 9.dp,
                top = if (compact) 3.dp else 4.dp,
                bottom = if (compact) 3.dp else 4.dp
            )
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (highlighted) {
                        Brush.verticalGradient(listOf(rowAccent, rowSecondary))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) rowAccent else rowAccent.copy(alpha = 0.80f),
            modifier = Modifier.size(if (compact) 15.dp else 16.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                letterSpacing = (-0.05).sp
            ),
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = if (highlighted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                fontFeatureSettings = "tnum"
            ),
            fontFamily = InfinityMonoFont,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = if (highlighted) rowAccent else InfinityColors.TextMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}
