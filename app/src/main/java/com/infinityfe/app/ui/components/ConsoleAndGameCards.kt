package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

@Composable
fun PlatformRail(
    platforms: List<PlatformWithCount>,
    selectedPlatformId: String?,
    onSelectPlatform: (String) -> Unit,
    showEmptyPlatforms: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visiblePlatforms = if (showEmptyPlatforms) {
        platforms
    } else {
        platforms.filter { it.gameCount > 0 }.ifEmpty { platforms.take(8) }
    }
    val listState = rememberLazyListState()
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current

    LaunchedEffect(selectedPlatformId, visiblePlatforms.size) {
        val idx = visiblePlatforms.indexOfFirst { it.platform.id == selectedPlatformId }
        if (idx >= 0) {
            listState.smartCenterScrollToItem(idx)
        }
    }

    val deduplicatedPlatforms = remember(visiblePlatforms) { visiblePlatforms.distinctBy { it.platform.id } }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(
            items = deduplicatedPlatforms,
            key = { it.platform.id },
            contentType = { "platform_strip_pill" }
        ) { item ->
            val selected = item.platform.id == selectedPlatformId
            val borderColor by animateColorAsState(
                targetValue = if (selected) accent else InfinityColors.HairlineBorder,
                animationSpec = ConsoleMotion.MicroColorSpec,
                label = "platBorder"
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) accent.copy(alpha = 0.16f) else InfinityColors.GlassSurfaceTop,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = borderColor
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectPlatform(item.platform.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else InfinityColors.TextMuted)
                    )
                    Text(
                        text = item.platform.shortName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (item.gameCount > 0) {
                        Text(
                            text = "${item.gameCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            color = if (selected) accent else InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed edge-to-edge game cover card with crisp thin single-tone accent focus ring
 * and soft outer halo. Full-color box art takes center stage on smoked obsidian surfaces.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCoverCard(
    game: GameEntity,
    platformShortName: String,
    @Suppress("UNUSED_PARAMETER") platformAccentHex: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "cardFocusProgress"
    )

    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val model = remember(artPath) { artworkModel(artPath) }
    val cardShape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .drawBehind {
                    val p = focusProgressState.value.coerceIn(0f, 1f)
                    if (p > 0.01f) {
                        val outline = cardShape.createOutline(size, layoutDirection, this)
                        drawOutline(
                            outline = outline,
                            color = accent.copy(alpha = 0.20f * p),
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                    }
                }
                .clip(cardShape)
                .background(InfinityColors.ObsidianElevated)
                .drawWithContent {
                    drawContent()
                    val p = focusProgressState.value.coerceIn(0f, 1f)
                    val outline = cardShape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = lerp(InfinityColors.HairlineBorder, accent, p),
                        style = Stroke(width = lerpFloat(1.dp.toPx(), 1.75.dp.toPx(), p))
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Tinted cyberpunk glass monogram fallback cover
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.tintedGlassTop(accent, focused = isSelected),
                                    InfinityColors.tintedGlassBottom(accent, secondaryAccent, focused = isSelected)
                                )
                            )
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InfinityColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (game.isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(InfinityColors.OledBlack.copy(alpha = 0.78f))
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = InfinityColors.Danger,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (game.playtimeSeconds > 0L) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InfinityColors.OledBlack.copy(alpha = 0.80f),
                    border = BorderStroke(0.75.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatPlaytime(game.playtimeSeconds),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontFamily = InfinityMonoFont,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }
        }

        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.1.sp),
            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleCard(
    console: ConsoleTileInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDoubleClickOrOpen: (() -> Unit)? = null,
    compact: Boolean = false,
    @Suppress("UNUSED_PARAMETER") maxPreviewCoverHeight: Dp = 96.dp,
    @Suppress("UNUSED_PARAMETER") isControllerMode: Boolean = false,
    @Suppress("UNUSED_PARAMETER") buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    accentOverride: Color? = null,
    cornerSecondaryColor: Color = LocalSecondaryAccentColor.current,
    modifier: Modifier = Modifier
) {
    val unifiedAccent = accentOverride ?: LocalAccentColor.current
    val secondaryAccent = if (accentOverride != null && cornerSecondaryColor == InfinityColors.DefaultAccent) {
        LocalSecondaryAccentColor.current
    } else {
        cornerSecondaryColor
    }
    val glowAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleGlowAlpha"
    )

    val cardRadius = 14.dp
    val cardShape = RoundedCornerShape(cardRadius)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                val p = glowAlphaState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        color = unifiedAccent.copy(alpha = 0.20f * p),
                        cornerRadius = cr,
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(cardShape)
                .drawBehind {
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lerp(
                                    InfinityColors.GlassSurfaceTop,
                                    InfinityColors.tintedGlassTop(unifiedAccent, focused = true),
                                    p
                                ),
                                lerp(
                                    InfinityColors.GlassSurfaceBottom,
                                    InfinityColors.tintedGlassBottom(unifiedAccent, unifiedAccent, focused = true),
                                    p
                                )
                            )
                        )
                    )
                }
                .drawWithContent {
                    drawContent()
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        color = lerp(InfinityColors.HairlineBorder, unifiedAccent, p),
                        cornerRadius = cr,
                        style = Stroke(width = lerpFloat(1.dp.toPx(), 1.75.dp.toPx(), p))
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onDoubleClick = onDoubleClickOrOpen
                )
        ) {
            val tightCard = compact
            val pad = if (tightCard) 7.dp else 10.dp
            val innerChamberShape = RoundedCornerShape(if (tightCard) 10.dp else 12.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Neutral dark OLED inner chamber framing console artwork
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(innerChamberShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.GlassInnerChamberTop,
                                    InfinityColors.GlassInnerChamberBottom
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) unifiedAccent.copy(alpha = 0.42f) else InfinityColors.HairlineBorder,
                            shape = innerChamberShape
                        )
                        .drawBehind {
                            if (isSelected) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            unifiedAccent.copy(alpha = 0.14f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.50f),
                                        radius = size.minDimension * 0.58f
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.50f),
                                    radius = size.minDimension * 0.58f
                                )
                            }
                        }
                        .padding(
                            horizontal = if (tightCard) 5.dp else 9.dp,
                            vertical = if (tightCard) 4.dp else 6.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ConsoleSilhouette(
                        consoleId = console.silhouetteId,
                        accentColor = unifiedAccent,
                        isFocused = isSelected,
                        kind = console.kind,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom Footer: Stadium shortName badge + tabular mono count pill
                val compactCount = when (console.kind) {
                    ConsoleTileKind.ALL_GAMES_FOLDER,
                    ConsoleTileKind.FAVORITES_FOLDER,
                    ConsoleTileKind.RECENT_FOLDER,
                    ConsoleTileKind.COLLECTIONS_FOLDER,
                    ConsoleTileKind.CONSOLES_FOLDER,
                    ConsoleTileKind.CONSOLE_CATEGORY,
                    ConsoleTileKind.CUSTOM_FOLDER -> if (tightCard) "${console.gameCount}" else (console.subtitle ?: "${console.gameCount}")
                    ConsoleTileKind.ANDROID_GAMES,
                    ConsoleTileKind.ROM_PLATFORM -> if (tightCard) {
                        "${console.gameCount}"
                    } else {
                        console.subtitle ?: "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (tightCard) 4.dp else 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (tightCard) 4.dp else 6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) unifiedAccent.copy(alpha = 0.18f) else InfinityColors.ObsidianElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) unifiedAccent.copy(alpha = 0.78f) else InfinityColors.HairlineBorder
                        ),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = console.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = if (tightCard) 6.dp else 9.dp,
                                vertical = 2.dp
                            )
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.ObsidianBase.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
                    ) {
                        Text(
                            text = compactCount,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            color = if (console.gameCount > 0) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = if (tightCard) 5.dp else 7.dp,
                                vertical = 2.dp
                            )
                        )
                    }
                }
            }
        }
    }
}

fun formatConsoleCaptionSubtitle(console: ConsoleTileInfo): String = when (console.kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER -> console.manufacturer.ifBlank { "Complete Library" }
    ConsoleTileKind.FAVORITES_FOLDER -> "Favorites"
    ConsoleTileKind.RECENT_FOLDER -> "Recently Played"
    ConsoleTileKind.COLLECTIONS_FOLDER -> "Collections"
    ConsoleTileKind.CONSOLES_FOLDER -> "All Systems"
    ConsoleTileKind.CONSOLE_CATEGORY -> console.manufacturer.ifBlank { "System Group" }
    ConsoleTileKind.ANDROID_GAMES -> "Android"
    ConsoleTileKind.CUSTOM_FOLDER -> "Custom Folder"
    ConsoleTileKind.ROM_PLATFORM -> if (console.releaseYear > 0 && console.manufacturer.isNotBlank()) {
        "${console.manufacturer} • ${console.releaseYear}"
    } else if (console.releaseYear > 0) {
        console.releaseYear.toString()
    } else {
        console.manufacturer.ifBlank { "Game Console" }
    }
}

@Composable
fun ConsoleCardCaption(
    console: ConsoleTileInfo,
    isFocused: Boolean,
    compact: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val unifiedAccent = accentOverride ?: LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val titleSize = if (compact) 14.5.sp else 17.sp
    val sublineSize = if (compact) 11.sp else 11.5.sp
    val sublineText = remember(console.kind, console.manufacturer, console.releaseYear) {
        formatConsoleCaptionSubtitle(console)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
    ) {
        Text(
            text = console.displayName,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = titleSize,
                lineHeight = titleSize * 1.12f,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                shadow = Shadow(
                    color = InfinityColors.OledBlack.copy(alpha = 0.90f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 6f
                )
            ),
            color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .width(if (isFocused) 28.dp else 16.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(if (isFocused) unifiedAccent else InfinityColors.HairlineBorder)
        )

        Text(
            text = sublineText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = InfinityMonoFont,
                fontSize = sublineSize,
                lineHeight = sublineSize * 1.18f,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = 0.45.sp,
                fontFeatureSettings = "tnum"
            ),
            color = if (isFocused) unifiedAccent else InfinityColors.TextMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
