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
                            brush = Brush.linearGradient(
                                colors = listOf(accent.copy(alpha = 0.26f * p), secondaryAccent.copy(alpha = 0.22f * p))
                            ),
                            style = Stroke(width = 4.5.dp.toPx())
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
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(InfinityColors.HairlineBorder, accent, p),
                                lerp(InfinityColors.HairlineBorder, secondaryAccent, p)
                            )
                        ),
                        style = Stroke(width = lerpFloat(1.dp.toPx(), 1.9.dp.toPx(), p))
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
    val unifiedAccent = accentOverride ?: InfinityColors.HolographicCyan
    val secondaryAccent = if (accentOverride != null && cornerSecondaryColor == InfinityColors.DefaultAccent) {
        InfinityColors.HolographicViolet
    } else {
        cornerSecondaryColor
    }
    val glass = remember(console.silhouetteId, console.accentHex) {
        com.infinityfe.app.ui.theme.platformGlassPalette(console.silhouetteId, console.accentHex)
    }
    val glowAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleGlowAlpha"
    )

    val cardRadius = if (compact) 14.dp else 18.dp
    val cardShape = RoundedCornerShape(cardRadius)

    Box(
        modifier = modifier
            .aspectRatio(0.76f)
            .drawBehind {
                val p = glowAlphaState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                unifiedAccent.copy(alpha = 0.34f * p),
                                secondaryAccent.copy(alpha = 0.28f * p)
                            )
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 5.5.dp.toPx())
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
                    val topColor = lerp(
                        Color(0xFF080A10).copy(alpha = 0.90f),
                        Color(0xFF0D111B).copy(alpha = 0.96f),
                        p
                    )
                    val bottomColor = lerp(
                        Color(0xFF0F131D).copy(alpha = 0.95f),
                        Color(0xFF151B28).copy(alpha = 0.98f),
                        p
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topColor, bottomColor)
                        )
                    )
                    // Crisp smoked-glass specular highlight across upper-left corner
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = lerpFloat(0.07f, 0.13f, p)),
                                Color.White.copy(alpha = lerpFloat(0.02f, 0.04f, p)),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width * 0.82f, size.height * 0.50f)
                        )
                    )
                    // Restrained studio spotlight behind authentic hardware colors
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = lerpFloat(0.04f, 0.08f, p)),
                                glass.rimGlow.copy(alpha = lerpFloat(0.05f, 0.14f, p)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.40f),
                            radius = size.minDimension * 0.68f
                        ),
                        radius = size.minDimension * 0.68f,
                        center = Offset(size.width * 0.5f, size.height * 0.40f)
                    )
                }
                .drawWithContent {
                    drawContent()
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    val smokedRimTop = lerp(Color(0xFF2A3244), glass.rimGlow, 0.26f)
                    val smokedRimBottom = Color(0xFF181D29)
                    val borderBrush = if (p > 0.3f) {
                        Brush.linearGradient(
                            colors = listOf(
                                lerp(smokedRimTop, unifiedAccent, p),
                                lerp(smokedRimBottom, secondaryAccent, p)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                smokedRimTop.copy(alpha = 0.78f),
                                smokedRimBottom.copy(alpha = 0.62f)
                            )
                        )
                    }
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = cr,
                        style = Stroke(width = lerpFloat(1.15.dp.toPx(), 2.1.dp.toPx(), p))
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onDoubleClick = onDoubleClickOrOpen
                )
        ) {
            val pad = if (compact) 8.dp else 11.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = pad, vertical = if (compact) 8.dp else 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 1.dp else 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ConsoleSilhouette(
                        consoleId = console.silhouetteId,
                        accentColor = glass.rimGlow,
                        isFocused = isSelected,
                        kind = console.kind,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (compact) 6.dp else 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
                ) {
                    Text(
                        text = formatShowcaseConsoleTitle(console),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = com.infinityfe.app.ui.theme.InfinityDisplayFont,
                            fontSize = if (compact) 12.5.sp else 15.5.sp,
                            lineHeight = if (compact) 15.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            shadow = Shadow(
                                color = InfinityColors.OledBlack.copy(alpha = 0.72f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 6f
                            )
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = formatShowcaseGameCount(console),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 10.5.sp else 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Medium,
                        color = InfinityColors.TextSecondary.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun formatShowcaseConsoleTitle(console: ConsoleTileInfo): String {
    if (console.kind != ConsoleTileKind.ROM_PLATFORM) {
        return console.displayName.uppercase()
    }
    val raw = console.displayName.trim()
    val short = console.shortName.trim()
    return when {
        short.equals("PS2", ignoreCase = true) ||
            short.equals("PSP", ignoreCase = true) ||
            short.equals("PS1", ignoreCase = true) ||
            short.equals("PS3", ignoreCase = true) ||
            short.equals("SNES", ignoreCase = true) ||
            short.equals("NES", ignoreCase = true) ||
            short.equals("N64", ignoreCase = true) ||
            short.equals("GBA", ignoreCase = true) ||
            short.equals("GBC", ignoreCase = true) ||
            short.equals("GB", ignoreCase = true) ||
            short.equals("NDS", ignoreCase = true) -> short.uppercase()
        raw.startsWith("Nintendo 3DS", ignoreCase = true) -> "NINTENDO 3DS"
        raw.startsWith("Nintendo DS", ignoreCase = true) -> "NINTENDO DS"
        raw.startsWith("Nintendo ", ignoreCase = true) -> raw.removePrefix("Nintendo ").uppercase()
        raw.startsWith("Sony ", ignoreCase = true) -> raw.removePrefix("Sony ").uppercase()
        raw.startsWith("Sega ", ignoreCase = true) -> raw.removePrefix("Sega ").uppercase()
        raw.startsWith("Microsoft ", ignoreCase = true) -> raw.removePrefix("Microsoft ").uppercase()
        raw.length <= 16 -> raw.uppercase()
        short.isNotBlank() -> short.uppercase()
        else -> raw.uppercase()
    }
}

fun formatShowcaseGameCount(console: ConsoleTileInfo): String {
    if (console.kind == ConsoleTileKind.ANDROID_GAMES) {
        return "${console.gameCount} ${if (console.gameCount == 1) "app" else "apps"}"
    }
    return "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
}

fun formatConsoleCaptionSubtitle(console: ConsoleTileInfo): String = formatShowcaseGameCount(console)

@Composable
fun ConsoleCardCaption(
    console: ConsoleTileInfo,
    isFocused: Boolean,
    compact: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val unifiedAccent = accentOverride ?: InfinityColors.HolographicCyan
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
    ) {
        Text(
            text = formatShowcaseConsoleTitle(console),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = com.infinityfe.app.ui.theme.InfinityDisplayFont,
                fontSize = if (compact) 14.sp else 16.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = formatShowcaseGameCount(console),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = InfinityMonoFont,
            color = if (isFocused) unifiedAccent else InfinityColors.TextMuted,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
