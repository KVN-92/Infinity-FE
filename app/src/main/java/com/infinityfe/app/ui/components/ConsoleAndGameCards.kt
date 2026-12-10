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
import androidx.compose.ui.graphics.StrokeCap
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
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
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
            val platColor = DynamicPaletteExtractor.parseColorSafe(item.platform.accentHex, accent)
            val borderColor by animateColorAsState(
                targetValue = if (selected) platColor else InfinityColors.BorderSubtle,
                animationSpec = ConsoleMotion.MicroColorSpec,
                label = "platBorder"
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) platColor.copy(alpha = 0.22f) else InfinityColors.SurfaceObsidian,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectPlatform(item.platform.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(platColor)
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
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) platColor else InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCoverCard(
    game: GameEntity,
    platformShortName: String,
    platformAccentHex: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platAccent = remember(platformAccentHex, accent) {
        DynamicPaletteExtractor.parseColorSafe(platformAccentHex, accent)
    }
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "cardFocusProgress"
    )

    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val model = remember(artPath) { artworkModel(artPath) }
    val cardShape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(InfinityColors.SurfaceObsidian, InfinityColors.SurfaceCard, p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = cardShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(InfinityColors.BorderSubtle, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 2.5.dp.toPx(), p))
                )
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(9.dp))
                .background(InfinityColors.SurfaceElevated)
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Styled fallback monogram cover using platform color
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    platAccent.copy(alpha = 0.28f),
                                    InfinityColors.SurfaceObsidian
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
                            color = platAccent,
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
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (game.playtimeSeconds > 0L) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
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
                            fontSize = 9.sp,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(5.dp))
        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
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
    maxPreviewCoverHeight: Dp = 96.dp,
    isControllerMode: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    accentOverride: Color? = null,
    cornerSecondaryColor: Color = InfinityColors.AuroraMagenta,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = remember(console.accentHex, accent, accentOverride) {
        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    }
    val glowAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleGlowAlpha"
    )

    val cardRadius = 20.dp
    val cardShape = RoundedCornerShape(cardRadius)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                val glowAlpha = glowAlphaState.value.coerceIn(0f, 1f)
                if (glowAlpha > 0.01f) {
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    // Cyan-to-magenta outer neon aurora bloom + crisp dual-tone halo
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                platColor.copy(alpha = 0.28f * glowAlpha),
                                InfinityColors.AuroraViolet.copy(alpha = 0.24f * glowAlpha),
                                cornerSecondaryColor.copy(alpha = 0.28f * glowAlpha)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 12.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                platColor.copy(alpha = 0.52f * glowAlpha),
                                cornerSecondaryColor.copy(alpha = 0.48f * glowAlpha)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 5.dp.toPx())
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
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(InfinityColors.GlassSurfaceTop, InfinityColors.GlassSurfaceFocusedTop, p),
                                lerp(InfinityColors.GlassSurfaceBottom, InfinityColors.GlassSurfaceFocusedBottom, p)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }
                .drawWithContent {
                    drawContent()
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(InfinityColors.GlassRimHighlight, platColor, p),
                                lerp(InfinityColors.HairlineBorder, InfinityColors.AuroraViolet, p * 0.85f),
                                lerp(InfinityColors.HairlineBorder, cornerSecondaryColor, p)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = lerpFloat(1.3.dp.toPx(), 2.4.dp.toPx(), p))
                    )
                    if (p > 0.05f) {
                        // Top & bottom specular glass highlight flares
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.65f * p),
                                    platColor.copy(alpha = 0.85f * p),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.14f, 1.5.dp.toPx()),
                            end = Offset(size.width * 0.86f, 1.5.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    cornerSecondaryColor.copy(alpha = 0.85f * p),
                                    Color.White.copy(alpha = 0.55f * p),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.18f, size.height - 1.5.dp.toPx()),
                            end = Offset(size.width * 0.82f, size.height - 1.5.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Neon corner brackets drawn inline with focus progress alpha
                        val strokePx = 2.3.dp.toPx()
                        val lenPx = 15.dp.toPx().coerceAtMost(size.minDimension * 0.35f)
                        val inset = strokePx / 2f
                        val tlColor = platColor.copy(alpha = 0.92f * p)
                        val brColor = cornerSecondaryColor.copy(alpha = 0.92f * p)
                        // Top-Left
                        drawLine(tlColor, Offset(inset, inset), Offset(inset + lenPx, inset), strokePx, StrokeCap.Round)
                        drawLine(tlColor, Offset(inset, inset), Offset(inset, inset + lenPx), strokePx, StrokeCap.Round)
                        // Top-Right
                        drawLine(tlColor, Offset(size.width - inset, inset), Offset(size.width - inset - lenPx, inset), strokePx, StrokeCap.Round)
                        drawLine(tlColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + lenPx), strokePx, StrokeCap.Round)
                        // Bottom-Left
                        drawLine(brColor, Offset(inset, size.height - inset), Offset(inset + lenPx, size.height - inset), strokePx, StrokeCap.Round)
                        drawLine(brColor, Offset(inset, size.height - inset), Offset(inset, size.height - inset - lenPx), strokePx, StrokeCap.Round)
                        // Bottom-Right
                        drawLine(brColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - lenPx, size.height - inset), strokePx, StrokeCap.Round)
                        drawLine(brColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - lenPx), strokePx, StrokeCap.Round)
                    }
                }
                .combinedClickable(
                    onClick = onClick,
                    onDoubleClick = onDoubleClickOrOpen
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                platColor.copy(alpha = if (isSelected) 0.24f else 0.10f),
                                InfinityColors.GlassSurfaceTop.copy(alpha = 0.86f),
                                InfinityColors.GlassSurfaceBottom.copy(alpha = 0.94f)
                            )
                        )
                    )
            ) {
                val tightCard = compact
                val pad = if (tightCard) 7.dp else 10.dp
                val innerChamberShape = RoundedCornerShape(if (tightCard) 11.dp else 14.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Recessed Inner Rounded Glass Chamber around the 3D-lit Hardware Silhouette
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
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        platColor.copy(alpha = if (isSelected) 0.45f else 0.22f),
                                        cornerSecondaryColor.copy(alpha = if (isSelected) 0.35f else 0.14f)
                                    )
                                ),
                                shape = innerChamberShape
                            )
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            platColor.copy(alpha = if (isSelected) 0.42f else 0.20f),
                                            cornerSecondaryColor.copy(alpha = if (isSelected) 0.20f else 0.08f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        radius = size.minDimension * 0.58f
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                    radius = size.minDimension * 0.58f
                                )
                            }
                            .padding(
                                horizontal = if (tightCard) 5.dp else 9.dp,
                                vertical = if (tightCard) 4.dp else 6.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ConsoleSilhouette(
                            consoleId = console.silhouetteId,
                            accentColor = platColor,
                            isFocused = isSelected,
                            kind = console.kind,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Bottom Footer: Glowing stadium shortName pill paired with game count underneath the inner chamber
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
                            color = platColor.copy(alpha = if (isSelected) 0.34f else 0.22f),
                            border = BorderStroke(
                                width = 1.15.dp,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isSelected) 0.65f else 0.32f),
                                        platColor.copy(alpha = if (isSelected) 0.90f else 0.55f)
                                    )
                                )
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = console.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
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
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
                        ) {
                            Text(
                                text = compactCount,
                                style = MaterialTheme.typography.labelSmall,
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
        console.manufacturer.ifBlank { "Retro System" }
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
    val accent = LocalAccentColor.current
    val platColor = remember(console.accentHex, accent, accentOverride) {
        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    }
    val titleSize = if (compact) 14.5.sp else 17.5.sp
    val sublineSize = if (compact) 11.sp else 12.sp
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
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.25).sp,
                shadow = Shadow(
                    color = InfinityColors.OledBlack.copy(alpha = 0.94f),
                    offset = Offset(0f, 2f),
                    blurRadius = 8f
                )
            ),
            color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary.copy(alpha = 0.90f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .width(if (isFocused) 28.dp else 18.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(
                    if (isFocused) platColor.copy(alpha = 0.92f)
                    else InfinityColors.HairlineBorder.copy(alpha = 0.85f)
                )
        )

        Text(
            text = sublineText,
            fontFamily = InfinityMonoFont,
            fontSize = sublineSize,
            lineHeight = sublineSize * 1.18f,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
            letterSpacing = 0.45.sp,
            color = if (isFocused) platColor.copy(alpha = 0.95f) else InfinityColors.TextSecondary.copy(alpha = 0.80f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
