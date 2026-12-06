package com.infinityfe.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

private enum class AppFilterTab(val label: String) {
    GAMES("Games"),
    ALL("All Apps"),
    FAVORITES("Favorites"),
    HIDDEN("Hidden")
}

@Composable
fun AndroidAppsScreen(
    apps: List<AndroidAppInfo>,
    isDualScreenActive: Boolean,
    onRefresh: () -> Unit,
    onLaunchApp: (packageName: String, onBottomScreen: Boolean) -> Unit,
    onToggleFavorite: (packageName: String) -> Unit,
    onToggleHidden: (packageName: String) -> Unit,
    onTogglePinnedGame: (packageName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    var selectedTab by remember { mutableStateOf(AppFilterTab.GAMES) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(apps, selectedTab, search) {
        apps.filter { app ->
            val matchesTab = when (selectedTab) {
                AppFilterTab.GAMES -> app.isGame && !app.isHidden
                AppFilterTab.ALL -> !app.isHidden
                AppFilterTab.FAVORITES -> app.isFavorite && !app.isHidden
                AppFilterTab.HIDDEN -> app.isHidden
            }
            val matchesSearch = search.isBlank() ||
                app.label.contains(search, ignoreCase = true) ||
                app.packageName.contains(search, ignoreCase = true)
            matchesTab && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search installed Android apps & games...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = accent)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilterTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (selectedTab == AppFilterTab.GAMES) {
                        "No Android games detected. Switch to All Apps and tap Pin to mark any app as a game."
                    } else {
                        "No matching Android apps found."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    AndroidAppRow(
                        app = app,
                        accent = accent,
                        isDualScreenActive = isDualScreenActive,
                        onLaunchTop = { onLaunchApp(app.packageName, false) },
                        onLaunchBottom = { onLaunchApp(app.packageName, true) },
                        onToggleFavorite = { onToggleFavorite(app.packageName) },
                        onToggleHidden = { onToggleHidden(app.packageName) },
                        onTogglePinnedGame = { onTogglePinnedGame(app.packageName) }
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
    isDualScreenActive: Boolean,
    onLaunchTop: () -> Unit,
    onLaunchBottom: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleHidden: () -> Unit,
    onTogglePinnedGame: () -> Unit
) {
    val iconBitmap = remember(app.packageName, app.icon) {
        app.icon?.let(::drawableToBitmap)?.asImageBitmap()
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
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

            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (app.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (app.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onTogglePinnedGame, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pin as Game",
                    tint = if (app.isPinnedGame) accent else InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onToggleHidden, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (app.isHidden) "Unhide" else "Hide",
                    tint = InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (isDualScreenActive) {
                Button(
                    onClick = onLaunchTop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = InfinityColors.OledBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Top", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onLaunchBottom,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Open", fontWeight = FontWeight.Bold)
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
