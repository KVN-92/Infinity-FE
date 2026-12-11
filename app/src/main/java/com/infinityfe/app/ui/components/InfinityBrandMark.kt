package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Shared flagship Infinity brand emblem renderer:
 * A continuous sculpted 3D Möbius ribbon rendered in two physical passes (under-crossing strand,
 * real clipped crossover occlusion shadow, and over-crossing strand) with variable ribbon twist
 * thickness, satin Cyan (#22D3EE) -> Indigo (#6366F1) -> Violet (#A855F7) facet shading, and a
 * crisp pearlescent specular highlight ridge—zero neon blur and zero fake background cutouts.
 */
internal fun DrawScope.drawSculptedMobiusInfinityMark(
    center: Offset,
    markWidth: Float,
    markHeight: Float,
    showAmbientHalo: Boolean = false,
    haloIntensity: Float = 1.0f
) {
    if (markWidth <= 2f || markHeight <= 2f) return

    val cx = center.x
    val cy = center.y

    val cyanBright = Color(0xFF5CE9FF)
    val cyanSatin = Color(0xFF22D3EE)
    val cyanDeep = Color(0xFF0E87C9)
    val indigoLight = Color(0xFF7B88FA)
    val indigoSatin = Color(0xFF5A67E8)
    val indigoDeep = Color(0xFF3941B4)
    val violetBright = Color(0xFFD8A4FF)
    val violetSatin = Color(0xFFA855F7)
    val violetDeep = Color(0xFF6E2AC9)

    // Restrained satin ambient backdrop glow when enabled on hero/card surfaces
    if (showAmbientHalo && haloIntensity > 0.01f) {
        val hAlpha = (0.17f * haloIntensity).coerceIn(0f, 0.30f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cyanSatin.copy(alpha = hAlpha), Color.Transparent),
                center = Offset(cx - markWidth * 0.23f, cy),
                radius = markWidth * 0.38f
            ),
            radius = markWidth * 0.38f,
            center = Offset(cx - markWidth * 0.23f, cy)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(violetSatin.copy(alpha = hAlpha), Color.Transparent),
                center = Offset(cx + markWidth * 0.23f, cy),
                radius = markWidth * 0.38f
            ),
            radius = markWidth * 0.38f,
            center = Offset(cx + markWidth * 0.23f, cy)
        )
    }

    // Parametric full-bodied lemniscate geometry sized cleanly within [markWidth x markHeight]
    // k = 0.42 produces lush, balanced loops matching the sculpted 3D Möbius launcher emblem.
    val k = 0.42f
    val maxRibbonHalf = (markHeight * 0.132f).coerceAtLeast(1.1f)
    val ampX = (markWidth * 0.5f - maxRibbonHalf * 1.18f).coerceAtLeast(markWidth * 0.28f)
    // Peak |sin(t)*cos(t)/(1 + k*cos^2(t))| occurs near cos^2(t) = 1/(1 + sqrt(1+k)) ≈ 0.415 -> value ≈ 0.420
    val ampY = ((markHeight * 0.5f - maxRibbonHalf * 1.18f) / 0.422f).coerceAtLeast(markHeight * 0.52f)

    fun centerPoint(t: Double): Offset {
        val s = sin(t).toFloat()
        val c = cos(t).toFloat()
        val denom = 1f + k * c * c
        return Offset(
            x = cx + (ampX * s) / denom,
            y = cy - (ampY * s * c) / denom
        )
    }

    fun ribbonHalfWidth(t: Double): Float {
        val s2 = sin(t).let { (it * it).toFloat() } // 1 at outer loop crests, 0 at center crossover
        return maxRibbonHalf * (0.76f + 0.24f * s2)
    }

    data class RibbonSample(
        val center: Offset,
        val upperEdge: Offset,
        val lowerEdge: Offset,
        val twistRidge: Offset
    )

    fun sampleAt(t: Double): RibbonSample {
        val eps = 0.008
        val p = centerPoint(t)
        val pPrev = centerPoint(t - eps)
        val pNext = centerPoint(t + eps)
        val tx = pNext.x - pPrev.x
        val ty = pNext.y - pPrev.y
        val len = hypot(tx, ty).coerceAtLeast(1e-4f)
        // Normal oriented generally upward (sunlit top-left edge) across each strand
        var nx = ty / len
        var ny = -tx / len
        if (ny > 0f || (kotlin.math.abs(ny) < 0.08f && nx > 0f)) {
            nx = -nx
            ny = -ny
        }
        val hw = ribbonHalfWidth(t)
        // Subtle Möbius twist ridge shifts across the ribbon face as it orbits each loop
        val ridgeShift = (0.18f * cos(t).toFloat()) * hw
        return RibbonSample(
            center = p,
            upperEdge = Offset(p.x + nx * hw, p.y + ny * hw),
            lowerEdge = Offset(p.x - nx * hw, p.y - ny * hw),
            twistRidge = Offset(p.x + nx * ridgeShift, p.y + ny * ridgeShift)
        )
    }

    fun buildRibbonPolygon(samples: List<RibbonSample>, topSelector: (RibbonSample) -> Offset, bottomSelector: (RibbonSample) -> Offset): Path {
        val path = Path()
        if (samples.isEmpty()) return path
        val firstTop = topSelector(samples.first())
        path.moveTo(firstTop.x, firstTop.y)
        for (i in 1 until samples.size) {
            val pt = topSelector(samples[i])
            path.lineTo(pt.x, pt.y)
        }
        for (i in samples.lastIndex downTo 0) {
            val pb = bottomSelector(samples[i])
            path.lineTo(pb.x, pb.y)
        }
        path.close()
        return path
    }

    fun buildPolyline(samples: List<RibbonSample>, selector: (RibbonSample) -> Offset): Path {
        val path = Path()
        if (samples.isEmpty()) return path
        val first = selector(samples.first())
        path.moveTo(first.x, first.y)
        for (i in 1 until samples.size) {
            val p = selector(samples[i])
            path.lineTo(p.x, p.y)
        }
        return path
    }

    val steps = 76
    // Under-strand: t in [0.46π .. 1.54π] (right crest -> bottom right -> center '\' under-bridge -> top left -> left crest)
    val underStart = 0.46 * PI
    val underEnd = 1.54 * PI
    val underSamples = List(steps + 1) { idx ->
        val t = underStart + (underEnd - underStart) * (idx.toDouble() / steps.toDouble())
        sampleAt(t)
    }

    // Over-strand: t in [-0.54π .. +0.54π] (left crest -> bottom left -> center '/' over-bridge -> top right -> right crest)
    val overStart = -0.54 * PI
    val overEnd = 0.54 * PI
    val overSamples = List(steps + 1) { idx ->
        val t = overStart + (overEnd - overStart) * (idx.toDouble() / steps.toDouble())
        sampleAt(t)
    }

    val leftEdgeX = cx - ampX - maxRibbonHalf
    val rightEdgeX = cx + ampX + maxRibbonHalf

    val satinBaseBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to cyanDeep,
            0.22f to cyanSatin,
            0.50f to indigoDeep,
            0.78f to violetDeep,
            1.00f to violetSatin
        ),
        start = Offset(leftEdgeX, cy + markHeight * 0.22f),
        end = Offset(rightEdgeX, cy - markHeight * 0.16f)
    )

    val satinLitFacetBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to cyanBright,
            0.26f to cyanSatin,
            0.50f to indigoLight,
            0.76f to violetBright,
            1.00f to violetSatin
        ),
        start = Offset(leftEdgeX, cy - markHeight * 0.28f),
        end = Offset(rightEdgeX, cy - markHeight * 0.08f)
    )

    val overBaseBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to cyanSatin,
            0.24f to lerp(cyanDeep, indigoSatin, 0.35f),
            0.50f to indigoSatin,
            0.78f to violetSatin,
            1.00f to violetDeep
        ),
        start = Offset(leftEdgeX, cy + markHeight * 0.20f),
        end = Offset(rightEdgeX, cy + markHeight * 0.05f)
    )

    val specularBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.White.copy(alpha = 0.72f),
            0.28f to cyanBright.copy(alpha = 0.62f),
            0.52f to Color.White.copy(alpha = 0.55f),
            0.80f to violetBright.copy(alpha = 0.72f),
            1.00f to Color.White.copy(alpha = 0.50f)
        ),
        start = Offset(leftEdgeX, cy - markHeight * 0.3f),
        end = Offset(rightEdgeX, cy - markHeight * 0.3f)
    )

    // ── PASS 1: Under-Crossing Sculpted Möbius Strand ─────────────────────────────
    val underFullPath = buildRibbonPolygon(underSamples, { it.upperEdge }, { it.lowerEdge })
    val underUpperFacetPath = buildRibbonPolygon(underSamples, { it.upperEdge }, { it.twistRidge })
    val underSpecularPath = buildPolyline(underSamples) { it.upperEdge }

    drawPath(path = underFullPath, brush = satinBaseBrush)
    drawPath(path = underUpperFacetPath, brush = satinLitFacetBrush, alpha = 0.88f)
    drawPath(
        path = underSpecularPath,
        brush = specularBrush,
        style = Stroke(
            width = (maxRibbonHalf * 0.16f).coerceIn(0.75f, 2.2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // ── PASS 2: Real Clipped Crossover Occlusion Shadow (Strictly on Under-Strand) ─
    val overCenterBridgeSamples = overSamples.subList(steps / 4, (steps * 3) / 4 + 1)
    val overShadowAxis = buildPolyline(overCenterBridgeSamples) { it.center }
    clipPath(underFullPath) {
        drawPath(
            path = overShadowAxis,
            color = Color(0xFF03050D).copy(alpha = 0.24f),
            style = Stroke(width = maxRibbonHalf * 3.15f, cap = StrokeCap.Round)
        )
        drawPath(
            path = overShadowAxis,
            color = Color(0xFF03050D).copy(alpha = 0.42f),
            style = Stroke(width = maxRibbonHalf * 2.40f, cap = StrokeCap.Round)
        )
        drawPath(
            path = overShadowAxis,
            color = Color(0xFF02040A).copy(alpha = 0.56f),
            style = Stroke(width = maxRibbonHalf * 1.88f, cap = StrokeCap.Round)
        )
    }

    // ── PASS 3: Over-Crossing Sculpted Möbius Strand + Twist Ridge + Specular Rim ─
    val overFullPath = buildRibbonPolygon(overSamples, { it.upperEdge }, { it.lowerEdge })
    val overUpperFacetPath = buildRibbonPolygon(overSamples, { it.upperEdge }, { it.twistRidge })
    val overTwistRidgePath = buildPolyline(overSamples) { it.twistRidge }
    val overSpecularPath = buildPolyline(overSamples) { it.upperEdge }

    drawPath(path = overFullPath, brush = overBaseBrush)
    drawPath(path = overUpperFacetPath, brush = satinLitFacetBrush, alpha = 0.94f)

    // Subtle sculpted 3D Möbius center bevel crease
    drawPath(
        path = overTwistRidgePath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                indigoLight.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.36f)
            ),
            startX = leftEdgeX,
            endX = rightEdgeX
        ),
        style = Stroke(
            width = (maxRibbonHalf * 0.13f).coerceIn(0.65f, 1.8f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // Crisp pearlescent top specular highlight rim
    drawPath(
        path = overSpecularPath,
        brush = specularBrush,
        style = Stroke(
            width = (maxRibbonHalf * 0.18f).coerceIn(0.85f, 2.4f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * Professional Sculpted Satin Möbius Infinity brand emblem in Cyan -> Indigo -> Violet.
 */
@Composable
fun InfinityBrandMark(
    modifier: Modifier = Modifier,
    width: Dp = 38.dp,
    height: Dp = 20.dp,
    @Suppress("UNUSED_PARAMETER") accent: Color = LocalAccentColor.current,
    showAmbientHalo: Boolean = false,
    contentDescriptionText: String? = "Infinity"
) {
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .semantics {
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                }
            }
    ) {
        drawSculptedMobiusInfinityMark(
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            markWidth = size.width,
            markHeight = size.height,
            showAmbientHalo = showAmbientHalo,
            haloIntensity = 1.0f
        )
    }
}

/**
 * Clean, authoritative modern geometric sans-serif "INFINITY" wordmark without sci-fi stencil
 * slices or trailing dual bars, rendered in bundled Outfit Bold with subtle satin Cyan-White-Violet polish.
 */
@Composable
fun InfinityStylizedWordmark(
    modifier: Modifier = Modifier,
    letterHeight: Dp = 13.dp,
    color: Color = Color.White,
    @Suppress("UNUSED_PARAMETER") glowColor: Color = InfinityColors.DownloadsAccent,
    contentDescriptionText: String? = "INFINITY"
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { (letterHeight * 1.12f).toSp() }
    val satinWordmarkBrush = Brush.horizontalGradient(
        colors = listOf(
            lerp(color, InfinityColors.HolographicCyan, 0.22f),
            color,
            lerp(color, InfinityColors.HolographicViolet, 0.24f)
        )
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.semantics {
            if (contentDescriptionText != null) {
                contentDescription = contentDescriptionText
            }
        }
    ) {
        Text(
            text = "INFINITY",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = InfinityDisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp,
                letterSpacing = 0.18.em,
                brush = satinWordmarkBrush
            )
        )
    }
}

/**
 * Paired Sculpted Möbius Infinity Emblem + clean modern geometric sans "INFINITY" wordmark.
 */
@Composable
fun InfinityBrandWordmark(
    compact: Boolean = false,
    accent: Color = LocalAccentColor.current,
    showWordmark: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        modifier = modifier
    ) {
        InfinityBrandMark(
            width = if (compact) 32.dp else 38.dp,
            height = if (compact) 17.dp else 20.dp,
            accent = accent
        )
        if (showWordmark) {
            InfinityStylizedWordmark(
                letterHeight = if (compact) 11.dp else 13.dp,
                glowColor = accent
            )
        }
    }
}
