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
 * Clean monochrome white sculpted Möbius Infinity brand mark without rainbow gradients.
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

    val whiteBright = Color(0xFFFFFFFF)
    val platinumSatin = Color(0xFFF1F5F9)
    val silverMid = Color(0xFFCBD5E1)
    val slateShadow = Color(0xFF94A3B8)

    if (showAmbientHalo && haloIntensity > 0.01f) {
        val hAlpha = (0.12f * haloIntensity).coerceIn(0f, 0.22f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(whiteBright.copy(alpha = hAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = markWidth * 0.48f
            ),
            radius = markWidth * 0.48f,
            center = Offset(cx, cy)
        )
    }

    val k = 0.42f
    val maxRibbonHalf = (markHeight * 0.132f).coerceAtLeast(1.1f)
    val ampX = (markWidth * 0.5f - maxRibbonHalf * 1.18f).coerceAtLeast(markWidth * 0.28f)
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
        val s2 = sin(t).let { (it * it).toFloat() }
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
        var nx = ty / len
        var ny = -tx / len
        if (ny > 0f || (kotlin.math.abs(ny) < 0.08f && nx > 0f)) {
            nx = -nx
            ny = -ny
        }
        val hw = ribbonHalfWidth(t)
        val ridgeShift = (0.18f * cos(t).toFloat()) * hw
        return RibbonSample(
            center = p,
            upperEdge = Offset(p.x + nx * hw, p.y + ny * hw),
            lowerEdge = Offset(p.x - nx * hw, p.y - ny * hw),
            twistRidge = Offset(p.x + nx * ridgeShift, p.y + ny * ridgeShift)
        )
    }

    fun buildRibbonPolygon(
        samples: List<RibbonSample>,
        topSelector: (RibbonSample) -> Offset,
        bottomSelector: (RibbonSample) -> Offset
    ): Path {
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

    val steps = 68
    val underStart = 0.46 * PI
    val underEnd = 1.54 * PI
    val underSamples = List(steps + 1) { idx ->
        val t = underStart + (underEnd - underStart) * (idx.toDouble() / steps.toDouble())
        sampleAt(t)
    }

    val overStart = -0.54 * PI
    val overEnd = 0.54 * PI
    val overSamples = List(steps + 1) { idx ->
        val t = overStart + (overEnd - overStart) * (idx.toDouble() / steps.toDouble())
        sampleAt(t)
    }

    val leftEdgeX = cx - ampX - maxRibbonHalf
    val rightEdgeX = cx + ampX + maxRibbonHalf

    val underBrush = Brush.linearGradient(
        colors = listOf(silverMid, slateShadow, silverMid),
        start = Offset(leftEdgeX, cy + markHeight * 0.20f),
        end = Offset(rightEdgeX, cy - markHeight * 0.16f)
    )
    val litFacetBrush = Brush.linearGradient(
        colors = listOf(whiteBright, platinumSatin, whiteBright),
        start = Offset(leftEdgeX, cy - markHeight * 0.28f),
        end = Offset(rightEdgeX, cy - markHeight * 0.08f)
    )
    val overBrush = Brush.linearGradient(
        colors = listOf(platinumSatin, silverMid, platinumSatin),
        start = Offset(leftEdgeX, cy + markHeight * 0.18f),
        end = Offset(rightEdgeX, cy + markHeight * 0.04f)
    )

    val underFullPath = buildRibbonPolygon(underSamples, { it.upperEdge }, { it.lowerEdge })
    val underUpperFacetPath = buildRibbonPolygon(underSamples, { it.upperEdge }, { it.twistRidge })
    drawPath(path = underFullPath, brush = underBrush)
    drawPath(path = underUpperFacetPath, brush = litFacetBrush, alpha = 0.90f)

    val overCenterBridgeSamples = overSamples.subList(steps / 4, (steps * 3) / 4 + 1)
    val overShadowAxis = buildPolyline(overCenterBridgeSamples) { it.center }
    clipPath(underFullPath) {
        drawPath(
            path = overShadowAxis,
            color = Color(0xFF05070B).copy(alpha = 0.50f),
            style = Stroke(width = maxRibbonHalf * 2.25f, cap = StrokeCap.Round)
        )
    }

    val overFullPath = buildRibbonPolygon(overSamples, { it.upperEdge }, { it.lowerEdge })
    val overUpperFacetPath = buildRibbonPolygon(overSamples, { it.upperEdge }, { it.twistRidge })
    val overSpecularPath = buildPolyline(overSamples) { it.upperEdge }
    drawPath(path = overFullPath, brush = overBrush)
    drawPath(path = overUpperFacetPath, brush = litFacetBrush, alpha = 0.96f)
    drawPath(
        path = overSpecularPath,
        color = whiteBright.copy(alpha = 0.78f),
        style = Stroke(
            width = (maxRibbonHalf * 0.16f).coerceIn(0.8f, 2.2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

@Composable
fun InfinityBrandMark(
    modifier: Modifier = Modifier,
    width: Dp = 32.dp,
    height: Dp = 17.dp,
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

@Composable
fun InfinityStylizedWordmark(
    modifier: Modifier = Modifier,
    letterHeight: Dp = 12.dp,
    color: Color = Color.White,
    @Suppress("UNUSED_PARAMETER") glowColor: Color = InfinityColors.SteamWhite,
    contentDescriptionText: String? = "Infinity Launcher"
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { (letterHeight * 1.08f).toSp() }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.semantics {
            if (contentDescriptionText != null) {
                contentDescription = contentDescriptionText
            }
        }
    ) {
        Text(
            text = "Infinity Launcher",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = InfinityDisplayFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp,
                letterSpacing = 0.04.em,
                color = color
            )
        )
    }
}

/**
 * Clean monochrome white Infinity corner mark (no wordmark text by default).
 */
@Composable
fun InfinityBrandWordmark(
    compact: Boolean = false,
    accent: Color = LocalAccentColor.current,
    showWordmark: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
        modifier = modifier
    ) {
        InfinityBrandMark(
            width = if (compact) 28.dp else 32.dp,
            height = if (compact) 15.dp else 17.dp,
            accent = accent
        )
        if (showWordmark) {
            InfinityStylizedWordmark(
                letterHeight = if (compact) 11.dp else 12.dp,
                glowColor = accent
            )
        }
    }
}
