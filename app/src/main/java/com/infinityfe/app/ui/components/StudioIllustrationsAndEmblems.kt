package com.infinityfe.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

/**
 * Frameless dark-studio 3D render illustration that blends seamlessly into the `#080A0E`
 * matte obsidian canvas on all four edges with an accent rim-light wash and zero rectangular seams.
 */
@Composable
fun StudioVignetteIllustration(
    @DrawableRes drawableRes: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = accent,
    imageAlpha: Float = 0.88f,
    tintStrength: Float = 0.16f,
    contentDescription: String? = null
) {
    val base = InfinityColors.ObsidianBase
    Box(
        modifier = modifier.background(base),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            alpha = imageAlpha.coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                    if (tintStrength > 0.005f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = tintStrength.coerceIn(0f, 0.45f)),
                                    secondaryAccent.copy(alpha = (tintStrength * 0.52f).coerceIn(0f, 0.30f)),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.44f),
                                radius = (maxDim * 0.68f).coerceAtLeast(1f)
                            ),
                            blendMode = BlendMode.Plus
                        )
                    }
                    // Smooth 4-edge studio vignette dissolving seamlessly into ObsidianBase
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to base,
                                0.16f to Color.Transparent,
                                0.80f to Color.Transparent,
                                1.0f to base
                            )
                        )
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to base,
                                0.16f to Color.Transparent,
                                0.84f to Color.Transparent,
                                1.0f to base
                            )
                        )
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
 * - `All Games`: Bold 2D purple-to-cyan Infinity logo ribbon with inner console bracket motifs
 * - `Favorites`: Vibrant 2D layered Heart with glossy top highlight & focus sparkles
 * - `Collections`: Three colorful 2D fanned-out game cases/boxes that spread wider on focus
 * - `Recent` / `Android Games` / custom folders: Cohesive 2D layered counterparts
 * Scales up prominently (`~0.72x -> 1.0x` inside a generous stage) when hovered or focused.
 */
@Composable
fun SmartFolderVectorEmblem(
    folderId: String?,
    kind: ConsoleTileKind,
    accent: Color,
    secondaryAccent: Color,
    focusProgress: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    largeStage: Boolean = false
) {
    val normalized = folderId?.trim()?.lowercase().orEmpty()
    val p = focusProgress.coerceIn(0f, 1f)
    val animatedScale by animateFloatAsState(
        targetValue = lerpFloat(0.72f, 1.05f, p),
        animationSpec = ConsoleMotion.HandheldFocusPopSpring,
        label = "smartFolder2dScale"
    )

    if (largeStage) {
        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val dynamicSide = (minOf(maxWidth, maxHeight) * 0.98f).coerceIn(58.dp, 138.dp)
            SmartFolder2dIconCanvas(
                normalized = normalized,
                kind = kind,
                accent = accent,
                secondaryAccent = secondaryAccent,
                focusProgress = p,
                animatedScale = animatedScale,
                modifier = Modifier.size(dynamicSide)
            )
        }
    } else {
        val baseSize = if (compact) 56.dp else 86.dp
        SmartFolder2dIconCanvas(
            normalized = normalized,
            kind = kind,
            accent = accent,
            secondaryAccent = secondaryAccent,
            focusProgress = p,
            animatedScale = animatedScale,
            modifier = modifier.size(baseSize)
        )
    }
}

@Composable
private fun SmartFolder2dIconCanvas(
    normalized: String,
    kind: ConsoleTileKind,
    accent: Color,
    secondaryAccent: Color,
    focusProgress: Float,
    animatedScale: Float,
    modifier: Modifier = Modifier
) {
    val p = focusProgress
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val baseRadius = (minOf(w, h) * 0.46f * animatedScale).coerceAtLeast(1f)

        val primaryColor = lerp(accent.copy(alpha = 0.88f), accent, p)
        val secondaryColor = lerp(secondaryAccent.copy(alpha = 0.82f), secondaryAccent, p)

        // Warm focused spotlight glow behind the 2D icon
        val glowAlpha = lerpFloat(0.14f, 0.36f, p)
        val glowPrimary = when {
            kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> Color(0xFFF43F5E)
            normalized == ALL_GAMES_FOLDER_ID -> Color(0xFF8B5CF6)
            kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> Color(0xFF38BDF8)
            else -> primaryColor
        }
        val glowSecondary = when {
            kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> Color(0xFFFB7185)
            normalized == ALL_GAMES_FOLDER_ID -> Color(0xFF00E5FF)
            kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> Color(0xFF14B8A6)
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
                radius = (baseRadius * 1.28f).coerceAtLeast(1f)
            ),
            radius = baseRadius * 1.28f,
            center = Offset(cx, cy)
        )

        when {
            kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> {
                drawPlayful2dHeartIcon(cx, cy, baseRadius, p)
            }
            kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> {
                drawPlayful2dFannedGameCasesIcon(cx, cy, baseRadius, p)
            }
            normalized == ALL_GAMES_FOLDER_ID -> {
                drawPlayful2dInfinityLogoIcon(cx, cy, baseRadius, p)
            }
            kind == ConsoleTileKind.RECENT_FOLDER || normalized == RECENT_FOLDER_ID -> {
                drawPlayful2dClockIcon(cx, cy, baseRadius, primaryColor, secondaryColor, p)
            }
            kind == ConsoleTileKind.ANDROID_GAMES || normalized == ANDROID_APPS_PLATFORM_ID -> {
                drawPlayful2dHandheldIcon(cx, cy, baseRadius, primaryColor, secondaryColor, p)
            }
            else -> {
                drawPlayful2dFolderIcon(cx, cy, baseRadius, primaryColor, secondaryColor, p)
            }
        }
    }
}

/**
 * Fun 2D layered Infinity Logo icon for "All Games" — vibrant purple-to-cyan figure-8 ribbon
 * with crisp crossover depth, glossy highlight, inner console bracket accents, and focus sparkles.
 */
private fun DrawScope.drawPlayful2dInfinityLogoIcon(
    cx: Float,
    cy: Float,
    r: Float,
    p: Float
) {
    val spanX = r * 0.96f
    val loopH = r * 0.56f
    val strokeW = r * 0.24f
    val violet = Color(0xFFA855F7)
    val indigo = Color(0xFF6366F1)
    val cyan = Color(0xFF00E5FF)
    val deepOutline = Color(0xFF0B1020)

    // Continuous smooth 2D Infinity figure-8 path
    val infinityPath = Path().apply {
        moveTo(cx, cy)
        cubicTo(
            cx - spanX * 0.34f, cy - loopH * 1.15f,
            cx - spanX * 1.06f, cy - loopH * 1.02f,
            cx - spanX * 0.96f, cy
        )
        cubicTo(
            cx - spanX * 1.06f, cy + loopH * 1.02f,
            cx - spanX * 0.34f, cy + loopH * 1.15f,
            cx, cy
        )
        cubicTo(
            cx + spanX * 0.34f, cy - loopH * 1.15f,
            cx + spanX * 1.06f, cy - loopH * 1.02f,
            cx + spanX * 0.96f, cy
        )
        cubicTo(
            cx + spanX * 1.06f, cy + loopH * 1.02f,
            cx + spanX * 0.34f, cy + loopH * 1.15f,
            cx, cy
        )
    }

    // Soft 2D drop shadow
    drawPath(
        path = infinityPath,
        color = deepOutline.copy(alpha = 0.52f),
        style = Stroke(width = strokeW * 1.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Vibrant purple-to-cyan gradient 2D ribbon
    val ribbonBrush = Brush.horizontalGradient(
        colors = listOf(violet, indigo, cyan),
        startX = cx - spanX,
        endX = cx + spanX
    )
    drawPath(
        path = infinityPath,
        brush = ribbonBrush,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Crisp crossover ribbon highlight (bottom-left to top-right weave over center)
    val overCross = Path().apply {
        moveTo(cx - spanX * 0.22f, cy + loopH * 0.36f)
        lineTo(cx + spanX * 0.22f, cy - loopH * 0.36f)
    }
    drawPath(
        path = overCross,
        color = deepOutline.copy(alpha = 0.38f),
        style = Stroke(width = strokeW * 1.18f, cap = StrokeCap.Round)
    )
    drawPath(
        path = overCross,
        brush = Brush.linearGradient(
            colors = listOf(indigo, cyan),
            start = Offset(cx - spanX * 0.22f, cy + loopH * 0.36f),
            end = Offset(cx + spanX * 0.22f, cy - loopH * 0.36f)
        ),
        style = Stroke(width = strokeW * 0.96f, cap = StrokeCap.Round)
    )

    // Subtle glossy 2D top sheen along both loops
    val sheenStroke = strokeW * 0.22f
    val leftSheen = Path().apply {
        moveTo(cx - spanX * 0.72f, cy - loopH * 0.42f)
        cubicTo(
            cx - spanX * 0.56f, cy - loopH * 0.68f,
            cx - spanX * 0.34f, cy - loopH * 0.62f,
            cx - spanX * 0.24f, cy - loopH * 0.42f
        )
    }
    val rightSheen = Path().apply {
        moveTo(cx + spanX * 0.26f, cy - loopH * 0.42f)
        cubicTo(
            cx + spanX * 0.38f, cy - loopH * 0.64f,
            cx + spanX * 0.60f, cy - loopH * 0.66f,
            cx + spanX * 0.74f, cy - loopH * 0.38f
        )
    }
    drawPath(leftSheen, color = Color.White.copy(alpha = lerpFloat(0.32f, 0.56f, p)), style = Stroke(width = sheenStroke, cap = StrokeCap.Round))
    drawPath(rightSheen, color = Color.White.copy(alpha = lerpFloat(0.34f, 0.60f, p)), style = Stroke(width = sheenStroke, cap = StrokeCap.Round))

    // Signature silver-white inner console brackets `[` `]` inside the left and right loops
    val bracketStroke = (r * 0.068f).coerceAtLeast(1.8f)
    val bracketH = loopH * 0.44f
    val bracketW = spanX * 0.16f
    val leftBracketX = cx - spanX * 0.62f
    val rightBracketX = cx + spanX * 0.62f
    val leftBracket = Path().apply {
        moveTo(leftBracketX + bracketW * 0.6f, cy - bracketH)
        lineTo(leftBracketX - bracketW * 0.5f, cy - bracketH)
        lineTo(leftBracketX - bracketW * 0.5f, cy + bracketH)
        lineTo(leftBracketX + bracketW * 0.6f, cy + bracketH)
    }
    val rightBracket = Path().apply {
        moveTo(rightBracketX - bracketW * 0.6f, cy - bracketH)
        lineTo(rightBracketX + bracketW * 0.5f, cy - bracketH)
        lineTo(rightBracketX + bracketW * 0.5f, cy + bracketH)
        lineTo(rightBracketX - bracketW * 0.6f, cy + bracketH)
    }
    val bracketColor = Color.White.copy(alpha = lerpFloat(0.75f, 0.96f, p))
    drawPath(leftBracket, color = bracketColor, style = Stroke(width = bracketStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(rightBracket, color = bracketColor, style = Stroke(width = bracketStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Cheerful floating 2D sparkles popping on focus
    if (p > 0.08f) {
        drawMiniFourPointSparkle(Offset(cx - spanX * 0.82f, cy - loopH * 0.98f), r * 0.14f * p, Color(0xFFE9D5FF).copy(alpha = 0.85f * p))
        drawMiniFourPointSparkle(Offset(cx + spanX * 0.84f, cy + loopH * 0.92f), r * 0.16f * p, Color(0xFFA5F3FC).copy(alpha = 0.90f * p))
    }
}

/**
 * Fun 2D layered Heart icon for "Favorites" — plump modern heart with warm rose-coral gradient,
 * clean inner rim, curved glossy shine, and joyful sparkle accents on focus.
 */
private fun DrawScope.drawPlayful2dHeartIcon(
    cx: Float,
    cy: Float,
    r: Float,
    p: Float
) {
    val scale = r * 0.92f
    val topY = cy - scale * 0.34f
    val bottomY = cy + scale * 0.82f

    fun buildHeartPath(s: Float, dy: Float = 0f): Path = Path().apply {
        val ty = cy - s * 0.32f + dy
        val by = cy + s * 0.82f + dy
        moveTo(cx, by)
        cubicTo(
            cx - s * 1.18f, cy + s * 0.14f + dy,
            cx - s * 1.06f, ty - s * 0.68f,
            cx - s * 0.44f, ty - s * 0.56f
        )
        cubicTo(
            cx - s * 0.16f, ty - s * 0.50f,
            cx - s * 0.03f, ty - s * 0.22f,
            cx, ty - s * 0.08f
        )
        cubicTo(
            cx + s * 0.03f, ty - s * 0.22f,
            cx + s * 0.16f, ty - s * 0.50f,
            cx + s * 0.44f, ty - s * 0.56f
        )
        cubicTo(
            cx + s * 1.06f, ty - s * 0.68f,
            cx + s * 1.18f, cy + s * 0.14f + dy,
            cx, by
        )
        close()
    }

    // Soft 2D base depth rim
    val shadowHeart = buildHeartPath(scale * 1.02f, dy = scale * 0.07f)
    drawPath(shadowHeart, color = Color(0xFF881337).copy(alpha = 0.72f))

    // Main plump 2D heart fill
    val mainHeart = buildHeartPath(scale)
    drawPath(
        path = mainHeart,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFF7A9A),
                Color(0xFFF43F5E),
                Color(0xFFE11D48)
            ),
            start = Offset(cx - scale * 0.7f, topY - scale * 0.5f),
            end = Offset(cx + scale * 0.6f, bottomY)
        )
    )

    // Crisp lighter 2D edge stroke
    drawPath(
        path = mainHeart,
        color = Color(0xFFFFCBD7).copy(alpha = lerpFloat(0.28f, 0.58f, p)),
        style = Stroke(width = (r * 0.055f).coerceAtLeast(1.4f), join = StrokeJoin.Round)
    )

    // Playful glossy curved highlight on left lobe
    val shinePath = Path().apply {
        moveTo(cx - scale * 0.64f, cy - scale * 0.30f)
        cubicTo(
            cx - scale * 0.64f, cy - scale * 0.58f,
            cx - scale * 0.42f, cy - scale * 0.66f,
            cx - scale * 0.24f, cy - scale * 0.56f
        )
    }
    drawPath(
        path = shinePath,
        color = Color.White.copy(alpha = lerpFloat(0.45f, 0.76f, p)),
        style = Stroke(width = (r * 0.105f).coerceAtLeast(2.4f), cap = StrokeCap.Round)
    )
    // Cute tiny specular dot below the curve
    drawCircle(
        color = Color.White.copy(alpha = lerpFloat(0.38f, 0.66f, p)),
        radius = (r * 0.052f).coerceAtLeast(1.5f),
        center = Offset(cx - scale * 0.62f, cy - scale * 0.06f)
    )

    // Sparkles that bloom joyfully on focus
    if (p > 0.08f) {
        drawMiniFourPointSparkle(Offset(cx + scale * 0.84f, cy - scale * 0.68f), r * 0.18f * p, Color(0xFFFDE68A).copy(alpha = 0.92f * p))
        drawMiniFourPointSparkle(Offset(cx - scale * 0.88f, cy + scale * 0.46f), r * 0.14f * p, Color(0xFFFFA6C1).copy(alpha = 0.88f * p))
        drawCircle(
            color = Color(0xFFFDE68A).copy(alpha = 0.75f * p),
            radius = (r * 0.045f * p).coerceAtLeast(1f),
            center = Offset(cx + scale * 0.78f, cy + scale * 0.44f)
        )
    }
}

/**
 * Fun 2D Fanned-Out Game Cases / Boxes icon for "Collections" — three vibrant rounded retail
 * game boxes fanned in an inviting arc that spread wider and pop up smoothly when focused.
 */
private fun DrawScope.drawPlayful2dFannedGameCasesIcon(
    cx: Float,
    cy: Float,
    r: Float,
    p: Float
) {
    val caseW = r * 0.78f
    val caseH = r * 1.12f
    val corner = CornerRadius(r * 0.13f, r * 0.13f)
    val fanAngle = lerpFloat(18f, 26f, p)
    val sideDropY = lerpFloat(r * 0.10f, r * 0.14f, p)
    val sideSpreadX = lerpFloat(r * 0.40f, r * 0.52f, p)
    val centerLiftY = lerpFloat(0f, -r * 0.09f, p)
    val pivot = Offset(cx, cy + caseH * 0.46f)

    fun drawGameCase(
        centerOffset: Offset,
        rotationDeg: Float,
        bodyTop: Color,
        bodyBottom: Color,
        bannerColor: Color,
        accentStripe: Color,
        isCenterHero: Boolean
    ) {
        val left = centerOffset.x - caseW * 0.5f
        val top = centerOffset.y - caseH * 0.5f
        val matrixPivot = Offset(centerOffset.x, pivot.y)
        drawContext.canvas.save()
        drawContext.transform.rotate(degrees = rotationDeg, pivot = matrixPivot)

        // Crisp 2D dark outline/shadow
        drawRoundRect(
            color = Color(0xFF06080E).copy(alpha = 0.72f),
            topLeft = Offset(left - 1.5f, top + 2.5f),
            size = Size(caseW + 3f, caseH + 2f),
            cornerRadius = corner
        )

        // Outer rounded plastic case shell
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(bodyTop, bodyBottom),
                startY = top,
                endY = top + caseH
            ),
            topLeft = Offset(left, top),
            size = Size(caseW, caseH),
            cornerRadius = corner
        )

        // Left spine groove (gives unmistakable physical game box feel)
        val spineW = caseW * 0.14f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(left, top),
            size = Size(spineW, caseH),
            cornerRadius = corner
        )
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(left + spineW, top + r * 0.06f),
            end = Offset(left + spineW, top + caseH - r * 0.06f),
            strokeWidth = (r * 0.025f).coerceAtLeast(1f)
        )

        // Classic retail top console header banner
        val bannerH = caseH * 0.17f
        drawRoundRect(
            color = bannerColor,
            topLeft = Offset(left + spineW + r * 0.03f, top + r * 0.04f),
            size = Size(caseW - spineW - r * 0.07f, bannerH),
            cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
        )

        // Playful cover art area motif
        val artCx = left + spineW + (caseW - spineW) * 0.5f
        val artCy = top + bannerH + (caseH - bannerH) * 0.50f
        if (isCenterHero) {
            // Bold central star/play badge + cheerful diagonal stripe
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = caseW * 0.26f,
                center = Offset(artCx, artCy)
            )
            val playTri = Path().apply {
                val s = caseW * 0.16f
                moveTo(artCx - s * 0.55f, artCy - s * 0.78f)
                lineTo(artCx + s * 0.92f, artCy)
                lineTo(artCx - s * 0.55f, artCy + s * 0.78f)
                close()
            }
            drawPath(playTri, color = Color.White.copy(alpha = 0.95f))
            // Bottom title bar graphic lines
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(artCx - caseW * 0.24f, top + caseH * 0.80f),
                size = Size(caseW * 0.48f, caseH * 0.065f),
                cornerRadius = CornerRadius(99f, 99f)
            )
        } else {
            // Minimal geometric cover art emblem for flanking boxes
            drawRoundRect(
                color = accentStripe.copy(alpha = 0.42f),
                topLeft = Offset(artCx - caseW * 0.22f, artCy - caseH * 0.12f),
                size = Size(caseW * 0.44f, caseH * 0.24f),
                cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.34f),
                topLeft = Offset(artCx - caseW * 0.18f, top + caseH * 0.79f),
                size = Size(caseW * 0.36f, caseH * 0.055f),
                cornerRadius = CornerRadius(99f, 99f)
            )
        }

        // Crisp 2D rim border
        drawRoundRect(
            color = Color.White.copy(alpha = if (isCenterHero) lerpFloat(0.38f, 0.72f, p) else 0.24f),
            topLeft = Offset(left, top),
            size = Size(caseW, caseH),
            cornerRadius = corner,
            style = Stroke(width = (r * 0.04f).coerceAtLeast(1.2f))
        )

        drawContext.canvas.restore()
    }

    // Left fanned game box (Nintendo/PlayStation-inspired cobalt blue)
    drawGameCase(
        centerOffset = Offset(cx - sideSpreadX, cy + sideDropY),
        rotationDeg = -fanAngle,
        bodyTop = Color(0xFF3B82F6),
        bodyBottom = Color(0xFF1D4ED8),
        bannerColor = Color(0xFFBFDBFE).copy(alpha = 0.88f),
        accentStripe = Color(0xFF93C5FD),
        isCenterHero = false
    )

    // Right fanned game box (vibrant emerald-teal)
    drawGameCase(
        centerOffset = Offset(cx + sideSpreadX, cy + sideDropY),
        rotationDeg = fanAngle,
        bodyTop = Color(0xFF14B8A6),
        bodyBottom = Color(0xFF0F766E),
        bannerColor = Color(0xFF99F6E4).copy(alpha = 0.88f),
        accentStripe = Color(0xFF5EEAD4),
        isCenterHero = false
    )

    // Center hero game box (violet-to-cyan glossy case lifting forward on focus)
    drawGameCase(
        centerOffset = Offset(cx, cy + centerLiftY),
        rotationDeg = 0f,
        bodyTop = Color(0xFF38BDF8),
        bodyBottom = Color(0xFF6366F1),
        bannerColor = Color.White.copy(alpha = 0.92f),
        accentStripe = Color(0xFFE0F2FE),
        isCenterHero = true
    )

    if (p > 0.08f) {
        drawMiniFourPointSparkle(Offset(cx - r * 0.88f, cy - r * 0.68f), r * 0.14f * p, Color(0xFFBAE6FD).copy(alpha = 0.88f * p))
        drawMiniFourPointSparkle(Offset(cx + r * 0.88f, cy - r * 0.66f), r * 0.16f * p, Color(0xFF99F6E4).copy(alpha = 0.90f * p))
    }
}

private fun DrawScope.drawPlayful2dClockIcon(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    p: Float
) {
    val rad = r * 0.82f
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
    if (p > 0.08f) {
        drawMiniFourPointSparkle(Offset(cx + rad * 0.88f, cy - rad * 0.76f), r * 0.14f * p, Color.White.copy(alpha = 0.85f * p))
    }
}

private fun DrawScope.drawPlayful2dHandheldIcon(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    p: Float
) {
    val bodyW = r * 1.72f
    val bodyH = r * 1.02f
    val left = cx - bodyW * 0.5f
    val top = cy - bodyH * 0.5f
    val cr = CornerRadius(bodyH * 0.44f, bodyH * 0.44f)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(primary, secondary)),
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = cr
    )
    // Inner dark OLED screen
    val screenW = bodyW * 0.46f
    val screenH = bodyH * 0.64f
    drawRoundRect(
        color = Color(0xFF0A0F1A),
        topLeft = Offset(cx - screenW * 0.5f, cy - screenH * 0.5f),
        size = Size(screenW, screenH),
        cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
    )
    // Left D-pad
    val lx = left + bodyW * 0.14f
    val arm = r * 0.13f
    val padW = (r * 0.085f).coerceAtLeast(2f)
    drawLine(Color.White.copy(alpha = 0.92f), Offset(lx - arm, cy), Offset(lx + arm, cy), strokeWidth = padW, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.92f), Offset(lx, cy - arm), Offset(lx, cy + arm), strokeWidth = padW, cap = StrokeCap.Round)
    // Right face buttons
    val rx = left + bodyW * 0.86f
    val dotR = (r * 0.068f).coerceAtLeast(1.8f)
    drawCircle(Color(0xFFFDE68A), radius = dotR, center = Offset(rx, cy - r * 0.12f))
    drawCircle(Color(0xFFA7F3D0), radius = dotR, center = Offset(rx + r * 0.11f, cy))
    drawCircle(Color(0xFFFDA4AF), radius = dotR, center = Offset(rx, cy + r * 0.12f))
    drawCircle(Color(0xFFBAE6FD), radius = dotR, center = Offset(rx - r * 0.11f, cy))
    drawRoundRect(
        color = Color.White.copy(alpha = lerpFloat(0.28f, 0.58f, p)),
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = cr,
        style = Stroke(width = (r * 0.045f).coerceAtLeast(1.2f))
    )
}

private fun DrawScope.drawPlayful2dFolderIcon(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    p: Float
) {
    val w = r * 1.54f
    val h = r * 1.12f
    val left = cx - w * 0.5f
    val top = cy - h * 0.48f
    val folderPath = Path().apply {
        moveTo(left + w * 0.08f, top)
        lineTo(left + w * 0.40f, top)
        lineTo(left + w * 0.50f, top + h * 0.18f)
        lineTo(left + w * 0.92f, top + h * 0.18f)
        quadraticTo(left + w, top + h * 0.18f, left + w, top + h * 0.28f)
        lineTo(left + w, top + h * 0.90f)
        quadraticTo(left + w, top + h, left + w * 0.90f, top + h)
        lineTo(left + w * 0.10f, top + h)
        quadraticTo(left, top + h, left, top + h * 0.90f)
        lineTo(left, top + h * 0.10f)
        quadraticTo(left, top, left + w * 0.08f, top)
        close()
    }
    drawPath(folderPath, brush = Brush.verticalGradient(listOf(primary, secondary)))
    drawPath(
        folderPath,
        color = Color.White.copy(alpha = lerpFloat(0.26f, 0.58f, p)),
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
