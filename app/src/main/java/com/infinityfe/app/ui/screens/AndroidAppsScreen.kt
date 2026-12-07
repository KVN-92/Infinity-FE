package com.infinityfe.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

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
    activeTextEditId: String? = null,
    isSearchBarFocused: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    modifier: Modifier = Modifier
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
            listState.animateScrollToItem(idx)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ControllerSearchBar(
                fieldId = "android_apps_search",
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search $folderName...",
                activeTextEditId = activeTextEditId,
                onBeginEdit = onBeginTextEdit,
                onEndEdit = onEndTextEdit,
                isFocused = isControllerMode && isSearchBarFocused,
                buttonGlyphStyle = buttonGlyphStyle,
                onTouchInput = onTouchInput,
                modifier = Modifier.weight(1f)
            )
            if (!isControllerMode) {
                IconButton(
                    onClick = {
                        onTouchInput()
                        onRefresh()
                    },
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = accent)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false },
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = effectiveTab == AndroidAppFilterTab.ALL,
                onClick = {
                    onTouchInput()
                    onSelectTab(AndroidAppFilterTab.ALL)
                },
                label = { Text("All (${apps.size})") },
                modifier = Modifier.focusProperties { canFocus = false }
            )
            FilterChip(
                selected = effectiveTab == AndroidAppFilterTab.FAVORITES,
                onClick = {
                    onTouchInput()
                    onSelectTab(AndroidAppFilterTab.FAVORITES)
                },
                label = { Text("Favorites") },
                modifier = Modifier.focusProperties { canFocus = false }
            )
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = when {
                        effectiveTab == AndroidAppFilterTab.FAVORITES ->
                            "No favorite items in $folderName yet."
                        isCustomFolder ->
                            "No apps in $folderName yet. Add apps from Settings › Emulators & Android › Android Games & Folders."
                        else ->
                            "No Android games found. Pick apps from Settings › Emulators & Android › Android Games & Folders."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .focusProperties { canFocus = false }
            ) {
                items(filtered, key = { it.packageName }) { app ->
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
    val iconBitmap = remember(app.packageName, app.icon) {
        app.icon?.let(::drawableToBitmap)?.asImageBitmap()
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceObsidian,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else InfinityColors.BorderSubtle),
        modifier = Modifier
            .testTag("android_app_row_${app.packageName}")
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .focusProperties { canFocus = false }
            .clickable(onClick = onRowClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(InfinityColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (app.isGame) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = accent
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (app.launchCount > 0) "${app.packageName} • ${app.launchCount} launches" else app.packageName,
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
                        tint = Color(0xFFF43F5E),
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
                        tint = if (app.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (isDualScreenActive) {
                    Button(
                        onClick = onLaunchTop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = InfinityColors.OledBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Text("Top", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onLaunchBottom,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Text("Bottom")
                    }
                } else {
                    Button(
                        onClick = onLaunchTop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = InfinityColors.OledBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Text("Open", fontWeight = FontWeight.Bold)
                    }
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

