package com.infinityfe.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 100% real-world-accurate 2D flat-vector hardware artwork for:
 * - **AYN Thor** (`150 × 94 × 25.6 mm` Dual-AMOLED clamshell: edge-to-edge black glass inner lid
 *   housing a true 16:9 6.0" top AMOLED, recessed central cylindrical barrel hinge with flush outer
 *   knuckles, and single-sheet full-glass lower deck housing a centered 3.92" `31:27` `1240×1080`
 *   bottom AMOLED flanked by RGB LED Hall sticks, cross D-pad, SNES Rainbow ABXY, Select/Start pills,
 *   and Home/AYN/Back utility buttons).
 * - **AYN Odin 3** (`224.8 × 87.5 × 16.6 mm` `~2.57:1` Single-Screen widescreen candybar: pill-rounded
 *   2.5D all-glass front faceplate without drooping grip horns, low-profile sculpted L1/R1 bumpers,
 *   centered true 16:9 6.0" AMOLED, RGB LED Hall sticks, asymmetrical D-pad & SNES Rainbow ABXY,
 *   dedicated Select/Start/Home/Back/AYN buttons, and symmetrical lower front-firing oval stereo speakers).
 *
 * When [isActiveOrFocused] is true (selected or hovered/focused), renders in full **Rainbow retro
 * color** with glowing cyan Hall-stick LED rings, lit AMOLED preview wireframes, and SNES-colored
 * ABXY caps. When false, renders in calm dimmed monochrome.
 */
@Composable
fun AynHandheldModeIllustration(
    isDualThor: Boolean,
    isActiveOrFocused: Boolean,
    accentColor: Color = Color(0xFF38BDF8),
    showDockPreview: Boolean = true,
    autoHideDockPreview: Boolean = false,
    showAndroidMascot: Boolean = false,
    hoverAnimProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val colorBlend by animateFloatAsState(
        targetValue = if (isActiveOrFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "aynDeviceColorBlend"
    )

    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 1f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val palette = aynRainbowPalette(colorBlend = colorBlend, accentColor = accentColor)

        if (isDualThor) {
            drawAynThor2D(
                cx = cx,
                cy = cy,
                u = unit,
                palette = palette,
                colorBlend = colorBlend,
                showDockPreview = showDockPreview,
                autoHideDockPreview = autoHideDockPreview,
                showAndroidMascot = showAndroidMascot,
                hoverAnimProgress = hoverAnimProgress
            )
        } else {
            drawAynOdin32D(
                cx = cx,
                cy = cy,
                u = unit,
                palette = palette,
                colorBlend = colorBlend,
                showAndroidMascot = showAndroidMascot,
                hoverAnimProgress = hoverAnimProgress
            )
        }
    }
}

internal data class AynDevicePalette(
    val shellTop: Color,
    val shellBottom: Color,
    val shellBorder: Color,
    val shellHighlight: Color,
    val glassDeckTop: Color,
    val glassDeckBottom: Color,
    val glassDeckBorder: Color,
    val hingeFillTop: Color,
    val hingeFillBottom: Color,
    val hingeRidge: Color,
    val shoulderFill: Color,
    val bezelFill: Color,
    val bezelBorder: Color,
    val screenTop: Color,
    val screenBottom: Color,
    val dpadFill: Color,
    val dpadRim: Color,
    val stickOuter: Color,
    val stickCap: Color,
    val stickRim: Color,
    val stickLedRing: Color,
    val btnXBlue: Color,
    val btnARed: Color,
    val btnBYellow: Color,
    val btnYGreen: Color,
    val miniBtnFill: Color,
    val speakerCutout: Color,
    val screenAccent: Color,
    val androidGreen: Color,
    val androidGlow: Color,
    val alphaScale: Float
)

internal fun aynRainbowPalette(colorBlend: Float, accentColor: Color): AynDevicePalette {
    val t = colorBlend.coerceIn(0f, 1f)
    return AynDevicePalette(
        // Rainbow retro warm-gray outer shell rim when active/hovered vs dimmed monochrome at rest
        shellTop = lerp(Color(0xFF2B303B), Color(0xFFE3E0D8), t),
        shellBottom = lerp(Color(0xFF1F232C), Color(0xFFC4BFB5), t),
        shellBorder = lerp(Color(0xFF535B6B), Color(0xFF8C877D), t),
        shellHighlight = lerp(Color(0xFF6B7384).copy(alpha = 0.22f), Color.White.copy(alpha = 0.76f), t),
        // Signature AYN Thor & Odin 3 edge-to-edge 2.5D smoked/obsidian glass front deck
        glassDeckTop = lerp(Color(0xFF1A1E28), Color(0xFF181C25), t),
        glassDeckBottom = lerp(Color(0xFF131720), Color(0xFF0E1118), t),
        glassDeckBorder = lerp(Color(0xFF394050), Color(0xFF333B4B), t),
        hingeFillTop = lerp(Color(0xFF232833), Color(0xFFCAC5BB), t),
        hingeFillBottom = lerp(Color(0xFF181C24), Color(0xFF9E998F), t),
        hingeRidge = lerp(Color(0xFF454C5B), Color(0xFF757067), t),
        shoulderFill = lerp(Color(0xFF232731), Color(0xFFB5B0A5), t),
        bezelFill = lerp(Color(0xFF10141D), Color(0xFF07090E), t),
        bezelBorder = lerp(Color(0xFF383F4E), Color(0xFF262D3B), t),
        screenTop = lerp(Color(0xFF161B25), Color(0xFF12233A), t),
        screenBottom = lerp(Color(0xFF10141D), Color(0xFF091220), t),
        dpadFill = lerp(Color(0xFF3D4452), Color(0xFF2E3440), t),
        dpadRim = lerp(Color(0xFF252A34), Color(0xFF171B23), t),
        stickOuter = lerp(Color(0xFF323844), Color(0xFF262B36), t),
        stickCap = lerp(Color(0xFF454C5B), Color(0xFF39404E), t),
        stickRim = lerp(Color(0xFF20252F), Color(0xFF141820), t),
        // Glowing RGB Hall-effect stick ring (lit cyan/accent when active or hovered, off when monochrome)
        stickLedRing = lerp(Color(0xFF2D3340), Color(0xFF22D3EE), t),
        // SNES Rainbow ABXY caps when active/hovered, muted monochrome gray at rest
        btnXBlue = lerp(Color(0xFF4A5160), Color(0xFF3B82F6), t),
        btnARed = lerp(Color(0xFF4A5160), Color(0xFFEF4444), t),
        btnBYellow = lerp(Color(0xFF4A5160), Color(0xFFFACC15), t),
        btnYGreen = lerp(Color(0xFF4A5160), Color(0xFF22C55E), t),
        miniBtnFill = lerp(Color(0xFF414856), Color(0xFF4B5363), t),
        speakerCutout = lerp(Color(0xFF2A303C), Color(0xFF080A0F), t),
        screenAccent = lerp(Color(0xFF64748B), accentColor, t),
        androidGreen = lerp(Color(0xFF5D6A66), Color(0xFF3DDC84), t),
        androidGlow = lerp(Color(0xFF334155), Color(0xFF3DDC84), t),
        alphaScale = 0.62f + 0.38f * t
    )
}

/**
 * 100% real-world-accurate 2D flat-vector **AYN Thor** (`150 × 94 mm` dual-AMOLED clamshell).
 * - Upper lid (`150:94` footprint): Slim outer shell rim + full black-glass inner lid framing a
 *   true `16:9` `6.0"` AMOLED display.
 * - Central cylindrical barrel hinge with flush outer hinge knuckles (no inaccurate hinge LED dot).
 * - Lower deck (`150:94` footprint): Slim outer shell rim + single-sheet full-glass control deck
 *   housing a centered `3.92"` (`31:27`, `1240×1080`) bottom AMOLED, glowing RGB Hall-effect stick
 *   rings, cross D-pad, SNES Rainbow ABXY, upper Select/Start pills, and lower Home/AYN & Back buttons.
 */
internal fun DrawScope.drawAynThor2D(
    cx: Float,
    cy: Float,
    u: Float,
    palette: AynDevicePalette,
    colorBlend: Float,
    showDockPreview: Boolean = false,
    autoHideDockPreview: Boolean = false,
    showAndroidMascot: Boolean = false,
    hoverAnimProgress: Float = 0f
) {
    val a = palette.alphaScale
    // Real AYN Thor closed footprint: 150 mm wide × 94 mm deep (height/width = 0.6267 per half, ~0.585 foreshortened open)
    val rawW = (u * 0.88f).coerceAtMost(size.width * 0.90f)
    val rawLidH = rawW * 0.565f
    val rawHingeH = rawW * 0.056f
    val rawDeckH = rawW * 0.575f
    val rawTotalH = rawLidH + rawHingeH + rawDeckH
    val fitScale = if (rawTotalH > size.height * 0.92f) (size.height * 0.92f) / rawTotalH else 1f

    val w = rawW * fitScale
    val topH = rawLidH * fitScale
    val hH = rawHingeH * fitScale
    val botH = rawDeckH * fitScale
    val leftX = cx - w * 0.5f
    val topY = cy - (topH + hH + botH) * 0.5f
    val outerCornerR = w * 0.074f
    val strokeW = (w * 0.0105f).coerceAtLeast(1.05f)
    val rimInset = w * 0.020f

    // Soft grounding halo behind active/hovered device
    if (colorBlend > 0.08f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (showAndroidMascot) palette.androidGlow else palette.screenAccent)
                        .copy(alpha = (0.16f + 0.14f * hoverAnimProgress) * colorBlend),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.70f
            ),
            radius = w * 0.70f,
            center = Offset(cx, cy)
        )
    }

    // ── 1. UPPER CLAMSHELL LID (Full Black-Glass Inner Lid + True 16:9 6.0" AMOLED) ──
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.shellTop.copy(alpha = a), palette.shellBottom.copy(alpha = a)),
            startY = topY,
            endY = topY + topH
        ),
        topLeft = Offset(leftX, topY),
        size = Size(w, topH),
        cornerRadius = CornerRadius(outerCornerR, outerCornerR)
    )
    drawLine(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * a),
        start = Offset(leftX + outerCornerR, topY + strokeW),
        end = Offset(leftX + w - outerCornerR, topY + strokeW),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX, topY),
        size = Size(w, topH),
        cornerRadius = CornerRadius(outerCornerR, outerCornerR),
        style = Stroke(width = strokeW)
    )

    // Edge-to-edge inner black glass lid sheet
    val upperGlass = Rect(
        left = leftX + rimInset,
        top = topY + rimInset,
        right = leftX + w - rimInset,
        bottom = topY + topH - rimInset * 0.85f
    )
    val upperGlassCorner = CornerRadius(outerCornerR * 0.80f, outerCornerR * 0.80f)
    drawRoundRect(
        color = palette.bezelFill.copy(alpha = a),
        topLeft = upperGlass.topLeft,
        size = upperGlass.size,
        cornerRadius = upperGlassCorner
    )
    drawRoundRect(
        color = palette.bezelBorder.copy(alpha = 0.75f * a),
        topLeft = upperGlass.topLeft,
        size = upperGlass.size,
        cornerRadius = upperGlassCorner,
        style = Stroke(width = strokeW * 0.75f)
    )

    // True 16:9 6.0" active AMOLED area centered inside the black glass lid
    val maxScrW = upperGlass.width * 0.90f
    val maxScrH = upperGlass.height * 0.86f
    val topScrW: Float
    val topScrH: Float
    if (maxScrW * (9f / 16f) <= maxScrH) {
        topScrW = maxScrW
        topScrH = maxScrW * (9f / 16f)
    } else {
        topScrH = maxScrH
        topScrW = maxScrH * (16f / 9f)
    }
    val topScreen = Rect(
        left = cx - topScrW * 0.5f,
        top = upperGlass.center.y - topScrH * 0.5f,
        right = cx + topScrW * 0.5f,
        bottom = upperGlass.center.y + topScrH * 0.5f
    )
    val screenCorner = CornerRadius(w * 0.018f, w * 0.018f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.screenTop.copy(alpha = a), palette.screenBottom.copy(alpha = a)),
            startY = topScreen.top,
            endY = topScreen.bottom
        ),
        topLeft = topScreen.topLeft,
        size = topScreen.size,
        cornerRadius = screenCorner
    )

    if (showAndroidMascot) {
        drawGlowingAndroidMascotInScreen(
            screen = topScreen,
            palette = palette,
            colorBlend = colorBlend,
            hoverAnimProgress = hoverAnimProgress,
            alpha = a
        )
    } else if (colorBlend > 0.12f) {
        drawThorTopShowcaseWireframe(
            screen = topScreen,
            accent = palette.screenAccent,
            alpha = colorBlend * a
        )
    }
    drawScreenGlassSheen(topScreen, alpha = (0.06f + 0.06f * colorBlend) * a)

    // ── 2. RECESSED CENTRAL CYLINDRICAL BARREL HINGE (Clean — No Fake Hinge LED Dot) ──
    val hingeY = topY + topH - strokeW * 0.25f
    val hingeTotalH = hH + strokeW * 0.5f
    val hingeOuterInset = w * 0.075f
    val hingeBarRect = Rect(
        left = leftX + hingeOuterInset,
        top = hingeY,
        right = leftX + w - hingeOuterInset,
        bottom = hingeY + hingeTotalH
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.hingeFillTop.copy(alpha = a),
                palette.hingeFillBottom.copy(alpha = a)
            ),
            startY = hingeBarRect.top,
            endY = hingeBarRect.bottom
        ),
        topLeft = hingeBarRect.topLeft,
        size = hingeBarRect.size,
        cornerRadius = CornerRadius(hingeTotalH * 0.46f, hingeTotalH * 0.46f)
    )
    // Specular cylinder highlight along center of barrel hinge
    drawLine(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * 0.65f * a),
        start = Offset(hingeBarRect.left + w * 0.13f, hingeBarRect.top + hingeTotalH * 0.34f),
        end = Offset(hingeBarRect.right - w * 0.13f, hingeBarRect.top + hingeTotalH * 0.34f),
        strokeWidth = (strokeW * 0.85f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = palette.hingeRidge.copy(alpha = a),
        topLeft = hingeBarRect.topLeft,
        size = hingeBarRect.size,
        cornerRadius = CornerRadius(hingeTotalH * 0.46f, hingeTotalH * 0.46f),
        style = Stroke(width = strokeW * 0.85f)
    )
    // Authentic symmetrical left & right barrel knuckle seams
    val knuckleLeftX = leftX + w * 0.21f
    val knuckleRightX = leftX + w * 0.79f
    for (kx in listOf(knuckleLeftX, knuckleRightX)) {
        drawLine(
            color = palette.hingeRidge.copy(alpha = 0.90f * a),
            start = Offset(kx, hingeBarRect.top + strokeW * 0.4f),
            end = Offset(kx, hingeBarRect.bottom - strokeW * 0.4f),
            strokeWidth = strokeW * 0.9f
        )
    }

    // ── 3. LOWER FULL-GLASS CONTROL DECK + 3.92" (31:27) BOTTOM AMOLED ──
    val deckY = topY + topH + hH
    // Slim Rainbow outer shell rim around lower deck
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.shellTop.copy(alpha = a), palette.shellBottom.copy(alpha = a)),
            startY = deckY,
            endY = deckY + botH
        ),
        topLeft = Offset(leftX, deckY),
        size = Size(w, botH),
        cornerRadius = CornerRadius(outerCornerR, outerCornerR)
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX, deckY),
        size = Size(w, botH),
        cornerRadius = CornerRadius(outerCornerR, outerCornerR),
        style = Stroke(width = strokeW)
    )

    // Signature AYN Thor single-sheet edge-to-edge glass face covering the entire lower deck
    val lowerGlass = Rect(
        left = leftX + rimInset,
        top = deckY + rimInset * 0.9f,
        right = leftX + w - rimInset,
        bottom = deckY + botH - rimInset
    )
    val lowerGlassCorner = CornerRadius(outerCornerR * 0.80f, outerCornerR * 0.80f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.glassDeckTop.copy(alpha = a),
                palette.glassDeckBottom.copy(alpha = a)
            ),
            startY = lowerGlass.top,
            endY = lowerGlass.bottom
        ),
        topLeft = lowerGlass.topLeft,
        size = lowerGlass.size,
        cornerRadius = lowerGlassCorner
    )
    drawRoundRect(
        color = palette.glassDeckBorder.copy(alpha = 0.80f * a),
        topLeft = lowerGlass.topLeft,
        size = lowerGlass.size,
        cornerRadius = lowerGlassCorner,
        style = Stroke(width = strokeW * 0.75f)
    )

    // Centered 3.92" 1240×1080 (31:27 = 1.148:1) bottom AMOLED screen
    val btmScrH = lowerGlass.height * 0.74f
    val btmScrW = (btmScrH * (31f / 27f)).coerceAtMost(lowerGlass.width * 0.48f)
    val btmRealH = btmScrW * (27f / 31f)
    val btmScreen = Rect(
        left = cx - btmScrW * 0.5f,
        top = lowerGlass.center.y - btmRealH * 0.5f,
        right = cx + btmScrW * 0.5f,
        bottom = lowerGlass.center.y + btmRealH * 0.5f
    )
    // Subtle recessed screen bezel border under the continuous glass sheet
    drawRoundRect(
        color = palette.bezelFill.copy(alpha = a),
        topLeft = Offset(btmScreen.left - strokeW * 1.4f, btmScreen.top - strokeW * 1.4f),
        size = Size(btmScreen.width + strokeW * 2.8f, btmScreen.height + strokeW * 2.8f),
        cornerRadius = CornerRadius(w * 0.020f, w * 0.020f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.screenTop.copy(alpha = a), palette.screenBottom.copy(alpha = a)),
            startY = btmScreen.top,
            endY = btmScreen.bottom
        ),
        topLeft = btmScreen.topLeft,
        size = btmScreen.size,
        cornerRadius = CornerRadius(w * 0.016f, w * 0.016f)
    )
    drawRoundRect(
        color = palette.bezelBorder.copy(alpha = 0.65f * a),
        topLeft = btmScreen.topLeft,
        size = btmScreen.size,
        cornerRadius = CornerRadius(w * 0.016f, w * 0.016f),
        style = Stroke(width = strokeW * 0.65f)
    )

    if (showAndroidMascot) {
        val tileGlow = palette.androidGreen.copy(alpha = (0.28f + 0.34f * colorBlend) * a)
        val cols = 3
        val pad = btmScreen.width * 0.13f
        val gap = btmScreen.width * 0.08f
        val tileS = (btmScreen.width - pad * 2f - gap * (cols - 1)) / cols
        val rowY = btmScreen.center.y - tileS * 0.5f
        for (i in 0 until cols) {
            val tx = btmScreen.left + pad + i * (tileS + gap)
            drawRoundRect(
                color = if (i == 1) tileGlow else palette.androidGreen.copy(alpha = 0.16f * a),
                topLeft = Offset(tx, rowY),
                size = Size(tileS, tileS),
                cornerRadius = CornerRadius(tileS * 0.28f, tileS * 0.28f)
            )
        }
    } else if (colorBlend > 0.12f) {
        drawThorBottomCompanionWireframe(
            screen = btmScreen,
            accent = palette.screenAccent,
            alpha = colorBlend * a,
            showDockPreview = showDockPreview,
            autoHideDockPreview = autoHideDockPreview
        )
    }
    drawScreenGlassSheen(btmScreen, alpha = (0.05f + 0.05f * colorBlend) * a)

    // Control Wings on the continuous glass lower deck
    val leftWingCenterX = lowerGlass.left + (btmScreen.left - lowerGlass.left) * 0.48f
    val rightWingCenterX = btmScreen.right + (lowerGlass.right - btmScreen.right) * 0.52f
    val stickR = w * 0.052f

    // Upper-left Select & upper-right Start horizontal pill buttons (real AYN Thor top-inward placement)
    val pillW = w * 0.034f
    val pillH = w * 0.013f
    val upperPillY = lowerGlass.top + lowerGlass.height * 0.12f
    drawRoundRect(
        color = palette.miniBtnFill.copy(alpha = a),
        topLeft = Offset(btmScreen.left - pillW * 1.35f, upperPillY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )
    drawRoundRect(
        color = palette.miniBtnFill.copy(alpha = a),
        topLeft = Offset(btmScreen.right + pillW * 0.35f, upperPillY),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
    )

    // Left Wing: RGB LED Hall-effect stick (top) + sculpted Cross D-pad (bottom)
    drawHallThumbstick(
        center = Offset(leftWingCenterX, lowerGlass.top + lowerGlass.height * 0.34f),
        radius = stickR,
        palette = palette,
        colorBlend = colorBlend,
        alpha = a
    )
    drawRetroDpad(
        center = Offset(leftWingCenterX, lowerGlass.top + lowerGlass.height * 0.69f),
        armHalfLen = w * 0.054f,
        armThickness = w * 0.033f,
        palette = palette,
        alpha = a
    )

    // Right Wing: SNES Rainbow ABXY diamond (top) + RGB LED Hall-effect stick (bottom)
    drawRainbowAbxyDiamond(
        center = Offset(rightWingCenterX, lowerGlass.top + lowerGlass.height * 0.34f),
        spread = w * 0.043f,
        buttonRadius = w * 0.0195f,
        palette = palette,
        alpha = a
    )
    drawHallThumbstick(
        center = Offset(rightWingCenterX, lowerGlass.top + lowerGlass.height * 0.69f),
        radius = stickR,
        palette = palette,
        colorBlend = colorBlend,
        alpha = a
    )

    // Lower-inward round Home/AYN (left) & Back (right) utility buttons flanking bottom screen lower corners
    val utilBtnR = (w * 0.012f).coerceAtLeast(1.1f)
    val utilBtnY = lowerGlass.top + lowerGlass.height * 0.87f
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = utilBtnR,
        center = Offset(btmScreen.left - utilBtnR * 2.2f, utilBtnY)
    )
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = utilBtnR,
        center = Offset(btmScreen.right + utilBtnR * 2.2f, utilBtnY)
    )
}

/**
 * 100% real-world-accurate 2D flat-vector **AYN Odin 3** (`224.8 × 87.5 × 16.6 mm` widescreen handheld).
 * - Exact `224.8 : 87.5` (`~2.57:1`) pill-rounded candybar front profile (no drooping grip horns).
 * - Low-profile sculpted L1 / R1 shoulder buttons hugging the top outer curves.
 * - Edge-to-edge 2.5D all-glass front faceplate spanning the entire device front.
 * - Centered true `16:9` `6.0"` AMOLED display (`1920×1080`).
 * - Asymmetrical RGB LED Hall-effect sticks, cross D-pad, SNES Rainbow ABXY, dedicated round
 *   Select/Start/Home/Back/AYN buttons, and symmetrical front-firing oval stereo speaker cutouts.
 */
internal fun DrawScope.drawAynOdin32D(
    cx: Float,
    cy: Float,
    u: Float,
    palette: AynDevicePalette,
    colorBlend: Float,
    showAndroidMascot: Boolean = false,
    hoverAnimProgress: Float = 0f
) {
    val a = palette.alphaScale
    // Real AYN Odin 3 front aspect ratio: 224.8 mm / 87.5 mm = 2.569
    val odinAspect = 224.8f / 87.5f
    val maxW = (size.width * 0.93f).coerceAtMost(u * 1.66f)
    val maxH = size.height * 0.72f
    val bodyW: Float
    val bodyH: Float
    if (maxW / odinAspect <= maxH) {
        bodyW = maxW
        bodyH = maxW / odinAspect
    } else {
        bodyH = maxH
        bodyW = maxH * odinAspect
    }

    val leftX = cx - bodyW * 0.5f
    val topY = cy - bodyH * 0.5f
    val strokeW = (bodyW * 0.0085f).coerceAtLeast(1.05f)
    val pillRadius = bodyH * 0.46f
    val rimInset = bodyW * 0.014f

    // Soft grounding halo behind active/hovered device
    if (colorBlend > 0.08f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (showAndroidMascot) palette.androidGlow else palette.screenAccent)
                        .copy(alpha = (0.16f + 0.14f * hoverAnimProgress) * colorBlend),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = bodyW * 0.54f
            ),
            radius = bodyW * 0.54f,
            center = Offset(cx, cy)
        )
    }

    // Low-profile sculpted L1 / R1 shoulder buttons hugging top outer curves
    val bumperW = bodyW * 0.155f
    val bumperH = bodyH * 0.095f
    val bumperProtrusion = bodyH * 0.036f
    val bumperInsetX = bodyW * 0.095f
    val bumperCorner = CornerRadius(bumperH * 0.60f, bumperH * 0.60f)
    for (bx in listOf(leftX + bumperInsetX, leftX + bodyW - bumperInsetX - bumperW)) {
        drawRoundRect(
            color = palette.shoulderFill.copy(alpha = a),
            topLeft = Offset(bx, topY - bumperProtrusion),
            size = Size(bumperW, bumperH),
            cornerRadius = bumperCorner
        )
        drawRoundRect(
            color = palette.shellBorder.copy(alpha = a),
            topLeft = Offset(bx, topY - bumperProtrusion),
            size = Size(bumperW, bumperH),
            cornerRadius = bumperCorner,
            style = Stroke(width = strokeW * 0.85f)
        )
    }

    // True pill-rounded Odin 3 outer chassis silhouette (224.8 × 87.5 mm stadium candybar)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.shellTop.copy(alpha = a), palette.shellBottom.copy(alpha = a)),
            startY = topY,
            endY = topY + bodyH
        ),
        topLeft = Offset(leftX, topY),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(pillRadius, pillRadius)
    )
    drawLine(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * a),
        start = Offset(leftX + pillRadius * 0.85f, topY + strokeW * 1.1f),
        end = Offset(leftX + bodyW - pillRadius * 0.85f, topY + strokeW * 1.1f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = palette.shellBorder.copy(alpha = a),
        topLeft = Offset(leftX, topY),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(pillRadius, pillRadius),
        style = Stroke(width = strokeW)
    )

    // Edge-to-edge 2.5D all-glass front faceplate covering the entire Odin 3 front
    val frontGlass = Rect(
        left = leftX + rimInset,
        top = topY + rimInset,
        right = leftX + bodyW - rimInset,
        bottom = topY + bodyH - rimInset
    )
    val glassRadius = (pillRadius - rimInset).coerceAtLeast(bodyH * 0.36f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                palette.glassDeckTop.copy(alpha = a),
                palette.glassDeckBottom.copy(alpha = a)
            ),
            startY = frontGlass.top,
            endY = frontGlass.bottom
        ),
        topLeft = frontGlass.topLeft,
        size = frontGlass.size,
        cornerRadius = CornerRadius(glassRadius, glassRadius)
    )
    drawRoundRect(
        color = palette.glassDeckBorder.copy(alpha = 0.82f * a),
        topLeft = frontGlass.topLeft,
        size = frontGlass.size,
        cornerRadius = CornerRadius(glassRadius, glassRadius),
        style = Stroke(width = strokeW * 0.75f)
    )

    // Centered true 16:9 6.0" AMOLED display
    val scrH = bodyH * 0.80f
    val scrW = scrH * (16f / 9f)
    val screen = Rect(
        left = cx - scrW * 0.5f,
        top = cy - scrH * 0.5f,
        right = cx + scrW * 0.5f,
        bottom = cy + scrH * 0.5f
    )
    drawRoundRect(
        color = palette.bezelFill.copy(alpha = a),
        topLeft = Offset(screen.left - strokeW * 1.6f, screen.top - strokeW * 1.6f),
        size = Size(screen.width + strokeW * 3.2f, screen.height + strokeW * 3.2f),
        cornerRadius = CornerRadius(bodyH * 0.068f, bodyH * 0.068f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.screenTop.copy(alpha = a), palette.screenBottom.copy(alpha = a)),
            startY = screen.top,
            endY = screen.bottom
        ),
        topLeft = screen.topLeft,
        size = screen.size,
        cornerRadius = CornerRadius(bodyH * 0.055f, bodyH * 0.055f)
    )
    drawRoundRect(
        color = palette.bezelBorder.copy(alpha = 0.65f * a),
        topLeft = screen.topLeft,
        size = screen.size,
        cornerRadius = CornerRadius(bodyH * 0.055f, bodyH * 0.055f),
        style = Stroke(width = strokeW * 0.65f)
    )

    if (showAndroidMascot) {
        drawGlowingAndroidMascotInScreen(
            screen = screen,
            palette = palette,
            colorBlend = colorBlend,
            hoverAnimProgress = hoverAnimProgress,
            alpha = a
        )
    } else if (colorBlend > 0.12f) {
        drawOdinSingleScreenWireframe(
            screen = screen,
            accent = palette.screenAccent,
            alpha = colorBlend * a
        )
    }
    drawScreenGlassSheen(screen, alpha = (0.06f + 0.06f * colorBlend) * a)

    // Left & Right control zones on the full-glass faceplate
    val leftZoneW = screen.left - frontGlass.left
    val rightZoneW = frontGlass.right - screen.right
    val leftCenterX = frontGlass.left + leftZoneW * 0.54f
    val rightCenterX = screen.right + rightZoneW * 0.46f
    val stickR = bodyH * 0.118f
    val miniBtnR = (bodyH * 0.024f).coerceAtLeast(1.25f)

    // Upper-inward round Select (left) & Start (right) buttons
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = miniBtnR,
        center = Offset(screen.left - leftZoneW * 0.18f, topY + bodyH * 0.18f)
    )
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = miniBtnR,
        center = Offset(screen.right + rightZoneW * 0.18f, topY + bodyH * 0.18f)
    )

    // Left controls: RGB LED Hall-effect stick (upper) + sculpted Cross D-pad (lower, slightly inward)
    drawHallThumbstick(
        center = Offset(leftCenterX - bodyW * 0.008f, topY + bodyH * 0.35f),
        radius = stickR,
        palette = palette,
        colorBlend = colorBlend,
        alpha = a
    )
    drawRetroDpad(
        center = Offset(leftCenterX + bodyW * 0.010f, topY + bodyH * 0.67f),
        armHalfLen = bodyH * 0.118f,
        armThickness = bodyH * 0.072f,
        palette = palette,
        alpha = a
    )

    // Right controls: SNES Rainbow ABXY diamond (upper) + RGB LED Hall-effect stick (lower, slightly inward)
    drawRainbowAbxyDiamond(
        center = Offset(rightCenterX + bodyW * 0.008f, topY + bodyH * 0.35f),
        spread = bodyH * 0.096f,
        buttonRadius = bodyH * 0.043f,
        palette = palette,
        alpha = a
    )
    drawHallThumbstick(
        center = Offset(rightCenterX - bodyW * 0.010f, topY + bodyH * 0.67f),
        radius = stickR,
        palette = palette,
        colorBlend = colorBlend,
        alpha = a
    )

    // Lower-inward dedicated round Home + AYN buttons (left) & Back button (right)
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = miniBtnR,
        center = Offset(screen.left - leftZoneW * 0.18f, topY + bodyH * 0.78f)
    )
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a * 0.88f),
        radius = miniBtnR * 0.88f,
        center = Offset(screen.left - leftZoneW * 0.18f, topY + bodyH * 0.87f)
    )
    drawCircle(
        color = palette.miniBtnFill.copy(alpha = a),
        radius = miniBtnR,
        center = Offset(screen.right + rightZoneW * 0.18f, topY + bodyH * 0.82f)
    )

    // Symmetrical front-firing oval stereo speaker cutouts on lower-left and lower-right glass face
    val spkW = bodyW * 0.032f
    val spkH = bodyH * 0.022f
    val spkY = topY + bodyH * 0.87f
    val spkInsetX = bodyW * 0.096f
    for (sx in listOf(leftX + spkInsetX, leftX + bodyW - spkInsetX - spkW)) {
        drawRoundRect(
            color = palette.speakerCutout.copy(alpha = 0.92f * a),
            topLeft = Offset(sx, spkY),
            size = Size(spkW, spkH),
            cornerRadius = CornerRadius(spkH * 0.5f, spkH * 0.5f)
        )
        drawRoundRect(
            color = palette.glassDeckBorder.copy(alpha = 0.65f * a),
            topLeft = Offset(sx, spkY),
            size = Size(spkW, spkH),
            cornerRadius = CornerRadius(spkH * 0.5f, spkH * 0.5f),
            style = Stroke(width = (strokeW * 0.55f).coerceAtLeast(0.6f))
        )
    }
}

private fun DrawScope.drawHallThumbstick(
    center: Offset,
    radius: Float,
    palette: AynDevicePalette,
    colorBlend: Float,
    alpha: Float
) {
    // Soft outer LED halo when colored/focused
    if (colorBlend > 0.10f) {
        drawCircle(
            color = palette.stickLedRing.copy(alpha = 0.24f * colorBlend * alpha),
            radius = radius * 1.36f,
            center = center
        )
    }
    // Recessed stick well + glowing RGB LED accent ring
    drawCircle(
        color = palette.stickRim.copy(alpha = alpha),
        radius = radius * 1.16f,
        center = center
    )
    drawCircle(
        color = palette.stickLedRing.copy(alpha = (0.45f + 0.55f * colorBlend) * alpha),
        radius = radius * 1.07f,
        center = center,
        style = Stroke(width = (radius * 0.16f).coerceAtLeast(0.9f))
    )
    // Concave Hall-effect thumbstick dome & inner grip ring
    drawCircle(
        color = palette.stickOuter.copy(alpha = alpha),
        radius = radius * 0.94f,
        center = center
    )
    drawCircle(
        color = palette.stickCap.copy(alpha = alpha),
        radius = radius * 0.66f,
        center = center
    )
    drawCircle(
        color = palette.shellHighlight.copy(alpha = palette.shellHighlight.alpha * 0.45f * alpha),
        radius = radius * 0.66f,
        center = center,
        style = Stroke(width = (radius * 0.13f).coerceAtLeast(0.75f))
    )
}

private fun DrawScope.drawRetroDpad(
    center: Offset,
    armHalfLen: Float,
    armThickness: Float,
    palette: AynDevicePalette,
    alpha: Float
) {
    val cr = CornerRadius(armThickness * 0.26f, armThickness * 0.26f)
    val rimPad = (armThickness * 0.10f).coerceAtLeast(0.7f)
    // Subtle dark recessed cross well
    drawRoundRect(
        color = palette.dpadRim.copy(alpha = 0.85f * alpha),
        topLeft = Offset(center.x - armHalfLen - rimPad, center.y - armThickness * 0.5f - rimPad),
        size = Size((armHalfLen + rimPad) * 2f, armThickness + rimPad * 2f),
        cornerRadius = cr
    )
    drawRoundRect(
        color = palette.dpadRim.copy(alpha = 0.85f * alpha),
        topLeft = Offset(center.x - armThickness * 0.5f - rimPad, center.y - armHalfLen - rimPad),
        size = Size(armThickness + rimPad * 2f, (armHalfLen + rimPad) * 2f),
        cornerRadius = cr
    )
    // Horizontal bar
    drawRoundRect(
        color = palette.dpadFill.copy(alpha = alpha),
        topLeft = Offset(center.x - armHalfLen, center.y - armThickness * 0.5f),
        size = Size(armHalfLen * 2f, armThickness),
        cornerRadius = cr
    )
    // Vertical bar
    drawRoundRect(
        color = palette.dpadFill.copy(alpha = alpha),
        topLeft = Offset(center.x - armThickness * 0.5f, center.y - armHalfLen),
        size = Size(armThickness, armHalfLen * 2f),
        cornerRadius = cr
    )
    // Center concave pivot dish
    drawCircle(
        color = palette.dpadRim.copy(alpha = 0.72f * alpha),
        radius = armThickness * 0.26f,
        center = center
    )
}

private fun DrawScope.drawRainbowAbxyDiamond(
    center: Offset,
    spread: Float,
    buttonRadius: Float,
    palette: AynDevicePalette,
    alpha: Float
) {
    val buttons = listOf(
        Offset(center.x, center.y - spread) to palette.btnXBlue,      // X (top) - Blue
        Offset(center.x + spread, center.y) to palette.btnARed,       // A (right) - Red
        Offset(center.x, center.y + spread) to palette.btnBYellow,    // B (bottom) - Yellow
        Offset(center.x - spread, center.y) to palette.btnYGreen      // Y (left) - Green
    )
    val rimW = (buttonRadius * 0.22f).coerceAtLeast(0.75f)
    buttons.forEach { (pos, color) ->
        drawCircle(
            color = palette.dpadRim.copy(alpha = 0.78f * alpha),
            radius = buttonRadius + rimW,
            center = pos
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = buttonRadius,
            center = pos
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.40f * alpha),
            radius = buttonRadius * 0.28f,
            center = Offset(pos.x - buttonRadius * 0.24f, pos.y - buttonRadius * 0.24f)
        )
    }
}

/**
 * Draws the iconic glowing green Android mascot head centered on the primary screen
 * (AYN Thor top 6" AMOLED in Dual-Screen mode, or AYN Odin 3 6" AMOLED in Single-Screen mode).
 */
private fun DrawScope.drawGlowingAndroidMascotInScreen(
    screen: Rect,
    palette: AynDevicePalette,
    colorBlend: Float,
    hoverAnimProgress: Float,
    alpha: Float
) {
    val cx = screen.center.x
    val cy = screen.center.y + screen.height * 0.06f
    val scaleBoost = 1f + 0.14f * sin(hoverAnimProgress * Math.PI).toFloat() + 0.05f * hoverAnimProgress
    val headR = minOf(screen.width * 0.22f, screen.height * 0.38f) * scaleBoost

    val glowRadius = headR * (2.2f + 0.45f * hoverAnimProgress)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.androidGlow.copy(alpha = (0.36f + 0.30f * hoverAnimProgress) * (0.55f + 0.45f * colorBlend) * alpha),
                palette.androidGlow.copy(alpha = 0.10f * colorBlend * alpha),
                Color.Transparent
            ),
            center = Offset(cx, screen.center.y),
            radius = glowRadius
        ),
        radius = glowRadius,
        center = Offset(cx, screen.center.y)
    )

    val mascotColor = lerp(
        palette.androidGreen,
        Color(0xFF5CF29F),
        (hoverAnimProgress * 0.35f).coerceIn(0f, 1f)
    ).copy(alpha = alpha)

    val antennaStroke = (headR * 0.15f).coerceAtLeast(1.6f)
    val antStartR = headR * 0.86f
    val antEndR = headR * 1.38f
    for (sign in listOf(-1f, 1f)) {
        val rad = Math.toRadians((sign * 30.0) - 90.0)
        val sx = cx + cos(rad).toFloat() * antStartR
        val sy = cy + sin(rad).toFloat() * antStartR
        val ex = cx + cos(rad).toFloat() * antEndR
        val ey = cy + sin(rad).toFloat() * antEndR
        drawLine(
            color = mascotColor,
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = antennaStroke,
            cap = StrokeCap.Round
        )
    }

    val domeRect = Rect(
        left = cx - headR,
        top = cy - headR,
        right = cx + headR,
        bottom = cy + headR
    )
    drawArc(
        color = mascotColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = domeRect.topLeft,
        size = domeRect.size
    )

    val eyeR = (headR * 0.13f).coerceAtLeast(1.3f)
    val eyeOffsetX = headR * 0.40f
    val eyeOffsetY = -headR * 0.38f
    val eyeColor = Color(0xFF0A141E).copy(alpha = alpha)
    drawCircle(eyeColor, eyeR, Offset(cx - eyeOffsetX, cy + eyeOffsetY))
    drawCircle(eyeColor, eyeR, Offset(cx + eyeOffsetX, cy + eyeOffsetY))
}

private fun DrawScope.drawThorTopShowcaseWireframe(
    screen: Rect,
    accent: Color,
    alpha: Float
) {
    val cols = 4
    val pad = screen.width * 0.07f
    val gap = screen.width * 0.045f
    val cardW = (screen.width - pad * 2f - gap * (cols - 1)) / cols
    val cardH = screen.height * 0.56f
    val cardY = screen.top + (screen.height - cardH) * 0.54f
    val cr = CornerRadius(screen.height * 0.07f, screen.height * 0.07f)
    for (i in 0 until cols) {
        val x = screen.left + pad + i * (cardW + gap)
        val focusedCard = i == 1
        drawRoundRect(
            color = if (focusedCard) accent.copy(alpha = 0.42f * alpha) else Color.White.copy(alpha = 0.12f * alpha),
            topLeft = Offset(x, cardY),
            size = Size(cardW, cardH),
            cornerRadius = cr
        )
        if (focusedCard) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.90f * alpha),
                topLeft = Offset(x, cardY),
                size = Size(cardW, cardH),
                cornerRadius = cr,
                style = Stroke(width = (screen.height * 0.025f).coerceAtLeast(1f))
            )
        }
    }
}

private fun DrawScope.drawThorBottomCompanionWireframe(
    screen: Rect,
    accent: Color,
    alpha: Float,
    showDockPreview: Boolean,
    autoHideDockPreview: Boolean
) {
    val pad = screen.width * 0.12f
    val strokeW = (screen.height * 0.032f).coerceAtLeast(1f)
    drawLine(
        color = Color.White.copy(alpha = 0.72f * alpha),
        start = Offset(screen.left + pad, screen.top + screen.height * 0.28f),
        end = Offset(screen.left + pad + screen.width * 0.50f, screen.top + screen.height * 0.28f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent.copy(alpha = 0.60f * alpha),
        start = Offset(screen.left + pad, screen.top + screen.height * 0.46f),
        end = Offset(screen.left + pad + screen.width * 0.68f, screen.top + screen.height * 0.46f),
        strokeWidth = strokeW * 0.85f,
        cap = StrokeCap.Round
    )
    if (showDockPreview) {
        val dockAlpha = if (autoHideDockPreview) 0.28f else 0.72f
        val dockW = screen.width * 0.74f
        val dockH = screen.height * 0.17f
        drawRoundRect(
            color = accent.copy(alpha = dockAlpha * 0.45f * alpha),
            topLeft = Offset(screen.center.x - dockW * 0.5f, screen.top + screen.height * 0.72f),
            size = Size(dockW, dockH),
            cornerRadius = CornerRadius(dockH * 0.5f, dockH * 0.5f)
        )
    }
}

private fun DrawScope.drawOdinSingleScreenWireframe(
    screen: Rect,
    accent: Color,
    alpha: Float
) {
    val pad = screen.width * 0.065f
    val paneH = screen.height - pad * 2f
    val leftPaneW = screen.width * 0.30f
    val cr = CornerRadius(screen.height * 0.06f, screen.height * 0.06f)
    drawRoundRect(
        color = accent.copy(alpha = 0.34f * alpha),
        topLeft = Offset(screen.left + pad, screen.top + pad),
        size = Size(leftPaneW, paneH),
        cornerRadius = cr
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.84f * alpha),
        topLeft = Offset(screen.left + pad, screen.top + pad),
        size = Size(leftPaneW, paneH),
        cornerRadius = cr,
        style = Stroke(width = (screen.height * 0.025f).coerceAtLeast(1f))
    )

    val gridStartX = screen.left + pad + leftPaneW + pad * 0.75f
    val gridAvailW = (screen.right - pad) - gridStartX
    val cols = 3
    val gap = gridAvailW * 0.07f
    val cardW = (gridAvailW - gap * (cols - 1)) / cols
    for (c in 0 until cols) {
        val x = gridStartX + c * (cardW + gap)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f * alpha),
            topLeft = Offset(x, screen.top + pad),
            size = Size(cardW, paneH * 0.45f),
            cornerRadius = cr
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f * alpha),
            topLeft = Offset(x, screen.top + pad + paneH * 0.55f),
            size = Size(cardW, paneH * 0.45f),
            cornerRadius = cr
        )
    }
}

private fun DrawScope.drawScreenGlassSheen(screen: Rect, alpha: Float) {
    val sheenPath = Path().apply {
        moveTo(screen.left, screen.top)
        lineTo(screen.left + screen.width * 0.46f, screen.top)
        lineTo(screen.left + screen.width * 0.16f, screen.bottom)
        lineTo(screen.left, screen.bottom)
        close()
    }
    drawPath(
        path = sheenPath,
        color = Color.White.copy(alpha = alpha)
    )
}
