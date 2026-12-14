package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Minimal monochrome screen-layout outline diagram for Dual-Screen (AYN Thor 6.0" + 3.92")
 * vs. Single-Screen (16:9 split-pane handheld) mode cards in Setup Wizard Step 2 and Display Settings.
 *
 * Uses strictly neutral monochrome slate/white outlines without colored clip-art fills.
 */
@Composable
fun AynHandheldModeIllustration(
    isDualThor: Boolean,
    isActiveOrFocused: Boolean,
    accentColor: Color = Color(0xFFF8FAFC),
    showDockPreview: Boolean = true,
    autoHideDockPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 1f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        val primaryStroke = if (isActiveOrFocused) {
            Color(0xFFF8FAFC).copy(alpha = 0.92f)
        } else {
            Color(0xFF94A3B8).copy(alpha = 0.52f)
        }
        val secondaryStroke = if (isActiveOrFocused) {
            Color(0xFFCBD5E1).copy(alpha = 0.62f)
        } else {
            Color(0xFF64748B).copy(alpha = 0.36f)
        }
        val panelFill = if (isActiveOrFocused) {
            Color(0xFF161B24)
        } else {
            Color(0xFF0E1117)
        }
        val screenFill = if (isActiveOrFocused) {
            Color(0xFF1E2532)
        } else {
            Color(0xFF11151D)
        }
        val mainStrokeWidth = (unit * 0.016f).coerceAtLeast(1.3f)
        val thinStrokeWidth = (unit * 0.011f).coerceAtLeast(1.0f)

        if (isDualThor) {
            drawMinimalDualScreenOutline(
                cx = cx,
                cy = cy,
                u = unit,
                primaryStroke = primaryStroke,
                secondaryStroke = secondaryStroke,
                panelFill = panelFill,
                screenFill = screenFill,
                mainStroke = mainStrokeWidth,
                thinStroke = thinStrokeWidth,
                isLit = isActiveOrFocused,
                showDockPreview = showDockPreview,
                autoHideDockPreview = autoHideDockPreview
            )
        } else {
            drawMinimalSingleScreenOutline(
                cx = cx,
                cy = cy,
                u = unit,
                primaryStroke = primaryStroke,
                secondaryStroke = secondaryStroke,
                panelFill = panelFill,
                screenFill = screenFill,
                mainStroke = mainStrokeWidth,
                thinStroke = thinStrokeWidth,
                isLit = isActiveOrFocused
            )
        }
    }
}

private fun DrawScope.drawMinimalDualScreenOutline(
    cx: Float,
    cy: Float,
    u: Float,
    primaryStroke: Color,
    secondaryStroke: Color,
    panelFill: Color,
    screenFill: Color,
    mainStroke: Float,
    thinStroke: Float,
    isLit: Boolean,
    showDockPreview: Boolean,
    autoHideDockPreview: Boolean
) {
    val bodyW = u * 0.80f
    val topLidH = u * 0.42f
    val hingeGap = u * 0.035f
    val bottomDeckH = u * 0.42f
    val totalH = topLidH + hingeGap + bottomDeckH
    val topY = cy - totalH * 0.5f
    val leftX = cx - bodyW * 0.5f
    val corner = CornerRadius(u * 0.055f, u * 0.055f)
    val screenCorner = CornerRadius(u * 0.03f, u * 0.03f)

    // Upper clamshell lid + 6.0" 16:9 showcase screen outline
    drawRoundRect(
        color = panelFill,
        topLeft = Offset(leftX, topY),
        size = Size(bodyW, topLidH),
        cornerRadius = corner
    )
    drawRoundRect(
        color = primaryStroke,
        topLeft = Offset(leftX, topY),
        size = Size(bodyW, topLidH),
        cornerRadius = corner,
        style = Stroke(width = mainStroke)
    )

    val topScreenPadX = bodyW * 0.065f
    val topScreenPadY = topLidH * 0.11f
    val topScreenLeft = leftX + topScreenPadX
    val topScreenTop = topY + topScreenPadY
    val topScreenW = bodyW - topScreenPadX * 2f
    val topScreenH = topLidH - topScreenPadY * 2f
    drawRoundRect(
        color = screenFill,
        topLeft = Offset(topScreenLeft, topScreenTop),
        size = Size(topScreenW, topScreenH),
        cornerRadius = screenCorner
    )
    drawRoundRect(
        color = if (isLit) Color.White.copy(alpha = 0.86f) else secondaryStroke,
        topLeft = Offset(topScreenLeft, topScreenTop),
        size = Size(topScreenW, topScreenH),
        cornerRadius = screenCorner,
        style = Stroke(width = thinStroke)
    )

    // Minimal monochrome cover grid wireframe inside top screen when active
    if (isLit) {
        val cols = 4
        val gap = topScreenW * 0.035f
        val pad = topScreenW * 0.06f
        val cardW = (topScreenW - pad * 2f - gap * (cols - 1)) / cols
        val cardH = topScreenH * 0.62f
        val cardY = topScreenTop + (topScreenH - cardH) * 0.5f
        for (i in 0 until cols) {
            val cardX = topScreenLeft + pad + i * (cardW + gap)
            drawRoundRect(
                color = if (i == 1) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
                topLeft = Offset(cardX, cardY),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
            )
            drawRoundRect(
                color = if (i == 1) Color.White.copy(alpha = 0.90f) else secondaryStroke,
                topLeft = Offset(cardX, cardY),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(u * 0.014f, u * 0.014f),
                style = Stroke(width = if (i == 1) mainStroke else thinStroke)
            )
        }
    }

    // Center clamshell hinge line
    val hingeY = topY + topLidH + hingeGap * 0.5f
    drawLine(
        color = secondaryStroke,
        start = Offset(leftX + bodyW * 0.14f, hingeY),
        end = Offset(leftX + bodyW * 0.86f, hingeY),
        strokeWidth = thinStroke
    )

    // Lower control deck + centered 3.92" companion screen outline
    val deckTop = topY + topLidH + hingeGap
    drawRoundRect(
        color = panelFill,
        topLeft = Offset(leftX, deckTop),
        size = Size(bodyW, bottomDeckH),
        cornerRadius = corner
    )
    drawRoundRect(
        color = primaryStroke,
        topLeft = Offset(leftX, deckTop),
        size = Size(bodyW, bottomDeckH),
        cornerRadius = corner,
        style = Stroke(width = mainStroke)
    )

    val btmScreenW = bodyW * 0.42f
    val btmScreenH = bottomDeckH * 0.76f
    val btmScreenLeft = cx - btmScreenW * 0.5f
    val btmScreenTop = deckTop + (bottomDeckH - btmScreenH) * 0.5f
    drawRoundRect(
        color = screenFill,
        topLeft = Offset(btmScreenLeft, btmScreenTop),
        size = Size(btmScreenW, btmScreenH),
        cornerRadius = screenCorner
    )
    drawRoundRect(
        color = if (isLit) Color.White.copy(alpha = 0.82f) else secondaryStroke,
        topLeft = Offset(btmScreenLeft, btmScreenTop),
        size = Size(btmScreenW, btmScreenH),
        cornerRadius = screenCorner,
        style = Stroke(width = thinStroke)
    )

    if (isLit) {
        // Minimal companion lines + optional bottom dock bar outline
        val lineLeft = btmScreenLeft + btmScreenW * 0.12f
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(lineLeft, btmScreenTop + btmScreenH * 0.26f),
            end = Offset(lineLeft + btmScreenW * 0.54f, btmScreenTop + btmScreenH * 0.26f),
            strokeWidth = thinStroke
        )
        drawLine(
            color = secondaryStroke,
            start = Offset(lineLeft, btmScreenTop + btmScreenH * 0.42f),
            end = Offset(lineLeft + btmScreenW * 0.72f, btmScreenTop + btmScreenH * 0.42f),
            strokeWidth = thinStroke
        )
        if (showDockPreview) {
            val dockAlpha = if (autoHideDockPreview) 0.30f else 0.68f
            val dockW = btmScreenW * 0.76f
            val dockH = btmScreenH * 0.16f
            drawRoundRect(
                color = Color.White.copy(alpha = dockAlpha),
                topLeft = Offset(cx - dockW * 0.5f, btmScreenTop + btmScreenH * 0.74f),
                size = Size(dockW, dockH),
                cornerRadius = CornerRadius(dockH * 0.5f, dockH * 0.5f),
                style = Stroke(width = thinStroke)
            )
        }
    }

    // Minimalist monochrome stick & control outlines flanking bottom screen
    val leftControlX = leftX + (btmScreenLeft - leftX) * 0.5f
    val rightControlX = (btmScreenLeft + btmScreenW) + (leftX + bodyW - (btmScreenLeft + btmScreenW)) * 0.5f
    val stickR = u * 0.042f
    drawCircle(
        color = secondaryStroke,
        radius = stickR,
        center = Offset(leftControlX, deckTop + bottomDeckH * 0.34f),
        style = Stroke(width = thinStroke)
    )
    drawCircle(
        color = secondaryStroke,
        radius = stickR,
        center = Offset(rightControlX, deckTop + bottomDeckH * 0.66f),
        style = Stroke(width = thinStroke)
    )
    val btnR = u * 0.015f
    val btnSpread = u * 0.032f
    val abxyCenterY = deckTop + bottomDeckH * 0.34f
    drawCircle(secondaryStroke, btnR, Offset(rightControlX, abxyCenterY - btnSpread), style = Stroke(thinStroke))
    drawCircle(secondaryStroke, btnR, Offset(rightControlX, abxyCenterY + btnSpread), style = Stroke(thinStroke))
    drawCircle(secondaryStroke, btnR, Offset(rightControlX - btnSpread, abxyCenterY), style = Stroke(thinStroke))
    drawCircle(secondaryStroke, btnR, Offset(rightControlX + btnSpread, abxyCenterY), style = Stroke(thinStroke))
}

private fun DrawScope.drawMinimalSingleScreenOutline(
    cx: Float,
    cy: Float,
    u: Float,
    primaryStroke: Color,
    secondaryStroke: Color,
    panelFill: Color,
    screenFill: Color,
    mainStroke: Float,
    thinStroke: Float,
    isLit: Boolean
) {
    val bodyW = u * 0.92f
    val bodyH = u * 0.44f
    val leftX = cx - bodyW * 0.5f
    val topY = cy - bodyH * 0.5f
    val bodyCorner = CornerRadius(bodyH * 0.36f, bodyH * 0.36f)
    val screenCorner = CornerRadius(u * 0.028f, u * 0.028f)

    // Horizontal single-screen handheld outline
    drawRoundRect(
        color = panelFill,
        topLeft = Offset(leftX, topY),
        size = Size(bodyW, bodyH),
        cornerRadius = bodyCorner
    )
    drawRoundRect(
        color = primaryStroke,
        topLeft = Offset(leftX, topY),
        size = Size(bodyW, bodyH),
        cornerRadius = bodyCorner,
        style = Stroke(width = mainStroke)
    )

    val screenW = bodyW * 0.60f
    val screenH = bodyH * 0.78f
    val screenLeft = cx - screenW * 0.5f
    val screenTop = cy - screenH * 0.5f
    drawRoundRect(
        color = screenFill,
        topLeft = Offset(screenLeft, screenTop),
        size = Size(screenW, screenH),
        cornerRadius = screenCorner
    )
    drawRoundRect(
        color = if (isLit) Color.White.copy(alpha = 0.86f) else secondaryStroke,
        topLeft = Offset(screenLeft, screenTop),
        size = Size(screenW, screenH),
        cornerRadius = screenCorner,
        style = Stroke(width = thinStroke)
    )

    if (isLit) {
        // Minimal monochrome split-pane outline inside the single 16:9 screen
        val pad = screenW * 0.06f
        val paneH = screenH - pad * 2f
        val leftPaneW = screenW * 0.30f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(screenLeft + pad, screenTop + pad),
            size = Size(leftPaneW, paneH),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.82f),
            topLeft = Offset(screenLeft + pad, screenTop + pad),
            size = Size(leftPaneW, paneH),
            cornerRadius = CornerRadius(u * 0.014f, u * 0.014f),
            style = Stroke(width = thinStroke)
        )

        val gridStartX = screenLeft + pad + leftPaneW + pad * 0.8f
        val gridAvailW = (screenLeft + screenW - pad) - gridStartX
        val cols = 3
        val gap = gridAvailW * 0.07f
        val cardW = (gridAvailW - gap * (cols - 1)) / cols
        for (c in 0 until cols) {
            val cxCard = gridStartX + c * (cardW + gap)
            drawRoundRect(
                color = secondaryStroke,
                topLeft = Offset(cxCard, screenTop + pad),
                size = Size(cardW, paneH * 0.46f),
                cornerRadius = CornerRadius(u * 0.01f, u * 0.01f),
                style = Stroke(width = thinStroke)
            )
            drawRoundRect(
                color = secondaryStroke,
                topLeft = Offset(cxCard, screenTop + pad + paneH * 0.54f),
                size = Size(cardW, paneH * 0.46f),
                cornerRadius = CornerRadius(u * 0.01f, u * 0.01f),
                style = Stroke(width = thinStroke)
            )
        }
    }

    // Minimalist monochrome left/right stick outlines
    val leftGripX = leftX + (screenLeft - leftX) * 0.52f
    val rightGripX = (screenLeft + screenW) + (leftX + bodyW - (screenLeft + screenW)) * 0.48f
    val stickR = u * 0.038f
    drawCircle(
        color = secondaryStroke,
        radius = stickR,
        center = Offset(leftGripX, topY + bodyH * 0.36f),
        style = Stroke(width = thinStroke)
    )
    drawCircle(
        color = secondaryStroke,
        radius = stickR,
        center = Offset(rightGripX, topY + bodyH * 0.64f),
        style = Stroke(width = thinStroke)
    )
}
