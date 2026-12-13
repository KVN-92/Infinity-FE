package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ChildProfileIcon
import com.infinityfe.app.data.prefs.KidOsWorld
import com.infinityfe.app.display.ChildPortalTransitionState
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.domain.ChildPlaytimeStatus
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont

fun childProfileAvatarIcon(icon: ChildProfileIcon): ImageVector = when (icon) {
    ChildProfileIcon.STAR -> Icons.Rounded.Star
    ChildProfileIcon.ROCKET -> Icons.Rounded.RocketLaunch
    ChildProfileIcon.GAMEPAD -> Icons.Rounded.SportsEsports
    ChildProfileIcon.CROWN -> Icons.Rounded.WorkspacePremium
    ChildProfileIcon.ROBOT -> Icons.Rounded.SmartToy
    ChildProfileIcon.SHIELD -> Icons.Rounded.Shield
}

@Immutable
data class KidWorldPalette(
    val world: KidOsWorld,
    val baseBackground: Color,
    val surfaceTop: Color,
    val surfaceBottom: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val playGreen: Color,
    val starGold: Color,
    val cardBorderResting: Color
)

@Composable
fun rememberKidWorldPalette(
    world: KidOsWorld,
    profileAccentHex: String
): KidWorldPalette {
    return remember(world, profileAccentHex) {
        val baseBg = DynamicPaletteExtractor.parseColorSafe(world.baseBgHex, Color(0xFF070B1E))
        val surfTop = DynamicPaletteExtractor.parseColorSafe(world.surfaceTopHex, Color(0xFF131C3D))
        val surfBot = DynamicPaletteExtractor.parseColorSafe(world.surfaceBottomHex, Color(0xFF0A1026))
        val worldPrimary = DynamicPaletteExtractor.parseColorSafe(world.primaryHex, Color(0xFF38BDF8))
        val profilePrimary = DynamicPaletteExtractor.parseColorSafe(profileAccentHex, worldPrimary)
        val secondary = DynamicPaletteExtractor.parseColorSafe(world.secondaryHex, Color(0xFFA855F7))
        KidWorldPalette(
            world = world,
            baseBackground = baseBg,
            surfaceTop = surfTop,
            surfaceBottom = surfBot,
            primaryAccent = profilePrimary,
            secondaryAccent = secondary,
            playGreen = Color(0xFF10B981),
            starGold = Color(0xFFFBBF24),
            cardBorderResting = worldPrimary.copy(alpha = 0.34f)
        )
    }
}

/**
 * AMOLED-safe, 0-FPS idle Canvas backdrop tailored to each [KidOsWorld].
 */
@Composable
fun KidWorldCanvasBackdrop(
    world: KidOsWorld,
    palette: KidWorldPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.baseBackground)

        // Soft upper-left and lower-right radial candy glows
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primaryAccent.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.18f, size.height * 0.16f),
                radius = size.maxDimension * 0.52f
            ),
            radius = size.maxDimension * 0.52f,
            center = Offset(size.width * 0.18f, size.height * 0.16f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.secondaryAccent.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.85f, size.height * 0.82f),
                radius = size.maxDimension * 0.48f
            ),
            radius = size.maxDimension * 0.48f,
            center = Offset(size.width * 0.85f, size.height * 0.82f)
        )

        when (world) {
            KidOsWorld.STARRY_SPACE -> drawStarrySpaceDecor(palette)
            KidOsWorld.CANDY_ARCADE -> drawCandyArcadeDecor(palette)
            KidOsWorld.SUNNY_TOYBOX -> drawSunnyToyboxDecor(palette)
            KidOsWorld.DINO_JUNGLE -> drawDinoJungleDecor(palette)
            KidOsWorld.CLASSIC_OS -> Unit
        }
    }
}

private fun DrawScope.drawStarrySpaceDecor(palette: KidWorldPalette) {
    val starPoints = listOf(
        0.08f to 0.22f, 0.16f to 0.68f, 0.28f to 0.14f, 0.44f to 0.24f,
        0.62f to 0.15f, 0.76f to 0.28f, 0.91f to 0.19f, 0.88f to 0.62f,
        0.71f to 0.78f, 0.34f to 0.84f
    )
    starPoints.forEachIndexed { idx, (rx, ry) ->
        val c = Offset(size.width * rx, size.height * ry)
        val r = if (idx % 2 == 0) 6.dp.toPx() else 4.dp.toPx()
        val tint = if (idx % 3 == 0) palette.starGold else palette.primaryAccent
        drawFourPointSparkle(c, r, tint.copy(alpha = 0.28f))
    }
    // Friendly ringed planet in top-right background
    val planetCenter = Offset(size.width * 0.87f, size.height * 0.24f)
    val planetRadius = (size.minDimension * 0.085f).coerceAtLeast(18f)
    drawCircle(
        color = palette.secondaryAccent.copy(alpha = 0.16f),
        radius = planetRadius,
        center = planetCenter
    )
    drawOval(
        color = palette.primaryAccent.copy(alpha = 0.22f),
        topLeft = Offset(planetCenter.x - planetRadius * 1.65f, planetCenter.y - planetRadius * 0.36f),
        size = Size(planetRadius * 3.3f, planetRadius * 0.72f),
        style = Stroke(width = 2.5.dp.toPx())
    )
}

private fun DrawScope.drawCandyArcadeDecor(palette: KidWorldPalette) {
    val bubbles = listOf(
        Triple(0.10f, 0.30f, 0.065f),
        Triple(0.24f, 0.78f, 0.050f),
        Triple(0.84f, 0.26f, 0.075f),
        Triple(0.90f, 0.72f, 0.055f),
        Triple(0.54f, 0.18f, 0.042f)
    )
    bubbles.forEachIndexed { idx, (rx, ry, rr) ->
        val center = Offset(size.width * rx, size.height * ry)
        val radius = size.minDimension * rr
        val tint = if (idx % 2 == 0) palette.primaryAccent else palette.secondaryAccent
        drawCircle(color = tint.copy(alpha = 0.11f), radius = radius, center = center)
        drawCircle(
            color = tint.copy(alpha = 0.24f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawSunnyToyboxDecor(palette: KidWorldPalette) {
    val blockSize = (size.minDimension * 0.08f).coerceAtLeast(20f)
    val spots = listOf(
        0.07f to 0.72f,
        0.86f to 0.20f,
        0.89f to 0.74f
    )
    spots.forEachIndexed { idx, (rx, ry) ->
        val topLeft = Offset(size.width * rx, size.height * ry)
        val tint = when (idx % 3) {
            0 -> palette.starGold
            1 -> palette.primaryAccent
            else -> palette.secondaryAccent
        }
        drawRoundRect(
            color = tint.copy(alpha = 0.12f),
            topLeft = topLeft,
            size = Size(blockSize, blockSize),
            cornerRadius = CornerRadius(blockSize * 0.28f, blockSize * 0.28f)
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.24f),
            topLeft = topLeft,
            size = Size(blockSize, blockSize),
            cornerRadius = CornerRadius(blockSize * 0.28f, blockSize * 0.28f),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawDinoJungleDecor(palette: KidWorldPalette) {
    val fireflies = listOf(
        0.12f to 0.25f, 0.22f to 0.74f, 0.48f to 0.16f,
        0.74f to 0.22f, 0.86f to 0.68f, 0.64f to 0.82f
    )
    fireflies.forEachIndexed { idx, (rx, ry) ->
        val c = Offset(size.width * rx, size.height * ry)
        val tint = if (idx % 2 == 0) palette.starGold else palette.playGreen
        drawCircle(color = tint.copy(alpha = 0.18f), radius = 9.dp.toPx(), center = c)
        drawCircle(color = tint.copy(alpha = 0.42f), radius = 3.5.dp.toPx(), center = c)
    }
}

internal fun DrawScope.drawFourPointSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Friendly top Kid OS banner with avatar icon greeting, colorful visual time-remaining bar,
 * battery badge, and subtle Parent PIN unlock button.
 */
@Composable
fun KidOsTopGreetingHeader(
    profile: ChildProfileConfig,
    palette: KidWorldPalette,
    playtimeStatus: ChildPlaytimeStatus?,
    telemetry: DeviceTelemetry,
    onRequestParentUnlockPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSecs = (profile.playtimeLimitMinutes * 60L).coerceAtLeast(1L)
    val remSecs = playtimeStatus?.remainingSeconds ?: profile.remainingSeconds
    val progress = if (profile.hasPlaytimeLimit) {
        (remSecs.toFloat() / totalSecs.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val barColor = when {
        !profile.hasPlaytimeLimit -> palette.playGreen
        progress > 0.35f -> palette.playGreen
        progress > 0.15f -> palette.starGold
        else -> Color(0xFFFB7185)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("kid_os_top_greeting_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Kid Avatar Badge + Greeting (Colorful Frosted Glass)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceTop.copy(alpha = 0.58f),
            border = BorderStroke(1.2.dp, palette.primaryAccent.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent.copy(alpha = 0.24f))
                        .border(1.2.dp, palette.primaryAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = childProfileAvatarIcon(profile.resolvedIcon),
                        contentDescription = null,
                        tint = palette.primaryAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column {
                    Text(
                        text = "${profile.name}'s ${palette.world.shortLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 2. Visual Time-Remaining Meter Pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceTop.copy(alpha = 0.56f),
            border = BorderStroke(1.1.dp, barColor.copy(alpha = 0.58f)),
            modifier = Modifier.testTag("kid_os_time_bar_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (profile.hasPlaytimeLimit) Icons.Rounded.Schedule else Icons.Rounded.Star,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(16.dp)
                )
                if (profile.hasPlaytimeLimit) {
                    Box(
                        modifier = Modifier
                            .width(76.dp)
                            .height(9.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.coerceAtLeast(0.06f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor)
                        )
                    }
                    Text(
                        text = playtimeStatus?.formattedRemaining() ?: "${profile.playtimeLimitMinutes}m",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = "Free Play",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                }
            }
        }

        // 3. Friendly Battery Pill
        val battPct = telemetry.batteryPercent.coerceIn(0, 100)
        val battTint = when {
            telemetry.isCharging -> palette.playGreen
            battPct <= 20 -> Color(0xFFFB7185)
            else -> palette.primaryAccent
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceTop.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, battTint.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (telemetry.isCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryFull
                    },
                    contentDescription = "Battery $battPct percent",
                    tint = battTint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "$battPct%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // 4. Subtle Tucked Parent PIN Lock Button
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceBottom.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onRequestParentUnlockPin() }
                .testTag("kid_os_parent_unlock_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Parent PIN Unlock",
                    tint = InfinityColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Parent",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextSecondary
                )
            }
        }
    }
}

/**
 * Oversized, super-easy bottom controller hint pills for young readers:
 * `[LB/RB] SHELF` on the left, `[Y] VIEW`, `[B] BACK`, `[X] STAR`, `[A] PLAY!` on the right.
 */
@Composable
fun KidOsBigPromptFooter(
    palette: KidWorldPalette,
    glyphGeneration: ButtonGlyphGeneration,
    showFavoriteHint: Boolean,
    showBackHint: Boolean,
    showViewToggleHint: Boolean,
    modifier: Modifier = Modifier
) {
    val glyphs = remember(glyphGeneration) { buttonGlyphsFor(glyphGeneration) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        palette.surfaceBottom.copy(alpha = 0.62f)
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("kid_os_big_prompt_footer"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KidBigButtonHintPill(
                glyph = "${glyphs.leftBumper}/${glyphs.rightBumper}",
                label = "SHELF",
                accent = palette.primaryAccent
            )
            if (showViewToggleHint) {
                KidBigButtonHintPill(
                    glyph = glyphs.search,
                    label = "VIEW",
                    accent = palette.secondaryAccent
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackHint) {
                KidBigButtonHintPill(
                    glyph = glyphs.back,
                    label = "BACK",
                    accent = Color(0xFFFB7185)
                )
            }
            if (showFavoriteHint) {
                KidBigButtonHintPill(
                    glyph = glyphs.favorite,
                    label = "STAR",
                    accent = palette.starGold
                )
            }
            KidBigButtonHintPill(
                glyph = glyphs.confirm,
                label = "PLAY!",
                accent = palette.playGreen,
                emphasized = true
            )
        }
    }
}

@Composable
private fun KidBigButtonHintPill(
    glyph: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (emphasized) accent.copy(alpha = 0.26f) else accent.copy(alpha = 0.15f),
        border = BorderStroke(if (emphasized) 2.dp else 1.5.dp, accent.copy(alpha = 0.78f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (emphasized) 13.dp else 10.dp,
                vertical = 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = glyph,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF041019)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }
    }
}

/**
 * Cheerful ~680ms Portal Morph transition overlay shown across Display 0 & Display 1
 * when entering or exiting Child Mode.
 */
@Composable
fun ChildPortalTransitionOverlay(
    transition: ChildPortalTransitionState?,
    modifier: Modifier = Modifier
) {
    var cached by remember { mutableStateOf<ChildPortalTransitionState?>(null) }
    if (transition != null) {
        cached = transition
    }
    var burstActive by remember { mutableStateOf(false) }
    LaunchedEffect(transition?.nonce) {
        if (transition != null) {
            burstActive = false
            burstActive = true
        } else {
            burstActive = false
        }
    }
    val ringScale by animateFloatAsState(
        targetValue = if (burstActive && transition != null) 1.08f else 0.78f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "childPortalRingScale"
    )

    AnimatedVisibility(
        visible = transition != null,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(220)),
        modifier = modifier.fillMaxSize()
    ) {
        val active = cached ?: return@AnimatedVisibility
        val world = KidOsWorld.fromRaw(active.kidWorldKey)
        val icon = ChildProfileIcon.fromRaw(active.iconKey)
        val palette = rememberKidWorldPalette(world = world, profileAccentHex = active.accentHex)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.baseBackground.copy(alpha = 0.94f))
                .testTag("child_portal_transition_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val baseR = size.minDimension * 0.34f * ringScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.primaryAccent.copy(alpha = 0.34f),
                            palette.secondaryAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseR * 1.6f
                    ),
                    radius = baseR * 1.6f,
                    center = center
                )
                drawCircle(
                    color = palette.primaryAccent.copy(alpha = 0.50f),
                    radius = baseR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawCircle(
                    color = palette.secondaryAccent.copy(alpha = 0.35f),
                    radius = baseR * 1.24f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .scale(ringScale)
                    .widthIn(max = 420.dp)
                    .padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent.copy(alpha = 0.25f))
                        .border(3.dp, palette.primaryAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (active.enteringChildMode) {
                            childProfileAvatarIcon(icon)
                        } else {
                            Icons.Rounded.NightsStay
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    text = if (active.enteringChildMode) {
                        "Welcome, ${active.profileName}!"
                    } else {
                        "Parent Mode Restored"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (active.enteringChildMode) {
                        if (world.isKidThemed) "Entering ${world.displayLabel}..." else "Kid Sandbox Ready"
                    } else {
                        "Full Console OS Unlocked"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryAccent,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
