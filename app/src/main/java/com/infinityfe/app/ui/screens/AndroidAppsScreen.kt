package com.infinityfe.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem

@Composable
fun AndroidAppsScreen(
    apps: List<AndroidAppInfo>,
    folderName: String,
    isCustomFolder: Boolean,
    selectedTab: AndroidAppFilterTab,
    searchQuery: String,
    selectedPackageName: String?,
    isControllerMode: Boolean,
    isDualScreenActive: Boolean,
    onSelectTab: (AndroidAppFilterTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectApp: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLaunchApp: (packageName: String, onBottomScreen: Boolean) -> Unit,
    onToggleFavorite: (packageName: String) -> Unit,
    modifier: Modifier = Modifier,
    activeTextEditId: String? = null,
    isSearchBarFocused: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val effectiveTab = if (selectedTab == AndroidAppFilterTab.FAVORITES) {
        AndroidAppFilterTab.FAVORITES
    } else {
        AndroidAppFilterTab.ALL
    }

    val filtered = remember(apps, effectiveTab, searchQuery) {
        apps.filter { app ->
            val matchesTab = when (effectiveTab) {
                AndroidAppFilterTab.FAVORITES -> app.isFavorite
                else -> true
            }
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
            matchesTab && matchesSearch
        }
    }

    val effectiveSelectedPkg = selectedPackageName?.takeIf { pkg -> filtered.any { it.packageName == pkg } }
        ?: filtered.firstOrNull()?.packageName
    val listState = rememberLazyListState()

    LaunchedEffect(effectiveSelectedPkg, filtered.size) {
        val idx = filtered.indexOfFirst { it.packageName == effectiveSelectedPkg }
        if (idx >= 0) {
            listState.smartCenterScrollToItem(idx)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShoulderBumperStepCap(
                    isLeft = true,
                    canStep = effectiveTab != AndroidAppFilterTab.ALL,
                    accent = accent,
                    glyphStyle = buttonGlyphStyle,
                    onStep = { onSelectTab(AndroidAppFilterTab.ALL) },
                    testTag = "android_apps_tab_lb"
                )
                ConsoleOsPill(
                    label = "All (${apps.size})",
                    selected = effectiveTab == AndroidAppFilterTab.ALL,
                    accent = accent,
                    onClick = {
                        onTouchInput()
                        onSelectTab(AndroidAppFilterTab.ALL)
                    }
                )
                ConsoleOsPill(
                    label = "Favorites",
                    selected = effectiveTab == AndroidAppFilterTab.FAVORITES,
                    accent = accent,
                    onClick = {
                        onTouchInput()
                        onSelectTab(AndroidAppFilterTab.FAVORITES)
                    }
                )
                ShoulderBumperStepCap(
                    isLeft = false,
                    canStep = effectiveTab != AndroidAppFilterTab.FAVORITES,
                    accent = accent,
                    glyphStyle = buttonGlyphStyle,
                    onStep = { onSelectTab(AndroidAppFilterTab.FAVORITES) },
                    testTag = "android_apps_tab_rb"
                )
            }
            if (!isControllerMode) {
                IconButton(
                    onClick = {
                        onTouchInput()
                        onRefresh()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(30.dp)
                        .focusProperties { canFocus = false }
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = accent, modifier = Modifier.size(16.dp))
                }
            }
        }

        AnimatedContent(
            targetState = filtered.isEmpty(),
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            label = "androidAppsEmptyVsList"
        ) { isEmpty ->
            if (isEmpty) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = when {
                            effectiveTab == AndroidAppFilterTab.FAVORITES ->
                                "No favorite items in $folderName yet."
                            isCustomFolder ->
                                "No apps in $folderName yet. Add apps from Settings › Android Apps & Games › Apps & Game Pinning."
                            else ->
                                "No Android games found. Pick apps from Settings › Android Apps & Games › Apps & Game Pinning."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            } else {
                val deduplicatedApps = remember(filtered) { filtered.distinctBy { it.packageName } }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = UiTokens.GameListFocusInset,
                        end = UiTokens.GameListFocusInset,
                        top = UiTokens.GameListVerticalPadding,
                        bottom = 26.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusProperties { canFocus = false }
                ) {
                    items(
                        items = deduplicatedApps,
                        key = { com.infinityfe.app.ui.components.LazyLayoutKeys.androidAppRow(it.packageName) },
                        contentType = { "android_app_row" }
                    ) { app ->
                        val isSelected = (!isControllerMode || !isSearchBarFocused) && app.packageName == effectiveSelectedPkg
                        AndroidAppRow(
                            app = app,
                            accent = accent,
                            isSelected = isSelected,
                            isControllerMode = isControllerMode,
                            isDualScreenActive = isDualScreenActive,
                            onRowClick = {
                                onTouchInput()
                                if (app.packageName == effectiveSelectedPkg && !isSearchBarFocused) {
                                    onLaunchApp(app.packageName, false)
                                } else {
                                    onSelectApp(app.packageName)
                                }
                            },
                            onLaunchTop = {
                                onTouchInput()
                                onLaunchApp(app.packageName, false)
                            },
                            onLaunchBottom = {
                                onTouchInput()
                                onLaunchApp(app.packageName, true)
                            },
                            onToggleFavorite = {
                                onTouchInput()
                                onToggleFavorite(app.packageName)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidAppRow(
    app: AndroidAppInfo,
    accent: Color,
    isSelected: Boolean,
    isControllerMode: Boolean,
    isDualScreenActive: Boolean,
    onRowClick: () -> Unit,
    onLaunchTop: () -> Unit,
    onLaunchBottom: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)

    ConsoleFocusItem(
        focusKey = app.packageName,
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = UiTokens.GameListFocusedScale,
        canAutoRequestFocus = false,
        bringIntoViewOnFocus = false,
        modifier = Modifier
            .padding(horizontal = UiTokens.GameListFocusInset)
            .testTag("android_app_row_${app.packageName}")
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = UiTokens.GameListRowHorizontalPadding,
                vertical = UiTokens.GameListRowVerticalPadding
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(InfinityColors.ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize().padding(3.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (app.isGame) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = accent
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (app.launchCount > 0) "${app.packageName} • Opened ${app.launchCount} ${if (app.launchCount == 1) "time" else "times"}" else app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isControllerMode) {
                if (app.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = InfinityColors.Danger,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Icon(
                        imageVector = if (app.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (app.isFavorite) InfinityColors.Danger else InfinityColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (isDualScreenActive) {
                    ConsoleOsActionButton(
                        label = "Top",
                        accent = accent,
                        primary = true,
                        compact = true,
                        onClick = onLaunchTop
                    )
                    ConsoleOsActionButton(
                        label = "Bottom",
                        accent = accent,
                        primary = false,
                        compact = true,
                        onClick = onLaunchBottom
                    )
                } else {
                    ConsoleOsActionButton(
                        label = "Open",
                        accent = accent,
                        primary = true,
                        compact = true,
                        onClick = onLaunchTop
                    )
                }
            }
        }
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

