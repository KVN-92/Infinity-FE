package com.infinityfe.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
 * Precision geometric vector linework emblems for virtual smart folders & Android Games
 * (`All Games`, `Favorites`, `Recent`, `Collections`, `Android Games`, and custom folders).
 * Stays calm platinum-slate linework at rest and blooms with signature accent glow on focus.
 */
@Composable
fun SmartFolderVectorEmblem(
    folderId: String?,
    kind: ConsoleTileKind,
    accent: Color,
    secondaryAccent: Color,
    focusProgress: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val normalized = folderId?.trim()?.lowercase().orEmpty()
    val emblemSize = if (compact) 46.dp else 64.dp
    val p = focusProgress.coerceIn(0f, 1f)

    Canvas(modifier = modifier.size(emblemSize)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = (minOf(w, h) * 0.44f).coerceAtLeast(1f)

        val primaryStroke = lerp(Color(0xFFD8E1EE).copy(alpha = 0.72f), accent, p)
        val secondaryStroke = lerp(Color(0xFF94A3B8).copy(alpha = 0.46f), secondaryAccent, p)
        val strokePx = (if (compact) 1.55.dp else 1.85.dp).toPx()
        val fineStrokePx = (if (compact) 1.0.dp else 1.15.dp).toPx()

        // Subtle radial ambient glow behind the precision vector emblem
        val glowAlpha = lerpFloat(0.10f, 0.30f, p)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = glowAlpha),
                    secondaryAccent.copy(alpha = glowAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = (radius * 1.28f).coerceAtLeast(1f)
            ),
            radius = radius * 1.28f,
            center = Offset(cx, cy)
        )

        // Precision outer technical registration ring
        drawCircle(
            color = secondaryStroke.copy(alpha = lerpFloat(0.22f, 0.42f, p)),
            radius = radius * 0.96f,
            center = Offset(cx, cy),
            style = Stroke(width = fineStrokePx)
        )

        when {
            kind == ConsoleTileKind.FAVORITES_FOLDER || normalized == FAVORITES_FOLDER_ID -> {
                drawFacetedStarCrest(cx, cy, radius * 0.68f, primaryStroke, secondaryStroke, strokePx, fineStrokePx, p)
            }
            kind == ConsoleTileKind.RECENT_FOLDER || normalized == RECENT_FOLDER_ID -> {
                drawChronometerEmblem(cx, cy, radius * 0.68f, primaryStroke, secondaryStroke, strokePx, fineStrokePx)
            }
            kind == ConsoleTileKind.COLLECTIONS_FOLDER || normalized == COLLECTIONS_FOLDER_ID -> {
                drawArchivalPlatesEmblem(cx, cy, radius * 0.66f, primaryStroke, secondaryStroke, strokePx, fineStrokePx, p)
            }
            kind == ConsoleTileKind.ANDROID_GAMES || normalized == ANDROID_APPS_PLATFORM_ID -> {
                drawAndroidCircuitControllerEmblem(cx, cy, radius * 0.68f, primaryStroke, secondaryStroke, strokePx, fineStrokePx)
            }
            normalized == ALL_GAMES_FOLDER_ID -> {
                drawIsometricGridPrismEmblem(cx, cy, radius * 0.68f, primaryStroke, secondaryStroke, strokePx, fineStrokePx, p)
            }
            else -> {
                drawCustomVaultFolderEmblem(cx, cy, radius * 0.66f, primaryStroke, secondaryStroke, strokePx, fineStrokePx)
            }
        }
    }
}

private fun DrawScope.drawIsometricGridPrismEmblem(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    strokePx: Float,
    finePx: Float,
    p: Float
) {
    // 2x2 precision floating diamond matrix representing the unified library catalog
    val offsets = listOf(
        Offset(0f, -r * 0.46f),
        Offset(-r * 0.46f, 0f),
        Offset(r * 0.46f, 0f),
        Offset(0f, r * 0.46f)
    )
    val tileR = r * 0.36f
    offsets.forEachIndexed { idx, delta ->
        val ox = cx + delta.x
        val oy = cy + delta.y
        val diamond = Path().apply {
            moveTo(ox, oy - tileR * 0.72f)
            lineTo(ox + tileR * 0.88f, oy)
            lineTo(ox, oy + tileR * 0.72f)
            lineTo(ox - tileR * 0.88f, oy)
            close()
        }
        if (idx == 0) {
            drawPath(
                path = diamond,
                color = primary.copy(alpha = lerpFloat(0.12f, 0.24f, p))
            )
        }
        drawPath(
            path = diamond,
            color = if (idx == 0 || idx == 3) primary else secondary,
            style = Stroke(width = if (idx == 0) strokePx else finePx, join = StrokeJoin.Round)
        )
    }
    drawCircle(color = primary, radius = strokePx * 0.9f, center = Offset(cx, cy))
}

private fun DrawScope.drawFacetedStarCrest(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    strokePx: Float,
    finePx: Float,
    p: Float
) {
    // 4-point precision star crest inside a rotated diamond bezel
    val bezel = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r * 0.86f, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r * 0.86f, cy)
        close()
    }
    drawPath(bezel, color = secondary, style = Stroke(width = finePx, join = StrokeJoin.Round))

    val star = Path().apply {
        val outer = r * 0.78f
        val inner = r * 0.25f
        for (i in 0 until 8) {
            val angle = (i * 45.0 - 90.0) * PI / 180.0
            val rad = if (i % 2 == 0) outer else inner
            val px = cx + (cos(angle) * rad).toFloat()
            val py = cy + (sin(angle) * rad).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(star, color = primary.copy(alpha = lerpFloat(0.14f, 0.28f, p)))
    drawPath(star, color = primary, style = Stroke(width = strokePx, join = StrokeJoin.Round))
}

private fun DrawScope.drawChronometerEmblem(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    strokePx: Float,
    finePx: Float
) {
    // Precision orbital sweep arc + chronometer hands
    drawArc(
        color = primary,
        startAngle = -215f,
        sweepAngle = 265f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.86f, cy - r * 0.86f),
        size = Size(r * 1.72f, r * 1.72f),
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
    for (tick in 0 until 4) {
        val a = (tick * 90.0) * PI / 180.0
        val p1 = Offset(cx + (cos(a) * r * 0.62f).toFloat(), cy + (sin(a) * r * 0.62f).toFloat())
        val p2 = Offset(cx + (cos(a) * r * 0.76f).toFloat(), cy + (sin(a) * r * 0.76f).toFloat())
        drawLine(color = secondary, start = p1, end = p2, strokeWidth = finePx, cap = StrokeCap.Round)
    }
    drawLine(
        color = primary,
        start = Offset(cx, cy),
        end = Offset(cx, cy - r * 0.48f),
        strokeWidth = strokePx,
        cap = StrokeCap.Round
    )
    drawLine(
        color = secondary,
        start = Offset(cx, cy),
        end = Offset(cx + r * 0.38f, cy + r * 0.20f),
        strokeWidth = strokePx,
        cap = StrokeCap.Round
    )
    drawCircle(color = primary, radius = strokePx * 1.1f, center = Offset(cx, cy))
}

private fun DrawScope.drawArchivalPlatesEmblem(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    strokePx: Float,
    finePx: Float,
    p: Float
) {
    // Three stacked isometric archival plates
    val layers = listOf(-r * 0.34f, 0f, r * 0.34f)
    layers.forEachIndexed { idx, dy ->
        val y = cy + dy
        val plate = Path().apply {
            moveTo(cx, y - r * 0.36f)
            lineTo(cx + r * 0.86f, y)
            lineTo(cx, y + r * 0.36f)
            lineTo(cx - r * 0.86f, y)
            close()
        }
        if (idx == 0) {
            drawPath(plate, color = primary.copy(alpha = lerpFloat(0.14f, 0.26f, p)))
        }
        drawPath(
            path = plate,
            color = if (idx == 0) primary else secondary,
            style = Stroke(width = if (idx == 0) strokePx else finePx, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawAndroidCircuitControllerEmblem(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    strokePx: Float,
    finePx: Float
) {
    // Handheld chassis capsule with precision D-pad cross and dual action nodes
    val bodyW = r * 1.68f
    val bodyH = r * 1.02f
    val cr = CornerRadius(bodyH * 0.46f, bodyH * 0.46f)
    drawRoundRect(
        color = primary,
        topLeft = Offset(cx - bodyW * 0.5f, cy - bodyH * 0.5f),
        size = Size(bodyW, bodyH),
        cornerRadius = cr,
        style = Stroke(width = strokePx)
    )
    // Inner display viewport frame
    val screenW = bodyW * 0.40f
    val screenH = bodyH * 0.56f
    drawRoundRect(
        color = secondary,
        topLeft = Offset(cx - screenW * 0.5f, cy - screenH * 0.5f),
        size = Size(screenW, screenH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = finePx)
    )
    // Left D-pad cross
    val lx = cx - bodyW * 0.32f
    val crossArm = r * 0.14f
    drawLine(primary, Offset(lx - crossArm, cy), Offset(lx + crossArm, cy), strokeWidth = finePx, cap = StrokeCap.Round)
    drawLine(primary, Offset(lx, cy - crossArm), Offset(lx, cy + crossArm), strokeWidth = finePx, cap = StrokeCap.Round)
    // Right face nodes
    val rx = cx + bodyW * 0.32f
    drawCircle(primary, radius = finePx * 1.15f, center = Offset(rx + r * 0.07f, cy - r * 0.08f))
    drawCircle(secondary, radius = finePx * 1.15f, center = Offset(rx - r * 0.07f, cy + r * 0.08f))
}

private fun DrawScope.drawCustomVaultFolderEmblem(
    cx: Float,
    cy: Float,
    r: Float,
    primary: Color,
    secondary: Color,
    strokePx: Float,
    finePx: Float
) {
    val w = r * 1.56f
    val h = r * 1.14f
    val left = cx - w * 0.5f
    val top = cy - h * 0.46f
    val folderPath = Path().apply {
        moveTo(left, top + h * 0.18f)
        lineTo(left, top)
        lineTo(left + w * 0.38f, top)
        lineTo(left + w * 0.48f, top + h * 0.18f)
        lineTo(left + w, top + h * 0.18f)
        lineTo(left + w, top + h)
        lineTo(left, top + h)
        close()
    }
    drawPath(folderPath, color = primary, style = Stroke(width = strokePx, join = StrokeJoin.Round))
    drawLine(
        color = secondary,
        start = Offset(left + w * 0.16f, top + h * 0.48f),
        end = Offset(left + w * 0.84f, top + h * 0.48f),
        strokeWidth = finePx,
        cap = StrokeCap.Round
    )
}
