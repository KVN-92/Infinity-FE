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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
 * Authentic physical retail box-art aspect ratio (`width / height`) per platform.
 * Returns null for generic/unmapped platforms so callers can fall back to the
 * scraped cover image's natural aspect ratio.
 */
fun resolvePlatformBoxArtAspectRatio(platformId: String): Float? {
    val key = platformId.lowercase().trim()
        .replace("_", "")
        .replace("-", "")
        .replace(" ", "")
    return when (key) {
        // Square cases (Game Boy, DS/3DS, PS1/Dreamcast jewel cases, handheld square boxes)
        "gb", "gameboy",
        "gbc", "gameboycolor",
        "gba", "gameboyadvance",
        "nds", "ds", "dsi", "nintendods", "nintendodsi",
        "n3ds", "3ds", "nintendo3ds", "newnintendo3ds",
        "psx", "ps1", "psone", "playstation",
        "dreamcast", "dc", "segadreamcast",
        "pcengine", "pcenginecd", "tg16", "tgcd", "turbografx16", "turbografxcd", "supergrafx",
        "ngp", "ngpc", "neogeopocket", "neogeopocketcolor", "neogeocd",
        "wonderswan", "wonderswancolor", "wsc",
        "pokemini", "pokemonmini", "pico8" -> 1.0f

        // Wide horizontal rectangular cartridge boxes (N64, SNES, Virtual Boy)
        "n64", "n64dd", "nintendo64",
        "snes", "sfc", "sfam", "snesmsu1", "superfamicom", "supernintendo", "supernintendoentertainmentsystem",
        "satellaview", "sufami" -> 1.42f
        "virtualboy", "vb" -> 1.38f

        // Tall slim cases (Switch, PSP, NA Saturn/Sega CD longboxes)
        "switch", "ns", "nsw", "nintendoswitch" -> 0.62f
        "psp", "playstationportable" -> 0.58f
        "saturn", "segasaturn", "segacd", "megacd" -> 0.64f

        // Compact Blu-ray / modern vertical cases (PS3, PS4, PS5, Vita, FDS, Game Gear)
        "ps3", "playstation3" -> 0.80f
        "ps4", "playstation4", "ps5", "playstation5", "psvita", "vita", "playstationvita" -> 0.78f
        "fds", "famicomdisksystem" -> 0.86f
        "gamegear", "gg", "segagamegear" -> 0.82f
        "atarilynx", "lynx" -> 0.78f

        // Standard vertical DVD & cartridge cases (PS2, GC, Wii, Wii U, Xbox, NES, Genesis, etc.)
        "ps2", "playstation2",
        "gc", "ngc", "gamecube", "nintendogamecube",
        "wii", "nintendowii",
        "wiiu", "nintendowiiu",
        "xbox", "xbox360",
        "nes", "fc", "famicom", "nintendoentertainmentsystem",
        "megadrive", "genesis", "segagenesis", "segamegadrive",
        "mastersystem", "sms", "segamastersystem", "sg1000", "sega32x", "32x",
        "atari2600", "atari5200", "atari7800", "atarijaguar", "atarijaguarcd", "jaguar",
        "neogeo", "neogeoaes", "arcade", "mame", "fbneo", "naomi", "atomiswave",
        "3do", "cdi", "pcfx", "colecovision", "intellivision", "vectrex", "ngage" -> 0.71f

        else -> null
    }
}

/**
 * Resolves the display aspect ratio for a game card: authentic platform case shape first,
 * falling back to the decoded cover image's natural aspect ratio (or standard 0.71f portrait).
 */
fun resolveBoxArtAspectRatio(
    platformId: String,
    imageNaturalAspect: Float? = null
): Float {
    val platformRatio = resolvePlatformBoxArtAspectRatio(platformId)
    if (platformRatio != null) return platformRatio
    if (imageNaturalAspect != null && imageNaturalAspect.isFinite() && imageNaturalAspect > 0.1f) {
        return imageNaturalAspect.coerceIn(0.58f, 1.48f)
    }
    return 0.71f
}

/**
 * Full-bleed edge-to-edge game cover card with authentic console case shape, crisp thin
 * accent focus ring, and optional centering inside a uniform grid cell for mixed folders.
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
    centerInUniformCell: Boolean = false,
    fillCellBounds: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "cardFocusProgress"
    )

    val context = LocalContext.current
    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val model = remember(artPath, context) { artworkImageRequest(context, artPath, 220, 220) }
    var imageNaturalAspect by remember(artPath) { mutableStateOf<Float?>(null) }
    val boxAspect = remember(game.platformId, imageNaturalAspect) {
        resolveBoxArtAspectRatio(game.platformId, imageNaturalAspect)
    }
    val cardShape = RoundedCornerShape(12.dp)

    Column(
        modifier = if (fillCellBounds) modifier.fillMaxSize() else modifier,
        verticalArrangement = Arrangement.spacedBy(if (fillCellBounds) 4.dp else 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = when {
                fillCellBounds -> Modifier
                    .weight(1f)
                    .fillMaxWidth()
                centerInUniformCell -> Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                else -> Modifier.fillMaxWidth()
            },
            contentAlignment = Alignment.Center
        ) {
        val artBoxModifier = when {
            fillCellBounds -> {
                val safeAspect = boxAspect.coerceIn(0.58f, 1.48f)
                val trimmedMaxHeight = maxHeight * 0.92f
                val targetW = minOf(maxWidth, trimmedMaxHeight * safeAspect)
                val targetH = (targetW / safeAspect).coerceAtMost(trimmedMaxHeight)
                Modifier
                    .width(targetW)
                    .height(targetH)
            }
            centerInUniformCell -> {
                if (boxAspect >= 1f) {
                    Modifier.fillMaxWidth().aspectRatio(boxAspect)
                } else {
                    Modifier.fillMaxHeight().aspectRatio(boxAspect)
                }
            }
            else -> Modifier.fillMaxWidth().aspectRatio(boxAspect)
        }
        Box(
            modifier = artBoxModifier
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
                    onSuccess = { state ->
                        val d = state.result.drawable
                        if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                            imageNaturalAspect = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                        }
                    },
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
        }

        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (fillCellBounds) 11.sp else 12.sp,
                lineHeight = if (fillCellBounds) 13.5.sp else 15.sp,
                letterSpacing = 0.1.sp
            ),
            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            textAlign = if (centerInUniformCell || fillCellBounds) TextAlign.Center else TextAlign.Start,
            maxLines = 2,
            minLines = if (fillCellBounds) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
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
            .aspectRatio(1f)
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
                            center = Offset(size.width * 0.5f, size.height * 0.36f),
                            radius = size.minDimension * 0.62f
                        ),
                        radius = size.minDimension * 0.62f,
                        center = Offset(size.width * 0.5f, size.height * 0.36f)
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
            val padH = if (compact) 7.dp else 9.dp
            val padV = if (compact) 6.dp else 8.dp
            val showReleaseYear = console.kind == ConsoleTileKind.ROM_PLATFORM && console.releaseYear > 0
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 2.dp else 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ConsoleSilhouette(
                        consoleId = console.silhouetteId,
                        accentColor = glass.rimGlow,
                        isFocused = isSelected,
                        kind = console.kind,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (compact) 3.dp else 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp)
                ) {
                    AuthenticConsoleWordmark(
                        console = console,
                        compact = compact,
                        accentHint = glass.rimGlow,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showReleaseYear) {
                        Text(
                            text = "${console.releaseYear}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 9.sp else 10.5.sp,
                                lineHeight = if (compact) 11.sp else 12.sp,
                                letterSpacing = 0.8.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextMuted.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = formatShowcaseGameCount(console),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 9.5.sp else 11.sp,
                            lineHeight = if (compact) 11.5.sp else 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Medium,
                        color = InfinityColors.TextSecondary.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private data class AuthenticWordmarkSpec(
    val text: androidx.compose.ui.text.AnnotatedString,
    val fontFamily: androidx.compose.ui.text.font.FontFamily = InfinityDisplayFont,
    val fontWeight: FontWeight = FontWeight.ExtraBold,
    val fontStyle: androidx.compose.ui.text.font.FontStyle = androidx.compose.ui.text.font.FontStyle.Normal,
    val letterSpacingSp: Float = 0.45f,
    val sizeScale: Float = 1.0f
)

@Composable
fun AuthenticConsoleWordmark(
    console: ConsoleTileInfo,
    compact: Boolean,
    accentHint: Color,
    modifier: Modifier = Modifier
) {
    val spec = remember(console.id, console.silhouetteId, console.displayName, console.kind, accentHint) {
        buildAuthenticWordmarkSpec(console, accentHint)
    }
    val plainLength = spec.text.text.length
    val hasExplicitBreak = spec.text.text.contains('\n')
    val baseSp = when {
        compact && (plainLength > 24 || hasExplicitBreak) -> 10.8f
        compact && plainLength > 15 -> 11.8f
        compact -> 13.0f
        plainLength > 26 -> 12.6f
        plainLength > 18 || hasExplicitBreak -> 13.8f
        plainLength > 12 -> 15.2f
        else -> 16.6f
    }
    val finalSp = (baseSp * spec.sizeScale).coerceIn(if (compact) 9.8f else 11.4f, if (compact) 14.4f else 18.2f)
    val lineHeightSp = (finalSp * 1.15f)

    Text(
        text = spec.text,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = spec.fontFamily,
            fontSize = finalSp.sp,
            lineHeight = lineHeightSp.sp,
            fontWeight = spec.fontWeight,
            fontStyle = spec.fontStyle,
            letterSpacing = spec.letterSpacingSp.sp,
            shadow = Shadow(
                color = InfinityColors.OledBlack.copy(alpha = 0.78f),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f
            )
        ),
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Single-line left-aligned authentic stylized brand wordmark for console game library headers.
 * Flattens explicit line breaks to spaces while preserving all authentic brand colors and lettering styles.
 */
@Composable
fun AuthenticConsoleHeaderWordmark(
    consoleId: String,
    displayName: String,
    kind: ConsoleTileKind = ConsoleTileKind.ROM_PLATFORM,
    accentHint: Color = LocalAccentColor.current,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val stubTile = remember(consoleId, displayName, kind) {
        ConsoleTileInfo(
            id = consoleId,
            displayName = displayName,
            shortName = displayName,
            manufacturer = "",
            releaseYear = 0,
            accentHex = "#22D3EE",
            gameCount = 0,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList(),
            kind = kind,
            silhouetteId = consoleId
        )
    }
    val spec = remember(stubTile, accentHint) {
        buildAuthenticWordmarkSpec(stubTile, accentHint)
    }
    val singleLineText = remember(spec.text) {
        val raw = spec.text
        if (!raw.text.contains('\n')) {
            raw
        } else {
            androidx.compose.ui.text.buildAnnotatedString {
                append(raw.text.replace('\n', ' '))
                raw.spanStyles.forEach { range ->
                    addStyle(range.item, range.start, range.end)
                }
            }
        }
    }
    val plainLen = singleLineText.text.length
    val baseSp = when {
        compact && plainLen > 24 -> 14.2f
        compact -> 16.0f
        plainLen > 26 -> 15.8f
        plainLen > 16 -> 17.4f
        else -> 19.2f
    }
    val finalSp = (baseSp * spec.sizeScale).coerceIn(if (compact) 13.0f else 14.5f, if (compact) 17.5f else 21.0f)

    Text(
        text = singleLineText,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = spec.fontFamily,
            fontSize = finalSp.sp,
            lineHeight = (finalSp * 1.16f).sp,
            fontWeight = spec.fontWeight,
            fontStyle = spec.fontStyle,
            letterSpacing = spec.letterSpacingSp.sp,
            shadow = Shadow(
                color = InfinityColors.OledBlack.copy(alpha = 0.80f),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f
            )
        ),
        textAlign = TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

private fun buildAuthenticWordmarkSpec(
    console: ConsoleTileInfo,
    accentHint: Color
): AuthenticWordmarkSpec {
    val key = console.silhouetteId.lowercase().ifBlank { console.id.lowercase() }
    val fullTitle = formatShowcaseConsoleTitle(console)

    fun styled(
        fontFamily: androidx.compose.ui.text.font.FontFamily = InfinityDisplayFont,
        fontWeight: FontWeight = FontWeight.ExtraBold,
        fontStyle: androidx.compose.ui.text.font.FontStyle = androidx.compose.ui.text.font.FontStyle.Normal,
        letterSpacingSp: Float = 0.45f,
        sizeScale: Float = 1.0f,
        block: androidx.compose.ui.text.AnnotatedString.Builder.() -> Unit
    ): AuthenticWordmarkSpec = AuthenticWordmarkSpec(
        text = androidx.compose.ui.text.buildAnnotatedString(block),
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        letterSpacingSp = letterSpacingSp,
        sizeScale = sizeScale
    )

    fun androidx.compose.ui.text.AnnotatedString.Builder.colored(
        value: String,
        color: Color,
        weight: FontWeight? = null,
        style: androidx.compose.ui.text.font.FontStyle? = null,
        letterSpacing: Float? = null,
        fontFamily: androidx.compose.ui.text.font.FontFamily? = null
    ) {
        val start = length
        append(value)
        addStyle(
            androidx.compose.ui.text.SpanStyle(
                color = color,
                fontWeight = weight,
                fontStyle = style,
                letterSpacing = letterSpacing?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                fontFamily = fontFamily
            ),
            start,
            length
        )
    }

    if (console.kind == ConsoleTileKind.ANDROID_GAMES || key == "android" || key == "android_odin3") {
        return styled(
            fontWeight = FontWeight.Bold,
            letterSpacingSp = 0.4f,
            sizeScale = 1.02f
        ) {
            colored("Android", Color(0xFF3DDC84), weight = FontWeight.ExtraBold)
        }
    }

    if (console.kind != ConsoleTileKind.ROM_PLATFORM) {
        val folderTint = when (console.kind) {
            ConsoleTileKind.FAVORITES_FOLDER -> Color(0xFFFF6B8A)
            ConsoleTileKind.ALL_GAMES_FOLDER, ConsoleTileKind.CONSOLES_FOLDER -> Color(0xFFE8F7FF)
            ConsoleTileKind.COLLECTIONS_FOLDER -> Color(0xFFDDD6FE)
            else -> Color.White
        }
        return styled(fontWeight = FontWeight.ExtraBold, letterSpacingSp = 0.35f) {
            colored(fullTitle, folderTint)
        }
    }

    val nintendoRed = Color(0xFFE60012)
    val snesPurple = Color(0xFFA78BFA)
    val segaBlue = Color(0xFF2896FF)
    val xboxGreen = Color(0xFF4ADE80)
    val atariOrange = Color(0xFFFF5E2B)
    val neoGold = Color(0xFFFACC15)
    val silverChrome = Color(0xFFE2E8F0)
    val psCobalt = Color(0xFF3B82F6)

    return when (key) {
        "nes" -> styled(letterSpacingSp = 0.5f, sizeScale = 0.96f) {
            colored("Nintendo\n", nintendoRed, weight = FontWeight.Black)
            colored("ENTERTAINMENT SYSTEM", Color(0xFFF1F5F9), weight = FontWeight.Bold, letterSpacing = 0.7f)
        }
        "fds" -> styled(letterSpacingSp = 0.45f, sizeScale = 0.94f) {
            colored("Family Computer\n", Color(0xFFEF4444), weight = FontWeight.Black)
            colored("DISK SYSTEM", Color(0xFFF5C542), weight = FontWeight.ExtraBold)
        }
        "snes" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.5f,
            sizeScale = 0.94f
        ) {
            colored("SUPER ", Color(0xFFEF4444), weight = FontWeight.Black)
            colored("NINTENDO\n", snesPurple, weight = FontWeight.Black)
            colored("ENTERTAINMENT SYSTEM", silverChrome, weight = FontWeight.Bold, letterSpacing = 0.65f)
        }
        "snesmsu1" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.45f,
            sizeScale = 0.93f
        ) {
            colored("SUPER NINTENDO\n", snesPurple, weight = FontWeight.Black)
            colored("MSU-1", Color(0xFF38BDF8), weight = FontWeight.ExtraBold)
        }
        "n64" -> styled(letterSpacingSp = 0.75f, sizeScale = 1.04f) {
            colored("NINTENDO ", nintendoRed, weight = FontWeight.Black)
            colored("6", Color(0xFF22C55E), weight = FontWeight.Black)
            colored("4", Color(0xFFFACC15), weight = FontWeight.Black)
        }
        "n64dd" -> styled(letterSpacingSp = 0.65f, sizeScale = 1.02f) {
            colored("NINTENDO ", nintendoRed, weight = FontWeight.Black)
            colored("64", Color(0xFF22C55E), weight = FontWeight.Black)
            colored("DD", Color(0xFF38BDF8), weight = FontWeight.Black)
        }
        "gc", "gamecube" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.0f) {
            colored("NINTENDO\n", silverChrome, weight = FontWeight.Bold, letterSpacing = 1.1f)
            colored("GAMECUBE", Color(0xFF818CF8), weight = FontWeight.Black, letterSpacing = 1.0f)
        }
        "wii" -> styled(fontWeight = FontWeight.SemiBold, letterSpacingSp = 0.25f, sizeScale = 1.08f) {
            colored("Nintendo ", Color(0xFFCBD5E1), weight = FontWeight.Medium)
            colored("Wii", Color.White, weight = FontWeight.Bold)
        }
        "wiiu" -> styled(fontWeight = FontWeight.SemiBold, letterSpacingSp = 0.25f, sizeScale = 1.04f) {
            colored("Nintendo ", Color(0xFFCBD5E1), weight = FontWeight.Medium)
            colored("Wii ", Color.White, weight = FontWeight.Bold)
            colored("U", Color(0xFF00B4E6), weight = FontWeight.Black)
        }
        "switch" -> styled(letterSpacingSp = 0.7f, sizeScale = 1.02f) {
            colored("NINTENDO\n", nintendoRed, weight = FontWeight.Black)
            colored("SWITCH", Color.White, weight = FontWeight.Black, letterSpacing = 0.9f)
        }
        "gb" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.6f,
            sizeScale = 1.02f
        ) {
            colored("Nintendo\n", Color(0xFFCBD5E1), weight = FontWeight.Bold, style = androidx.compose.ui.text.font.FontStyle.Normal)
            colored("GAME BOY", Color(0xFF7B8FF7), weight = FontWeight.Black)
        }
        "gbc" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.55f,
            sizeScale = 0.98f
        ) {
            colored("GAME BOY\n", Color(0xFFCBD5E1), weight = FontWeight.Black)
            colored("C", Color(0xFFEF4444), weight = FontWeight.Black)
            colored("O", Color(0xFFA855F7), weight = FontWeight.Black)
            colored("L", Color(0xFF84CC16), weight = FontWeight.Black)
            colored("O", Color(0xFFFACC15), weight = FontWeight.Black)
            colored("R", Color(0xFF38BDF8), weight = FontWeight.Black)
        }
        "gba" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.6f,
            sizeScale = 0.98f
        ) {
            colored("GAME BOY\n", silverChrome, weight = FontWeight.Black)
            colored("ADVANCE", Color(0xFF7C83FD), weight = FontWeight.Black, letterSpacing = 0.9f)
        }
        "nds" -> styled(letterSpacingSp = 0.75f, sizeScale = 1.02f) {
            colored("NINTENDO ", silverChrome, weight = FontWeight.Bold)
            colored("DS", Color(0xFF38BDF8), weight = FontWeight.Black)
        }
        "n3ds", "3ds" -> styled(letterSpacingSp = 0.7f, sizeScale = 1.02f) {
            colored("NINTENDO ", silverChrome, weight = FontWeight.Bold)
            colored("3", nintendoRed, weight = FontWeight.Black)
            colored("DS", Color.White, weight = FontWeight.Black)
        }
        "virtualboy" -> styled(letterSpacingSp = 0.9f, sizeScale = 1.0f) {
            colored("VIRTUAL BOY", Color(0xFFFF1F3D), weight = FontWeight.Black)
        }
        "pokemini" -> styled(letterSpacingSp = 0.4f, sizeScale = 0.98f) {
            colored("Pokémon ", Color(0xFFFACC15), weight = FontWeight.Black)
            colored("mini", Color(0xFF38BDF8), weight = FontWeight.Bold)
        }
        "psx", "ps1" -> styled(letterSpacingSp = 0.35f, sizeScale = 1.02f) {
            colored("Play", Color.White, weight = FontWeight.Black)
            colored("Station", Color(0xFFCBD5E1), weight = FontWeight.Bold)
        }
        "ps2" -> styled(letterSpacingSp = 0.4f, sizeScale = 1.02f) {
            colored("PlayStation ", Color.White, weight = FontWeight.ExtraBold)
            colored("2", psCobalt, weight = FontWeight.Black)
        }
        "ps3" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.0f) {
            colored("PLAYSTATION ", Color.White, weight = FontWeight.Bold)
            colored("3", Color(0xFFEF4444), weight = FontWeight.Black)
        }
        "psp" -> styled(letterSpacingSp = 0.55f, sizeScale = 0.96f) {
            colored("PlayStation\n", Color.White, weight = FontWeight.ExtraBold)
            colored("Portable", Color(0xFF93C5FD), weight = FontWeight.Bold)
        }
        "psvita", "vita" -> styled(letterSpacingSp = 0.55f, sizeScale = 0.98f) {
            colored("PlayStation\n", Color.White, weight = FontWeight.ExtraBold)
            colored("Vita", Color(0xFF38BDF8), weight = FontWeight.Black)
        }
        "megadrive", "genesis" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.0f) {
            colored("SEGA\n", segaBlue, weight = FontWeight.Black, letterSpacing = 1.2f)
            colored(
                if (console.displayName.contains("Mega Drive", ignoreCase = true)) "MEGA DRIVE" else "GENESIS",
                silverChrome,
                weight = FontWeight.Black,
                letterSpacing = 1.0f
            )
        }
        "mastersystem" -> styled(letterSpacingSp = 0.65f, sizeScale = 0.96f) {
            colored("SEGA\n", segaBlue, weight = FontWeight.Black, letterSpacing = 1.2f)
            colored("Master System", Color(0xFFF87171), weight = FontWeight.ExtraBold)
        }
        "gamegear" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.65f,
            sizeScale = 0.98f
        ) {
            colored("SEGA\n", segaBlue, weight = FontWeight.Black, style = androidx.compose.ui.text.font.FontStyle.Normal, letterSpacing = 1.2f)
            colored("GAME GEAR", Color.White, weight = FontWeight.Black)
        }
        "segacd" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.02f) {
            colored("SEGA ", segaBlue, weight = FontWeight.Black, letterSpacing = 1.1f)
            colored("CD", Color(0xFF60A5FA), weight = FontWeight.Black)
        }
        "sega32x" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.02f) {
            colored("SEGA ", segaBlue, weight = FontWeight.Black, letterSpacing = 1.1f)
            colored("32X", Color(0xFFFACC15), weight = FontWeight.Black)
        }
        "saturn" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.0f) {
            colored("SEGA\n", segaBlue, weight = FontWeight.Black, letterSpacing = 1.2f)
            colored("SATURN", Color(0xFFE2E8F0), weight = FontWeight.Black, letterSpacing = 1.1f)
        }
        "dreamcast" -> styled(letterSpacingSp = 0.45f, sizeScale = 1.0f) {
            colored("SEGA\n", segaBlue, weight = FontWeight.Black, letterSpacing = 1.2f)
            colored("D", Color(0xFFF97316), weight = FontWeight.Black)
            colored("reamcast", Color.White, weight = FontWeight.ExtraBold)
        }
        "sg-1000", "naomi", "model2", "model3" -> styled(letterSpacingSp = 0.75f, sizeScale = 0.98f) {
            val rest = console.displayName.removePrefix("Sega ").removePrefix("SEGA ").trim()
            colored("SEGA\n", segaBlue, weight = FontWeight.Black, letterSpacing = 1.2f)
            colored(rest.uppercase(), Color.White, weight = FontWeight.ExtraBold)
        }
        "xbox" -> styled(letterSpacingSp = 1.1f, sizeScale = 1.06f) {
            colored("XBOX", xboxGreen, weight = FontWeight.Black)
        }
        "xbox360" -> styled(letterSpacingSp = 0.85f, sizeScale = 1.02f) {
            colored("XBOX ", Color.White, weight = FontWeight.Black)
            colored("360", xboxGreen, weight = FontWeight.Black)
        }
        "atari2600", "atari5200", "atari7800", "atari800", "atarilynx", "atarijaguar", "atarijaguarcd", "atarist" -> styled(
            letterSpacingSp = 0.75f,
            sizeScale = 0.98f
        ) {
            val model = console.displayName.removePrefix("Atari ").removePrefix("ATARI ").trim()
            colored("ATARI\n", atariOrange, weight = FontWeight.Black, letterSpacing = 1.1f)
            colored(model.uppercase(), Color(0xFFFDE68A), weight = FontWeight.ExtraBold)
        }
        "neogeo", "neogeocd", "ngp", "ngpc" -> styled(letterSpacingSp = 0.75f, sizeScale = 0.95f) {
            val model = when (key) {
                "neogeo" -> "NEO·GEO"
                "neogeocd" -> "NEO·GEO CD"
                "ngp" -> "NEO·GEO\nPOCKET"
                else -> "NEO·GEO\nPOCKET COLOR"
            }
            colored(model, neoGold, weight = FontWeight.Black)
        }
        "pcengine", "tg-cd", "supergrafx", "pcfx" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.55f,
            sizeScale = 0.95f
        ) {
            when (key) {
                "pcengine" -> {
                    colored("TurboGrafx", Color.White, weight = FontWeight.Black)
                    colored("-16", Color(0xFFF97316), weight = FontWeight.Black)
                }
                "tg-cd" -> {
                    colored("TurboGrafx", Color.White, weight = FontWeight.Black)
                    colored("-CD", Color(0xFFF97316), weight = FontWeight.Black)
                }
                "supergrafx" -> {
                    colored("PC Engine\n", Color(0xFFF97316), weight = FontWeight.Black)
                    colored("SuperGrafx", Color.White, weight = FontWeight.ExtraBold)
                }
                else -> {
                    colored("NEC ", Color(0xFF60A5FA), weight = FontWeight.Black)
                    colored("PC-FX", Color.White, weight = FontWeight.Black)
                }
            }
        }
        "wonderswan", "wonderswancolor" -> styled(letterSpacingSp = 0.4f, sizeScale = 0.96f) {
            colored("WonderSwan", Color(0xFF38BDF8), weight = FontWeight.ExtraBold)
            if (key == "wonderswancolor") {
                colored("\nColor", Color(0xFFF472B6), weight = FontWeight.Black)
            }
        }
        "c64" -> styled(letterSpacingSp = 0.45f, sizeScale = 0.98f) {
            colored("Commodore ", silverChrome, weight = FontWeight.ExtraBold)
            colored("64", Color(0xFFEF4444), weight = FontWeight.Black)
        }
        "amiga" -> styled(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            letterSpacingSp = 0.65f,
            sizeScale = 1.0f
        ) {
            colored("Commodore\n", silverChrome, weight = FontWeight.Bold)
            colored("AMIGA", Color(0xFFF97316), weight = FontWeight.Black)
        }
        "zxspectrum" -> styled(letterSpacingSp = 0.4f, sizeScale = 0.96f) {
            colored("ZX ", Color.White, weight = FontWeight.Black)
            colored("Spec", Color(0xFFEF4444), weight = FontWeight.ExtraBold)
            colored("tr", Color(0xFFFACC15), weight = FontWeight.ExtraBold)
            colored("um", Color(0xFF38BDF8), weight = FontWeight.ExtraBold)
        }
        "pico8" -> styled(fontFamily = InfinityMonoFont, letterSpacingSp = 0.8f, sizeScale = 1.04f) {
            colored("PICO", Color(0xFFFF77A8), weight = FontWeight.Black)
            colored("-8", Color(0xFF29ADFF), weight = FontWeight.Black)
        }
        "arcade", "mame", "fbneo", "cps" -> styled(letterSpacingSp = 0.7f, sizeScale = 0.98f) {
            colored(fullTitle, Color(0xFFFBBF24), weight = FontWeight.Black)
        }
        else -> styled(letterSpacingSp = 0.45f, sizeScale = 0.96f) {
            val blended = lerp(Color.White, accentHint, 0.14f)
            colored(fullTitle, blended, weight = FontWeight.ExtraBold)
        }
    }
}

fun formatShowcaseConsoleTitle(console: ConsoleTileInfo): String {
    if (console.kind == ConsoleTileKind.ANDROID_GAMES) {
        return "Android"
    }
    if (console.kind != ConsoleTileKind.ROM_PLATFORM) {
        return console.displayName.trim()
    }
    val key = console.silhouetteId.lowercase().ifBlank { console.id.lowercase() }
    val raw = console.displayName.trim()
    return when (key) {
        "nes" -> "Nintendo Entertainment System"
        "fds" -> "Family Computer Disk System"
        "snes" -> "Super Nintendo Entertainment System"
        "snesmsu1" -> "Super Nintendo MSU-1"
        "n64" -> "Nintendo 64"
        "n64dd" -> "Nintendo 64DD"
        "gc", "gamecube" -> "Nintendo GameCube"
        "wii" -> "Nintendo Wii"
        "wiiu" -> "Nintendo Wii U"
        "switch" -> "Nintendo Switch"
        "gb" -> "Nintendo Game Boy"
        "gbc" -> "Game Boy Color"
        "gba" -> "Game Boy Advance"
        "nds" -> "Nintendo DS"
        "n3ds", "3ds" -> "Nintendo 3DS"
        "virtualboy" -> "Virtual Boy"
        "psx", "ps1" -> "PlayStation"
        "ps2" -> "PlayStation 2"
        "ps3" -> "PlayStation 3"
        "psp" -> "PlayStation Portable"
        "psvita", "vita" -> "PlayStation Vita"
        "megadrive", "genesis" -> if (raw.contains("Mega Drive", ignoreCase = true)) "Sega Mega Drive" else "Sega Genesis"
        "mastersystem" -> "Sega Master System"
        "gamegear" -> "Sega Game Gear"
        "segacd" -> "Sega CD"
        "sega32x" -> "Sega 32X"
        "saturn" -> "Sega Saturn"
        "dreamcast" -> "Sega Dreamcast"
        "xbox" -> "Xbox"
        "xbox360" -> "Xbox 360"
        "neogeo" -> "SNK Neo Geo"
        "neogeocd" -> "SNK Neo Geo CD"
        "ngp" -> "Neo Geo Pocket"
        "ngpc" -> "Neo Geo Pocket Color"
        "pcengine" -> "TurboGrafx-16"
        "tg-cd" -> "TurboGrafx-CD"
        "mame" -> "MAME Arcade"
        else -> raw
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
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
    ) {
        Text(
            text = formatShowcaseConsoleTitle(console),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = com.infinityfe.app.ui.theme.InfinityDisplayFont,
                fontSize = if (compact) 13.5.sp else 15.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        if (console.kind == ConsoleTileKind.ROM_PLATFORM && console.releaseYear > 0) {
            Text(
                text = "${console.releaseYear}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontFamily = InfinityMonoFont,
                color = InfinityColors.TextMuted,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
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
