package com.infinityfe.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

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
 * Pure SteamOS frameless edge-to-edge game cover card:
 * - Authentic physical console box aspect ratio
 * - Crisp neutral white focus ring (#F8FAFC) with subtle soft halo
 * - Zero status pill clutter on cover face (only a tiny favorite heart when favorited)
 * - Clean matte-slate typographic fallback when no cover art is scraped yet
 * - Hidden unfocused grid title; 1-second delayed smooth marquee title on the focused game
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCoverCard(
    game: GameEntity,
    platformShortName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    centerInUniformCell: Boolean = false,
    fillCellBounds: Boolean = false
) {
    val focusRingColor = Color(0xFFF8FAFC)
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "cardFocusProgress"
    )

    val context = LocalContext.current
    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val model = remember(artPath, context) { artworkImageRequest(context, artPath, 240, 240) }
    var imageNaturalAspect by remember(artPath) { mutableStateOf<Float?>(null) }
    val boxAspect = remember(game.platformId, imageNaturalAspect) {
        resolveBoxArtAspectRatio(game.platformId, imageNaturalAspect)
    }
    val cardShape = RoundedCornerShape(10.dp)

    Column(
        modifier = if (fillCellBounds) modifier.fillMaxSize() else modifier,
        verticalArrangement = Arrangement.spacedBy(if (fillCellBounds) 3.dp else 5.dp),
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
                    val trimmedMaxHeight = maxHeight * 0.96f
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
                    .graphicsLayer {
                        val p = focusProgressState.value.coerceIn(0f, 1f)
                        val s = lerpFloat(1f, 1.055f, p)
                        scaleX = s
                        scaleY = s
                    }
                    .drawBehind {
                        val p = focusProgressState.value.coerceIn(0f, 1f)
                        if (p > 0.01f) {
                            val outline = cardShape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                color = focusRingColor.copy(alpha = 0.22f * p),
                                style = Stroke(width = 4.2.dp.toPx())
                            )
                        }
                    }
                    .clip(cardShape)
                    .background(Color(0xFF12161F))
                    .drawWithContent {
                        drawContent()
                        val p = focusProgressState.value.coerceIn(0f, 1f)
                        val outline = cardShape.createOutline(size, layoutDirection, this)
                        drawOutline(
                            outline = outline,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lerp(InfinityColors.HairlineTopRim, focusRingColor, p),
                                    lerp(InfinityColors.HairlineBottomRim, focusRingColor.copy(alpha = 0.90f), p)
                                )
                            ),
                            style = Stroke(width = lerpFloat(0.8.dp.toPx(), 2.0.dp.toPx(), p))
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
                    // Clean typographic matte-slate cover placeholder with game title and console
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF161B25),
                                        Color(0xFF0E1118)
                                    )
                                )
                            )
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = platformShortName,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = InfinityColors.TextMuted,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = InfinityColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Covers stay completely clean except a tiny top-right favorite heart
                if (game.isFavorite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF080A0E).copy(alpha = 0.76f))
                            .padding(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = InfinityColors.Danger,
                            modifier = Modifier.size(10.5.dp)
                        )
                    }
                }
            }
        }

        // Pure cover wall: unfocused titles hidden; focused game scrolls smoothly after 1s delay
        val marqueeModifier = if (isSelected) {
            Modifier.basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = 1_000,
                repeatDelayMillis = 1_400
            )
        } else {
            Modifier
        }

        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (fillCellBounds) 10.5.sp else 12.sp,
                lineHeight = if (fillCellBounds) 12.5.sp else 14.5.sp,
                letterSpacing = 0.1.sp,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.82f),
                    offset = Offset(0f, 1.dp.value),
                    blurRadius = 4f
                )
            ),
            color = InfinityColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = if (centerInUniformCell || fillCellBounds) TextAlign.Center else TextAlign.Start,
            maxLines = 1,
            minLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .graphicsLayer { alpha = focusProgressState.value }
                .then(marqueeModifier)
        )
    }
}

/**
 * SteamOS Console & Smart Folder card:
 * - ROM Console tiles: deeply dimmed photorealistic dark-studio hardware backdrop + clean minimal
 *   neutral console text logo + game count (zero vector clip-art silhouettes, zero year clutter).
 * - Smart Folders & Android Games: matte-slate card (#11151C–#171D27) with a clean centered
 *   monochrome Material icon + title + count.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleCard(
    console: ConsoleTileInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDoubleClickOrOpen: (() -> Unit)? = null,
    compact: Boolean = false,
    accentOverride: Color? = null,
    cornerSecondaryColor: Color = LocalSecondaryAccentColor.current,
    modifier: Modifier = Modifier
) {
    val focusRingColor = Color(0xFFF8FAFC)
    val glowAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleGlowAlpha"
    )

    val cardRadius = if (compact) 14.dp else 16.dp
    val cardShape = RoundedCornerShape(cardRadius)
    val isSmartOrAndroid = console.kind != ConsoleTileKind.ROM_PLATFORM ||
        ConsoleStudioArtCatalog.isSmartOrAndroidFolder(console.id)
    val studioBackdropRes = remember(console.id, console.silhouetteId, isSmartOrAndroid) {
        if (isSmartOrAndroid) null
        else ConsoleStudioArtCatalog.studioBackdropResForPlatform(console.id, console.silhouetteId)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                val p = glowAlphaState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        color = focusRingColor.copy(alpha = 0.22f * p),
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
                .background(
                    Brush.verticalGradient(
                        colors = if (isSelected) {
                            listOf(Color(0xFF171D27), Color(0xFF10141C))
                        } else {
                            listOf(Color(0xFF12161E), Color(0xFF0B0E14))
                        }
                    )
                )
                .drawWithContent {
                    drawContent()
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    val borderBrush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(InfinityColors.HairlineTopRim, focusRingColor, p),
                            lerp(InfinityColors.HairlineBottomRim, focusRingColor.copy(alpha = 0.90f), p)
                        )
                    )
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = cr,
                        style = Stroke(width = lerpFloat(0.85.dp.toPx(), 2.0.dp.toPx(), p))
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onDoubleClick = onDoubleClickOrOpen
                )
        ) {
            if (studioBackdropRes != null) {
                Image(
                    painter = painterResource(id = studioBackdropRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = glowAlphaState.value.coerceIn(0f, 1f)
                            alpha = lerpFloat(0.32f, 0.48f, p)
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFF080A0E).copy(alpha = 0.34f),
                                    0.52f to Color(0xFF080A0E).copy(alpha = 0.56f),
                                    1.0f to Color(0xFF080A0E).copy(alpha = 0.90f)
                                )
                            )
                        )
                )
            }

            val padH = if (compact) 8.dp else 12.dp
            val padV = if (compact) 8.dp else 12.dp

            if (isSmartOrAndroid) {
                val folderIcon = remember(console.id, console.kind) {
                    when (console.kind) {
                        ConsoleTileKind.ANDROID_GAMES -> ConsoleStudioArtCatalog.monochromeIconForFolder("android_apps")
                        ConsoleTileKind.FAVORITES_FOLDER -> ConsoleStudioArtCatalog.monochromeIconForFolder("favorites_folder")
                        ConsoleTileKind.RECENT_FOLDER -> ConsoleStudioArtCatalog.monochromeIconForFolder("recent_folder")
                        ConsoleTileKind.COLLECTIONS_FOLDER -> ConsoleStudioArtCatalog.monochromeIconForFolder("collections_folder")
                        else -> ConsoleStudioArtCatalog.monochromeIconForFolder(console.id)
                    }
                }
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
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = folderIcon,
                            contentDescription = console.displayName,
                            tint = Color.White.copy(alpha = if (isSelected) 0.94f else 0.68f),
                            modifier = Modifier.size(if (compact) 30.dp else 42.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AuthenticConsoleWordmark(
                            console = console,
                            compact = compact,
                            accentHint = focusRingColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = formatShowcaseGameCount(console),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (compact) 9.5.sp else 11.sp,
                                lineHeight = if (compact) 11.5.sp else 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = InfinityColors.TextSecondary.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // Clean minimal console text logo + game count anchored cleanly over dark studio render
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    AuthenticConsoleWordmark(
                        console = console,
                        compact = compact,
                        accentHint = focusRingColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                    Text(
                        text = formatShowcaseGameCount(console),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 9.5.sp else 11.sp,
                            lineHeight = if (compact) 11.5.sp else 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Medium,
                        color = InfinityColors.TextSecondary.copy(alpha = 0.90f),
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
    val text: AnnotatedString,
    val fontFamily: FontFamily = InfinityDisplayFont,
    val fontWeight: FontWeight = FontWeight.Bold,
    val fontStyle: FontStyle = FontStyle.Normal,
    val letterSpacingSp: Float = 0.25f,
    val sizeScale: Float = 1.0f
)

@Composable
fun AuthenticConsoleWordmark(
    console: ConsoleTileInfo,
    compact: Boolean,
    accentHint: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier
) {
    val spec = remember(console.id, console.silhouetteId, console.displayName, console.kind) {
        buildCleanConsoleWordmarkSpec(console)
    }
    val plainLength = spec.text.text.length
    val hasExplicitBreak = spec.text.text.contains('\n')
    val baseSp = when {
        compact && (plainLength > 24 || hasExplicitBreak) -> 10.8f
        compact && plainLength > 15 -> 11.8f
        compact -> 13.2f
        plainLength > 26 -> 12.8f
        plainLength > 18 || hasExplicitBreak -> 14.0f
        plainLength > 12 -> 15.6f
        else -> 17.2f
    }
    val finalSp = (baseSp * spec.sizeScale).coerceIn(if (compact) 10.0f else 11.8f, if (compact) 14.6f else 18.6f)
    val lineHeightSp = finalSp * 1.15f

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
                color = Color.Black.copy(alpha = 0.85f),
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
            accentHex = "#F8FAFC",
            gameCount = 0,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList(),
            kind = kind,
            silhouetteId = consoleId
        )
    }
    val spec = remember(stubTile) {
        buildCleanConsoleWordmarkSpec(stubTile)
    }
    val singleLineText = remember(spec.text) {
        val raw = spec.text
        if (!raw.text.contains('\n')) {
            raw
        } else {
            buildAnnotatedString {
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
        else -> 19.0f
    }
    val finalSp = (baseSp * spec.sizeScale).coerceIn(if (compact) 13.0f else 14.5f, if (compact) 17.5f else 20.5f)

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
                color = Color.Black.copy(alpha = 0.80f),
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

/**
 * Clean minimal monochrome/slate typographic console wordmarks (zero multi-color rainbow cartoon spans).
 */
private fun buildCleanConsoleWordmarkSpec(
    console: ConsoleTileInfo
): AuthenticWordmarkSpec {
    val key = console.silhouetteId.lowercase().ifBlank { console.id.lowercase() }
    val fullTitle = formatShowcaseConsoleTitle(console)
    val crispWhite = Color(0xFFF8FAFC)
    val softSlate = Color(0xFFCBD5E1)

    fun styled(
        fontFamily: FontFamily = InfinityDisplayFont,
        fontWeight: FontWeight = FontWeight.Bold,
        fontStyle: FontStyle = FontStyle.Normal,
        letterSpacingSp: Float = 0.3f,
        sizeScale: Float = 1.0f,
        block: AnnotatedString.Builder.() -> Unit
    ): AuthenticWordmarkSpec = AuthenticWordmarkSpec(
        text = buildAnnotatedString(block),
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        letterSpacingSp = letterSpacingSp,
        sizeScale = sizeScale
    )

    fun AnnotatedString.Builder.tone(
        value: String,
        color: Color,
        weight: FontWeight? = null,
        letterSpacing: Float? = null
    ) {
        val start = length
        append(value)
        addStyle(
            SpanStyle(
                color = color,
                fontWeight = weight,
                letterSpacing = letterSpacing?.sp ?: TextUnit.Unspecified
            ),
            start,
            length
        )
    }

    if (console.kind == ConsoleTileKind.ANDROID_GAMES || key == "android" || key == "android_apps") {
        return styled(fontWeight = FontWeight.Bold, letterSpacingSp = 0.2f) {
            tone("Android Games", crispWhite, weight = FontWeight.Bold)
        }
    }

    if (console.kind != ConsoleTileKind.ROM_PLATFORM) {
        return styled(fontWeight = FontWeight.Bold, letterSpacingSp = 0.2f) {
            tone(fullTitle, crispWhite, weight = FontWeight.Bold)
        }
    }

    return when (key) {
        "nes" -> styled(letterSpacingSp = 0.35f, sizeScale = 0.96f) {
            tone("Nintendo\n", softSlate, weight = FontWeight.SemiBold)
            tone("NES", crispWhite, weight = FontWeight.ExtraBold, letterSpacing = 0.8f)
        }
        "snes" -> styled(letterSpacingSp = 0.35f, sizeScale = 0.96f) {
            tone("Super Nintendo", crispWhite, weight = FontWeight.Bold)
        }
        "n64" -> styled(letterSpacingSp = 0.45f, sizeScale = 1.02f) {
            tone("Nintendo 64", crispWhite, weight = FontWeight.ExtraBold)
        }
        "gc", "gamecube" -> styled(letterSpacingSp = 0.5f, sizeScale = 1.0f) {
            tone("GameCube", crispWhite, weight = FontWeight.ExtraBold)
        }
        "wii" -> styled(letterSpacingSp = 0.25f, sizeScale = 1.05f) {
            tone("Nintendo ", softSlate, weight = FontWeight.Medium)
            tone("Wii", crispWhite, weight = FontWeight.Bold)
        }
        "wiiu" -> styled(letterSpacingSp = 0.25f, sizeScale = 1.02f) {
            tone("Wii U", crispWhite, weight = FontWeight.ExtraBold)
        }
        "switch" -> styled(letterSpacingSp = 0.5f, sizeScale = 1.0f) {
            tone("Nintendo\n", softSlate, weight = FontWeight.Medium)
            tone("Switch", crispWhite, weight = FontWeight.ExtraBold)
        }
        "gb" -> styled(letterSpacingSp = 0.4f, sizeScale = 1.0f) {
            tone("Game Boy", crispWhite, weight = FontWeight.ExtraBold)
        }
        "gbc" -> styled(letterSpacingSp = 0.35f, sizeScale = 0.98f) {
            tone("Game Boy Color", crispWhite, weight = FontWeight.Bold)
        }
        "gba" -> styled(letterSpacingSp = 0.35f, sizeScale = 0.98f) {
            tone("Game Boy\n", softSlate, weight = FontWeight.Medium)
            tone("Advance", crispWhite, weight = FontWeight.ExtraBold)
        }
        "nds" -> styled(letterSpacingSp = 0.45f, sizeScale = 1.02f) {
            tone("Nintendo DS", crispWhite, weight = FontWeight.ExtraBold)
        }
        "n3ds", "3ds" -> styled(letterSpacingSp = 0.45f, sizeScale = 1.02f) {
            tone("Nintendo 3DS", crispWhite, weight = FontWeight.ExtraBold)
        }
        "psx", "ps1" -> styled(letterSpacingSp = 0.3f, sizeScale = 1.02f) {
            tone("PlayStation", crispWhite, weight = FontWeight.ExtraBold)
        }
        "ps2" -> styled(letterSpacingSp = 0.35f, sizeScale = 1.02f) {
            tone("PlayStation 2", crispWhite, weight = FontWeight.ExtraBold)
        }
        "ps3" -> styled(letterSpacingSp = 0.4f, sizeScale = 1.0f) {
            tone("PlayStation 3", crispWhite, weight = FontWeight.ExtraBold)
        }
        "psp" -> styled(letterSpacingSp = 0.4f, sizeScale = 0.98f) {
            tone("PlayStation\n", softSlate, weight = FontWeight.Medium)
            tone("Portable", crispWhite, weight = FontWeight.Bold)
        }
        "psvita", "vita" -> styled(letterSpacingSp = 0.4f, sizeScale = 0.98f) {
            tone("PS Vita", crispWhite, weight = FontWeight.ExtraBold)
        }
        "megadrive", "genesis" -> styled(letterSpacingSp = 0.45f, sizeScale = 1.0f) {
            val label = if (console.displayName.contains("Mega Drive", ignoreCase = true)) {
                "Sega Mega Drive"
            } else {
                "Sega Genesis"
            }
            tone(label, crispWhite, weight = FontWeight.Bold)
        }
        "saturn" -> styled(letterSpacingSp = 0.45f, sizeScale = 1.0f) {
            tone("Sega Saturn", crispWhite, weight = FontWeight.ExtraBold)
        }
        "dreamcast" -> styled(letterSpacingSp = 0.35f, sizeScale = 1.0f) {
            tone("Dreamcast", crispWhite, weight = FontWeight.ExtraBold)
        }
        else -> styled(letterSpacingSp = 0.3f, sizeScale = 0.96f) {
            tone(fullTitle, crispWhite, weight = FontWeight.Bold)
        }
    }
}

fun formatShowcaseConsoleTitle(console: ConsoleTileInfo): String {
    if (console.kind == ConsoleTileKind.ANDROID_GAMES) {
        return "Android Games"
    }
    if (console.kind != ConsoleTileKind.ROM_PLATFORM) {
        return console.displayName.trim()
    }
    val key = console.silhouetteId.lowercase().ifBlank { console.id.lowercase() }
    val raw = console.displayName.trim()
    return when (key) {
        "nes" -> "Nintendo Entertainment System"
        "fds" -> "Family Computer Disk System"
        "snes" -> "Super Nintendo"
        "snesmsu1" -> "Super Nintendo MSU-1"
        "n64" -> "Nintendo 64"
        "n64dd" -> "Nintendo 64DD"
        "gc", "gamecube" -> "Nintendo GameCube"
        "wii" -> "Nintendo Wii"
        "wiiu" -> "Nintendo Wii U"
        "switch" -> "Nintendo Switch"
        "gb" -> "Game Boy"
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
    val unifiedAccent = accentOverride ?: Color(0xFFF8FAFC)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
    ) {
        Text(
            text = formatShowcaseConsoleTitle(console),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = if (compact) 13.5.sp else 15.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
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
