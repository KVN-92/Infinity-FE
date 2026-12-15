package com.infinityfe.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import com.infinityfe.app.R
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalIsDualScreenActive
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Delay before a hovered/focused folder card triggers its one-shot hover animation (`0.3s`).
 */
const val FOLDER_HOVER_ANIMATION_DELAY_MS: Long = 300L

/**
 * Resolves the hardware-accurate Downloads studio illustration:
 * - Dual-Screen: games & cover art floating into a Rainbow AYN Thor clamshell.
 * - Single-Screen: games & cover art floating into a Rainbow AYN Odin 3 handheld.
 */
@DrawableRes
fun downloadsStudioIllustrationRes(isDualScreenMode: Boolean): Int =
    if (isDualScreenMode) R.drawable.img_studio_downloads_thor else R.drawable.img_studio_downloads_odin3

/**
 * Frameless dark-studio 3D render illustration that feathers softly to 100% transparent on all
 * four edges via offscreen DstIn alpha masking so it melts invisibly into any glowing backdrop.
 */
@Composable
fun StudioVignetteIllustration(
    @DrawableRes drawableRes: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = accent,
    imageAlpha: Float = 0.90f,
    tintStrength: Float = 0.14f,
    contentDescription: String? = null
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            alpha = imageAlpha.coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                    if (tintStrength > 0.005f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = tintStrength.coerceIn(0f, 0.42f)),
                                    secondaryAccent.copy(alpha = (tintStrength * 0.50f).coerceIn(0f, 0.28f)),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.44f),
                                radius = (maxDim * 0.62f).coerceAtLeast(1f)
                            ),
                            blendMode = BlendMode.Plus
                        )
                    }
                    // Wide soft transparent alpha-mask feathering on all 4 edges + corners
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.22f to Color.Black,
                                0.76f to Color.Black,
                                1.0f to Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.22f to Color.Black,
                                0.78f to Color.Black,
                                1.0f to Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )
    }
}

/**
 * Shared frameless empty-state hero pairing a moody dark-studio 3D render with editorial typography
 * and optional controller/touch action slot.
 */
@Composable
fun FramelessIllustratedEmptyState(
    @DrawableRes drawableRes: Int,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = accent,
    illustrationHeight: Dp = 176.dp,
    illustrationWidth: Dp = 256.dp,
    actionContent: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StudioVignetteIllustration(
            drawableRes = drawableRes,
            accent = accent,
            secondaryAccent = secondaryAccent,
            imageAlpha = 0.86f,
            tintStrength = 0.18f,
            modifier = Modifier
                .widthIn(max = illustrationWidth)
                .fillMaxWidth()
                .height(illustrationHeight)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = 20.sp
            ),
            fontWeight = FontWeight.Bold,
            color = InfinityColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = InfinityColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 460.dp)
        )
        if (actionContent != null) {
            Spacer(modifier = Modifier.height(16.dp))
            actionContent()
        }
    }
}

/**
 * Playful-yet-refined 2D layered vector icons for smart console cards & Android Games:
 * - **All**: 2D Infinity logo ribbon with crisp one-shot glow/shimmer sweep after `0.2s` hover
 * - **Favorites**: Clean **symmetrical** 2D heart with one-shot heartbeat double-pop after `0.2s` hover
 * - **Collections**: 2D fanned-out video game cases that swing open & lift after `0.2s` hover
 * - **Android Games**: Mode-aware **AYN Thor** (Dual-Screen, glowing green Android mascot centered
 *   on top screen) or **AYN Odin 3** (Single-Screen, glowing green Android mascot centered on screen),
 *   with one-shot screen wake glow & mascot pop after `0.2s` hover
 *
 * Unfocused icons sit in softly muted color; hovering immediately brightens them, then after a
 * `200ms` dwell plays one crisp custom motion and holds still.
 */
@Composable
fun SmartFolderVectorEmblem(
    folderId: String?,
    kind: ConsoleTileKind,
    accent: Color,
    secondaryAccent: Color,
    focusProgress: Float,
    modifier: Modifier = Modifier,
    isFocused: Boolean = focusProgress > 0.5f,
    hoverAnimProgress: Float? = null,
    isDualScreenMode: Boolean = LocalIsDualScreenActive.current,
    compact: Boolean = false,
    largeStage: Boolean = false
) {
    val normalized = folderId?.trim()?.lowercase().orEmpty()
    val p = focusProgress.coerceIn(0f, 1f)

    // Self-managed 0.2s dwell one-shot animation if caller does not pass an external progress
    val internalHoverAnim = remember(normalized) { Animatable(0f) }
    LaunchedEffect(isFocused, normalized, hoverAnimProgress == null) {
        if (hoverAnimProgress != null) return@LaunchedEffect
        if (isFocused) {
            delay(FOLDER_HOVER_ANIMATION_DELAY_MS)
            internalHoverAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
        } else {
            internalHoverAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        }
    }
    val h = (hoverAnimProgress ?: internalHoverAnim.value).coerceIn(0f, 1f)

    val animatedScale by animateFloatAsState(
        targetValue = lerpFloat(0.76f, 1.04f, p),
        animationSpec = ConsoleMotion.HandheldFocusPopSpring,
        label = "smartFolder2dScale"
    )

    if (largeStage) {
        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val dynamicSide = (minOf(maxWidth, maxHeight) * 0.98f).coerceIn(60.dp, 144.dp)
            SmartFolder2dIconCanvas(
                normalized = normalized,
                kind = kind,
                accent = accent,
                secondaryAccent = secondaryAccent,
                focusProgress = p,
                hoverProgress = h,
                animatedScale = animatedScale,
                isDualScreenMode = isDualScreenMode,
                modifier = Modifier.size(dynamicSide)
            )
        }
    } else {
        val baseSize = if (compact) 58.dp else 90.dp
        SmartFolder2dIconCanvas(
            normalized = normalized,
            kind = kind,
            accent = accent,
            secondaryAccent = secondaryAccent,
            focusProgress = p,
            hoverProgress = h,
            animatedScale = animatedScale,
            isDualScreenMode = isDualScreenMode,
            modifier = modifier.size(baseSize)
        )
    }
}

/**
 * Softly mutes a color toward neutral slate when idle (`p == 0f`) and restores full rich color
 * as the cursor hovers (`p -> 1f`).
 */
private fun mutedOrVibrant(vibrant: Color, focusProgress: Float, mutedFloor: Float = 0.44f): Color {
    val luma = vibrant.red * 0.299f + vibrant.green * 0.587f + vibrant.blue * 0.114f
    val muted = Color(
        red = lerpFloat(luma * 0.86f, vibrant.red, mutedFloor),
        green = lerpFloat(luma * 0.88f, vibrant.green, mutedFloor),
        blue = lerpFloat(luma * 0.94f, vibrant.blue, mutedFloor),
        alpha = vibrant.alpha
    )
    return lerp(muted, vibrant, focusProgress.coerceIn(0f, 1f))
}

@Composable
private fun SmartFolder2dIconCanvas(
    normalized: String,
    kind: ConsoleTileKind,
    accent: Color,
    secondaryAccent: Color,
    focusProgress: Float,
    hoverProgress: Float,
    animatedScale: Float,
    isDualScreenMode: Boolean,
    modifier: Modifier = Modifier
) {
    val p = focusProgress.coerceIn(0f, 1f)
    val h = hoverProgress.coerceIn(0f, 1f)
    val isAllGamesFolder = normalized == ALL_GAMES_FOLDER_ID

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val hPx = size.height
            val cx = w * 0.5f
            val cy = hPx * 0.5f
            val baseRadius = (minOf(w, hPx) * 0.46f * animatedScale).coerceAtLeast(1f)

            val primaryColor = mutedOrVibrant(accent, p)
            val secondaryColor = mutedOrVibrant(secondaryAccent, p)

            // Symmetrical focused spotlight glow behind the 2D icon
            val glowAlpha = lerpFloat(0.08f, 0.26f, p) + 0.14f * h
            val glowPrimary = when {
                kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> Color(0xFFF43F5E)
                isAllGamesFolder -> Color(0xFF8B5CF6)
                kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> Color(0xFF38BDF8)
                kind == ConsoleTileKind.ANDROID_GAMES || normalized == ANDROID_APPS_PLATFORM_ID -> Color(0xFF3DDC84)
                else -> primaryColor
            }
            val glowSecondary = when {
                kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> Color(0xFFFB7185)
                isAllGamesFolder -> Color(0xFF00E5FF)
                kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> Color(0xFF38BDF8)
                kind == ConsoleTileKind.ANDROID_GAMES || normalized == ANDROID_APPS_PLATFORM_ID -> Color(0xFF10B981)
                else -> secondaryColor
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowPrimary.copy(alpha = glowAlpha),
                        glowSecondary.copy(alpha = glowAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = (baseRadius * (1.22f + 0.14f * h)).coerceAtLeast(1f)
                ),
                radius = baseRadius * (1.22f + 0.14f * h),
                center = Offset(cx, cy)
            )

            when {
                isAllGamesFolder -> {
                    // Official Infinity Logo emblem rendered as centered Image overlay below
                }
                kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> {
                    drawSymmetrical2dHeartIcon(cx, cy, baseRadius, p, h)
                }
                kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> {
                    drawPlayful2dFannedGameCasesIcon(cx, cy, baseRadius, p, h)
                }
                kind == ConsoleTileKind.ANDROID_GAMES || normalized == ANDROID_APPS_PLATFORM_ID -> {
                    drawAndroidGamesDeviceIcon(
                        cx = cx,
                        cy = cy,
                        unit = minOf(w, hPx) * animatedScale,
                        isDualScreen = isDualScreenMode,
                        p = p,
                        h = h
                    )
                }
                kind == ConsoleTileKind.RECENT_FOLDER || normalized == RECENT_FOLDER_ID -> {
                    drawPlayful2dClockIcon(cx, cy, baseRadius, primaryColor, secondaryColor, p, h)
                }
                else -> {
                    drawPlayful2dFolderIcon(cx, cy, baseRadius, primaryColor, secondaryColor, p, h)
                }
            }
        }

        if (isAllGamesFolder) {
            val saturation = lerpFloat(0.46f, 1.04f, p)
            val colorFilter = remember(saturation) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
            }
            val popScale = animatedScale * (1f + 0.05f * sin(h * PI).toFloat() + 0.025f * h)
            val liftDp = (-2.5f * h).dp
            Image(
                painter = painterResource(id = R.drawable.img_infinity_logo_emblem),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                alpha = lerpFloat(0.82f, 1.0f, p),
                modifier = Modifier
                    .fillMaxSize(0.84f)
                    .graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                        translationY = liftDp.toPx()
                    }
            )
        }
    }
}

/**
 * Mode-aware **Android Games** folder icon:
 * - Dual-Screen mode: clean 2D **AYN Thor** clamshell with glowing green Android mascot centered on top screen.
 * - Single-Screen mode: clean 2D **AYN Odin 3** handheld with glowing green Android mascot centered on screen.
 * Idle = softly muted Rainbow retro gray; hover brightens + after 0.2s dwell plays a crisp screen-wake pop.
 */
private fun DrawScope.drawAndroidGamesDeviceIcon(
    cx: Float,
    cy: Float,
    unit: Float,
    isDualScreen: Boolean,
    p: Float,
    h: Float
) {
    // Softly muted color at idle (0.58), brightening smoothly to full crisp Rainbow retro gray (1.0) on hover
    val colorBlend = lerpFloat(0.56f, 1.0f, p)
    val liftY = -unit * 0.032f * h
    val popScale = 1f + 0.055f * sin(h * PI).toFloat() + 0.025f * h
    val palette = aynRainbowPalette(
        colorBlend = colorBlend,
        accentColor = Color(0xFF3DDC84)
    )
    if (isDualScreen) {
        drawAynThor2D(
            cx = cx,
            cy = cy + liftY,
            u = unit * 1.04f * popScale,
            palette = palette,
            colorBlend = colorBlend,
            showDockPreview = false,
            autoHideDockPreview = false,
            showAndroidMascot = true,
            hoverAnimProgress = h
        )
    } else {
        drawAynOdin32D(
            cx = cx,
            cy = cy + liftY,
            u = unit * 0.88f * popScale,
            palette = palette,
            colorBlend = colorBlend,
            showAndroidMascot = true,
            hoverAnimProgress = h
        )
    }
}

/**
 * Clean, strictly **mirror-symmetrical** 2D layered Heart icon for "Favorites":
 * - Mirror-balanced left and right lobes, vertical symmetric gradient, and mirrored twin rim highlights.
 * - Zero floating sparkles or stray dots.
 * - After `0.3s` hover dwell (`h: 0 -> 1`), plays one crisp **heartbeat double-pop** (lub-dub) and holds still.
 */
private fun DrawScope.drawSymmetrical2dHeartIcon(
    cx: Float,
    cy: Float,
    r: Float,
    p: Float,
    h: Float
) {
    // Crisp two-beat heartbeat pulse (lub-dub) during h in [0, 1], settling gently lifted at h == 1
    val beat1 = exp(-((h - 0.26f) * (h - 0.26f)) / 0.011f) * 0.14f
    val beat2 = exp(-((h - 0.58f) * (h - 0.58f)) / 0.014f) * 0.095f
    val heartScale = r * 0.90f * (1f + beat1 + beat2 + 0.035f * h)
    val liftY = -r * 0.04f * h
    val drawCy = cy + liftY

    val topGlowRose = mutedOrVibrant(Color(0xFFFF7A9A), p)
    val midRose = mutedOrVibrant(Color(0xFFF43F5E), p)
    val deepRose = mutedOrVibrant(Color(0xFFE11D48), p)
    val baseShadow = mutedOrVibrant(Color(0xFF881337), p)
    val iconAlpha = lerpFloat(0.80f, 1.0f, p)

    fun buildSymmetricalHeartPath(s: Float, dy: Float = 0f): Path = Path().apply {
        val ty = drawCy - s * 0.30f + dy
        val by = drawCy + s * 0.84f + dy
        moveTo(cx, by)
        // Left half (exact mirror of right half)
        cubicTo(
            cx - s * 1.12f, drawCy + s * 0.14f + dy,
            cx - s * 1.04f, ty - s * 0.66f,
            cx - s * 0.45f, ty - s * 0.56f
        )
        cubicTo(
            cx - s * 0.17f, ty - s * 0.51f,
            cx - s * 0.04f, ty - s * 0.22f,
            cx, ty - s * 0.06f
        )
        // Right half (exact mirror of left half)
        cubicTo(
            cx + s * 0.04f, ty - s * 0.22f,
            cx + s * 0.17f, ty - s * 0.51f,
            cx + s * 0.45f, ty - s * 0.56f
        )
        cubicTo(
            cx + s * 1.04f, ty - s * 0.66f,
            cx + s * 1.12f, drawCy + s * 0.14f + dy,
            cx, by
        )
        close()
    }

    // Symmetrical 2D base depth rim
    val shadowHeart = buildSymmetricalHeartPath(heartScale * 1.02f, dy = heartScale * 0.065f)
    drawPath(shadowHeart, color = baseShadow.copy(alpha = 0.72f * iconAlpha))

    // Symmetrical vertical gradient fill
    val mainHeart = buildSymmetricalHeartPath(heartScale)
    drawPath(
        path = mainHeart,
        brush = Brush.verticalGradient(
            colors = listOf(
                topGlowRose.copy(alpha = iconAlpha),
                midRose.copy(alpha = iconAlpha),
                deepRose.copy(alpha = iconAlpha)
            ),
            startY = drawCy - heartScale * 0.90f,
            endY = drawCy + heartScale * 0.86f
        )
    )

    // Symmetrical inner highlight heart for crisp layered 2D dimension
    val innerHeart = buildSymmetricalHeartPath(heartScale * 0.78f, dy = -heartScale * 0.02f)
    drawPath(
        path = innerHeart,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.14f + 0.12f * p + 0.08f * h) * iconAlpha),
                Color.Transparent
            ),
            startY = drawCy - heartScale * 0.72f,
            endY = drawCy + heartScale * 0.40f
        )
    )

    // Symmetrical crisp rim stroke
    drawPath(
        path = mainHeart,
        color = Color(0xFFFFCBD7).copy(alpha = lerpFloat(0.24f, 0.62f, p)),
        style = Stroke(width = (r * 0.052f).coerceAtLeast(1.4f), join = StrokeJoin.Round)
    )

    // Twin mirror-balanced curved sheen highlights on BOTH upper lobes (strictly symmetrical)
    val lobeShineAlpha = lerpFloat(0.30f, 0.62f, p) + 0.12f * h
    val shineStroke = (r * 0.085f).coerceAtLeast(2.0f)
    for (sign in listOf(-1f, 1f)) {
        val lobeShine = Path().apply {
            moveTo(cx + sign * heartScale * 0.64f, drawCy - heartScale * 0.28f)
            cubicTo(
                cx + sign * heartScale * 0.64f, drawCy - heartScale * 0.56f,
                cx + sign * heartScale * 0.44f, drawCy - heartScale * 0.64f,
                cx + sign * heartScale * 0.26f, drawCy - heartScale * 0.54f
            )
        }
        drawPath(
            path = lobeShine,
            color = Color.White.copy(alpha = lobeShineAlpha),
            style = Stroke(width = shineStroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Clean, strictly **mirror-symmetrical** 2D 3-Card Game Collection Fan icon for "Collections":
 * - Two identical flanking cards rotated at `-fanAngle` and `+fanAngle` behind a centered hero card.
 * - Every card uses a centered top header bar, centered geometric diamond emblem, and centered bottom pill
 *   (no left-only spine, no rightward play arrow, no mismatched left/right colors, and no floating sparkles).
 */
private fun DrawScope.drawPlayful2dFannedGameCasesIcon(
    cx: Float,
    cy: Float,
    r: Float,
    p: Float,
    h: Float
) {
    val caseW = r * 0.76f
    val caseH = r * 1.10f
    val corner = CornerRadius(r * 0.13f, r * 0.13f)
    val fanEase = h + 0.10f * sin(h * PI).toFloat()
    val fanAngle = lerpFloat(13f, 25f, fanEase)
    val sideDropY = lerpFloat(r * 0.08f, r * 0.14f, fanEase)
    val sideSpreadX = lerpFloat(r * 0.36f, r * 0.54f, fanEase)
    val centerLiftY = lerpFloat(0f, -r * 0.11f, fanEase)
    val pivot = Offset(cx, cy + caseH * 0.46f)
    val iconAlpha = lerpFloat(0.82f, 1.0f, p)

    fun drawSymmetricalCollectionCard(
        centerOffset: Offset,
        rotationDeg: Float,
        bodyTop: Color,
        bodyBottom: Color,
        bannerColor: Color,
        accentEmblem: Color,
        isCenterHero: Boolean
    ) {
        val left = centerOffset.x - caseW * 0.5f
        val top = centerOffset.y - caseH * 0.5f
        val matrixPivot = Offset(centerOffset.x, pivot.y)
        drawContext.canvas.save()
        drawContext.transform.rotate(degrees = rotationDeg, pivot = matrixPivot)

        // Symmetrical centered drop shadow
        drawRoundRect(
            color = Color(0xFF06080E).copy(alpha = 0.70f * iconAlpha),
            topLeft = Offset(left - 1.5f, top + 2.5f),
            size = Size(caseW + 3f, caseH + 2f),
            cornerRadius = corner
        )

        // Symmetrical card body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(bodyTop.copy(alpha = iconAlpha), bodyBottom.copy(alpha = iconAlpha)),
                startY = top,
                endY = top + caseH
            ),
            topLeft = Offset(left, top),
            size = Size(caseW, caseH),
            cornerRadius = corner
        )

        // Symmetrical centered top banner bar
        val insetX = caseW * 0.14f
        val bannerH = caseH * 0.14f
        drawRoundRect(
            color = bannerColor.copy(alpha = bannerColor.alpha * iconAlpha),
            topLeft = Offset(left + insetX, top + caseH * 0.09f),
            size = Size(caseW - insetX * 2f, bannerH),
            cornerRadius = CornerRadius(r * 0.055f, r * 0.055f)
        )

        // Strictly mirror-symmetrical centered artwork emblem
        val artCx = centerOffset.x
        val artCy = top + caseH * 0.50f
        if (isCenterHero) {
            drawCircle(
                color = Color.White.copy(alpha = 0.20f * iconAlpha),
                radius = caseW * 0.25f,
                center = Offset(artCx, artCy)
            )
            val d = caseW * 0.155f
            val diamond = Path().apply {
                moveTo(artCx, artCy - d)
                lineTo(artCx + d, artCy)
                lineTo(artCx, artCy + d)
                lineTo(artCx - d, artCy)
                close()
            }
            drawPath(diamond, color = Color.White.copy(alpha = 0.95f * iconAlpha))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.44f * iconAlpha),
                topLeft = Offset(artCx - caseW * 0.24f, top + caseH * 0.79f),
                size = Size(caseW * 0.48f, caseH * 0.060f),
                cornerRadius = CornerRadius(99f, 99f)
            )
        } else {
            drawRoundRect(
                color = accentEmblem.copy(alpha = 0.40f * iconAlpha),
                topLeft = Offset(artCx - caseW * 0.21f, artCy - caseH * 0.11f),
                size = Size(caseW * 0.42f, caseH * 0.22f),
                cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.32f * iconAlpha),
                topLeft = Offset(artCx - caseW * 0.18f, top + caseH * 0.79f),
                size = Size(caseW * 0.36f, caseH * 0.055f),
                cornerRadius = CornerRadius(99f, 99f)
            )
        }

        // Symmetrical crisp rim border
        drawRoundRect(
            color = Color.White.copy(alpha = (if (isCenterHero) lerpFloat(0.34f, 0.76f, p) else 0.24f) * iconAlpha),
            topLeft = Offset(left, top),
            size = Size(caseW, caseH),
            cornerRadius = corner,
            style = Stroke(width = (r * 0.04f).coerceAtLeast(1.2f))
        )

        drawContext.canvas.restore()
    }

    val flankTop = mutedOrVibrant(Color(0xFF2563EB), p)
    val flankBottom = mutedOrVibrant(Color(0xFF1E3A8A), p)
    val flankBanner = mutedOrVibrant(Color(0xFFBAE6FD), p).copy(alpha = 0.86f)
    val flankEmblem = mutedOrVibrant(Color(0xFF93C5FD), p)

    // Left flanking card (-fanAngle)
    drawSymmetricalCollectionCard(
        centerOffset = Offset(cx - sideSpreadX, cy + sideDropY),
        rotationDeg = -fanAngle,
        bodyTop = flankTop,
        bodyBottom = flankBottom,
        bannerColor = flankBanner,
        accentEmblem = flankEmblem,
        isCenterHero = false
    )

    // Right flanking card (+fanAngle — exact mirror of left flanking card)
    drawSymmetricalCollectionCard(
        centerOffset = Offset(cx + sideSpreadX, cy + sideDropY),
        rotationDeg = fanAngle,
        bodyTop = flankTop,
        bodyBottom = flankBottom,
        bannerColor = flankBanner,
        accentEmblem = flankEmblem,
        isCenterHero = false
    )

    // Center hero card (0° — lifts straight up on hover dwell)
    drawSymmetricalCollectionCard(
        centerOffset = Offset(cx, cy + centerLiftY),
        rotationDeg = 0f,
        bodyTop = mutedOrVibrant(Color(0xFF38BDF8), p),
        bodyBottom = mutedOrVibrant(Color(0xFF6366F1), p),
        bannerColor = Color.White.copy(alpha = 0.92f),
        accentEmblem = Color(0xFFE0F2FE),
        isCenterHero = true
    )
}

private fun DrawScope.drawPlayful2dClockIcon(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    p: Float,
    h: Float
) {
    val rad = r * (0.82f + 0.04f * h)
    drawCircle(
        brush = Brush.linearGradient(listOf(primary.copy(alpha = 0.28f), secondary.copy(alpha = 0.16f))),
        radius = rad,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = primary,
        radius = rad,
        center = Offset(cx, cy),
        style = Stroke(width = (r * 0.12f).coerceAtLeast(2.4f))
    )
    val handW = (r * 0.11f).coerceAtLeast(2.2f)
    drawLine(Color.White, Offset(cx, cy), Offset(cx, cy - rad * 0.52f), strokeWidth = handW, cap = StrokeCap.Round)
    drawLine(secondary, Offset(cx, cy), Offset(cx + rad * 0.42f, cy + rad * 0.22f), strokeWidth = handW, cap = StrokeCap.Round)
    drawCircle(Color.White, radius = handW * 0.72f, center = Offset(cx, cy))
    if (h > 0.05f) {
        drawMiniFourPointSparkle(Offset(cx + rad * 0.88f, cy - rad * 0.76f), r * 0.14f * h, Color.White.copy(alpha = 0.85f * h))
    }
}

private fun DrawScope.drawPlayful2dFolderIcon(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    p: Float,
    h: Float
) {
    val w = r * 1.54f
    val hPx = r * 1.12f
    val left = cx - w * 0.5f
    val top = cy - hPx * 0.48f - r * 0.05f * h
    val folderPath = Path().apply {
        moveTo(left + w * 0.08f, top)
        lineTo(left + w * 0.40f, top)
        lineTo(left + w * 0.50f, top + hPx * 0.18f)
        lineTo(left + w * 0.92f, top + hPx * 0.18f)
        quadraticTo(left + w, top + hPx * 0.18f, left + w, top + hPx * 0.28f)
        lineTo(left + w, top + hPx * 0.90f)
        quadraticTo(left + w, top + hPx, left + w * 0.90f, top + hPx)
        lineTo(left + w * 0.10f, top + hPx)
        quadraticTo(left, top + hPx, left, top + hPx * 0.90f)
        lineTo(left, top + hPx * 0.10f)
        quadraticTo(left, top, left + w * 0.08f, top)
        close()
    }
    drawPath(folderPath, brush = Brush.verticalGradient(listOf(primary, secondary)))
    drawPath(
        folderPath,
        color = Color.White.copy(alpha = lerpFloat(0.24f, 0.58f, p)),
        style = Stroke(width = (r * 0.045f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawMiniFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    if (radius <= 0.5f) return
    val inner = radius * 0.28f
    val sparkle = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(sparkle, color = color)
}
