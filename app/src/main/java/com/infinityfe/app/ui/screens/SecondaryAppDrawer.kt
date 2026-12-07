package com.infinityfe.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.components.ControllerSearchBar
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.normalizeBottomDockSlots
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.data.repository.resolveAppLaunchOnBottomScreen
import com.infinityfe.app.data.repository.visibleAppDrawerApps
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.AppQuickActionItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import com.infinityfe.app.ui.viewmodel.buildAppQuickActions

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

@OptIn(ExperimentalFoundationApi::class)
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
    onOpenAppActionMenu: (packageName: String, slotIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val normalizedSlots = remember(dockPackages) { normalizeBottomDockSlots(dockPackages) }
    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }

    Surface(
        color = InfinityColors.SurfaceObsidian,
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
            .pointerInput(isDrawerOpen) {
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (accumulatedDrag < -28f && !isDrawerOpen) {
                            accumulatedDrag = 0f
                            onOpenAppDrawerSwipeUp()
                        }
                    }
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = InfinityColors.BorderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Apps drawer button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDrawerOpen) accent else InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.dp, if (isDrawerOpen) accent else InfinityColors.BorderSubtle),
                    modifier = Modifier
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .focusProperties { canFocus = false }
                        .clickable { onToggleAppDrawer() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "App Drawer",
                            tint = if (isDrawerOpen) InfinityColors.OledBlack else accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Apps",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDrawerOpen) InfinityColors.OledBlack else InfinityColors.TextPrimary
                        )
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = InfinityColors.BorderSubtle,
                    modifier = Modifier.height(30.dp)
                )

                // 5 customizable favorite app slots
                for (slotIdx in 0 until BOTTOM_DOCK_SLOT_COUNT) {
                    val pkg = normalizedSlots[slotIdx]
                    val app = pkg.takeIf { it.isNotBlank() }?.let { appsByPkg[it] }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (app != null) InfinityColors.SurfaceElevated else InfinityColors.OledBlack.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (app != null) InfinityColors.BorderSubtle else InfinityColors.BorderSubtle.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .focusProperties { canFocus = false }
                            .combinedClickable(
                                onClick = {
                                    if (app != null) {
                                        onLaunchAppSmart(app.packageName)
                                    } else {
                                        onOpenDockSlotAssign(slotIdx)
                                    }
                                },
                                onLongClick = {
                                    if (app != null) {
                                        onOpenAppActionMenu(app.packageName, slotIdx)
                                    } else {
                                        onOpenDockSlotAssign(slotIdx)
                                    }
                                }
                            )
                    ) {
                        if (app != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val iconBitmap = remember(app.packageName, app.icon) {
                                        app.icon?.let { drawableToImageBitmap(it) }
                                    }
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = app.label,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = app.label,
                                            tint = accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isDualScreenActive) {
                                    val onBottom = resolveAppLaunchOnBottomScreen(app)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 3.dp, end = 2.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (onBottom) accent else InfinityColors.Success)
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
                                    modifier = Modifier.size(18.dp)
                                )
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
                gridState.animateScrollToItem(idx)
            }
        }
    }

    Surface(
        color = InfinityColors.OledBlack.copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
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
                    .padding(horizontal = 12.dp, vertical = 8.dp)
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
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusProperties { canFocus = false }
                    ) {
                        items(pinnedOrFavApps, key = { "fav_${it.packageName}" }) { app ->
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns.coerceIn(3, 6)),
                    state = gridState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .focusProperties { canFocus = false }
                ) {
                    items(visibleApps, key = { it.packageName }) { app ->
                        val isSelected = isControllerFocused && app.packageName == effectiveSelectedPkg
                        val dockSlotIdx = dockSlots.indexOf(app.packageName).takeIf { it >= 0 }
                        val onBottom = resolveAppLaunchOnBottomScreen(app)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) InfinityColors.SurfaceCard else InfinityColors.SurfaceObsidian,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else InfinityColors.BorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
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
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp),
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
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                            )
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = InfinityColors.SurfaceElevated,
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SportsEsports,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(22.dp)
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
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val actions = remember(app, isDualScreenActive, dockSlots, contextSlotIndex) {
        buildAppQuickActions(
            app = app,
            isDualScreen = isDualScreenActive,
            dockSlots = dockSlots,
            contextSlotIndex = contextSlotIndex
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .clickable { onDismiss() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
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
                    for (slot in 0 until BOTTOM_DOCK_SLOT_COUNT) {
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isFocused) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                            border = BorderStroke(
                                width = if (isFocused) 1.5.dp else 1.dp,
                                color = if (isFocused) accent else InfinityColors.BorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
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
