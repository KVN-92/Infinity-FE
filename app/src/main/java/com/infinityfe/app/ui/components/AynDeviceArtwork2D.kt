package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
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

/**
 * Reusable hero hardware illustration for Dual-Screen (AYN Thor) vs. Single-Screen (AYN Odin 3)
 * selection cards in Setup Wizard Step 2 and Settings -> Display Mode.
 *
 * - When [isActiveOrFocused] is true: AMOLED screen(s) illuminate with a subtle glowing dual-screen
 *   vs. single-screen split layout preview and signature cyan Hall-stick RGB LED rings light up.
 * - When [isActiveOrFocused] is false: chassis is slightly dimmed and screen(s) + LED rings power off.
 */
@Composable
fun AynHandheldModeIllustration(
    isDualThor: Boolean,
    isActiveOrFocused: Boolean,
    accentColor: Color = Color(0xFF22D3EE),
    showDockPreview: Boolean = true,
    autoHideDockPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 1f) return@Canvas
        val ox = (size.width - unit) / 2f
        val oy = (size.height - unit) / 2f

        val key = if (isDualThor) "android" else "android_odin3"
        val spec = resolveFactoryHardwareColors(key, accentColor)
        val dimFactor = if (isActiveOrFocused) 0f else 0.30f
        fun tone(c: Color): Color = if (dimFactor <= 0f) c else lerp(c, Color(0xFF07090E), dimFactor)

        val palette = Hardware3DPalette(
            shellTop = tone(spec.shellTop),
            shellFront = tone(spec.shellFront),
            shellSide = tone(spec.shellSide),
            trimLight = tone(spec.trimLight),
            trimDark = spec.trimDark,
            recess = Color(0xFF06080D),
            outline = if (isActiveOrFocused) {
                lerp(spec.shellTop, accentColor, 0.38f).copy(alpha = 0.84f)
            } else {
                Color(0xFF475063).copy(alpha = 0.48f)
            },
            specular = Color.White.copy(alpha = if (isActiveOrFocused) 0.42f else 0.16f),
            primaryAccent = accentColor,
            secondaryAccent = tone(spec.secondaryAccent),
            ledColor = spec.ledColor,
            screenTop = spec.screenTop,
            screenBottom = spec.screenBottom,
            screenGlow = accentColor.copy(alpha = if (isActiveOrFocused) 0.42f else 0f),
            strokePx = (unit * 0.012f).coerceAtLeast(1.1f),
            isFocused = isActiveOrFocused
        )

        if (isDualThor) {
            drawAynThorStraightOn(
                ox = ox,
                oy = oy,
                u = unit,
                p = palette,
                screensLit = isActiveOrFocused,
                showScreenLayoutPreview = isActiveOrFocused,
                fillProgress = 1f,
                showDockPreview = showDockPreview,
                autoHideDockPreview = autoHideDockPreview
            )
        } else {
            drawAynOdin3StraightOn(
                ox = ox,
                oy = oy,
                u = unit,
                p = palette,
                screensLit = isActiveOrFocused,
                showScreenLayoutPreview = isActiveOrFocused,
                fillProgress = 1f
            )
        }
    }
}

/**
 * Straight-on front view of the open matte-black clamshell **AYN Thor** (6.0" Top + 3.92" Bottom):
 * - Symmetric slim-bezel 6.0" 16:9 upper AMOLED clamshell lid
 * - Sculpted cylindrical center hinge barrel with status LED + L1/R1 shoulder bumpers
 * - Contoured matte-black lower control deck housing the centered 3.92" near-square companion AMOLED,
 *   signature cyan RGB LED-ringed Hall-effect thumbsticks, tactile left D-pad, right ABXY diamond,
 *   system micro-buttons, and front-edge stereo speaker slits.
 * - Supports [fillProgress] (`0f` = hollow silver-grey monochrome outline, `1f` = rich shaded fill).
 */
internal fun DrawScope.drawAynThorStraightOn(
    ox: Float,
    oy: Float,
    u: Float,
    p: Hardware3DPalette,
    screensLit: Boolean = true,
    showScreenLayoutPreview: Boolean = false,
    fillProgress: Float = 1f,
    showAndroidLogo: Boolean = false,
    showDockPreview: Boolean = true,
    autoHideDockPreview: Boolean = false
) {
    val fp = fillProgress.coerceIn(0f, 1f)
    val monoStroke = Color(0xFF8E97A8).copy(alpha = 0.74f)
    val monoSubStroke = Color(0xFF646D7E).copy(alpha = 0.62f)
    val contourColor = lerp(monoStroke, p.outline, fp)
    val subContourColor = lerp(monoSubStroke, p.trimLight.copy(alpha = 0.75f), fp)
    val strokeW = p.strokePx * (1.08f - 0.12f * fp)
    val cyanRing = Color(0xFF22D3EE)

    if (fp > 0.02f) {
        drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.93f, u * 0.40f, u * 0.052f, alpha = 0.54f * fp)
    }

    val cx = ox + u * 0.50f

    // 1. Upper 6.0" 16:9 Clamshell Lid (Straight-On Symmetric Front View)
    val lidW = u * 0.78f
    val lidH = u * 0.40f
    val lidX = cx - lidW / 2f
    val lidY = oy + u * 0.055f
    val lidCr = CornerRadius(u * 0.046f, u * 0.046f)

    if (fp > 0.01f) {
        drawRoundRect(
            color = p.shellSide.copy(alpha = fp),
            topLeft = Offset(lidX, lidY + u * 0.010f),
            size = Size(lidW, lidH),
            cornerRadius = lidCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerp(p.shellTop, Color.White, 0.10f).copy(alpha = fp),
                    p.shellTop.copy(alpha = fp),
                    p.shellFront.copy(alpha = fp)
                ),
                startY = lidY,
                endY = lidY + lidH
            ),
            topLeft = Offset(lidX, lidY),
            size = Size(lidW, lidH),
            cornerRadius = lidCr
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(lidX, lidY),
            size = Size(lidW, lidH),
            cornerRadius = lidCr
        )
    }
    drawRoundRect(
        color = contourColor,
        topLeft = Offset(lidX, lidY),
        size = Size(lidW, lidH),
        cornerRadius = lidCr,
        style = Stroke(width = strokeW)
    )

    // Top 6.0" 16:9 AMOLED Panel
    val topScrW = lidW * 0.88f
    val topScrH = lidH * 0.80f
    val topScrX = cx - topScrW / 2f
    val topScrY = lidY + (lidH - topScrH) / 2f
    drawHandheldAmoledPanel(
        x = topScrX,
        y = topScrY,
        w = topScrW,
        h = topScrH,
        radius = u * 0.022f,
        p = p,
        isLit = screensLit,
        fillProgress = fp,
        subContour = subContourColor
    )

    if (screensLit && showAndroidLogo && fp > 0.05f) {
        drawClassicGreenAndroidHead(
            cx = topScrX + topScrW * 0.50f,
            cy = topScrY + topScrH * 0.58f,
            headRadius = topScrH * 0.34f,
            alpha = fp,
            isFocused = p.isFocused
        )
    } else if (screensLit && showScreenLayoutPreview && fp > 0.05f) {
        val uiAlpha = 0.85f * fp
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.28f * uiAlpha),
            topLeft = Offset(topScrX + topScrW * 0.30f, topScrY + topScrH * 0.09f),
            size = Size(topScrW * 0.40f, topScrH * 0.09f),
            cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
        )
        val sideW = topScrW * 0.18f
        val sideH = topScrH * 0.44f
        val sideY = topScrY + topScrH * 0.32f
        drawRoundRect(
            color = Color(0xFFA855F7).copy(alpha = 0.30f * uiAlpha),
            topLeft = Offset(topScrX + topScrW * 0.14f, sideY),
            size = Size(sideW, sideH),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        drawRoundRect(
            color = Color(0xFFA855F7).copy(alpha = 0.30f * uiAlpha),
            topLeft = Offset(topScrX + topScrW * 0.68f, sideY),
            size = Size(sideW, sideH),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        val heroW = topScrW * 0.26f
        val heroH = topScrH * 0.54f
        val heroX = cx - heroW / 2f
        val heroY = topScrY + topScrH * 0.26f
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(cyanRing.copy(alpha = 0.52f * uiAlpha), Color(0xFF3B82F6).copy(alpha = 0.32f * uiAlpha)),
                startY = heroY,
                endY = heroY + heroH
            ),
            topLeft = Offset(heroX, heroY),
            size = Size(heroW, heroH),
            cornerRadius = CornerRadius(u * 0.016f, u * 0.016f)
        )
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.85f * uiAlpha),
            topLeft = Offset(heroX, heroY),
            size = Size(heroW, heroH),
            cornerRadius = CornerRadius(u * 0.016f, u * 0.016f),
            style = Stroke(width = p.strokePx * 0.85f)
        )
    }

    // 2. Symmetric L1/R1 Shoulder Bumpers + Center Cylindrical Hinge Barrel
    val hingeY = lidY + lidH - u * 0.004f
    val hingeH = u * 0.046f
    val shoulderW = u * 0.14f
    val shoulderH = u * 0.032f
    val shoulderCr = CornerRadius(u * 0.014f, u * 0.014f)

    listOf(lidX + u * 0.015f, lidX + lidW - shoulderW - u * 0.015f).forEach { sx ->
        if (fp > 0.01f) {
            drawRoundRect(
                color = Color(0xFF323948).copy(alpha = fp),
                topLeft = Offset(sx, hingeY + u * 0.007f),
                size = Size(shoulderW, shoulderH),
                cornerRadius = shoulderCr
            )
        }
        drawRoundRect(
            color = subContourColor,
            topLeft = Offset(sx, hingeY + u * 0.007f),
            size = Size(shoulderW, shoulderH),
            cornerRadius = shoulderCr,
            style = Stroke(width = strokeW * 0.8f)
        )
    }

    val barrelW = lidW * 0.72f
    val barrelX = cx - barrelW / 2f
    val barrelCr = CornerRadius(hingeH * 0.5f, hingeH * 0.5f)
    if (fp > 0.01f) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFF394152).copy(alpha = fp),
                    Color(0xFF1A1E28).copy(alpha = fp),
                    Color(0xFF0E1117).copy(alpha = fp)
                ),
                startY = hingeY,
                endY = hingeY + hingeH
            ),
            topLeft = Offset(barrelX, hingeY),
            size = Size(barrelW, hingeH),
            cornerRadius = barrelCr
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(barrelX, hingeY),
            size = Size(barrelW, hingeH),
            cornerRadius = barrelCr
        )
    }
    drawRoundRect(
        color = contourColor,
        topLeft = Offset(barrelX, hingeY),
        size = Size(barrelW, hingeH),
        cornerRadius = barrelCr,
        style = Stroke(width = strokeW * 0.9f)
    )
    if (screensLit && fp > 0.1f) {
        drawGlowingLed(cx, hingeY + hingeH * 0.50f, u * 0.0085f, p.ledColor.copy(alpha = fp), p.isFocused)
    } else {
        drawCircle(
            color = subContourColor,
            radius = u * 0.007f,
            center = Offset(cx, hingeY + hingeH * 0.50f),
            style = Stroke(width = strokeW * 0.7f)
        )
    }

    // 3. Lower Matte-Black Control Deck (Straight-On Front View)
    val deckW = u * 0.80f
    val deckH = u * 0.405f
    val deckX = cx - deckW / 2f
    val deckY = hingeY + hingeH - u * 0.003f
    val deckCr = CornerRadius(u * 0.068f, u * 0.068f)

    if (fp > 0.01f) {
        drawRoundRect(
            color = p.shellSide.copy(alpha = fp),
            topLeft = Offset(deckX, deckY + u * 0.016f),
            size = Size(deckW, deckH),
            cornerRadius = deckCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerp(p.shellTop, Color.White, 0.08f).copy(alpha = fp),
                    p.shellFront.copy(alpha = fp),
                    lerp(p.shellFront, p.shellSide, 0.55f).copy(alpha = fp)
                ),
                startY = deckY,
                endY = deckY + deckH
            ),
            topLeft = Offset(deckX, deckY),
            size = Size(deckW, deckH),
            cornerRadius = deckCr
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(deckX, deckY),
            size = Size(deckW, deckH),
            cornerRadius = deckCr
        )
    }
    drawRoundRect(
        color = contourColor,
        topLeft = Offset(deckX, deckY),
        size = Size(deckW, deckH),
        cornerRadius = deckCr,
        style = Stroke(width = strokeW)
    )

    // Centered 3.92" Near-Square Companion AMOLED Touchscreen (1240x1080 ~ 1.15:1)
    val botScrH = deckH * 0.76f
    val botScrW = botScrH * 1.15f
    val botScrX = cx - botScrW / 2f
    val botScrY = deckY + (deckH - botScrH) * 0.44f
    drawHandheldAmoledPanel(
        x = botScrX,
        y = botScrY,
        w = botScrW,
        h = botScrH,
        radius = u * 0.020f,
        p = p,
        isLit = screensLit,
        fillProgress = fp,
        subContour = subContourColor
    )

    if (screensLit && showAndroidLogo && fp > 0.05f) {
        drawClassicGreenAndroidHead(
            cx = topScrX + topScrW * 0.50f,
            cy = topScrY + topScrH * 0.58f,
            headRadius = topScrH * 0.34f,
            alpha = fp,
            isFocused = p.isFocused
        )
    } else if (screensLit && showScreenLayoutPreview && fp > 0.05f) {
        val uiAlpha = 0.85f * fp
        val panelBottomScale = if (showDockPreview && !autoHideDockPreview) 0.25f else 0.34f
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.26f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.08f, botScrY + botScrH * 0.10f),
            size = Size(botScrW * 0.84f, botScrH * 0.24f),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        drawRoundRect(
            color = Color(0xFFA855F7).copy(alpha = 0.26f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.08f, botScrY + botScrH * 0.40f),
            size = Size(botScrW * 0.40f, botScrH * panelBottomScale),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        drawRoundRect(
            color = Color(0xFF38BDF8).copy(alpha = 0.26f * uiAlpha),
            topLeft = Offset(botScrX + botScrW * 0.52f, botScrY + botScrH * 0.40f),
            size = Size(botScrW * 0.40f, botScrH * panelBottomScale),
            cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
        )
        if (showDockPreview) {
            if (!autoHideDockPreview) {
                // Flush edge-to-edge always-visible bottom apps dock with 4 app icons
                val dockH = botScrH * 0.17f
                val dockY = botScrY + botScrH - dockH - botScrH * 0.04f
                drawRoundRect(
                    color = cyanRing.copy(alpha = 0.36f * uiAlpha),
                    topLeft = Offset(botScrX + botScrW * 0.05f, dockY),
                    size = Size(botScrW * 0.90f, dockH),
                    cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
                )
                drawRoundRect(
                    color = cyanRing.copy(alpha = 0.78f * uiAlpha),
                    topLeft = Offset(botScrX + botScrW * 0.05f, dockY),
                    size = Size(botScrW * 0.90f, dockH),
                    cornerRadius = CornerRadius(u * 0.012f, u * 0.012f),
                    style = Stroke(width = p.strokePx * 0.65f)
                )
                val dotColors = listOf(cyanRing, Color(0xFFA855F7), Color(0xFF34D399), Color(0xFFF59E0B))
                dotColors.forEachIndexed { idx, col ->
                    val dx = botScrX + botScrW * (0.20f + idx * 0.20f)
                    drawCircle(
                        color = col.copy(alpha = 0.92f * uiAlpha),
                        radius = dockH * 0.28f,
                        center = Offset(dx, dockY + dockH * 0.50f)
                    )
                }
            } else {
                // Slim auto-hide dock handle pill peeking from bottom edge
                val handleW = botScrW * 0.44f
                val handleH = botScrH * 0.085f
                val handleX = botScrX + (botScrW - handleW) / 2f
                val handleY = botScrY + botScrH - handleH - botScrH * 0.06f
                drawRoundRect(
                    color = cyanRing.copy(alpha = 0.70f * uiAlpha),
                    topLeft = Offset(handleX, handleY),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleH / 2f, handleH / 2f)
                )
            }
        } else {
            // Dock Off: tiny corner Apps shortcut pill only
            val pillW = botScrW * 0.22f
            val pillH = botScrH * 0.11f
            drawRoundRect(
                color = Color(0xFF94A3B8).copy(alpha = 0.45f * uiAlpha),
                topLeft = Offset(botScrX + botScrW * 0.72f, botScrY + botScrH * 0.82f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
            )
        }
    }

    // Left Controls: Upper Cyan-LED Hall Stick + Lower Cross D-Pad
    val leftColX = deckX + (botScrX - deckX) * 0.50f
    drawStraightOnHallStick(
        cx = leftColX,
        cy = deckY + deckH * 0.32f,
        outerR = u * 0.050f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnDPad(
        cx = leftColX,
        cy = deckY + deckH * 0.69f,
        armLen = u * 0.088f,
        armThick = u * 0.028f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )

    // Right Controls: Upper ABXY Diamond + Lower Cyan-LED Hall Stick
    val rightColX = botScrX + botScrW + (deckX + deckW - (botScrX + botScrW)) * 0.50f
    drawStraightOnAbxyDiamond(
        cx = rightColX,
        cy = deckY + deckH * 0.32f,
        spread = u * 0.036f,
        btnR = u * 0.0145f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnHallStick(
        cx = rightColX,
        cy = deckY + deckH * 0.69f,
        outerR = u * 0.050f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )

    // Front-lip stereo speaker slits
    val slitY = deckY + deckH * 0.92f
    val slitColor = if (fp > 0.01f) Color(0xFF394152).copy(alpha = 0.4f + 0.6f * fp) else subContourColor
    drawLine(
        color = slitColor,
        start = Offset(deckX + deckW * 0.16f, slitY),
        end = Offset(deckX + deckW * 0.25f, slitY),
        strokeWidth = strokeW * 0.95f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = slitColor,
        start = Offset(deckX + deckW * 0.75f, slitY),
        end = Offset(deckX + deckW * 0.84f, slitY),
        strokeWidth = strokeW * 0.95f,
        cap = StrokeCap.Round
    )
}

/**
 * Straight-on front view of the **AYN Odin 3** single-screen horizontal flagship handheld:
 * - Matte-black contoured ergonomic body with top L1/R1 shoulder bumpers & L2/R2 trigger tips
 * - Seamless edge-to-edge 2.5D curved all-glass front faceplate spanning controls + screen
 * - Centered 6.0" 16:9 AMOLED display flush beneath the all-glass front
 * - Signature cyan (`#22D3EE`) RGB LED rings around asymmetric Hall-effect thumbsticks matching the Thor,
 *   tactile cross D-pad, ABXY diamond, Home/Back/Start/Select micro-pills, and front speaker slits.
 * - Supports [fillProgress] (`0f` = hollow silver-grey monochrome outline, `1f` = rich shaded fill).
 */
internal fun DrawScope.drawAynOdin3StraightOn(
    ox: Float,
    oy: Float,
    u: Float,
    p: Hardware3DPalette,
    screensLit: Boolean = true,
    showScreenLayoutPreview: Boolean = false,
    fillProgress: Float = 1f,
    showAndroidLogo: Boolean = false
) {
    val fp = fillProgress.coerceIn(0f, 1f)
    val monoStroke = Color(0xFF8E97A8).copy(alpha = 0.74f)
    val monoSubStroke = Color(0xFF646D7E).copy(alpha = 0.62f)
    val contourColor = lerp(monoStroke, p.outline, fp)
    val subContourColor = lerp(monoSubStroke, p.trimLight.copy(alpha = 0.75f), fp)
    val strokeW = p.strokePx * (1.08f - 0.12f * fp)
    val cyanRing = Color(0xFF22D3EE)

    val cx = ox + u * 0.50f
    val bodyW = u * 0.92f
    val bodyH = u * 0.42f
    val bodyX = cx - bodyW / 2f
    val bodyY = oy + u * 0.29f
    val pillRadius = bodyH * 0.46f
    val bodyCr = CornerRadius(pillRadius, pillRadius)

    if (fp > 0.02f) {
        drawStudioFloorShadow(cx, bodyY + bodyH + u * 0.09f, u * 0.44f, u * 0.052f, alpha = 0.54f * fp)
    }

    // 1. Top L1/R1 Shoulder Bumpers + Subtle Inner L2/R2 Trigger Tips
    val bumperW = u * 0.165f
    val bumperH = u * 0.036f
    val bumperY = bodyY - u * 0.017f
    val bumperCr = CornerRadius(u * 0.018f, u * 0.018f)
    listOf(bodyX + u * 0.085f, bodyX + bodyW - bumperW - u * 0.085f).forEach { bx ->
        if (fp > 0.01f) {
            drawRoundRect(
                color = Color(0xFF2D3342).copy(alpha = fp),
                topLeft = Offset(bx, bumperY),
                size = Size(bumperW, bumperH),
                cornerRadius = bumperCr
            )
        }
        drawRoundRect(
            color = subContourColor,
            topLeft = Offset(bx, bumperY),
            size = Size(bumperW, bumperH),
            cornerRadius = bumperCr,
            style = Stroke(width = strokeW * 0.82f)
        )
    }

    // 2. Matte-Black Ergonomic Outer Chassis + Lower Grip Rim
    if (fp > 0.01f) {
        drawRoundRect(
            color = p.shellSide.copy(alpha = fp),
            topLeft = Offset(bodyX, bodyY + u * 0.016f),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2A303D).copy(alpha = fp),
                    Color(0xFF161A23).copy(alpha = fp),
                    Color(0xFF0C0F15).copy(alpha = fp)
                ),
                startY = bodyY,
                endY = bodyY + bodyH
            ),
            topLeft = Offset(bodyX, bodyY),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCr
        )

        // 3. Seamless Edge-to-Edge 2.5D All-Glass Front Faceplate Inset
        val glassInset = u * 0.013f
        val glassW = bodyW - glassInset * 2f
        val glassH = bodyH - glassInset * 2f
        val glassX = bodyX + glassInset
        val glassY = bodyY + glassInset
        val glassCr = CornerRadius(pillRadius - glassInset, pillRadius - glassInset)

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF181D27).copy(alpha = 0.96f * fp),
                    Color(0xFF0D1017).copy(alpha = 0.98f * fp),
                    Color(0xFF090B10).copy(alpha = 0.98f * fp)
                ),
                startY = glassY,
                endY = glassY + glassH
            ),
            topLeft = Offset(glassX, glassY),
            size = Size(glassW, glassH),
            cornerRadius = glassCr
        )

        val frontSheen = Path().apply {
            moveTo(glassX + glassW * 0.16f, glassY)
            lineTo(glassX + glassW * 0.30f, glassY)
            lineTo(glassX + glassW * 0.18f, glassY + glassH)
            lineTo(glassX + glassW * 0.06f, glassY + glassH)
            close()
        }
        drawPath(
            frontSheen,
            color = Color.White.copy(alpha = (if (screensLit) 0.065f else 0.032f) * fp)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (if (screensLit) 0.24f else 0.11f) * fp),
                    cyanRing.copy(alpha = (if (screensLit) 0.14f else 0.03f) * fp),
                    Color.Transparent
                ),
                startY = glassY,
                endY = glassY + glassH
            ),
            topLeft = Offset(glassX, glassY),
            size = Size(glassW, glassH),
            cornerRadius = glassCr,
            style = Stroke(width = p.strokePx * 0.75f)
        )
    } else {
        drawRoundRect(
            color = Color(0xFF07090F),
            topLeft = Offset(bodyX, bodyY),
            size = Size(bodyW, bodyH),
            cornerRadius = bodyCr
        )
        val glassInset = u * 0.015f
        drawRoundRect(
            color = monoSubStroke.copy(alpha = 0.38f),
            topLeft = Offset(bodyX + glassInset, bodyY + glassInset),
            size = Size(bodyW - glassInset * 2f, bodyH - glassInset * 2f),
            cornerRadius = CornerRadius(pillRadius - glassInset, pillRadius - glassInset),
            style = Stroke(width = strokeW * 0.65f)
        )
    }

    drawRoundRect(
        color = contourColor,
        topLeft = Offset(bodyX, bodyY),
        size = Size(bodyW, bodyH),
        cornerRadius = bodyCr,
        style = Stroke(width = strokeW)
    )

    // 4. Centered 6.0" 16:9 AMOLED Display Flush Under Seamless All-Glass Front
    val scrH = bodyH * 0.80f
    val scrW = scrH * 1.66f
    val scrX = cx - scrW / 2f
    val scrY = bodyY + (bodyH - scrH) / 2f
    drawHandheldAmoledPanel(
        x = scrX,
        y = scrY,
        w = scrW,
        h = scrH,
        radius = u * 0.020f,
        p = p,
        isLit = screensLit,
        fillProgress = fp,
        subContour = subContourColor
    )

    if (screensLit && showAndroidLogo && fp > 0.05f) {
        drawClassicGreenAndroidHead(
            cx = scrX + scrW * 0.50f,
            cy = scrY + scrH * 0.58f,
            headRadius = scrH * 0.34f,
            alpha = fp,
            isFocused = p.isFocused
        )
    } else if (screensLit && showScreenLayoutPreview && fp > 0.05f) {
        val uiAlpha = 0.85f * fp
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.28f * uiAlpha),
            topLeft = Offset(scrX + scrW * 0.26f, scrY + scrH * 0.08f),
            size = Size(scrW * 0.48f, scrH * 0.09f),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        val paneY = scrY + scrH * 0.23f
        val paneH = scrH * 0.66f
        val leftW = scrW * 0.38f
        val leftX = scrX + scrW * 0.07f
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(cyanRing.copy(alpha = 0.46f * uiAlpha), Color(0xFF3B82F6).copy(alpha = 0.26f * uiAlpha)),
                startY = paneY,
                endY = paneY + paneH
            ),
            topLeft = Offset(leftX, paneY),
            size = Size(leftW, paneH),
            cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
        )
        drawRoundRect(
            color = cyanRing.copy(alpha = 0.80f * uiAlpha),
            topLeft = Offset(leftX, paneY),
            size = Size(leftW, paneH),
            cornerRadius = CornerRadius(u * 0.015f, u * 0.015f),
            style = Stroke(width = p.strokePx * 0.8f)
        )
        val rightX = scrX + scrW * 0.50f
        val rightW = scrW * 0.43f
        val rowH = paneH * 0.27f
        for (row in 0..2) {
            val ry = paneY + row * (rowH + paneH * 0.09f)
            drawRoundRect(
                color = (if (row == 0) cyanRing else Color(0xFFA855F7)).copy(alpha = (if (row == 0) 0.38f else 0.22f) * uiAlpha),
                topLeft = Offset(rightX, ry),
                size = Size(rightW, rowH),
                cornerRadius = CornerRadius(u * 0.011f, u * 0.011f)
            )
        }
    }

    // 5. Left Side Controls (Upper Cyan-LED Hall Stick + Lower Cross D-Pad + Micro System Pills)
    val leftWingCenter = bodyX + (scrX - bodyX) * 0.53f
    drawStraightOnHallStick(
        cx = leftWingCenter,
        cy = bodyY + bodyH * 0.33f,
        outerR = u * 0.048f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnDPad(
        cx = leftWingCenter + u * 0.006f,
        cy = bodyY + bodyH * 0.68f,
        armLen = u * 0.082f,
        armThick = u * 0.026f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    val pillColor = if (fp > 0.01f) Color(0xFF343C4D).copy(alpha = fp) else Color.Transparent
    listOf(bodyY + bodyH * 0.22f, bodyY + bodyH * 0.80f).forEach { py ->
        drawCircle(color = pillColor, radius = u * 0.0085f, center = Offset(scrX - u * 0.022f, py))
        drawCircle(color = subContourColor, radius = u * 0.0085f, center = Offset(scrX - u * 0.022f, py), style = Stroke(width = strokeW * 0.65f))
    }

    // 6. Right Side Controls (Upper ABXY Diamond + Lower Cyan-LED Hall Stick + Start/Select Micro Pills)
    val rightWingCenter = scrX + scrW + (bodyX + bodyW - (scrX + scrW)) * 0.47f
    drawStraightOnAbxyDiamond(
        cx = rightWingCenter,
        cy = bodyY + bodyH * 0.33f,
        spread = u * 0.035f,
        btnR = u * 0.014f,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    drawStraightOnHallStick(
        cx = rightWingCenter - u * 0.006f,
        cy = bodyY + bodyH * 0.68f,
        outerR = u * 0.048f,
        ringColor = cyanRing,
        ringLit = screensLit,
        fillProgress = fp,
        strokePx = strokeW,
        subContour = subContourColor
    )
    listOf(bodyY + bodyH * 0.22f, bodyY + bodyH * 0.80f).forEach { py ->
        drawCircle(color = pillColor, radius = u * 0.0085f, center = Offset(scrX + scrW + u * 0.022f, py))
        drawCircle(color = subContourColor, radius = u * 0.0085f, center = Offset(scrX + scrW + u * 0.022f, py), style = Stroke(width = strokeW * 0.65f))
    }

    // Front stereo speaker slits along lower curved glass chin
    val slitY = bodyY + bodyH * 0.90f
    val slitColor = if (fp > 0.01f) Color(0xFF384052).copy(alpha = 0.4f + 0.6f * fp) else subContourColor
    drawLine(
        color = slitColor,
        start = Offset(leftWingCenter - u * 0.028f, slitY),
        end = Offset(leftWingCenter + u * 0.028f, slitY),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = slitColor,
        start = Offset(rightWingCenter - u * 0.028f, slitY),
        end = Offset(rightWingCenter + u * 0.028f, slitY),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round
    )
}

/**
 * Classic glowing green Android head silhouette (semicircular dome, angled antennae, and twin eyes)
 * rendered centered inside the AYN Thor top screen and AYN Odin 3 main screen for the Android folder card.
 */
private fun DrawScope.drawClassicGreenAndroidHead(
    cx: Float,
    cy: Float,
    headRadius: Float,
    alpha: Float,
    isFocused: Boolean
) {
    val androidGreenBright = Color(0xFF3DDC84)
    val androidGreenDeep = Color(0xFF16A34A)
    val glowAlpha = (if (isFocused) 0.42f else 0.28f) * alpha

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                androidGreenBright.copy(alpha = glowAlpha),
                androidGreenDeep.copy(alpha = glowAlpha * 0.38f),
                Color.Transparent
            ),
            center = Offset(cx, cy - headRadius * 0.25f),
            radius = headRadius * 1.95f
        ),
        radius = headRadius * 1.95f,
        center = Offset(cx, cy - headRadius * 0.25f)
    )

    val antennaStroke = (headRadius * 0.145f).coerceAtLeast(1.4f)
    val antStartY = cy - headRadius * 0.72f
    val antEndY = cy - headRadius * 1.24f
    val antStartDx = headRadius * 0.36f
    val antEndDx = headRadius * 0.68f
    drawLine(
        color = androidGreenBright.copy(alpha = alpha),
        start = Offset(cx - antStartDx, antStartY),
        end = Offset(cx - antEndDx, antEndY),
        strokeWidth = antennaStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = androidGreenBright.copy(alpha = alpha),
        start = Offset(cx + antStartDx, antStartY),
        end = Offset(cx + antEndDx, antEndY),
        strokeWidth = antennaStroke,
        cap = StrokeCap.Round
    )

    val domeRect = Rect(
        left = cx - headRadius,
        top = cy - headRadius,
        right = cx + headRadius,
        bottom = cy + headRadius
    )
    val headPath = Path().apply {
        moveTo(cx - headRadius, cy + headRadius * 0.10f)
        arcTo(
            rect = domeRect,
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        lineTo(cx + headRadius, cy + headRadius * 0.10f)
        close()
    }
    drawPath(
        path = headPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF6EE7B7).copy(alpha = alpha),
                androidGreenBright.copy(alpha = alpha),
                androidGreenDeep.copy(alpha = alpha)
            ),
            startY = cy - headRadius,
            endY = cy + headRadius * 0.12f
        )
    )
    drawPath(
        path = headPath,
        color = Color(0xFFA7F3D0).copy(alpha = (if (isFocused) 0.78f else 0.50f) * alpha),
        style = Stroke(width = (headRadius * 0.07f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
    )

    val eyeR = (headRadius * 0.115f).coerceAtLeast(1.1f)
    val eyeY = cy - headRadius * 0.36f
    val eyeDx = headRadius * 0.42f
    drawCircle(color = Color(0xFF061018).copy(alpha = alpha), radius = eyeR, center = Offset(cx - eyeDx, eyeY))
    drawCircle(color = Color(0xFF061018).copy(alpha = alpha), radius = eyeR, center = Offset(cx + eyeDx, eyeY))
}

private fun DrawScope.drawHandheldAmoledPanel(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    p: Hardware3DPalette,
    isLit: Boolean,
    fillProgress: Float,
    subContour: Color
) {
    val tl = Offset(x, y)
    val sz = Size(w, h)
    val cr = CornerRadius(radius, radius)

    if (fillProgress > 0.01f) {
        drawRoundRect(
            color = Color(0xFF04060A).copy(alpha = fillProgress),
            topLeft = Offset(x - p.strokePx * 0.5f, y - p.strokePx * 0.5f),
            size = Size(w + p.strokePx, h + p.strokePx),
            cornerRadius = cr
        )
        if (isLit) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.screenTop.copy(alpha = fillProgress),
                        p.screenBottom.copy(alpha = fillProgress)
                    ),
                    startY = y,
                    endY = y + h
                ),
                topLeft = tl,
                size = sz,
                cornerRadius = cr
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22D3EE).copy(alpha = (if (p.isFocused) 0.30f else 0.18f) * fillProgress),
                        Color(0xFFA855F7).copy(alpha = (if (p.isFocused) 0.14f else 0.07f) * fillProgress),
                        Color.Transparent
                    ),
                    center = Offset(x + w * 0.50f, y + h * 0.48f),
                    radius = maxOf(w, h) * 0.72f
                ),
                topLeft = tl,
                size = sz,
                cornerRadius = cr
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D13).copy(alpha = fillProgress),
                        Color(0xFF06080C).copy(alpha = fillProgress)
                    ),
                    startY = y,
                    endY = y + h
                ),
                topLeft = tl,
                size = sz,
                cornerRadius = cr
            )
        }

        val glare = Path().apply {
            moveTo(x + w * 0.08f, y)
            lineTo(x + w * 0.30f, y)
            lineTo(x + w * 0.12f, y + h)
            lineTo(x, y + h)
            close()
        }
        drawPath(
            glare,
            color = Color.White.copy(alpha = (if (isLit) 0.10f else 0.035f) * fillProgress)
        )
    }

    drawRoundRect(
        color = if (fillProgress > 0.5f && isLit) Color(0xFF38BDF8).copy(alpha = 0.28f * fillProgress) else subContour,
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(width = (p.strokePx * 0.75f).coerceAtLeast(0.9f))
    )
}

private fun DrawScope.drawStraightOnHallStick(
    cx: Float,
    cy: Float,
    outerR: Float,
    ringColor: Color,
    ringLit: Boolean,
    fillProgress: Float,
    strokePx: Float,
    subContour: Color
) {
    if (fillProgress > 0.01f) {
        drawCircle(
            color = Color(0xFF06080E).copy(alpha = fillProgress),
            radius = outerR,
            center = Offset(cx, cy)
        )
        if (ringLit) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.42f * fillProgress),
                        ringColor.copy(alpha = 0.12f * fillProgress),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.38f
                ),
                radius = outerR * 1.38f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.94f * fillProgress),
                radius = outerR * 0.89f,
                center = Offset(cx, cy),
                style = Stroke(width = (strokePx * 1.05f).coerceAtLeast(1.1f))
            )
        } else {
            drawCircle(
                color = Color(0xFF283040).copy(alpha = fillProgress),
                radius = outerR * 0.88f,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx * 0.75f)
            )
        }
        drawCircle(
            color = Color(0xFF29303D).copy(alpha = fillProgress),
            radius = outerR * 0.66f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF1B202A).copy(alpha = fillProgress),
            radius = outerR * 0.44f,
            center = Offset(cx, cy)
        )
    } else {
        drawCircle(
            color = subContour,
            radius = outerR * 0.92f,
            center = Offset(cx, cy),
            style = Stroke(width = strokePx * 0.85f)
        )
        drawCircle(
            color = subContour.copy(alpha = 0.65f),
            radius = outerR * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = strokePx * 0.70f)
        )
    }
}

private fun DrawScope.drawStraightOnDPad(
    cx: Float,
    cy: Float,
    armLen: Float,
    armThick: Float,
    fillProgress: Float,
    strokePx: Float,
    subContour: Color
) {
    val halfL = armLen / 2f
    val halfT = armThick / 2f
    val cross = Path().apply {
        moveTo(cx - halfT, cy - halfL)
        lineTo(cx + halfT, cy - halfL)
        lineTo(cx + halfT, cy - halfT)
        lineTo(cx + halfL, cy - halfT)
        lineTo(cx + halfL, cy + halfT)
        lineTo(cx + halfT, cy + halfT)
        lineTo(cx + halfT, cy + halfL)
        lineTo(cx - halfT, cy + halfL)
        lineTo(cx - halfT, cy + halfT)
        lineTo(cx - halfL, cy + halfT)
        lineTo(cx - halfL, cy - halfT)
        lineTo(cx - halfT, cy - halfT)
        close()
    }
    if (fillProgress > 0.01f) {
        drawPath(cross, color = Color(0xFF2E3544).copy(alpha = fillProgress))
        drawCircle(
            color = Color(0xFF1A1F29).copy(alpha = fillProgress),
            radius = armThick * 0.28f,
            center = Offset(cx, cy)
        )
    }
    drawPath(
        cross,
        color = if (fillProgress > 0.5f) Color(0xFF525D73).copy(alpha = 0.75f * fillProgress) else subContour,
        style = Stroke(width = strokePx * 0.78f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawStraightOnAbxyDiamond(
    cx: Float,
    cy: Float,
    spread: Float,
    btnR: Float,
    fillProgress: Float,
    strokePx: Float,
    subContour: Color
) {
    val centers = listOf(
        Offset(cx, cy - spread) to Color(0xFF363E4F),
        Offset(cx + spread, cy) to Color(0xFF363E4F),
        Offset(cx, cy + spread) to Color(0xFF363E4F),
        Offset(cx - spread, cy) to Color(0xFF363E4F)
    )
    centers.forEach { (pt, capColor) ->
        if (fillProgress > 0.01f) {
            drawCircle(color = Color(0xFF07090F).copy(alpha = fillProgress), radius = btnR, center = Offset(pt.x, pt.y + btnR * 0.16f))
            drawCircle(color = capColor.copy(alpha = fillProgress), radius = btnR, center = pt)
            drawCircle(
                color = Color.White.copy(alpha = 0.22f * fillProgress),
                radius = btnR * 0.34f,
                center = Offset(pt.x - btnR * 0.22f, pt.y - btnR * 0.22f)
            )
        } else {
            drawCircle(
                color = subContour,
                radius = btnR,
                center = pt,
                style = Stroke(width = strokePx * 0.75f)
            )
        }
    }
}
