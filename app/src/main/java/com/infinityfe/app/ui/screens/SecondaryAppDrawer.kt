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
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DEFAULT_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.normalizeBottomDockSlots
import com.infinityfe.app.data.prefs.swapBottomDockSlots
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.data.repository.resolveAppLaunchOnBottomScreen
import com.infinityfe.app.data.repository.visibleAppDrawerApps
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.AppQuickActionItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import com.infinityfe.app.ui.viewmodel.buildAppQuickActions
import kotlin.math.abs
import kotlinx.coroutines.delay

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

@Composable
fun SecondaryBottomDock(
    dockPackages: List<String>,
    slotCount: Int = UiTokens.DEFAULT_DOCK_SLOTS,
    installedApps: List<AndroidAppInfo>,
    isDrawerOpen: Boolean,
    isDualScreenActive: Boolean,
    isEditMode: Boolean = false,
    onEnterEditMode: () -> Unit = {},
    onExitEditMode: () -> Unit = {},
    onClearDockSlot: (Int) -> Unit = {},
    onSwapDockSlots: (Int, Int) -> Unit = { _, _ -> },
    onDockInteraction: () -> Unit = {},
    onHideDock: (() -> Unit)? = null,
    onToggleAppDrawer: () -> Unit,
    onOpenAppDrawerSwipeUp: () -> Unit,
    onLaunchAppSmart: (String) -> Unit,
    onOpenDockSlotAssign: (Int) -> Unit,
    onOpenAppActionMenu: (packageName: String, slotIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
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
        UiTokens.BottomDockInnerIconSize
    } else {
        UiTokens.BottomDockInnerIconSizeCompact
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

    val baseWiggleDegState: State<Float> = if (isEditMode) {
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
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        AnimatedVisibility(visible = isEditMode) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clickable { onExitEditMode() }
                    .testTag("dock_edit_mode_banner")
            ) {
                Text(
                    text = "EDIT DOCK • Drag to swap • Tap × to remove • Done",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val fixedDockWidth = maxWidth.coerceAtMost(UiTokens.BottomDockMaxWidth)
            val maxSlotIcon = ((fixedDockWidth - UiTokens.BottomDockHorizontalPadding * 2 - 17.dp) / (activeSlotCount + 1) - 4.dp)
                .coerceAtLeast(32.dp)
            val iconSize = minOf(baseIconSize, maxSlotIcon)
            val iconSizePx = with(density) { iconSize.toPx() }
            val appIconInnerSize = minOf(baseAppIconInnerSize, (iconSize - 14.dp).coerceAtLeast(20.dp))

            val dockShape = RoundedCornerShape(22.dp)
            val appsBtnShape = RoundedCornerShape(14.dp)
            Surface(
                shape = dockShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isEditMode) 1.75.dp else 1.35.dp,
                    brush = Brush.linearGradient(
                        colors = if (isEditMode) {
                            listOf(
                                InfinityColors.AuroraCyan,
                                InfinityColors.AuroraMagenta
                            )
                        } else {
                            listOf(
                                InfinityColors.GlassRimHighlight,
                                InfinityColors.AuroraCyan.copy(alpha = 0.42f),
                                InfinityColors.AuroraViolet.copy(alpha = 0.36f),
                                InfinityColors.AuroraMagenta.copy(alpha = 0.28f)
                            )
                        }
                    )
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .testTag("secondary_bottom_dock_bar")
                    .width(fixedDockWidth)
                    .height(UiTokens.BottomDockHeight)
                    .clip(dockShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceTop,
                                InfinityColors.GlassSurfaceBottom
                            )
                        )
                    )
                    .pointerInput(isEditMode) {
                        if (isEditMode) {
                            detectTapGestures { /* absorb taps inside capsule background */ }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = UiTokens.BottomDockHorizontalPadding,
                            vertical = UiTokens.BottomDockVerticalPadding
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left rounded-square glossy navy-indigo Apps drawer squircle button matching photo
                    val appsAccent = InfinityColors.AuroraCyan
                    Surface(
                        shape = appsBtnShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 1.65.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    appsAccent,
                                    InfinityColors.AuroraMagenta.copy(alpha = 0.85f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .size(iconSize)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            appsAccent.copy(alpha = if (isDrawerOpen) 0.50f else 0.32f),
                                            Color.Transparent
                                        ),
                                        radius = size.minDimension * 0.72f
                                    )
                                )
                            }
                            .clip(appsBtnShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isDrawerOpen) {
                                        listOf(
                                            appsAccent.copy(alpha = 0.85f),
                                            InfinityColors.AuroraViolet.copy(alpha = 0.75f)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFF283655),
                                            Color(0xFF131B2E)
                                        )
                                    }
                                )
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
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = "App Drawer",
                                tint = Color.White,
                                modifier = Modifier.size((appIconInnerSize - 3.dp).coerceAtLeast(22.dp))
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .width(1.2.dp)
                            .height(32.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        InfinityColors.GlassRimHighlight,
                                        InfinityColors.AuroraCyan.copy(alpha = 0.42f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Configurable circular app shortcut slots (2..6, default 5) distributed evenly across fixed dock bar width.
                    // Pointer input runs on this stationary Row so slot hit-testing bounds never drift with icon translation.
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
                                if (onBottom) accent else InfinityColors.Success
                            } else null
                            val isDraggingThis = isEditMode && draggingSlotIdx == slotIdx
                            val isHoldingThis = !isEditMode && holdingSlotIdx == slotIdx && holdProgress > 0.02f

                            // Stationary anchor Box: records true resting bounds in the Row without drag offset.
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

                                // Subtle slot drop target ring visible underneath the dragged icon
                                if (isDraggingThis) {
                                    Box(
                                        modifier = Modifier
                                            .size(iconSize)
                                            .clip(slotShape)
                                            .border(
                                                width = 1.5.dp,
                                                color = accent.copy(alpha = 0.55f),
                                                shape = slotShape
                                            )
                                    )
                                }

                                val squircleBorderBrush = when {
                                    isHoldingThis || isDraggingThis -> Brush.linearGradient(
                                        listOf(Color.White, accent, InfinityColors.AuroraMagenta)
                                    )
                                    targetCueColor != null -> Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.72f),
                                            targetCueColor.copy(alpha = 0.88f),
                                            InfinityColors.GlassRimShadow
                                        )
                                    )
                                    app != null -> Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.55f),
                                            InfinityColors.GlassRimHighlight,
                                            InfinityColors.GlassRimShadow
                                        )
                                    )
                                    else -> Brush.linearGradient(
                                        listOf(
                                            InfinityColors.GlassRimHighlight,
                                            InfinityColors.HairlineBorder.copy(alpha = 0.72f)
                                        )
                                    )
                                }

                                Surface(
                                    shape = slotShape,
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        width = when {
                                            isHoldingThis -> 2.dp
                                            isDraggingThis -> 2.dp
                                            targetCueColor != null -> 1.6.dp
                                            app != null -> 1.35.dp
                                            else -> 1.dp
                                        },
                                        brush = squircleBorderBrush
                                    ),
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
                                        .background(
                                            Brush.linearGradient(
                                                colors = if (app != null) {
                                                    listOf(
                                                        Color(0xFF283756),
                                                        Color(0xFF141D33)
                                                    )
                                                } else {
                                                    listOf(
                                                        InfinityColors.GlassSurfaceTop,
                                                        InfinityColors.GlassSurfaceBottom
                                                    )
                                                },
                                                start = Offset.Zero,
                                                end = Offset(120f, 120f)
                                            )
                                        )
                                        .drawBehind {
                                            if (app != null) {
                                                // Top glossy specular highlight arc across populated squircle
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = 0.28f),
                                                            Color.Transparent
                                                        ),
                                                        center = Offset(size.width * 0.35f, size.height * 0.18f),
                                                        radius = size.minDimension * 0.68f
                                                    )
                                                )
                                            }
                                        }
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
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val iconBitmap = remember(app.packageName, app.icon) {
                                                app.icon?.let { drawableToImageBitmap(it) }
                                            }
                                            if (iconBitmap != null) {
                                                Image(
                                                    bitmap = iconBitmap,
                                                    contentDescription = app.label,
                                                    modifier = Modifier
                                                        .size(appIconInnerSize)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.SportsEsports,
                                                    contentDescription = app.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size((appIconInnerSize - 6.dp).coerceAtLeast(16.dp))
                                                )
                                            }
                                            if (targetCueColor != null && !isEditMode) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(3.5.dp)
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(targetCueColor)
                                                        .border(1.dp, InfinityColors.SpaceBase, CircleShape)
                                                )
                                            }
                                        }
                                    } else if (isEditMode) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Pin App to Slot ${slotIdx + 1}",
                                                tint = InfinityColors.TextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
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
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val assignSlot = coord.appDrawerAssigningDockSlot
    val isControllerFocused = coord.appDrawerControllerFocused
    val dockSlots = uiState.settings.bottomDockPackages
    val searchQuery = coord.appDrawerSearchQuery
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

    Surface(
        color = InfinityColors.SpaceBase.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        border = BorderStroke(1.25.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InfinityColors.SurfaceObsidian)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (assignSlot != null) {
                            "Pin App to Dock Slot ${assignSlot + 1}"
                        } else {
                            "App Drawer"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = if (assignSlot != null) {
                            "Tap or press Confirm on an app to assign shortcut"
                        } else {
                            "${visibleApps.size} apps • Long-press or Y for display & dock options"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isControllerFocused) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "SEL / B Close",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier
                        .size(32.dp)
                        .focusProperties { canFocus = false }
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close App Drawer", tint = InfinityColors.TextSecondary)
                }
            }

            // Search bar
            ControllerSearchBar(
                fieldId = "app_drawer_search",
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search installed apps...",
                activeTextEditId = coord.activeTextEditId,
                onBeginEdit = onBeginTextEdit,
                onEndEdit = onEndTextEdit,
                isFocused = isControllerFocused && coord.pageSearchBarFocused,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                onTouchInput = onTouchInput,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            )

            // Pinned & Favorites Strip
            if (pinnedOrFavApps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PINNED & FAVORITES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextMuted
                    )
                    val deduplicatedPinned = remember(pinnedOrFavApps) { pinnedOrFavApps.distinctBy { it.packageName } }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusProperties { canFocus = false }
                    ) {
                        items(
                            items = deduplicatedPinned,
                            key = { it.packageName },
                            contentType = { "pinned_app" }
                        ) { app ->
                            val dockSlot = dockSlots.indexOf(app.packageName).takeIf { it >= 0 }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InfinityColors.SurfaceObsidian,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .widthIn(min = 96.dp, max = 140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .focusProperties { canFocus = false }
                                    .combinedClickable(
                                        onClick = {
                                            if (assignSlot != null) {
                                                onAssignDockSlot(assignSlot, app.packageName)
                                            } else {
                                                onLaunchAppSmart(app.packageName)
                                            }
                                        },
                                        onLongClick = {
                                            onOpenAppActionMenu(app.packageName, dockSlot)
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val iconBitmap = remember(app.packageName, app.icon) {
                                        app.icon?.let { drawableToImageBitmap(it) }
                                    }
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = app.label,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(5.dp))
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
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            // All Apps Grid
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
                            "No installed launcher apps detected yet."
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
                    val deduplicatedVisible = remember(visibleApps) { visibleApps.distinctBy { it.packageName } }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns.coerceIn(4, 7)),
                        state = gridState,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .focusProperties { canFocus = false }
                    ) {
                        items(
                            items = deduplicatedVisible,
                            key = { it.packageName },
                            contentType = { "drawer_app" }
                        ) { app ->
                        val isSelected = isControllerFocused && app.packageName == effectiveSelectedPkg
                        val dockSlotIdx = dockSlots.indexOf(app.packageName).takeIf { it >= 0 }
                        val onBottom = resolveAppLaunchOnBottomScreen(app)

                        ConsoleFocusItem(
                            focusKey = app.packageName,
                            isSelected = isSelected,
                            isControllerMode = isControllerFocused,
                            accent = accent,
                            shape = RoundedCornerShape(10.dp),
                            focusedScale = 1.06f,
                            containerColor = InfinityColors.ObsidianContainer,
                            focusedContainerColor = InfinityColors.ObsidianElevated,
                            canAutoRequestFocus = false,
                            bringIntoViewOnFocus = true,
                            onFocused = { onSelectPackage(app.packageName) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                                .combinedClickable(
                                    onClick = {
                                        onSelectPackage(app.packageName)
                                        if (assignSlot != null) {
                                            onAssignDockSlot(assignSlot, app.packageName)
                                        } else {
                                            onLaunchAppSmart(app.packageName)
                                        }
                                    },
                                    onLongClick = {
                                        onOpenAppActionMenu(app.packageName, dockSlotIdx ?: assignSlot)
                                    }
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val iconBitmap = remember(app.packageName, app.icon) {
                                            app.icon?.let { drawableToImageBitmap(it) }
                                        }
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = InfinityColors.SurfaceElevated,
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SportsEsports,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (uiState.isDualScreenActive) {
                                            Text(
                                                text = if (onBottom) "BTM" else "TOP",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (onBottom) accent else InfinityColors.Success
                                            )
                                        }
                                        if (dockSlotIdx != null) {
                                            Text(
                                                text = "D${dockSlotIdx + 1}",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = InfinityColors.Warning
                                            )
                                        }
                                    }
                                }

                                if (app.isFavorite) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Favorite",
                                        tint = Color(0xFFF43F5E),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(12.dp)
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
    dockSlotCount: Int = UiTokens.DEFAULT_DOCK_SLOTS,
    isDualScreenActive: Boolean,
    isControllerFocused: Boolean,
    focusedIndex: Int,
    contextSlotIndex: Int?,
    onExecuteAction: (AndroidAppInfo, AppQuickActionItem) -> Unit,
    onSetDockSlot: (slotIndex: Int, packageName: String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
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
            .background(Color.Black.copy(alpha = 0.76f))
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
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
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
                // App Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val iconBitmap = remember(app.packageName, app.icon) {
                        app.icon?.let { drawableToImageBitmap(it) }
                    }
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

                // Direct 5 Dock Slot Picker Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Dock:",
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

                // Quick Action Rows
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
