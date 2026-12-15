package com.infinityfe.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.data.prefs.normalizeBottomDockSlots
import com.infinityfe.app.data.prefs.swapBottomDockSlots
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.data.repository.resolveAppLaunchOnBottomScreen
import com.infinityfe.app.data.repository.visibleAppDrawerApps
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.HeaderShortcutIconButton
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.AppQuickActionItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import com.infinityfe.app.ui.viewmodel.buildAppQuickActions
import kotlinx.coroutines.delay
import kotlin.math.abs

fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap.asImageBitmap()
    }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}

internal const val DOCK_EDIT_HOLD_TIMEOUT_MS = 550L
private const val DOCK_EDIT_HOLD_VISUAL_DELAY_MS = 100L

internal fun findDockSlotAtX(
    x: Float,
    slotBounds: Map<Int, Rect>,
    slotCount: Int
): Int? {
    if (slotCount <= 0) return null
    val validEntries = slotBounds.entries.filter { it.key in 0 until slotCount }
    if (validEntries.isEmpty()) return null
    validEntries.firstOrNull { x >= it.value.left && x <= it.value.right }?.let { return it.key }
    val nearest = validEntries.minByOrNull { abs(it.value.center.x - x) } ?: return null
    val tolerance = (nearest.value.width * 0.65f).coerceAtLeast(16f)
    return if (abs(nearest.value.center.x - x) <= nearest.value.width * 0.5f + tolerance) {
        nearest.key
    } else {
        null
    }
}

internal fun resolveDockSwapTarget(
    currentSlot: Int,
    draggedCenterX: Float,
    slotBounds: Map<Int, Rect>,
    slotCount: Int,
    hysteresisRatio: Float = 0.55f
): Int? {
    if (currentSlot !in 0 until slotCount) return null
    val curRect = slotBounds[currentSlot] ?: return null
    val curCenter = curRect.center.x
    val nearest = slotBounds.entries
        .filter { it.key in 0 until slotCount }
        .minByOrNull { abs(it.value.center.x - draggedCenterX) }
        ?: return null
    if (nearest.key == currentSlot) return null
    val targetCenter = nearest.value.center.x
    val distBetween = abs(targetCenter - curCenter)
    if (distBetween <= 0f) return null
    val distFromCur = abs(draggedCenterX - curCenter)
    return if (distFromCur >= distBetween * hysteresisRatio) nearest.key else null
}

private suspend fun AwaitPointerEventScope.trackDockSlotDrag(
    initialSlot: Int,
    downPos: Offset,
    startPos: Offset,
    pointerId: PointerId,
    slotBoundsPx: Map<Int, Rect>,
    activeSlotCount: Int,
    onDragBegan: (slot: Int, fingerOffsetX: Float, pointerX: Float, pointerY: Float, startY: Float) -> Unit,
    onDragMoved: (pointerX: Float, pointerY: Float) -> Unit,
    onSwap: (fromSlot: Int, toSlot: Int) -> Unit,
    onDragFinished: () -> Unit
) {
    val startCenterX = slotBoundsPx[initialSlot]?.center?.x ?: startPos.x
    val fingerOffsetX = downPos.x - startCenterX
    var activeDragSlot = initialSlot
    onDragBegan(initialSlot, fingerOffsetX, startPos.x, startPos.y, downPos.y)
    try {
        drag(pointerId) { change ->
            if (change.positionChanged()) {
                change.consume()
            }
            onDragMoved(change.position.x, change.position.y)
            val draggedCenterX = change.position.x - fingerOffsetX
            val targetSlot = resolveDockSwapTarget(
                currentSlot = activeDragSlot,
                draggedCenterX = draggedCenterX,
                slotBounds = slotBoundsPx,
                slotCount = activeSlotCount
            )
            if (targetSlot != null && targetSlot != activeDragSlot) {
                onSwap(activeDragSlot, targetSlot)
                activeDragSlot = targetSlot
            }
        }
    } finally {
        onDragFinished()
    }
}

/**
 * Floating frosted-glass shortcut dock capsule centered near the bottom edge of Display 1
 * with clean bare app icons, swipe-up All Apps trigger, swipe-down hide, and 550ms long-press
 * wiggle drag-to-swap editing.
 */
@Composable
fun SecondaryBottomDock(
    dockPackages: List<String>,
    installedApps: List<AndroidAppInfo>,
    isDrawerOpen: Boolean,
    isDualScreenActive: Boolean,
    onToggleAppDrawer: () -> Unit,
    onOpenAppDrawerSwipeUp: () -> Unit,
    onLaunchAppSmart: (String) -> Unit,
    onOpenDockSlotAssign: (Int) -> Unit,
    modifier: Modifier = Modifier,
    slotCount: Int = UiTokens.DEFAULT_DOCK_SLOTS,
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    onExitEditMode: () -> Unit = {},
    onClearDockSlot: (Int) -> Unit = {},
    onSwapDockSlots: (Int, Int) -> Unit = { _, _ -> },
    onDockInteraction: () -> Unit = {},
    onHideDock: (() -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activeSlotCount = slotCount.coerceIn(UiTokens.MIN_DOCK_SLOTS, UiTokens.MAX_DOCK_SLOTS)
    val normalizedSlots = remember(dockPackages, activeSlotCount) {
        normalizeBottomDockSlots(dockPackages, activeSlotCount)
    }
    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    val baseIconSize = if (activeSlotCount <= 5) {
        UiTokens.BottomDockIconSize
    } else {
        UiTokens.BottomDockIconSizeCompact
    }
    val baseAppIconInnerSize = if (activeSlotCount <= 5) {
        UiTokens.BottomDockInnerIconSize + 4.dp
    } else {
        UiTokens.BottomDockInnerIconSizeCompact + 3.dp
    }

    var holdingSlotIdx by remember { mutableIntStateOf(-1) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(holdingSlotIdx, isEditMode) {
        if (holdingSlotIdx >= 0 && !isEditMode) {
            holdProgress = 0f
            delay(DOCK_EDIT_HOLD_VISUAL_DELAY_MS)
            val start = System.currentTimeMillis()
            val rampMs = (DOCK_EDIT_HOLD_TIMEOUT_MS - DOCK_EDIT_HOLD_VISUAL_DELAY_MS)
                .coerceAtLeast(1L)
                .toFloat()
            while (holdingSlotIdx >= 0 && !isEditMode) {
                val frac = ((System.currentTimeMillis() - start).toFloat() / rampMs).coerceIn(0f, 1f)
                holdProgress = frac
                if (frac >= 1f) break
                delay(16L)
            }
        } else {
            holdProgress = 0f
        }
    }

    val isUserActiveForWiggle by if (isEditMode) {
        com.infinityfe.app.display.UserInteractionThrottle.observeUserActive().collectAsState(
            initial = com.infinityfe.app.display.UserInteractionThrottle.isUserActive()
        )
    } else {
        remember { mutableStateOf(false) }
    }
    val baseWiggleDegState: State<Float> = if (isEditMode && isUserActiveForWiggle) {
        val infiniteTransition = rememberInfiniteTransition(label = "dockEditWiggle")
        infiniteTransition.animateFloat(
            initialValue = -3.6f,
            targetValue = 3.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 120, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dockWiggleAngle"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val slotBoundsPx = remember(activeSlotCount) { mutableStateMapOf<Int, Rect>() }
    var workingSlots by remember(activeSlotCount) { mutableStateOf(normalizedSlots) }
    var pendingPersistedSlots by remember(activeSlotCount) { mutableStateOf<List<String>?>(null) }
    var draggingSlotIdx by remember { mutableIntStateOf(-1) }
    var dragPointerX by remember { mutableFloatStateOf(0f) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var dragFingerOffsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(normalizedSlots, draggingSlotIdx) {
        if (draggingSlotIdx < 0) {
            val pending = pendingPersistedSlots
            if (pending == null || normalizedSlots == pending) {
                workingSlots = normalizedSlots
                pendingPersistedSlots = null
            }
        }
    }

    LaunchedEffect(pendingPersistedSlots) {
        if (pendingPersistedSlots != null) {
            delay(650L)
            if (draggingSlotIdx < 0) {
                pendingPersistedSlots = null
                workingSlots = normalizedSlots
            }
        }
    }

    LaunchedEffect(isEditMode) {
        if (!isEditMode) {
            draggingSlotIdx = -1
        }
    }

    val currentIsEditMode by rememberUpdatedState(isEditMode)
    val currentAppsByPkg by rememberUpdatedState(appsByPkg)
    val currentOnEnterEdit by rememberUpdatedState(onEnterEditMode)
    val currentOnExitEdit by rememberUpdatedState(onExitEditMode)
    val currentOnSwapSlots by rememberUpdatedState(onSwapDockSlots)
    val currentOnClearSlot by rememberUpdatedState(onClearDockSlot)
    val currentOnLaunch by rememberUpdatedState(onLaunchAppSmart)
    val currentOnAssign by rememberUpdatedState(onOpenDockSlotAssign)
    val currentOnDockInteract by rememberUpdatedState(onDockInteraction)
    val currentOnHideDock by rememberUpdatedState(onHideDock)
    val currentOnOpenDrawerSwipe by rememberUpdatedState(onOpenAppDrawerSwipeUp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(
                if (isEditMode) {
                    Modifier.pointerInput(isEditMode) {
                        detectTapGestures { currentOnExitEdit() }
                    }
                } else {
                    Modifier.pointerInput(isDrawerOpen, onHideDock != null) {
                        detectVerticalDragGestures(
                            onDragStart = { accumulatedDrag = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                accumulatedDrag += dragAmount
                                if (accumulatedDrag < -28f && !isDrawerOpen) {
                                    accumulatedDrag = 0f
                                    currentOnDockInteract()
                                    currentOnOpenDrawerSwipe()
                                } else if (accumulatedDrag > 26f && currentOnHideDock != null) {
                                    accumulatedDrag = 0f
                                    currentOnHideDock?.invoke()
                                }
                            }
                        )
                    }
                }
            )
    ) {
        AnimatedVisibility(visible = isEditMode) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .padding(bottom = 5.dp)
                    .clickable { onExitEditMode() }
                    .testTag("dock_edit_mode_banner")
            ) {
                Text(
                    text = "EDIT DOCK • Drag to swap • Tap × to remove • Done",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.5.dp)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val maxCapsuleWidth = minOf(maxWidth, (activeSlotCount * 58 + 86).dp)
            val maxSlotIcon = ((maxCapsuleWidth - 28.dp - 17.dp) / (activeSlotCount + 1) - 4.dp)
                .coerceAtLeast(32.dp)
            val iconSize = minOf(baseIconSize, maxSlotIcon)
            val iconSizePx = with(density) { iconSize.toPx() }
            val appIconInnerSize = minOf(baseAppIconInnerSize, (iconSize - 6.dp).coerceAtLeast(22.dp))

            val dockShape = RoundedCornerShape(26.dp)
            Surface(
                shape = dockShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isEditMode) 1.3.dp else 1.dp,
                    brush = Brush.verticalGradient(
                        if (isEditMode) {
                            listOf(accent.copy(alpha = 0.85f), secondaryAccent.copy(alpha = 0.55f))
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.16f),
                                accent.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.07f)
                            )
                        }
                    )
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .testTag("secondary_bottom_dock_bar")
                    .width(maxCapsuleWidth)
                    .height(UiTokens.BottomDockHeight)
                    .clip(dockShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.SmokedGlassTop.copy(alpha = 0.88f),
                                InfinityColors.SmokedGlassBottom.copy(alpha = 0.94f)
                            )
                        )
                    )
                    .pointerInput(isEditMode) {
                        if (isEditMode) {
                            detectTapGestures { /* absorb taps inside capsule */ }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Bare All Apps Grid Trigger Icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(CircleShape)
                            .then(
                                if (isDrawerOpen) {
                                    Modifier.background(accent.copy(alpha = 0.18f))
                                } else {
                                    Modifier
                                }
                            )
                            .focusProperties { canFocus = false }
                            .clickable {
                                onDockInteraction()
                                if (isEditMode) {
                                    onExitEditMode()
                                } else {
                                    onToggleAppDrawer()
                                }
                            }
                            .testTag("dock_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "App Drawer",
                            tint = if (isDrawerOpen) accent else InfinityColors.TextPrimary,
                            modifier = Modifier.size((appIconInnerSize - 8.dp).coerceAtLeast(20.dp))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 7.dp)
                            .width(1.dp)
                            .height(24.dp)
                            .background(Color.White.copy(alpha = 0.11f))
                    )

                    // Stationary slot Row for stable drag-swap hit-testing with bare floating app icons
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(activeSlotCount) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startSlot = findDockSlotAtX(down.position.x, slotBoundsPx, activeSlotCount)
                                        ?: return@awaitEachGesture
                                    currentOnDockInteract()

                                    val onSwapLive: (Int, Int) -> Unit = { fromSlot, toSlot ->
                                        val updated = swapBottomDockSlots(
                                            slots = workingSlots,
                                            fromIndex = fromSlot,
                                            toIndex = toSlot,
                                            slotCount = activeSlotCount
                                        )
                                        workingSlots = updated
                                        pendingPersistedSlots = updated
                                        currentOnSwapSlots(fromSlot, toSlot)
                                        draggingSlotIdx = toSlot
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }

                                    if (!currentIsEditMode) {
                                        holdingSlotIdx = startSlot
                                        val slop = viewConfiguration.touchSlop
                                        var releasedEarly = false
                                        var movedTooFar = false
                                        var lastPos = down.position
                                        try {
                                            val timedOut = withTimeoutOrNull(DOCK_EDIT_HOLD_TIMEOUT_MS) {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                        ?: event.changes.firstOrNull()
                                                    if (change == null || !change.pressed) {
                                                        releasedEarly = true
                                                        break
                                                    }
                                                    lastPos = change.position
                                                    if ((change.position - down.position).getDistance() > slop) {
                                                        movedTooFar = true
                                                        break
                                                    }
                                                }
                                            } == null

                                            if (timedOut) {
                                                holdingSlotIdx = -1
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                currentOnEnterEdit()
                                                val startPkg = workingSlots.getOrNull(startSlot).orEmpty()
                                                val hasApp = startPkg.isNotBlank() && currentAppsByPkg.containsKey(startPkg)
                                                if (hasApp) {
                                                    trackDockSlotDrag(
                                                        initialSlot = startSlot,
                                                        downPos = down.position,
                                                        startPos = lastPos,
                                                        pointerId = down.id,
                                                        slotBoundsPx = slotBoundsPx,
                                                        activeSlotCount = activeSlotCount,
                                                        onDragBegan = { slot, fingerOff, px, py, sy ->
                                                            draggingSlotIdx = slot
                                                            dragFingerOffsetX = fingerOff
                                                            dragPointerX = px
                                                            dragPointerY = py
                                                            dragStartY = sy
                                                        },
                                                        onDragMoved = { px, py ->
                                                            currentOnDockInteract()
                                                            dragPointerX = px
                                                            dragPointerY = py
                                                        },
                                                        onSwap = onSwapLive,
                                                        onDragFinished = { draggingSlotIdx = -1 }
                                                    )
                                                } else {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        event.changes.forEach { it.consume() }
                                                        if (event.changes.none { it.pressed }) break
                                                    }
                                                }
                                            } else if (releasedEarly && !movedTooFar) {
                                                val pkg = workingSlots.getOrNull(startSlot).orEmpty()
                                                val target = pkg.takeIf { it.isNotBlank() }?.let { currentAppsByPkg[it] }
                                                if (target != null) {
                                                    currentOnLaunch(target.packageName)
                                                } else {
                                                    currentOnAssign(startSlot)
                                                }
                                            }
                                        } finally {
                                            if (holdingSlotIdx == startSlot) {
                                                holdingSlotIdx = -1
                                            }
                                        }
                                    } else {
                                        val startPkg = workingSlots.getOrNull(startSlot).orEmpty()
                                        val hasApp = startPkg.isNotBlank() && currentAppsByPkg.containsKey(startPkg)
                                        if (!hasApp) return@awaitEachGesture
                                        val dragStart = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                                            change.consume()
                                        } ?: return@awaitEachGesture
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        trackDockSlotDrag(
                                            initialSlot = startSlot,
                                            downPos = down.position,
                                            startPos = dragStart.position,
                                            pointerId = dragStart.id,
                                            slotBoundsPx = slotBoundsPx,
                                            activeSlotCount = activeSlotCount,
                                            onDragBegan = { slot, fingerOff, px, py, sy ->
                                                draggingSlotIdx = slot
                                                dragFingerOffsetX = fingerOff
                                                dragPointerX = px
                                                dragPointerY = py
                                                dragStartY = sy
                                            },
                                            onDragMoved = { px, py ->
                                                currentOnDockInteract()
                                                dragPointerX = px
                                                dragPointerY = py
                                            },
                                            onSwap = onSwapLive,
                                            onDragFinished = { draggingSlotIdx = -1 }
                                        )
                                    }
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val minSlotCenterX = slotBoundsPx.entries
                            .filter { it.key in 0 until activeSlotCount }
                            .minOfOrNull { it.value.center.x }
                        val maxSlotCenterX = slotBoundsPx.entries
                            .filter { it.key in 0 until activeSlotCount }
                            .maxOfOrNull { it.value.center.x }

                        for (slotIdx in 0 until activeSlotCount) {
                            val pkg = workingSlots.getOrNull(slotIdx).orEmpty()
                            val app = pkg.takeIf { it.isNotBlank() }?.let { appsByPkg[it] }
                            val targetCueColor = if (app != null && isDualScreenActive) {
                                val onBottom = resolveAppLaunchOnBottomScreen(app)
                                if (onBottom) accent else InfinityColors.DownloadsSecondary
                            } else null
                            val isDraggingThis = isEditMode && draggingSlotIdx == slotIdx
                            val isHoldingThis = !isEditMode && holdingSlotIdx == slotIdx && holdProgress > 0.02f

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(iconSize)
                                    .zIndex(if (isDraggingThis) 10f else 0f)
                                    .onGloballyPositioned { coords ->
                                        slotBoundsPx[slotIdx] = coords.boundsInParent()
                                    }
                            ) {
                                val slotShape = RoundedCornerShape(14.dp)

                                if (isDraggingThis) {
                                    Box(
                                        modifier = Modifier
                                            .size(iconSize)
                                            .clip(slotShape)
                                            .border(
                                                width = 1.4.dp,
                                                color = accent.copy(alpha = 0.55f),
                                                shape = slotShape
                                            )
                                    )
                                }

                                // Bare app icons at rest; subtle dashed/hairline slot ring strictly when empty or editing
                                val showSlotFrame = isEditMode || isHoldingThis || isDraggingThis || app == null
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(iconSize)
                                        .graphicsLayer {
                                            val slotCenterX = slotBoundsPx[slotIdx]?.center?.x
                                            val visualTx = if (isDraggingThis && slotCenterX != null) {
                                                val rawDesiredCenter = dragPointerX - dragFingerOffsetX
                                                val clampedCenter = if (minSlotCenterX != null && maxSlotCenterX != null) {
                                                    rawDesiredCenter.coerceIn(
                                                        minSlotCenterX - iconSizePx * 0.25f,
                                                        maxSlotCenterX + iconSizePx * 0.25f
                                                    )
                                                } else {
                                                    rawDesiredCenter
                                                }
                                                clampedCenter - slotCenterX
                                            } else {
                                                0f
                                            }
                                            val visualTy = if (isDraggingThis) {
                                                ((dragPointerY - dragStartY) * 0.2f).coerceIn(-6f, 6f) - 2f
                                            } else {
                                                0f
                                            }
                                            val baseWiggle = baseWiggleDegState.value
                                            val wiggleAngle = when {
                                                !isEditMode || isDraggingThis -> 0f
                                                slotIdx % 2 == 0 -> baseWiggle
                                                else -> -baseWiggle
                                            }
                                            translationX = visualTx
                                            translationY = visualTy
                                            rotationZ = wiggleAngle
                                            val dragScale = if (isDraggingThis) 1.08f else 1f
                                            scaleX = dragScale
                                            scaleY = dragScale
                                        }
                                        .clip(slotShape)
                                        .then(
                                            if (showSlotFrame) {
                                                Modifier
                                                    .background(Color.White.copy(alpha = if (app == null) 0.03f else 0.06f))
                                                    .border(
                                                        width = if (isHoldingThis || isDraggingThis) 1.4.dp else 0.9.dp,
                                                        color = if (isHoldingThis || isDraggingThis) {
                                                            accent
                                                        } else {
                                                            Color.White.copy(alpha = 0.11f)
                                                        },
                                                        shape = slotShape
                                                    )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .focusProperties { canFocus = false }
                                        .then(
                                            if (isEditMode && app == null) {
                                                Modifier.clickable {
                                                    currentOnDockInteract()
                                                    currentOnAssign(slotIdx)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .testTag("dock_slot_$slotIdx")
                                ) {
                                    if (app != null) {
                                        val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(appIconInnerSize)
                                                    .clip(RoundedCornerShape(11.dp))
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.SportsEsports,
                                                contentDescription = app.label,
                                                tint = Color.White,
                                                modifier = Modifier.size((appIconInnerSize - 6.dp).coerceAtLeast(18.dp))
                                            )
                                        }
                                        if (targetCueColor != null && !isEditMode) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 1.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(targetCueColor)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Pin App to Slot ${slotIdx + 1}",
                                            tint = InfinityColors.TextMuted.copy(alpha = if (isEditMode) 0.90f else 0.45f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                if (isEditMode && app != null && !isDraggingThis) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .zIndex(12f)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                currentOnDockInteract()
                                                val cleared = workingSlots.toMutableList().apply {
                                                    if (slotIdx in indices) this[slotIdx] = ""
                                                }
                                                workingSlots = cleared
                                                pendingPersistedSlots = cleared
                                                currentOnClearSlot(slotIdx)
                                            }
                                            .testTag("dock_slot_remove_$slotIdx")
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = InfinityColors.Danger,
                                            border = BorderStroke(1.dp, InfinityColors.OledBlack),
                                            modifier = Modifier.size(16.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove ${app.label} from Dock",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Flush 100% full-screen smoked-glass All Apps drawer with borderless underline search,
 * hairline Pinned & Favorites ribbon, and clean bare-icon grid tiles.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSheetContent(
    uiState: InfinityUiState,
    gridColumns: Int,
    onSearchQueryChange: (String) -> Unit,
    onSelectPackage: (String?) -> Unit,
    onLaunchAppSmart: (String) -> Unit,
    onAssignDockSlot: (slotIndex: Int, packageName: String) -> Unit,
    onOpenAppActionMenu: (packageName: String, slotIndex: Int?) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val coord = uiState.coordinator
    val assignSlot = coord.appDrawerAssigningDockSlot
    val isControllerFocused = coord.appDrawerControllerFocused
    val dockSlots = uiState.settings.bottomDockPackages
    val searchQuery = coord.appDrawerSearchQuery
    val glyphs = remember(uiState.settings.buttonGlyphStyle) {
        buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    }
    val glyphGeneration = uiState.settings.resolvedGlyphGeneration
    var manualSearchExpanded by remember { mutableStateOf(false) }
    val searchVisible = manualSearchExpanded ||
        searchQuery.isNotBlank() ||
        coord.activeTextEditId == "app_drawer_search" ||
        (isControllerFocused && coord.pageSearchBarFocused)

    val visibleApps = remember(uiState.androidApps, searchQuery) {
        visibleAppDrawerApps(uiState.androidApps, searchQuery)
    }
    val pinnedOrFavApps = remember(visibleApps, dockSlots, searchQuery) {
        if (searchQuery.isNotBlank()) emptyList()
        else visibleApps.filter { app -> app.isFavorite || app.packageName in dockSlots }
    }
    val effectiveSelectedPkg = coord.selectedAppDrawerPackage
        ?.takeIf { pkg -> visibleApps.any { it.packageName == pkg } }
        ?: visibleApps.firstOrNull()?.packageName

    val gridState = rememberLazyGridState()
    LaunchedEffect(effectiveSelectedPkg, isControllerFocused, visibleApps.size) {
        if (isControllerFocused && effectiveSelectedPkg != null) {
            val idx = visibleApps.indexOfFirst { it.packageName == effectiveSelectedPkg }
            if (idx >= 0) {
                gridState.smartCenterScrollToItem(idx)
            }
        }
    }

    val isFullScreenOverlay = coord.appDrawerOnPrimaryTop
    var headerSwipeDownAccumPx by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(
                accent = accent,
                secondaryAccent = secondaryAccent,
                topGlowStrength = 0.16f
            )
            .testTag("app_drawer_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist Borderless Header (supports swipe-down close + top-right X)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(onCloseDrawer) {
                        val closeThresholdPx = 36.dp.toPx()
                        detectVerticalDragGestures(
                            onDragStart = { headerSwipeDownAccumPx = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                headerSwipeDownAccumPx += dragAmount
                                if (headerSwipeDownAccumPx > closeThresholdPx) {
                                    headerSwipeDownAccumPx = 0f
                                    onTouchInput()
                                    onCloseDrawer()
                                }
                            }
                        )
                    }
                    .padding(
                        start = 16.dp,
                        end = if (isFullScreenOverlay) 156.dp else 14.dp,
                        top = if (isFullScreenOverlay) 12.dp else 10.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (assignSlot != null) {
                            "Pin App to Shortcut ${assignSlot + 1}"
                        } else {
                            "All Apps"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 19.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${visibleApps.size}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }

                HeaderShortcutIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search Installed Apps",
                    shortcutGlyph = if (isControllerFocused) glyphs.search else "",
                    glyphGeneration = glyphGeneration,
                    accentColor = accent,
                    isActive = searchVisible,
                    buttonTestTag = "app_drawer_search_trigger",
                    onClick = {
                        onTouchInput()
                        if (searchVisible) {
                            manualSearchExpanded = false
                            if (searchQuery.isNotBlank()) {
                                onSearchQueryChange("")
                            }
                            onEndTextEdit("app_drawer_search")
                        } else {
                            manualSearchExpanded = true
                            onBeginTextEdit("app_drawer_search")
                        }
                    }
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            onCloseDrawer()
                        }
                        .testTag("app_drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close App Drawer",
                        tint = InfinityColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            FramelessHairlineDivider(accent = accent, alpha = 0.09f)

            // Expandable Borderless Underline Search Bar
            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) +
                    fadeIn(animationSpec = tween(170, easing = ConsoleMotion.GentleEase)),
                exit = shrinkVertically(animationSpec = tween(170, easing = ConsoleMotion.EmphasizedEase)) +
                    fadeOut(animationSpec = tween(140, easing = ConsoleMotion.GentleEase))
            ) {
                ControllerSearchBar(
                    fieldId = "app_drawer_search",
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Search installed apps...",
                    activeTextEditId = coord.activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = { endedId ->
                        onEndTextEdit(endedId)
                        if (searchQuery.isBlank()) {
                            manualSearchExpanded = false
                        }
                    },
                    isFocused = isControllerFocused && coord.pageSearchBarFocused,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    onTouchInput = onTouchInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Frameless Hairline Pinned & Favorites Ribbon
            if (pinnedOrFavApps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_drawer_pinned_strip")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PINNED & FAVORITES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.9.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = accent.copy(alpha = 0.88f)
                        )
                        val deduplicatedPinned = remember(pinnedOrFavApps) {
                            pinnedOrFavApps.distinctBy { it.packageName }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                        ) {
                            items(
                                items = deduplicatedPinned,
                                key = { LazyLayoutKeys.pinnedAppPill(it.packageName) },
                                contentType = { "pinned_app" }
                            ) { app ->
                                val dockSlot = dockSlots.indexOf(app.packageName).takeIf { it >= 0 }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.055f))
                                        .focusProperties { canFocus = false }
                                        .combinedClickable(
                                            onClick = {
                                                onTouchInput()
                                                if (assignSlot != null) {
                                                    onAssignDockSlot(assignSlot, app.packageName)
                                                } else {
                                                    onLaunchAppSmart(app.packageName)
                                                }
                                            },
                                            onLongClick = {
                                                onTouchInput()
                                                onOpenAppActionMenu(app.packageName, dockSlot)
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = app.label,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 112.dp)
                                    )
                                }
                            }
                        }
                    }
                    FramelessHairlineDivider(alpha = 0.07f)
                }
            }

            // Flush Smoked-Glass Bare-Icon App Grid
            if (visibleApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "No apps found on your device yet."
                        } else {
                            "No apps matching \"$searchQuery\""
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = InfinityColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                ConsoleScrollIndicatorsBox(
                    gridState = gridState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val deduplicatedVisible = remember(visibleApps) {
                        visibleApps.distinctBy { it.packageName }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns.coerceIn(4, 7)),
                        state = gridState,
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .focusProperties { canFocus = false }
                    ) {
                        items(
                            items = deduplicatedVisible,
                            key = { LazyLayoutKeys.drawerAppTile(it.packageName) },
                            contentType = { "drawer_app" }
                        ) { app ->
                            val isSelected = isControllerFocused && app.packageName == effectiveSelectedPkg
                            val dockSlotIdx = dockSlots.indexOf(app.packageName).takeIf { it >= 0 }

                            ConsoleFocusItem(
                                focusKey = app.packageName,
                                isSelected = isSelected,
                                isControllerMode = isControllerFocused,
                                accent = accent,
                                shape = RoundedCornerShape(14.dp),
                                focusedScale = 1.06f,
                                containerColor = Color.Transparent,
                                containerBottomColor = Color.Transparent,
                                restingBorderColor = Color.Transparent,
                                focusedContainerColor = InfinityColors.GlassSurfaceFocusedTop.copy(alpha = 0.78f),
                                canAutoRequestFocus = false,
                                bringIntoViewOnFocus = true,
                                onFocused = { onSelectPackage(app.packageName) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusProperties { canFocus = false }
                                    .combinedClickable(
                                        onClick = {
                                            onTouchInput()
                                            onSelectPackage(app.packageName)
                                            if (assignSlot != null) {
                                                onAssignDockSlot(assignSlot, app.packageName)
                                            } else {
                                                onLaunchAppSmart(app.packageName)
                                            }
                                        },
                                        onLongClick = {
                                            onTouchInput()
                                            onOpenAppActionMenu(app.packageName, dockSlotIdx ?: assignSlot)
                                        }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.SportsEsports,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }

                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )

                                        if (dockSlotIdx != null) {
                                            Text(
                                                text = "D${dockSlotIdx + 1}",
                                                fontSize = 8.5.sp,
                                                fontFamily = InfinityMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                color = accent.copy(alpha = 0.85f)
                                            )
                                        }
                                    }

                                    if (app.isFavorite) {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = "Favorite",
                                            tint = Color(0xFFF43F5E),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isControllerFocused) {
                ButtonPromptBar(
                    prompts = contextButtonPromptsFor(uiState)
                )
            }
        }
    }
}

@Composable
fun AppQuickActionOverlay(
    app: AndroidAppInfo,
    dockSlots: List<String>,
    isDualScreenActive: Boolean,
    isControllerFocused: Boolean,
    focusedIndex: Int,
    contextSlotIndex: Int?,
    onExecuteAction: (AndroidAppInfo, AppQuickActionItem) -> Unit,
    onSetDockSlot: (slotIndex: Int, packageName: String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dockSlotCount: Int = UiTokens.DEFAULT_DOCK_SLOTS
) {
    val accent = LocalAccentColor.current
    val safeSlotCount = normalizeBottomDockSlotCount(dockSlotCount)
    val actions = remember(app, isDualScreenActive, dockSlots, contextSlotIndex, safeSlotCount) {
        buildAppQuickActions(
            app = app,
            isDualScreen = isDualScreenActive,
            dockSlots = dockSlots,
            contextSlotIndex = contextSlotIndex,
            dockSlotCount = safeSlotCount
        )
    }

    val cardVisible = remember { MutableTransitionState(false).apply { targetState = true } }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.ModalScrim)
            .clickable { onDismiss() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visibleState = cardVisible,
            enter = ConsoleMotion.modalEnterTransition(),
            exit = ConsoleMotion.modalExitTransition()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.ObsidianElevated,
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .focusProperties { canFocus = false }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                        } else {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = appDisplayModeLabel(app),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(28.dp)
                                .focusProperties { canFocus = false }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                        }
                    }

                    if (isDualScreenActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Shortcuts:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextSecondary
                            )
                            for (slot in 0 until safeSlotCount) {
                                val isAssignedHere = dockSlots.getOrNull(slot) == app.packageName
                                val slotOccupiedByOther = !isAssignedHere && !dockSlots.getOrNull(slot).isNullOrBlank()
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isAssignedHere -> accent
                                        slotOccupiedByOther -> InfinityColors.SurfaceCard
                                        else -> InfinityColors.SurfaceElevated
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAssignedHere) accent else InfinityColors.BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            if (isAssignedHere) {
                                                onSetDockSlot(slot, null)
                                            } else {
                                                onSetDockSlot(slot, app.packageName)
                                            }
                                            onDismiss()
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${slot + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isAssignedHere) InfinityColors.OledBlack else InfinityColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = InfinityColors.BorderSubtle)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        actions.forEachIndexed { idx, action ->
                            val isFocused = isControllerFocused && idx == focusedIndex.coerceIn(0, actions.lastIndex)
                            val leadingIcon = when (action.id) {
                                "launch_top", "launch_bottom" -> Icons.AutoMirrored.Rounded.OpenInNew
                                "toggle_favorite" -> if (app.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
                                "close" -> Icons.Rounded.Close
                                else -> Icons.Rounded.Apps
                            }
                            val rowScaleState = animateFloatAsState(
                                targetValue = if (isFocused) 1.015f else 1f,
                                animationSpec = ConsoleMotion.FocusSpring,
                                label = "quickActionRowScale"
                            )
                            val rowFocusState = animateFloatAsState(
                                targetValue = if (isFocused) 1f else 0f,
                                animationSpec = ConsoleMotion.MicroFloatSpec,
                                label = "quickActionRowFocus"
                            )
                            val actionShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val s = rowScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .clip(actionShape)
                                    .drawBehind {
                                        val p = rowFocusState.value.coerceIn(0f, 1f)
                                        drawRect(color = lerp(InfinityColors.SurfaceElevated, accent.copy(alpha = 0.22f), p))
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        val p = rowFocusState.value.coerceIn(0f, 1f)
                                        val outline = actionShape.createOutline(size, layoutDirection, this)
                                        drawOutline(
                                            outline = outline,
                                            color = lerp(InfinityColors.BorderSubtle, accent, p),
                                            style = Stroke(width = lerpFloat(1.dp.toPx(), 1.5.dp.toPx(), p))
                                        )
                                    }
                                    .focusProperties { canFocus = false }
                                    .clickable { onExecuteAction(app, action) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = leadingIcon,
                                        contentDescription = null,
                                        tint = if (isFocused) accent else InfinityColors.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
