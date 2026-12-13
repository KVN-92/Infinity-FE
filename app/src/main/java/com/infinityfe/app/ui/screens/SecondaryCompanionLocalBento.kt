package com.infinityfe.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.consoleEncyclopediaFor
import com.infinityfe.app.ui.components.ConsoleSilhouette
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import java.util.Locale

private data class CompanionConsoleCardSnapshot(
    val targetId: String,
    val silhouetteId: String,
    val kind: ConsoleTileKind,
    val gameCount: Int,
    val entry: com.infinityfe.app.display.ConsoleEncyclopediaEntry
)

@Composable
internal fun CompanionConsoleOverview(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val console = uiState.highlightedConsole
    val targetId = console?.id ?: ALL_GAMES_FOLDER_ID
    val fallbackName = when {
        console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> "All Games"
        else -> console.displayName
    }
    val gameCount = when {
        console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> uiState.allGamesCount
        else -> console.gameCount
    }
    val entry = remember(targetId, fallbackName) {
        consoleEncyclopediaFor(platformId = targetId, fallbackName = fallbackName)
    }
    val cardSnapshot = remember(targetId, console?.silhouetteId, console?.kind, gameCount, entry) {
        CompanionConsoleCardSnapshot(
            targetId = targetId,
            silhouetteId = console?.silhouetteId ?: ALL_GAMES_FOLDER_ID,
            kind = console?.kind ?: ConsoleTileKind.ALL_GAMES_FOLDER,
            gameCount = gameCount,
            entry = entry
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.24f),
                        InfinityColors.ObsidianBase.copy(alpha = 0.94f),
                        InfinityColors.ObsidianBase
                    )
                )
            )
            .focusProperties { canFocus = false }
            .testTag("companion_console_encyclopedia")
    ) {
        AnimatedContent(
            targetState = cardSnapshot,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            modifier = Modifier.fillMaxSize(),
            label = "companionConsoleEncyclopediaCrossfade"
        ) { state ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Console Header Card: Emblem + Full Name + Game Count
                InfinityCard(
                    accent = accent,
                    isHighlighted = true,
                    cornerRadius = 15.dp,
                    containerColor = InfinityColors.SmokedGlassTop,
                    containerBottomColor = InfinityColors.SmokedGlassBottom,
                    restingBorderColor = InfinityColors.TopLitGlassEdge,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenConsole(state.targetId) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                            border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(68.dp)
                                .height(50.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                            ) {
                                ConsoleSilhouette(
                                    consoleId = state.silhouetteId,
                                    accentColor = accent,
                                    isFocused = true,
                                    kind = state.kind,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.entry.name,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = InfinityDisplayFont
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            CompanionBadge(
                                text = "${String.format(Locale.US, "%,d", state.gameCount)} ${if (state.gameCount == 1) "Game" else "Games"}",
                                color = accent,
                                filled = true
                            )
                        }
                    }
                }

                // 2. Manufacturer & Release Date Smoked-Glass Spec Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ConsoleFactPillCard(
                        icon = Icons.Rounded.Business,
                        label = "MANUFACTURER",
                        value = state.entry.manufacturer,
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                    ConsoleFactPillCard(
                        icon = Icons.Rounded.CalendarMonth,
                        label = "RELEASE DATE",
                        value = state.entry.releaseDate,
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3. Historical Console Description Card
                InfinityCard(
                    accent = accent,
                    cornerRadius = 15.dp,
                    containerColor = InfinityColors.SmokedGlassTop,
                    containerBottomColor = InfinityColors.SmokedGlassBottom,
                    restingBorderColor = InfinityColors.TopLitGlassEdge,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (state.entry.isSystemHardware) "CONSOLE OVERVIEW" else "SHELF OVERVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.8.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = state.entry.description,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = InfinityColors.TextPrimary.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleFactPillCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    InfinityCard(
        accent = accent,
        cornerRadius = 13.dp,
        containerColor = InfinityColors.SmokedGlassTop,
        containerBottomColor = InfinityColors.SmokedGlassBottom,
        restingBorderColor = InfinityColors.TopLitGlassEdge,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 9.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextMuted
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = InfinityColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CompanionAndroidFolderOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .focusProperties { canFocus = false },
        contentAlignment = Alignment.Center
    ) {
        InfinityCard(
            accent = accent,
            cornerRadius = 16.dp,
            containerColor = InfinityColors.SmokedGlassTop,
            containerBottomColor = InfinityColors.SmokedGlassBottom,
            restingBorderColor = InfinityColors.TopLitGlassEdge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = folderTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    CompanionBadge(
                        text = "${apps.size} ${if (apps.size == 1) "App" else "Apps"}",
                        color = accent,
                        filled = true
                    )
                }

                if (selected != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val bitmap = rememberAppIconBitmap(selected.packageName, selected.icon)
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = selected.label,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = selected.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanionBadge(text = appDisplayModeLabel(selected), color = accent)
                                if (selected.launchCount > 0) {
                                    CompanionBadge(
                                        text = "Opened ${selected.launchCount}x",
                                        color = InfinityColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No Android apps in this collection yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                }
            }
        }
    }
}
