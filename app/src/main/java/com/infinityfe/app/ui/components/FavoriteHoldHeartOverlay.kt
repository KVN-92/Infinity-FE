package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.infinityfe.app.display.FavoriteHoldOverlayState
import com.infinityfe.app.display.FavoriteHoldPhase
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private val HeartRosePrimary = Color(0xFFF43F5E)
private val HeartRoseGlow = Color(0xFFFB7185)
private val HeartBreakAccent = Color(0xFFA855F7)

@Composable
fun FavoriteHoldHeartOverlay(
    overlay: FavoriteHoldOverlayState?,
    modifier: Modifier = Modifier
) {
    var lastOverlay by remember { mutableStateOf<FavoriteHoldOverlayState?>(null) }
    if (overlay != null) {
        lastOverlay = overlay
    }

    AnimatedVisibility(
        visible = overlay != null,
        enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.90f, animationSpec = ConsoleMotion.FocusSpring),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150)),
        modifier = modifier
            .fillMaxSize()
            .zIndex(32f)
            .focusProperties { canFocus = false }
    ) {
        val current = lastOverlay ?: return@AnimatedVisibility
        val isCompleted = current.phase == FavoriteHoldPhase.COMPLETED
        val cardAccent = if (current.isFavoriting) HeartRosePrimary else HeartRoseGlow

        val popScale = remember(current.gameId, current.isFavoriting, current.completionNonce) {
            Animatable(1f)
        }
        val burstProgress = remember(current.gameId, current.isFavoriting, current.completionNonce) {
            Animatable(0f)
        }
        val breakProgress = remember(current.gameId, current.isFavoriting, current.completionNonce) {
            Animatable(0f)
        }

        LaunchedEffect(current.phase, current.isFavoriting, current.completionNonce) {
            if (current.phase == FavoriteHoldPhase.COMPLETED) {
                if (current.isFavoriting) {
                    popScale.snapTo(0.88f)
                    popScale.animateTo(
                        targetValue = 1.32f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessHigh
                        )
                    )
                    popScale.animateTo(
                        targetValue = 1.08f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    breakProgress.snapTo(0f)
                    breakProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                    )
                }
            } else {
                popScale.snapTo(1f)
                burstProgress.snapTo(0f)
                breakProgress.snapTo(0f)
            }
        }

        LaunchedEffect(current.phase, current.isFavoriting, current.completionNonce) {
            if (current.phase == FavoriteHoldPhase.COMPLETED && current.isFavoriting) {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = InfinityColors.ObsidianBase.copy(alpha = 0.92f),
                border = BorderStroke(
                    width = 1.35.dp,
                    brush = Brush.linearGradient(
                        if (current.isFavoriting) {
                            listOf(HeartRoseGlow, HeartRosePrimary)
                        } else {
                            listOf(HeartRoseGlow.copy(alpha = 0.85f), HeartBreakAccent.copy(alpha = 0.85f))
                        }
                    )
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .width(216.dp)
                    .focusProperties { canFocus = false }
                    .testTag("favorite_hold_heart_overlay")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val ringInset = 6.dp.toPx()
                            val ringRectSize = Size(
                                width = size.width - ringInset * 2f,
                                height = size.height - ringInset * 2f
                            )

                            // Radial soft aura behind heart
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        cardAccent.copy(alpha = if (isCompleted) 0.28f else 0.12f + 0.12f * current.progress),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = size.minDimension * 0.52f
                                )
                            )

                            // Outer 3s countdown ring track & arc
                            drawArc(
                                color = InfinityColors.HairlineBorder.copy(alpha = 0.65f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(ringInset, ringInset),
                                size = ringRectSize,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(HeartRoseGlow, HeartRosePrimary, HeartBreakAccent, HeartRoseGlow)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * current.progress.coerceIn(0f, 1f),
                                useCenter = false,
                                topLeft = Offset(ringInset, ringInset),
                                size = ringRectSize,
                                style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Inner heart geometry centered in the ring
                            val heartPad = 26.dp.toPx()
                            val heartLeft = heartPad
                            val heartTop = heartPad + 2.dp.toPx()
                            val heartWidth = size.width - heartPad * 2f
                            val heartHeight = size.height - heartPad * 2f
                            val heartBounds = Rect(
                                left = heartLeft,
                                top = heartTop,
                                right = heartLeft + heartWidth,
                                bottom = heartTop + heartHeight
                            )
                            val heartPath = buildHeartPath(heartBounds)
                            val heartCx = heartBounds.center.x
                            val topCleftY = heartBounds.top + heartBounds.height * 0.25f
                            val bottomTipY = heartBounds.top + heartBounds.height * 0.94f

                            if (current.isFavoriting) {
                                val dynamicScale = if (isCompleted) {
                                    popScale.value
                                } else {
                                    0.94f + 0.08f * current.progress
                                }
                                withTransform({
                                    scale(scaleX = dynamicScale, scaleY = dynamicScale, pivot = Offset(cx, cy))
                                }) {
                                    drawPath(
                                        path = heartPath,
                                        color = HeartRosePrimary.copy(alpha = 0.14f)
                                    )
                                    val fillRatio = if (isCompleted) 1f else current.progress.coerceIn(0f, 1f)
                                    if (fillRatio > 0.005f) {
                                        clipPath(heartPath) {
                                            val fillTop = bottomTipY - (bottomTipY - heartBounds.top) * fillRatio
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(HeartRoseGlow, HeartRosePrimary),
                                                    startY = fillTop,
                                                    endY = bottomTipY
                                                ),
                                                topLeft = Offset(heartBounds.left - 8f, fillTop),
                                                size = Size(heartBounds.width + 16f, (bottomTipY - fillTop) + 8f)
                                            )
                                            if (!isCompleted && fillRatio < 0.98f) {
                                                val crestWave = Path().apply {
                                                    moveTo(heartBounds.left - 6f, fillTop)
                                                    val segments = 8
                                                    for (i in 0..segments) {
                                                        val t = i / segments.toFloat()
                                                        val x = heartBounds.left + heartBounds.width * t
                                                        val y = fillTop + sin((t * 2f + current.progress * 10f) * PI).toFloat() * 2.4f
                                                        lineTo(x, y)
                                                    }
                                                    lineTo(heartBounds.right + 6f, fillTop + 6f)
                                                    lineTo(heartBounds.left - 6f, fillTop + 6f)
                                                    close()
                                                }
                                                drawPath(
                                                    path = crestWave,
                                                    color = Color.White.copy(alpha = 0.30f)
                                                )
                                            }
                                        }
                                    }
                                    drawPath(
                                        path = heartPath,
                                        color = if (isCompleted) Color.White.copy(alpha = 0.85f) else HeartRoseGlow,
                                        style = Stroke(
                                            width = if (isCompleted) 2.2.dp.toPx() else 1.9.dp.toPx(),
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                // Celebratory pop shockwave + spark rays on completion
                                if (isCompleted && burstProgress.value > 0f) {
                                    val bp = burstProgress.value
                                    val ringAlpha = (1f - bp).coerceIn(0f, 1f) * 0.72f
                                    drawCircle(
                                        color = HeartRoseGlow.copy(alpha = ringAlpha),
                                        radius = (heartBounds.width * 0.48f) + bp * 24.dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2.dp.toPx() * (1f - bp * 0.6f))
                                    )
                                    val rayCount = 8
                                    for (i in 0 until rayCount) {
                                        val angleRad = (i * (360f / rayCount)) * (PI / 180.0)
                                        val innerR = heartBounds.width * 0.48f + bp * 8.dp.toPx()
                                        val outerR = innerR + 9.dp.toPx() * (1f - bp * 0.35f)
                                        drawLine(
                                            color = Color.White.copy(alpha = ringAlpha),
                                            start = Offset(
                                                cx + cos(angleRad).toFloat() * innerR,
                                                cy + sin(angleRad).toFloat() * innerR
                                            ),
                                            end = Offset(
                                                cx + cos(angleRad).toFloat() * outerR,
                                                cy + sin(angleRad).toFloat() * outerR
                                            ),
                                            strokeWidth = 2.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            } else {
                                // Unfavoriting: jagged crack forms down center, then snaps cleanly in two
                                val crackVertices = listOf(
                                    Offset(heartCx, topCleftY),
                                    Offset(heartCx - heartWidth * 0.08f, heartBounds.top + heartHeight * 0.41f),
                                    Offset(heartCx + heartWidth * 0.09f, heartBounds.top + heartHeight * 0.56f),
                                    Offset(heartCx - heartWidth * 0.06f, heartBounds.top + heartHeight * 0.73f),
                                    Offset(heartCx, bottomTipY + 2f)
                                )

                                if (!isCompleted) {
                                    val tremorX = sin(current.progress * 52f) * 2.2.dp.toPx() * current.progress
                                    withTransform({
                                        translate(left = tremorX, top = 0f)
                                    }) {
                                        drawPath(
                                            path = heartPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(HeartRoseGlow, HeartRosePrimary)
                                            )
                                        )
                                        drawPath(
                                            path = heartPath,
                                            color = HeartRoseGlow,
                                            style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round)
                                        )

                                        val crackProg = current.progress.coerceIn(0f, 1f)
                                        if (crackProg > 0.02f) {
                                            val crackPath = buildPartialCrackPath(crackVertices, crackProg)
                                            drawPath(
                                                path = crackPath,
                                                color = InfinityColors.ObsidianBase,
                                                style = Stroke(
                                                    width = (2.2.dp.toPx() + crackProg * 2.0.dp.toPx()),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Miter
                                                )
                                            )
                                            drawPath(
                                                path = crackPath,
                                                color = Color.White.copy(alpha = 0.75f * crackProg),
                                                style = Stroke(
                                                    width = 1.1.dp.toPx(),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Miter
                                                )
                                            )
                                            if (crackProg > 0.35f) {
                                                val v1 = crackVertices[1]
                                                val branchFrac = ((crackProg - 0.35f) / 0.35f).coerceIn(0f, 1f)
                                                drawLine(
                                                    color = InfinityColors.ObsidianBase,
                                                    start = v1,
                                                    end = Offset(
                                                        v1.x - heartWidth * 0.16f * branchFrac,
                                                        v1.y - heartHeight * 0.06f * branchFrac
                                                    ),
                                                    strokeWidth = 1.8.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                            if (crackProg > 0.65f) {
                                                val v2 = crackVertices[2]
                                                val branchFrac = ((crackProg - 0.65f) / 0.35f).coerceIn(0f, 1f)
                                                drawLine(
                                                    color = InfinityColors.ObsidianBase,
                                                    start = v2,
                                                    end = Offset(
                                                        v2.x + heartWidth * 0.17f * branchFrac,
                                                        v2.y - heartHeight * 0.05f * branchFrac
                                                    ),
                                                    strokeWidth = 1.8.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Full break: left and right halves clip along zigzag seam and fly apart
                                    val bp = breakProgress.value.coerceIn(0f, 1f)
                                    val halfAlpha = (1f - (bp * 0.75f)).coerceIn(0.22f, 1f)
                                    val leftHalfMask = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(crackVertices.first().x, 0f)
                                        crackVertices.forEach { lineTo(it.x, it.y) }
                                        lineTo(crackVertices.last().x, size.height)
                                        lineTo(0f, size.height)
                                        close()
                                    }
                                    val rightHalfMask = Path().apply {
                                        moveTo(size.width, 0f)
                                        lineTo(crackVertices.first().x, 0f)
                                        crackVertices.forEach { lineTo(it.x, it.y) }
                                        lineTo(crackVertices.last().x, size.height)
                                        lineTo(size.width, size.height)
                                        close()
                                    }
                                    val splitOffsetPx = 15.dp.toPx() * bp
                                    val dropOffsetPx = 7.dp.toPx() * bp
                                    val splitRotation = 18f * bp

                                    withTransform({
                                        translate(left = -splitOffsetPx, top = dropOffsetPx)
                                        rotate(degrees = -splitRotation, pivot = Offset(heartCx, bottomTipY))
                                    }) {
                                        clipPath(leftHalfMask) {
                                            drawPath(
                                                path = heartPath,
                                                color = HeartRosePrimary.copy(alpha = halfAlpha)
                                            )
                                            drawPath(
                                                path = heartPath,
                                                color = HeartRoseGlow.copy(alpha = halfAlpha),
                                                style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
                                            )
                                        }
                                    }
                                    withTransform({
                                        translate(left = splitOffsetPx, top = dropOffsetPx)
                                        rotate(degrees = splitRotation, pivot = Offset(heartCx, bottomTipY))
                                    }) {
                                        clipPath(rightHalfMask) {
                                            drawPath(
                                                path = heartPath,
                                                color = HeartRosePrimary.copy(alpha = halfAlpha)
                                            )
                                            drawPath(
                                                path = heartPath,
                                                color = HeartRoseGlow.copy(alpha = halfAlpha),
                                                style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
                                            )
                                        }
                                    }

                                    // Small flying heart shards at center fracture
                                    val shardAlpha = (1f - bp).coerceIn(0f, 1f)
                                    if (shardAlpha > 0.02f) {
                                        val shards = listOf(
                                            Offset(-0.35f, -0.8f),
                                            Offset(0.45f, -0.65f),
                                            Offset(-0.6f, 0.25f),
                                            Offset(0.55f, 0.45f),
                                            Offset(0.05f, 0.9f)
                                        )
                                        shards.forEachIndexed { idx, dir ->
                                            val sx = cx + dir.x * (6.dp.toPx() + 18.dp.toPx() * bp)
                                            val sy = cy + dir.y * (4.dp.toPx() + 14.dp.toPx() * bp)
                                            val shardR = (3.dp.toPx() - 1.dp.toPx() * bp).coerceAtLeast(1.dp.toPx())
                                            val shardPath = Path().apply {
                                                moveTo(sx, sy - shardR)
                                                lineTo(sx + shardR * 0.9f, sy + shardR * 0.6f)
                                                lineTo(sx - shardR * 0.8f, sy + shardR * 0.8f)
                                                close()
                                            }
                                            drawPath(
                                                path = shardPath,
                                                color = (if (idx % 2 == 0) HeartRoseGlow else Color.White).copy(alpha = shardAlpha)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = current.gameTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val statusText = when {
                        isCompleted && current.isFavoriting -> "Favorited!"
                        isCompleted && !current.isFavoriting -> "Unfavorited"
                        current.isFavoriting -> {
                            val secs = ceil((1f - current.progress) * 3f).toInt().coerceIn(1, 3)
                            "Hold ${secs}s to Favorite"
                        }
                        else -> {
                            val secs = ceil((1f - current.progress) * 3f).toInt().coerceIn(1, 3)
                            "Hold ${secs}s to Unfavorite"
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cardAccent.copy(alpha = if (isCompleted) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun buildHeartPath(bounds: Rect): Path {
    val cx = bounds.center.x
    val w = bounds.width
    val h = bounds.height
    val top = bounds.top
    val topCleftY = top + h * 0.24f
    val bottomTipY = top + h * 0.94f

    return Path().apply {
        moveTo(cx, topCleftY)
        cubicTo(
            cx + w * 0.16f, top,
            cx + w * 0.54f, top + h * 0.08f,
            cx + w * 0.48f, top + h * 0.42f
        )
        cubicTo(
            cx + w * 0.44f, top + h * 0.64f,
            cx + w * 0.18f, top + h * 0.80f,
            cx, bottomTipY
        )
        cubicTo(
            cx - w * 0.18f, top + h * 0.80f,
            cx - w * 0.44f, top + h * 0.64f,
            cx - w * 0.48f, top + h * 0.42f
        )
        cubicTo(
            cx - w * 0.54f, top + h * 0.08f,
            cx - w * 0.16f, top,
            cx, topCleftY
        )
        close()
    }
}

private fun buildPartialCrackPath(
    vertices: List<Offset>,
    fraction: Float
): Path {
    val path = Path()
    if (vertices.isEmpty()) return path
    val f = fraction.coerceIn(0f, 1f)
    path.moveTo(vertices.first().x, vertices.first().y)
    if (vertices.size == 1 || f <= 0f) return path

    val segmentCount = vertices.size - 1
    val scaled = f * segmentCount
    for (i in 0 until segmentCount) {
        if (scaled <= i) break
        val segFrac = (scaled - i).coerceIn(0f, 1f)
        val start = vertices[i]
        val end = vertices[i + 1]
        val x = start.x + (end.x - start.x) * segFrac
        val y = start.y + (end.y - start.y) * segFrac
        path.lineTo(x, y)
    }
    return path
}
