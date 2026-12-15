package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.display.FocusTravelDirection
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalFocusMoveNonce
import com.infinityfe.app.ui.theme.LocalFocusTravelDirection
import com.infinityfe.app.ui.theme.LocalIsDualScreenActive
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PlatformAccentLookupBySlug: Map<String, Color> by lazy {
    buildMap {
        for (platform in DefaultPlatforms.all) {
            val parsed = InfinityColors.parseHexColorOrNull(platform.accentHex) ?: continue
            val normalizedId = platform.id.lowercase().replace("_", "").replace("-", "").replace(" ", "")
            put(normalizedId, parsed)
            platform.folderNamesCsv.split(',').forEach { alias ->
                val clean = alias.trim().lowercase().replace("_", "").replace("-", "").replace(" ", "")
                if (clean.isNotEmpty() && !containsKey(clean)) {
                    put(clean, parsed)
                }
            }
        }
    }
}

fun resolvePlatformSignatureColor(
    platformIdOrSlug: String?,
    explicitHex: String? = null,
    fallback: Color = InfinityColors.ElectricCyan
): Color {
    InfinityColors.parseHexColorOrNull(explicitHex)?.let { return it }
    val normalized = platformIdOrSlug?.trim()?.lowercase()
        ?.replace("_", "")
        ?.replace("-", "")
        ?.replace(" ", "")
    if (!normalized.isNullOrEmpty()) {
        PlatformAccentLookupBySlug[normalized]?.let { return it }
    }
    return fallback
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
 * Cartridge-inspired typographic cover card tinted by the game's console signature color.
 * Keeps unscraped shelves looking intentional and tactile with molded top grip grooves,
 * a console-tinted header band + monospace platform badge, and a recessed satin label chamber.
 */
@Composable
fun CartridgeFallbackCover(
    title: String,
    platformShortName: String,
    consoleColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val secondaryColor = remember(consoleColor) {
        InfinityColors.complementarySecondaryForColor(consoleColor)
    }
    val innerRadius = if (compact) 6.dp else 8.dp
    val innerShape = RoundedCornerShape(innerRadius)
    val outerPad = if (compact) 5.dp else 7.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF151A24),
                        Color(0xFF0C0F16)
                    )
                )
            )
            .padding(horizontal = outerPad, vertical = outerPad),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Molded top cartridge grip ridges
        Column(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .padding(bottom = if (compact) 3.dp else 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                )
            }
        }

        // Recessed cartridge label sticker chamber
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(innerShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            lerp(Color(0xFF141923), consoleColor, 0.08f),
                            Color(0xFF0A0D14)
                        )
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            consoleColor.copy(alpha = 0.42f),
                            secondaryColor.copy(alpha = 0.18f)
                        )
                    ),
                    shape = innerShape
                )
        ) {
            // Console-colored top label header strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                consoleColor.copy(alpha = 0.86f),
                                secondaryColor.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .padding(
                        horizontal = if (compact) 5.dp else 7.dp,
                        vertical = if (compact) 2.5.dp else 3.5.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = platformShortName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 8.5.sp else 9.5.sp,
                        lineHeight = if (compact) 10.sp else 11.sp,
                        letterSpacing = 0.6.sp
                    ),
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF06080C),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) 4.dp else 5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF06080C).copy(alpha = 0.45f))
                )
            }

            // Recessed satin title field
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 5.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = (if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleSmall).copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 10.5.sp else 12.5.sp,
                        lineHeight = if (compact) 12.5.sp else 15.sp
                    ),
                    color = InfinityColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = if (compact) 3 else 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Subtle bottom accent registration bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                consoleColor.copy(alpha = 0.45f),
                                secondaryColor.copy(alpha = 0.25f)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Applies a subtle handheld console directional tilt impulse when a card catches focus from
 * D-pad or analog stick navigation, then springs cleanly back to flat.
 */
fun Modifier.handheldFocusTilt(
    isFocused: Boolean,
    maxTiltDeg: Float = 2.4f
): Modifier = composed {
    val direction = LocalFocusTravelDirection.current
    val moveNonce = LocalFocusMoveNonce.current
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }

    LaunchedEffect(isFocused, moveNonce) {
        if (!isFocused) {
            tiltX.snapTo(0f)
            tiltY.snapTo(0f)
        } else {
            val impulseX = when (direction) {
                FocusTravelDirection.UP -> maxTiltDeg
                FocusTravelDirection.DOWN -> -maxTiltDeg
                else -> 0f
            }
            val impulseY = when (direction) {
                FocusTravelDirection.RIGHT -> maxTiltDeg
                FocusTravelDirection.LEFT -> -maxTiltDeg
                else -> 0f
            }
            if (impulseX != 0f || impulseY != 0f) {
                tiltX.snapTo(impulseX)
                tiltY.snapTo(impulseY)
                launch { tiltX.animateTo(0f, ConsoleMotion.HandheldTiltSettleSpring) }
                launch { tiltY.animateTo(0f, ConsoleMotion.HandheldTiltSettleSpring) }
            }
        }
    }

    graphicsLayer {
        cameraDistance = 14f * density
        rotationX = tiltX.value
        rotationY = tiltY.value
    }
}

/**
 * Subtle focused-only cover badges so unfocused box art stays 100% pure and unobstructed:
 * - Top-start: glowing cyan `NEW` dot when unplayed, or color-coded completion status pip.
 * - Top-end: crisp crimson heart pip when favorited.
 */
@Composable
fun FocusedGameCoverBadges(
    game: GameEntity,
    isFocused: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val completion = remember(game.completionStatus) {
        GameCompletionStatus.fromRaw(game.completionStatus)
    }
    val isNewGame = game.playtimeSeconds == 0L &&
        game.lastPlayedAt == 0L &&
        completion == GameCompletionStatus.UNPLAYED
    val statusDotColor = remember(completion) {
        when (completion) {
            GameCompletionStatus.BEATEN -> InfinityColors.Success
            GameCompletionStatus.COMPLETED_100 -> InfinityColors.TrophyGold
            GameCompletionStatus.PLAYING -> InfinityColors.ElectricCyan
            GameCompletionStatus.DROPPED -> InfinityColors.Danger
            GameCompletionStatus.UNPLAYED -> null
        }
    }
    val pad = if (compact) 5.dp else 6.dp

    AnimatedVisibility(
        visible = isFocused && (isNewGame || statusDotColor != null || game.isFavorite),
        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.86f, animationSpec = tween(150)),
        exit = fadeOut(tween(110)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isNewGame) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(pad)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF080A0E).copy(alpha = 0.82f))
                        .border(0.75.dp, InfinityColors.ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 2.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 4.5.dp else 5.5.dp)
                            .clip(CircleShape)
                            .background(InfinityColors.ElectricCyan)
                    )
                    Text(
                        text = "NEW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = if (compact) 7.5.sp else 8.5.sp,
                            lineHeight = if (compact) 8.5.sp else 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
            } else if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(pad)
                        .clip(CircleShape)
                        .background(Color(0xFF080A0E).copy(alpha = 0.80f))
                        .border(0.75.dp, statusDotColor.copy(alpha = 0.55f), CircleShape)
                        .padding(3.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 5.5.dp else 6.5.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                }
            }

            if (game.isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(pad)
                        .clip(CircleShape)
                        .background(Color(0xFF080A0E).copy(alpha = 0.80f))
                        .padding(if (compact) 3.dp else 3.5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = InfinityColors.Danger,
                        modifier = Modifier.size(if (compact) 10.dp else 11.dp)
                    )
                }
            }
        }
    }
}

/**
 * Frameless edge-to-edge game cover card with Infinity-FE Cool-Tech focus treatment:
 * - Authentic physical console box aspect ratio
 * - Snappy spring pop with subtle directional tilt on controller focus
 * - Dual-tone gradient focus ring with soft outer halo
 * - Subtle colored spotlight pool beneath the lifted cover when focused
 * - Cartridge-style typographic fallback tinted by console color when cover art is unscraped
 * - Focused-only subtle NEW / status / favorite badges; unfocused box art stays completely clean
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
    fillCellBounds: Boolean = false,
    platformAccentHex: String? = null
) {
    val primaryAccent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val cartridgeColor = remember(game.platformId, platformAccentHex, primaryAccent) {
        resolvePlatformSignatureColor(
            platformIdOrSlug = game.platformId,
            explicitHex = platformAccentHex,
            fallback = primaryAccent
        )
    }
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.HandheldFocusPopSpring,
        label = "cardFocusProgress"
    )

    val context = LocalContext.current
    val artPath = remember(game.coverArtPath, game.screenshotPath, game.heroArtPath) {
        resolveValidArtworkPath(game.coverArtPath, game.screenshotPath, game.heroArtPath)
    }
    val model = remember(artPath, context) { artworkImageRequest(context, artPath, 240, 240) }
    val knownRatio = remember(game.platformId) { resolvePlatformBoxArtAspectRatio(game.platformId) }
    var imageNaturalAspect by remember(artPath) { mutableStateOf<Float?>(null) }
    var loadFailed by remember(artPath) { mutableStateOf(false) }
    val boxAspect = remember(game.platformId, knownRatio, imageNaturalAspect) {
        resolveBoxArtAspectRatio(game.platformId, if (knownRatio == null) imageNaturalAspect else null)
    }
    val cardShape = remember { RoundedCornerShape(12.dp) }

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
                    .handheldFocusTilt(isFocused = isSelected, maxTiltDeg = 2.4f)
                    .graphicsLayer {
                        val p = focusProgressState.value.coerceIn(0f, 1.12f)
                        val s = lerpFloat(1f, 1.06f, p)
                        scaleX = s
                        scaleY = s
                    }
                    .drawBehind {
                        val p = focusProgressState.value.coerceIn(0f, 1f)
                        if (p > 0.01f) {
                            // Subtle colored spotlight pool beneath the lifted cover
                            val poolWidth = size.width * 0.96f
                            val poolHeight = 16.dp.toPx()
                            val poolCenter = Offset(size.width * 0.5f, size.height + 2.dp.toPx())
                            drawOval(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to primaryAccent.copy(alpha = 0.34f * p),
                                        0.52f to secondaryAccent.copy(alpha = 0.14f * p),
                                        1.0f to Color.Transparent
                                    ),
                                    center = poolCenter,
                                    radius = (poolWidth * 0.52f).coerceAtLeast(12f)
                                ),
                                topLeft = Offset(
                                    x = (size.width - poolWidth) * 0.5f,
                                    y = size.height - poolHeight * 0.36f
                                ),
                                size = Size(poolWidth, poolHeight)
                            )

                            // Soft dual-tone outer halo
                            val outline = cardShape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        primaryAccent.copy(alpha = 0.30f * p),
                                        secondaryAccent.copy(alpha = 0.22f * p)
                                    )
                                ),
                                style = Stroke(width = 4.6.dp.toPx())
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
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    lerp(InfinityColors.HairlineTopRim, primaryAccent, p),
                                    lerp(InfinityColors.HairlineBottomRim, secondaryAccent.copy(alpha = 0.94f), p)
                                )
                            ),
                            style = Stroke(width = lerpFloat(0.85.dp.toPx(), 2.1.dp.toPx(), p))
                        )
                    }
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
            ) {
                if (model != null && !loadFailed) {
                    AsyncImage(
                        model = model,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        onSuccess = { state ->
                            loadFailed = false
                            if (knownRatio == null) {
                                val d = state.result.drawable
                                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                                    imageNaturalAspect = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                                }
                            }
                        },
                        onError = { loadFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CartridgeFallbackCover(
                        title = game.title,
                        platformShortName = platformShortName,
                        consoleColor = cartridgeColor,
                        compact = fillCellBounds
                    )
                }

                FocusedGameCoverBadges(
                    game = game,
                    isFocused = isSelected,
                    compact = fillCellBounds,
                    modifier = Modifier.fillMaxSize()
                )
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
 * Smoked-Satin Console & Smart Folder card:
 * - Stays calm, neutral dark smoked glass when unfocused so dark-studio hardware renders breathe.
 * - Lights up ONLY when focused with the platform's signature brand accent (dual-tone gradient
 *   ring, soft outer halo, brand-tinted folder icon & monospace game count).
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
    val fallbackAccent = accentOverride ?: LocalAccentColor.current
    val brandPrimary = remember(console.accentHex, fallbackAccent) {
        InfinityColors.parseHexColorOrNull(console.accentHex) ?: fallbackAccent
    }
    val brandSecondary = remember(console.accentHex, brandPrimary, cornerSecondaryColor) {
        if (InfinityColors.parseHexColorOrNull(console.accentHex) != null) {
            InfinityColors.complementarySecondaryForColor(brandPrimary)
        } else {
            cornerSecondaryColor
        }
    }
    val glowAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.HandheldFocusPopSpring,
        label = "consoleGlowAlpha"
    )
    // Wait 0.2s when hovered/focused, then play one crisp animation and hold still
    val hoverAnimProgress = remember(console.id) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(isSelected, console.id) {
        if (isSelected) {
            kotlinx.coroutines.delay(FOLDER_HOVER_ANIMATION_DELAY_MS)
            hoverAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 440,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            )
        } else {
            hoverAnimProgress.animateTo(
                targetValue = 0f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 160,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            )
        }
    }

    val cardRadius = if (compact) 14.dp else 16.dp
    val cardShape = remember(cardRadius) { RoundedCornerShape(cardRadius) }
    val isDualScreenMode = LocalIsDualScreenActive.current
    val isSmartOrAndroid = console.kind != ConsoleTileKind.ROM_PLATFORM ||
        ConsoleStudioArtCatalog.isSmartOrAndroidFolder(console.id)
    val studioBackdropRes = remember(console.id, console.silhouetteId, isDualScreenMode) {
        ConsoleStudioArtCatalog.studioBackdropResForTile(
            platformId = console.id,
            silhouetteId = console.silhouetteId,
            isDualScreenMode = isDualScreenMode
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .handheldFocusTilt(isFocused = isSelected, maxTiltDeg = 2.2f)
            .graphicsLayer {
                val p = glowAlphaState.value.coerceIn(0f, 1.12f)
                val s = lerpFloat(1f, 1.045f, p)
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val p = glowAlphaState.value.coerceIn(0f, 1f)
                val h = hoverAnimProgress.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                brandPrimary.copy(alpha = (0.30f + 0.18f * h) * p),
                                brandSecondary.copy(alpha = (0.22f + 0.14f * h) * p)
                            )
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = (5.0.dp + 1.6.dp * h).toPx())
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
                    val h = hoverAnimProgress.value.coerceIn(0f, 1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lerp(InfinityColors.GlassSurfaceTop, lerp(Color(0xFF171E2A), brandPrimary, 0.16f + 0.08f * h), p),
                                lerp(InfinityColors.GlassSurfaceBottom, lerp(Color(0xFF0E131B), brandSecondary, 0.09f + 0.06f * h), p)
                            )
                        )
                    )
                }
                .drawWithContent {
                    drawContent()
                    val animP = glowAlphaState.value.coerceIn(0f, 1f)
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    val borderBrush = Brush.linearGradient(
                        colors = listOf(
                            lerp(InfinityColors.HairlineTopRim, brandPrimary, animP),
                            lerp(InfinityColors.HairlineBottomRim, brandSecondary.copy(alpha = 0.94f), animP)
                        )
                    )
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = cr,
                        style = Stroke(width = lerpFloat(0.85.dp.toPx(), 2.1.dp.toPx(), animP))
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onDoubleClick = onDoubleClickOrOpen
                )
        ) {
            if (studioBackdropRes != null) {
                // Zero-recomposition GPU crossfade between static muted and vivid ColorFilters
                val studioPainter = painterResource(id = studioBackdropRes)
                Image(
                    painter = studioPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ConsolePhotoMutedFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = glowAlphaState.value.coerceIn(0f, 1f)
                            val h = hoverAnimProgress.value.coerceIn(0f, 1f)
                            val hoverBlend = (p * 0.22f + h * 0.78f).coerceIn(0f, 1f)
                            val photoScale = 1f + 0.075f * h
                            scaleX = photoScale
                            scaleY = photoScale
                            translationY = -4.dp.toPx() * h
                            alpha = lerpFloat(0.46f, 0.0f, hoverBlend)
                        }
                )
                Image(
                    painter = studioPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ConsolePhotoVividFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = glowAlphaState.value.coerceIn(0f, 1f)
                            val h = hoverAnimProgress.value.coerceIn(0f, 1f)
                            val hoverBlend = (p * 0.22f + h * 0.78f).coerceIn(0f, 1f)
                            val photoScale = 1f + 0.075f * h
                            scaleX = photoScale
                            scaleY = photoScale
                            translationY = -4.dp.toPx() * h
                            alpha = hoverBlend
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val p = glowAlphaState.value.coerceIn(0f, 1f)
                            val h = hoverAnimProgress.value.coerceIn(0f, 1f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to lerp(Color(0xFF080A0E), brandPrimary, (0.16f + 0.22f * h) * p)
                                            .copy(alpha = lerpFloat(0.36f, 0.04f, h)),
                                        0.56f to lerp(Color(0xFF080A0E), brandPrimary, (0.08f + 0.12f * h) * p)
                                            .copy(alpha = lerpFloat(0.48f, 0.08f, h)),
                                        1.0f to lerp(Color(0xFF080A0E), brandPrimary, (0.20f + 0.14f * h) * p)
                                            .copy(alpha = lerpFloat(0.88f, 0.68f, h))
                                    )
                                )
                            )
                        }
                )
            }

            val padH = if (compact) 8.dp else 12.dp
            val padV = if (compact) 8.dp else 12.dp
            val countColor = if (isSelected) {
                lerp(Color.White, brandPrimary, 0.68f)
            } else {
                InfinityColors.TextSecondary.copy(alpha = 0.88f)
            }
            val companyLabel = remember(console.kind, console.manufacturer) {
                formatConsoleCompanyLabel(console)
            }
            val releaseYearLabel = remember(console.kind, console.releaseYear) {
                formatConsoleReleaseYear(console)
            }

            if (studioBackdropRes == null && isSmartOrAndroid) {
                val p = glowAlphaState.value.coerceIn(0f, 1f)
                val h = hoverAnimProgress.value.coerceIn(0f, 1f)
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
                        SmartFolderVectorEmblem(
                            folderId = console.id,
                            kind = console.kind,
                            accent = brandPrimary,
                            secondaryAccent = brandSecondary,
                            focusProgress = p,
                            isFocused = isSelected,
                            hoverAnimProgress = h,
                            compact = compact,
                            largeStage = !compact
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
                            accentHint = brandPrimary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = formatShowcaseGameCount(console),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                lineHeight = if (compact) 11.5.sp else 12.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = countColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (companyLabel != null) {
                        Text(
                            text = companyLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = if (compact) 8.sp else 9.sp,
                                lineHeight = if (compact) 9.5.sp else 10.5.sp,
                                letterSpacing = 1.25.sp,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.85f),
                                    offset = Offset(0f, 1f),
                                    blurRadius = 4f
                                )
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) {
                                InfinityColors.TextSecondary.copy(alpha = 0.92f)
                            } else {
                                InfinityColors.TextMuted.copy(alpha = 0.90f)
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(if (compact) 1.dp else 2.dp))
                    }
                    AuthenticConsoleWordmark(
                        console = console,
                        compact = compact,
                        accentHint = brandPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                    val metaText = remember(console.id, console.gameCount, console.kind, releaseYearLabel) {
                        val gamesLabel = formatShowcaseGameCount(console)
                        if (releaseYearLabel != null) {
                            buildAnnotatedString {
                                append(releaseYearLabel)
                                pushStyle(SpanStyle(color = InfinityColors.TextMuted.copy(alpha = 0.65f)))
                                append("  |  ")
                                pop()
                                append(gamesLabel)
                            }
                        } else {
                            AnnotatedString(gamesLabel)
                        }
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            lineHeight = if (compact) 11.5.sp else 12.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = countColor,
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

private val ConsolePhotoMutedFilter: androidx.compose.ui.graphics.ColorFilter by lazy {
    val sat = androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0.24f) }
    val gain = androidx.compose.ui.graphics.ColorMatrix(
        floatArrayOf(
            0.92f, 0f, 0f, 0f, 0f,
            0f, 0.92f, 0f, 0f, 0f,
            0f, 0f, 0.92f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    gain.timesAssign(sat)
    androidx.compose.ui.graphics.ColorFilter.colorMatrix(gain)
}

private val ConsolePhotoVividFilter: androidx.compose.ui.graphics.ColorFilter by lazy {
    val sat = androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1.88f) }
    val gain = androidx.compose.ui.graphics.ColorMatrix(
        floatArrayOf(
            1.26f, 0f, 0f, 0f, 3.5f,
            0f, 1.26f, 0f, 0f, 3.5f,
            0f, 0f, 1.26f, 0f, 3.5f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    gain.timesAssign(sat)
    androidx.compose.ui.graphics.ColorFilter.colorMatrix(gain)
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

fun formatConsoleCompanyLabel(console: ConsoleTileInfo): String? {
    if (console.kind != ConsoleTileKind.ROM_PLATFORM) return null
    val trimmed = console.manufacturer.trim()
    return trimmed.takeIf { it.isNotEmpty() }?.uppercase()
}

fun formatConsoleReleaseYear(console: ConsoleTileInfo): String? {
    if (console.kind != ConsoleTileKind.ROM_PLATFORM) return null
    return console.releaseYear.takeIf { it in 1970..2035 }?.toString()
}

fun formatShowcaseGameCount(console: ConsoleTileInfo): String {
    if (console.kind == ConsoleTileKind.ANDROID_GAMES) {
        return "${console.gameCount} ${if (console.gameCount == 1) "app" else "apps"}"
    }
    return "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
}

fun formatConsoleMetaLine(console: ConsoleTileInfo): String {
    val countLabel = formatShowcaseGameCount(console)
    val year = formatConsoleReleaseYear(console)
    return if (year != null) "$year | $countLabel" else countLabel
}

fun formatConsoleCaptionSubtitle(console: ConsoleTileInfo): String = formatConsoleMetaLine(console)

@Composable
fun ConsoleCardCaption(
    console: ConsoleTileInfo,
    isFocused: Boolean,
    compact: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val unifiedAccent = InfinityColors.parseHexColorOrNull(console.accentHex)
        ?: accentOverride
        ?: LocalAccentColor.current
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
