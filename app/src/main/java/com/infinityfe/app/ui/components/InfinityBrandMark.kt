package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

/**
 * Redesigned Dual-Screen Infinity brand emblem:
 * A continuous uniform monoline ribbon looping smoothly around two balanced symmetric glowing
 * clamshell display frames with internal glass depth, meeting at a crisp 45-degree hinge fold
 * in a calibrated Violet (#9366E8) to Cyan (#22C3E6) gradient.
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
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        val violet = InfinityColors.LocalLibraryAccent
        val bridgeTint = lerp(InfinityColors.LocalLibraryAccent, InfinityColors.DownloadsAccent, 0.5f)
        val cyan = InfinityColors.DownloadsAccent

        val strokeW = (h * 0.145f).coerceIn(1.7.dp.toPx(), 6.5.dp.toPx())
        val padX = strokeW * 0.85f
        val padY = strokeW * 0.85f
        val leftX = padX
        val rightX = w - padX
        val topY = padY
        val bottomY = h - padY

        // 45-degree hinge fold vector at center (cx, cy)
        val hingeSpan = ((h - padY * 2f) * 0.25f).coerceAtLeast(strokeW * 1.15f)

        // Subtle ambient halo behind the twin loops
        if (showAmbientHalo) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(violet.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(cx - w * 0.22f, cy),
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = Offset(cx - w * 0.22f, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyan.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(cx + w * 0.22f, cy),
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = Offset(cx + w * 0.22f, cy)
            )
        }

        // Balanced symmetric twin display screens nested inside the left & right loops
        val screenW = (w * 0.215f).coerceAtLeast(strokeW * 1.9f)
        val screenH = (h * 0.48f).coerceAtLeast(strokeW * 2.3f)
        val screenCorner = (screenW * 0.22f).coerceAtLeast(1.4.dp.toPx())
        val screenOffset = w * 0.235f

        val leftScreenRect = Rect(
            left = cx - screenOffset - screenW * 0.5f,
            top = cy - screenH * 0.5f,
            right = cx - screenOffset + screenW * 0.5f,
            bottom = cy + screenH * 0.5f
        )
        val rightScreenRect = Rect(
            left = cx + screenOffset - screenW * 0.5f,
            top = cy - screenH * 0.5f,
            right = cx + screenOffset + screenW * 0.5f,
            bottom = cy + screenH * 0.5f
        )

        drawTwinDisplayFrame(
            rect = leftScreenRect,
            corner = screenCorner,
            rimColor = violet,
            glowColor = bridgeTint,
            strokeW = (strokeW * 0.48f).coerceAtLeast(1.dp.toPx())
        )
        drawTwinDisplayFrame(
            rect = rightScreenRect,
            corner = screenCorner,
            rimColor = cyan,
            glowColor = bridgeTint,
            strokeW = (strokeW * 0.48f).coerceAtLeast(1.dp.toPx())
        )

        // Continuous uniform monoline infinity path with clean 45-degree diagonal crossover
        val infinityPath = Path().apply {
            // Top-left into center 45° hinge (top-left -> bottom-right)
            moveTo(cx - hingeSpan, cy - hingeSpan)
            lineTo(cx + hingeSpan, cy + hingeSpan)
            // Right loop
            cubicTo(
                cx + hingeSpan + w * 0.11f, bottomY + h * 0.04f,
                rightX, bottomY,
                rightX, cy
            )
            cubicTo(
                rightX, topY,
                cx + hingeSpan + w * 0.11f, topY - h * 0.04f,
                cx + hingeSpan, cy - hingeSpan
            )
            // Center 45° hinge (top-right -> bottom-left)
            lineTo(cx - hingeSpan, cy + hingeSpan)
            // Left loop
            cubicTo(
                cx - hingeSpan - w * 0.11f, bottomY + h * 0.04f,
                leftX, bottomY,
                leftX, cy
            )
            cubicTo(
                leftX, topY,
                cx - hingeSpan - w * 0.11f, topY - h * 0.04f,
                cx - hingeSpan, cy - hingeSpan
            )
            close()
        }

        // Over-crossing 45° hinge fold segment (top-left -> bottom-right)
        val hingeFoldPath = Path().apply {
            moveTo(cx - hingeSpan * 1.10f, cy - hingeSpan * 1.10f)
            lineTo(cx + hingeSpan * 1.10f, cy + hingeSpan * 1.10f)
        }

        val ribbonGradient = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to violet,
                0.48f to bridgeTint,
                1.0f to cyan
            ),
            start = Offset(leftX, cy),
            end = Offset(rightX, cy)
        )
        val ribbonGlowGradient = Brush.linearGradient(
            colors = listOf(violet.copy(alpha = 0.22f), cyan.copy(alpha = 0.22f)),
            start = Offset(leftX, cy),
            end = Offset(rightX, cy)
        )

        // Outer restrained glow + uniform calibrated monoline stroke
        drawPath(
            path = infinityPath,
            brush = ribbonGlowGradient,
            style = Stroke(width = strokeW * 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = infinityPath,
            brush = ribbonGradient,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 45° hinge fold occlusion gap + precision over-stroke
        drawPath(
            path = hingeFoldPath,
            color = InfinityColors.ObsidianBase.copy(alpha = 0.94f),
            style = Stroke(width = strokeW * 1.56f, cap = StrokeCap.Butt)
        )
        drawPath(
            path = hingeFoldPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    lerp(violet, bridgeTint, 0.35f),
                    lerp(bridgeTint, cyan, 0.35f)
                ),
                start = Offset(cx - hingeSpan, cy - hingeSpan),
                end = Offset(cx + hingeSpan, cy + hingeSpan)
            ),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawTwinDisplayFrame(
    rect: Rect,
    corner: Float,
    rimColor: Color,
    glowColor: Color,
    strokeW: Float
) {
    val tl = Offset(rect.left, rect.top)
    val sz = Size(rect.width, rect.height)
    val r = CornerRadius(corner, corner)

    // Deep obsidian display backing + diagonal translucent glass depth sheen
    drawRoundRect(
        color = InfinityColors.ObsidianBase.copy(alpha = 0.88f),
        topLeft = tl,
        size = sz,
        cornerRadius = r
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                rimColor.copy(alpha = 0.26f),
                glowColor.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            ),
            start = Offset(rect.left, rect.top),
            end = Offset(rect.right, rect.bottom)
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = r
    )
    // Sleek screen diagonal reflection slice
    val glassSlice = Path().apply {
        moveTo(rect.left + rect.width * 0.24f, rect.top + rect.height * 0.12f)
        lineTo(rect.left + rect.width * 0.72f, rect.top + rect.height * 0.12f)
        lineTo(rect.left + rect.width * 0.38f, rect.bottom - rect.height * 0.14f)
        lineTo(rect.left + rect.width * 0.14f, rect.bottom - rect.height * 0.14f)
        close()
    }
    drawPath(
        path = glassSlice,
        color = Color.White.copy(alpha = 0.13f)
    )
    // Crisp monoline screen bezel
    drawRoundRect(
        color = rimColor.copy(alpha = 0.86f),
        topLeft = tl,
        size = sz,
        cornerRadius = r,
        style = Stroke(width = strokeW)
    )
}

/**
 * Custom stylized "INFINITY" geometric uppercase vector wordmark:
 * Wide-proportioned capitals with 45-degree angular bevel cuts, clean geometric stem slices
 * on N / F / T, and a dual-bar accent echoing the dual-screen architecture, shaded in pure
 * high-contrast white with a restrained outer glow.
 */
@Composable
fun InfinityStylizedWordmark(
    modifier: Modifier = Modifier,
    letterHeight: Dp = 13.dp,
    color: Color = Color.White,
    glowColor: Color = InfinityColors.DownloadsAccent,
    contentDescriptionText: String? = "INFINITY"
) {
    // Total aspect ratio in glyph units (6.26w : 1.0h)
    val aspect = 6.26f
    val wordWidth = letterHeight * aspect
    Canvas(
        modifier = modifier
            .size(width = wordWidth, height = letterHeight)
            .semantics {
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                }
            }
    ) {
        val h = size.height
        val scale = h
        val s = 0.165f // stroke / bar thickness
        val gap = 0.205f // letter spacing
        val cut = 0.085f // 45° angular bevel cut
        val sliceGap = 0.055f // razor-clean geometric stem slice gap

        fun px(x: Float) = x * scale
        fun py(y: Float) = y * scale

        val combined = Path()

        // Helper for chamfered vertical pillar ('I')
        fun addLetterI(ox: Float) {
            val w = 0.21f
            combined.apply {
                moveTo(px(ox + cut), py(0f))
                lineTo(px(ox + w), py(0f))
                lineTo(px(ox + w), py(1f - cut))
                lineTo(px(ox + w - cut), py(1f))
                lineTo(px(ox), py(1f))
                lineTo(px(ox), py(cut))
                close()
            }
        }

        // Helper for wide geometric 'N' with clean diagonal stem slice
        fun addLetterN(ox: Float) {
            val w = 0.68f
            combined.apply {
                // Left stem (45° top-left bevel)
                moveTo(px(ox + cut), py(0f))
                lineTo(px(ox + s), py(0f))
                lineTo(px(ox + s), py(1f))
                lineTo(px(ox), py(1f))
                lineTo(px(ox), py(cut))
                close()

                // Right stem (45° bottom-right bevel)
                moveTo(px(ox + w - s), py(0f))
                lineTo(px(ox + w), py(0f))
                lineTo(px(ox + w), py(1f - cut))
                lineTo(px(ox + w - cut), py(1f))
                lineTo(px(ox + w - s), py(1f))
                close()

                // Angled diagonal crossbar sliced cleanly before meeting right stem
                val diagStartX = ox + s * 0.85f
                val diagEndX = ox + w - s - sliceGap
                moveTo(px(diagStartX), py(0f))
                lineTo(px(diagStartX + s * 1.15f), py(0f))
                lineTo(px(diagEndX), py(0.76f))
                lineTo(px(diagEndX), py(1.0f))
                lineTo(px(diagEndX - s * 1.05f), py(1.0f))
                lineTo(px(diagStartX), py(0.22f))
                close()
            }
        }

        // 'F' with beveled top bar and cleanly sliced middle bar
        fun addLetterF(ox: Float) {
            val w = 0.60f
            combined.apply {
                // Vertical stem + top bar unified with 45° angular bevel cuts
                moveTo(px(ox + cut), py(0f))
                lineTo(px(ox + w), py(0f))
                lineTo(px(ox + w - cut), py(s))
                lineTo(px(ox + s), py(s))
                lineTo(px(ox + s), py(1f))
                lineTo(px(ox), py(1f))
                lineTo(px(ox), py(cut))
                close()

                // Sliced middle crossbar (detached cleanly from vertical stem)
                val barStart = ox + s + sliceGap
                val barTop = 0.44f
                val barBot = barTop + s
                moveTo(px(barStart), py(barTop))
                lineTo(px(ox + w * 0.86f), py(barTop))
                lineTo(px(ox + w * 0.86f - cut), py(barBot))
                lineTo(px(barStart), py(barBot))
                close()
            }
        }

        // 'T' with sleek horizontal slice separating top bar from center stem
        fun addLetterT(ox: Float) {
            val w = 0.64f
            combined.apply {
                // Top crossbar (beveled left & right)
                moveTo(px(ox + cut), py(0f))
                lineTo(px(ox + w), py(0f))
                lineTo(px(ox + w - cut), py(s))
                lineTo(px(ox), py(s))
                close()

                // Center stem detached by clean geometric slice
                val stemL = ox + (w - s) * 0.5f
                val stemR = stemL + s
                val stemTop = s + sliceGap
                moveTo(px(stemL), py(stemTop))
                lineTo(px(stemR), py(stemTop))
                lineTo(px(stemR), py(1f - cut))
                lineTo(px(stemR - cut), py(1f))
                lineTo(px(stemL), py(1f))
                close()
            }
        }

        // 'Y' with angled upper arms and chamfered stem
        fun addLetterY(ox: Float) {
            val w = 0.66f
            val mid = ox + w * 0.5f
            val forkY = 0.56f
            combined.apply {
                // Left upper arm
                moveTo(px(ox), py(0f))
                lineTo(px(ox + s * 1.15f), py(0f))
                lineTo(px(mid), py(forkY - s * 0.25f))
                lineTo(px(mid - s * 0.5f), py(forkY))
                close()

                // Right upper arm
                moveTo(px(ox + w - s * 1.15f), py(0f))
                lineTo(px(ox + w), py(0f))
                lineTo(px(mid + s * 0.5f), py(forkY))
                lineTo(px(mid), py(forkY - s * 0.25f))
                close()

                // Lower vertical stem (with subtle slice below fork)
                val stemTop = forkY + sliceGap * 0.55f
                moveTo(px(mid - s * 0.5f), py(stemTop))
                lineTo(px(mid + s * 0.5f), py(stemTop))
                lineTo(px(mid + s * 0.5f), py(1f - cut))
                lineTo(px(mid + s * 0.5f - cut), py(1f))
                lineTo(px(mid - s * 0.5f), py(1f))
                close()
            }
        }

        // Dual-bar accent trailing the wordmark (echoes the twin displays)
        val dualBars = Path()
        fun addDualBarAccent(ox: Float) {
            val barW = 0.26f
            val barH = 0.115f
            val y1 = 0.62f
            val y2 = 0.86f
            dualBars.apply {
                moveTo(px(ox + 0.04f), py(y1))
                lineTo(px(ox + barW), py(y1))
                lineTo(px(ox + barW - 0.04f), py(y1 + barH))
                lineTo(px(ox), py(y1 + barH))
                close()

                moveTo(px(ox + 0.04f), py(y2))
                lineTo(px(ox + barW), py(y2))
                lineTo(px(ox + barW - 0.04f), py(y2 + barH))
                lineTo(px(ox), py(y2 + barH))
                close()
            }
        }

        var cursorX = 0f
        addLetterI(cursorX); cursorX += 0.21f + gap
        addLetterN(cursorX); cursorX += 0.68f + gap
        addLetterF(cursorX); cursorX += 0.60f + gap
        addLetterI(cursorX); cursorX += 0.21f + gap
        addLetterN(cursorX); cursorX += 0.68f + gap
        addLetterI(cursorX); cursorX += 0.21f + gap
        addLetterT(cursorX); cursorX += 0.64f + gap
        addLetterY(cursorX); cursorX += 0.66f + gap * 0.68f
        addDualBarAccent(cursorX)

        // Subtle outer soft glow under pure white wordmark caps
        drawPath(
            path = combined,
            color = glowColor.copy(alpha = 0.18f),
            style = Stroke(width = (h * 0.14f).coerceAtLeast(1.4.dp.toPx()), join = StrokeJoin.Round)
        )
        drawPath(
            path = combined,
            color = color.copy(alpha = 0.20f),
            style = Stroke(width = (h * 0.08f).coerceAtLeast(0.9.dp.toPx()), join = StrokeJoin.Round)
        )
        // Razor-sharp pure white geometric caps
        drawPath(path = combined, color = color)

        // Calibrated violet-to-cyan dual-bar accent flourish
        drawPath(
            path = dualBars,
            brush = Brush.horizontalGradient(
                colors = listOf(InfinityColors.LocalLibraryAccent, InfinityColors.DownloadsAccent)
            )
        )
    }
}

/**
 * Paired Dual-Screen Infinity Emblem + stylized geometric "INFINITY" vector wordmark.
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
            width = if (compact) 30.dp else 36.dp,
            height = if (compact) 16.dp else 19.dp,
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
