package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor

/**
 * Custom Compose Canvas brand mark for Infinity-FE:
 * Two interlocking horizontal oval twin rings rendered with a medium sculpted brushed-silver bevel
 * and a hairline accent light seam right where the rings cross (representing dual screens).
 */
@Composable
fun InfinityBrandMark(
    modifier: Modifier = Modifier,
    width: Dp = 36.dp,
    height: Dp = 20.dp,
    accent: Color = LocalAccentColor.current,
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
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        // Two overlapping horizontal ovals interlocked across the center crossing
        val strokeW = (h * 0.175f).coerceAtLeast(1.8.dp.toPx())
        val padY = strokeW * 0.72f
        val padX = strokeW * 0.72f
        val ringHeight = (h - padY * 2f).coerceAtLeast(2f)
        val ringWidth = ((w - padX * 2f) * 0.56f).coerceAtLeast(2f)
        val leftRect = Rect(
            left = padX,
            top = padY,
            right = padX + ringWidth,
            bottom = padY + ringHeight
        )
        val rightRect = Rect(
            left = w - padX - ringWidth,
            top = padY,
            right = w - padX,
            bottom = padY + ringHeight
        )

        if (showAmbientHalo) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.24f),
                        accent.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(cx, cy)
            )
        }

        val silverBevelBrush = Brush.linearGradient(
            colors = listOf(
                InfinityColors.BrushedSilverHigh,
                InfinityColors.BrushedSilverMid,
                InfinityColors.BrushedSilverLow,
                InfinityColors.BrushedSilverMid,
                InfinityColors.BrushedSilverHigh
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val topSpecularBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.88f),
                InfinityColors.BrushedSilverMid.copy(alpha = 0.25f),
                Color.Transparent
            ),
            startY = padY,
            endY = padY + ringHeight
        )
        val innerShadowBrush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF2B303B).copy(alpha = 0.75f)
            ),
            startY = cy,
            endY = padY + ringHeight
        )

        val baseStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bevelHighlightStroke = Stroke(width = strokeW * 0.34f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val innerShadowStroke = Stroke(width = strokeW * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // 1. Base dual rings
        drawOval(
            brush = silverBevelBrush,
            topLeft = leftRect.topLeft,
            size = leftRect.size,
            style = baseStroke
        )
        drawOval(
            brush = silverBevelBrush,
            topLeft = rightRect.topLeft,
            size = rightRect.size,
            style = baseStroke
        )

        // 2. Sculpted bevel top sheen & bottom underside depth on both rings
        drawOval(
            brush = topSpecularBrush,
            topLeft = Offset(leftRect.left, leftRect.top - strokeW * 0.14f),
            size = leftRect.size,
            style = bevelHighlightStroke
        )
        drawOval(
            brush = topSpecularBrush,
            topLeft = Offset(rightRect.left, rightRect.top - strokeW * 0.14f),
            size = rightRect.size,
            style = bevelHighlightStroke
        )
        drawOval(
            brush = innerShadowBrush,
            topLeft = Offset(leftRect.left, leftRect.top + strokeW * 0.16f),
            size = leftRect.size,
            style = innerShadowStroke
        )
        drawOval(
            brush = innerShadowBrush,
            topLeft = Offset(rightRect.left, rightRect.top + strokeW * 0.16f),
            size = rightRect.size,
            style = innerShadowStroke
        )

        // 3. Interlocking weave at the upper-center crossing:
        // Left ring's right-top arc passes OVER the right ring's left-top arc,
        // creating genuine interlocking dual-ring geometry.
        val overArcStart = -44f
        val overArcSweep = 66f
        val occlusionStroke = Stroke(width = strokeW * 1.38f, cap = StrokeCap.Butt)
        drawArc(
            color = InfinityColors.OledBlack.copy(alpha = 0.82f),
            startAngle = overArcStart + 6f,
            sweepAngle = overArcSweep - 12f,
            useCenter = false,
            topLeft = leftRect.topLeft,
            size = leftRect.size,
            style = occlusionStroke
        )
        drawArc(
            brush = silverBevelBrush,
            startAngle = overArcStart,
            sweepAngle = overArcSweep,
            useCenter = false,
            topLeft = leftRect.topLeft,
            size = leftRect.size,
            style = baseStroke
        )
        drawArc(
            brush = topSpecularBrush,
            startAngle = overArcStart,
            sweepAngle = overArcSweep,
            useCenter = false,
            topLeft = Offset(leftRect.left, leftRect.top - strokeW * 0.14f),
            size = leftRect.size,
            style = bevelHighlightStroke
        )

        // 4. Hairline ice-blue (unified accent) light seam right along the crossing junction
        val seamHalfH = ringHeight * 0.25f
        val seamHalfW = strokeW * 0.58f
        val seamPath = Path().apply {
            moveTo(cx - seamHalfW, cy - seamHalfH)
            lineTo(cx + seamHalfW, cy + seamHalfH)
        }
        // Soft focused glow right around the hairline seam
        drawPath(
            path = seamPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.42f),
                    accent.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                start = Offset(cx - seamHalfW, cy - seamHalfH),
                end = Offset(cx + seamHalfW, cy + seamHalfH)
            ),
            style = Stroke(width = strokeW * 0.62f, cap = StrokeCap.Round)
        )
        // Crisp razor-thin luminous seam line
        drawPath(
            path = seamPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent,
                    Color.White.copy(alpha = 0.92f),
                    accent,
                    Color.Transparent
                ),
                start = Offset(cx - seamHalfW, cy - seamHalfH),
                end = Offset(cx + seamHalfW, cy + seamHalfH)
            ),
            style = Stroke(width = (strokeW * 0.22f).coerceAtLeast(1.1.dp.toPx()), cap = StrokeCap.Round)
        )
    }
}

/**
 * Paired dual-ring vector mark + concise "INFINITY" geometric display wordmark.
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
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
        modifier = modifier
    ) {
        InfinityBrandMark(
            width = if (compact) 28.dp else 34.dp,
            height = if (compact) 16.dp else 19.dp,
            accent = accent
        )
        if (showWordmark) {
            Text(
                text = "INFINITY",
                style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                    fontFamily = InfinityDisplayFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (compact) 1.4.sp else 1.8.sp,
                    color = InfinityColors.TextPrimary
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
