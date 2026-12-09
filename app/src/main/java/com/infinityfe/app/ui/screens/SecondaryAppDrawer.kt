package com.infinityfe.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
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
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DEFAULT_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.normalizeBottomDockSlots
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
import kotlin.math.roundToInt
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
            delay(180L)
            val start = System.currentTimeMillis()
            while (holdingSlotIdx >= 0 && !isEditMode) {
                val frac = ((System.currentTimeMillis() - start).toFloat() / 1820f).coerceIn(0f, 1f)
                holdProgress = frac
                if (frac >= 1f) break
                delay(16L)
            }
        } else {
            holdProgress = 0f
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "dockEditWiggle")
    val baseWiggleDeg by infiniteTransition.animateFloat(
        initialValue = -3.6f,
        targetValue = 3.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dockWiggleAngle"
    )

    val slotCentersPx = remember(activeSlotCount) { mutableStateMapOf<Int, Float>() }
    var draggingSlotIdx by remember { mutableIntStateOf(-1) }
    var dragTranslationX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isEditMode) {
        if (!isEditMode) {
            draggingSlotIdx = -1
            dragTranslationX = 0f
        }
    }

    val currentOnExitEdit by rememberUpdatedState(onExitEditMode)
    val currentOnSwapSlots by rememberUpdatedState(onSwapDockSlots)
    val currentOnDockInteract by rememberUpdatedState(onDockInteraction)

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
                    Modifier
                }
            )
            .pointerInput(isDrawerOpen, isEditMode, onHideDock != null) {
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (!isEditMode && accumulatedDrag < -28f && !isDrawerOpen) {
                            accumulatedDrag = 0f
                            onDockInteraction()
                            onOpenAppDrawerSwipeUp()
                        } else if (!isEditMode && accumulatedDrag > 26f && onHideDock != null) {
                            accumulatedDrag = 0f
                            onHideDock()
                        }
                    }
                )
            }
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
            val appIconInnerSize = minOf(baseAppIconInnerSize, (iconSize - 14.dp).coerceAtLeast(20.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = if (isEditMode) 1.5.dp else 1.dp,
                    color = accent.copy(alpha = if (isEditMode) 0.85f else 0.45f)
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .testTag("secondary_bottom_dock_bar")
                    .width(fixedDockWidth)
                    .height(UiTokens.BottomDockHeight)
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
                    // Circular Apps drawer button (icon only)
                    Surface(
                        shape = CircleShape,
                        color = if (isDrawerOpen) accent else InfinityColors.SurfaceElevated,
                        border = BorderStroke(1.5.dp, if (isDrawerOpen) accent else accent.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .size(iconSize)
                            .clip(CircleShape)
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
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "App Drawer",
                                tint = if (isDrawerOpen) InfinityColors.SpaceBase else accent,
                                modifier = Modifier.size((appIconInnerSize - 6.dp).coerceAtLeast(22.dp))
                            )
                        }
                    }

                    VerticalDivider(
                        thickness = 1.dp,
                        color = InfinityColors.BorderSubtle,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .height(30.dp)
                    )

                    // Configurable circular app shortcut slots (2..6, default 5) distributed evenly across fixed dock bar width
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                for (slotIdx in 0 until activeSlotCount) {
                    val pkg = normalizedSlots[slotIdx]
                    val app = pkg.takeIf { it.isNotBlank() }?.let { appsByPkg[it] }
                    val targetCueColor = if (app != null && isDualScreenActive) {
                        val onBottom = resolveAppLaunchOnBottomScreen(app)
                        if (onBottom) accent else InfinityColors.Success
                    } else null
                    val isDraggingThis = isEditMode && draggingSlotIdx == slotIdx
                    val wiggleAngle = when {
                        !isEditMode -> 0f
                        isDraggingThis -> 0f
                        slotIdx % 2 == 0 -> baseWiggleDeg
                        else -> -baseWiggleDeg
                    }
                    val currentApp by rememberUpdatedState(app)
                    val currentOnLaunch by rememberUpdatedState(onLaunchAppSmart)
                    val currentOnAssign by rememberUpdatedState(onOpenDockSlotAssign)
                    val currentOnEnterEdit by rememberUpdatedState(onEnterEditMode)

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(iconSize)
                            .zIndex(if (isDraggingThis) 10f else 0f)
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInParent()
                                slotCentersPx[slotIdx] = (b.left + b.right) * 0.5f
                            }
                            .offset {
                                IntOffset(
                                    x = if (isDraggingThis) dragTranslationX.roundToInt() else 0,
                                    y = 0
                                )
                            }
                            .graphicsLayer {
                                rotationZ = wiggleAngle
                                val dragScale = if (isDraggingThis) 1.12f else 1f
                                scaleX = dragScale
                                scaleY = dragScale
                            }
                    ) {
                        val isHoldingThis = !isEditMode && holdingSlotIdx == slotIdx && holdProgress > 0.02f
                        Surface(
                            shape = CircleShape,
                            color = if (app != null) InfinityColors.SurfaceCard else InfinityColors.SurfaceElevated.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = when {
                                    isHoldingThis -> 2.dp
                                    isDraggingThis -> 2.dp
                                    targetCueColor != null -> 1.5.dp
                                    else -> 1.dp
                                },
                                color = when {
                                    isHoldingThis -> accent
                                    isDraggingThis -> accent
                                    targetCueColor != null -> targetCueColor.copy(alpha = 0.80f)
                                    app != null -> InfinityColors.BorderSubtle
                                    else -> InfinityColors.BorderSubtle.copy(alpha = 0.45f)
                                }
                            ),
                            modifier = Modifier
                                .size(iconSize)
                                .clip(CircleShape)
                                .focusProperties { canFocus = false }
                                .then(
                                    if (!isEditMode) {
                                        Modifier.pointerInput(slotIdx) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                currentOnDockInteract()
                                                holdingSlotIdx = slotIdx
                                                val slop = viewConfiguration.touchSlop
                                                var releasedEarly = false
                                                var movedTooFar = false
                                                try {
                                                    val timedOut = withTimeoutOrNull(2000L) {
                                                        while (true) {
                                                            val event = awaitPointerEvent()
                                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                                ?: event.changes.firstOrNull()
                                                            if (change == null || !change.pressed) {
                                                                releasedEarly = true
                                                                break
                                                            }
                                                            if ((change.position - down.position).getDistance() > slop) {
                                                                movedTooFar = true
                                                                break
                                                            }
                                                        }
                                                    } == null

                                                    if (timedOut) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        currentOnEnterEdit()
                                                        while (true) {
                                                            val event = awaitPointerEvent()
                                                            event.changes.forEach { it.consume() }
                                                            if (event.changes.none { it.pressed }) break
                                                        }
                                                    } else if (releasedEarly && !movedTooFar) {
                                                        val target = currentApp
                                                        if (target != null) {
                                                            currentOnLaunch(target.packageName)
                                                        } else {
                                                            currentOnAssign(slotIdx)
                                                        }
                                                    }
                                                } finally {
                                                    if (holdingSlotIdx == slotIdx) {
                                                        holdingSlotIdx = -1
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Modifier
                                            .pointerInput(slotIdx, activeSlotCount) {
                                                var activeDragSlot = slotIdx
                                                detectHorizontalDragGestures(
                                                    onDragStart = {
                                                        activeDragSlot = slotIdx
                                                        draggingSlotIdx = slotIdx
                                                        dragTranslationX = 0f
                                                        currentOnDockInteract()
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    },
                                                    onDragEnd = {
                                                        draggingSlotIdx = -1
                                                        dragTranslationX = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggingSlotIdx = -1
                                                        dragTranslationX = 0f
                                                    },
                                                    onHorizontalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        currentOnDockInteract()
                                                        dragTranslationX += dragAmount
                                                        val curCenter = slotCentersPx[activeDragSlot] ?: return@detectHorizontalDragGestures
                                                        val virtualCenter = curCenter + dragTranslationX
                                                        val nearest = slotCentersPx.entries
                                                            .filter { it.key in 0 until activeSlotCount }
                                                            .minByOrNull { abs(it.value - virtualCenter) }
                                                        if (nearest != null && nearest.key != activeDragSlot) {
                                                            val pitch = abs(nearest.value - curCenter)
                                                            if (abs(virtualCenter - curCenter) >= pitch * 0.45f) {
                                                                val targetSlot = nearest.key
                                                                val deltaCenters = nearest.value - curCenter
                                                                currentOnSwapSlots(activeDragSlot, targetSlot)
                                                                activeDragSlot = targetSlot
                                                                draggingSlotIdx = targetSlot
                                                                dragTranslationX -= deltaCenters
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                            .clickable {
                                                currentOnDockInteract()
                                                if (currentApp == null) {
                                                    currentOnAssign(slotIdx)
                                                }
                                            }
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
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = app.label,
                                            tint = accent,
                                            modifier = Modifier.size((appIconInnerSize - 6.dp).coerceAtLeast(16.dp))
                                        )
                                    }
                                    if (targetCueColor != null && !isEditMode) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(targetCueColor)
                                                .border(1.dp, InfinityColors.SpaceBase, CircleShape)
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Pin App to Slot ${slotIdx + 1}",
                                        tint = InfinityColors.TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (isEditMode && app != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .zIndex(12f)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        currentOnDockInteract()
                                        onClearDockSlot(slotIdx)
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
                        items(deduplicatedPinned, key = { "fav_${it.packageName}" }) { app ->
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
                        items(deduplicatedVisible, key = { "drawer_app_${it.packageName}" }) { app ->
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
                        val rowScale by animateFloatAsState(
                            targetValue = if (isFocused) 1.015f else 1f,
                            animationSpec = ConsoleMotion.FocusSpring,
                            label = "quickActionRowScale"
                        )
                        val rowBg by animateColorAsState(
                            targetValue = if (isFocused) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "quickActionRowBg"
                        )
                        val rowBorder by animateColorAsState(
                            targetValue = if (isFocused) accent else InfinityColors.BorderSubtle,
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "quickActionRowBorder"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rowBg,
                            border = BorderStroke(
                                width = if (isFocused) 1.5.dp else 1.dp,
                                color = rowBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = rowScale
                                    scaleY = rowScale
                                }
                                .clip(RoundedCornerShape(10.dp))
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
