package com.infinityfe.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.KidOsWorld
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.ui.theme.InfinityColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Friendly Kid OS launch error overlay displayed instead of technical emulator error diagnostics
 * whenever a game cannot open or an emulator is missing in Child Mode.
 * Features a custom vector Sleepy Robot holding an unplugged game controller, a big
 * "[A] Go Back to Games" button, and a subtle "[Y] Parent Fix (PIN)" unlock pill.
 */
@Composable
fun KidFriendlyLaunchErrorModal(
    fallback: LaunchFallbackState,
    childProfile: ChildProfileConfig?,
    onGoBack: () -> Unit,
    onRequestParentFix: () -> Unit,
    modifier: Modifier = Modifier
) {
    val world = childProfile?.resolvedKidWorld?.takeIf { it != KidOsWorld.CLASSIC_OS }
        ?: KidOsWorld.STARRY_SPACE
    val palette = rememberKidWorldPalette(
        world = world,
        profileAccentHex = childProfile?.accentHex ?: "#38BDF8"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.ModalScrim.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onGoBack() }
            .padding(20.dp)
            .testTag("kid_friendly_launch_error_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surfaceTop,
            border = BorderStroke(2.5.dp, palette.primaryAccent.copy(alpha = 0.78f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.primaryAccent.copy(alpha = 0.16f),
                                palette.surfaceTop,
                                palette.surfaceBottom
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Custom vector sleepy robot holding an unplugged controller
                    SleepyRobotUnpluggedIllustration(
                        primaryAccent = palette.primaryAccent,
                        secondaryAccent = palette.secondaryAccent,
                        starGold = palette.starGold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .testTag("kid_sleepy_robot_illustration")
                    )

                    // Soft game badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.baseBackground.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = palette.starGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = fallback.gameTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = "Oops! This game is taking a nap!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Please show this screen to a parent so they can plug it in for you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center
                    )

                    // Primary big Go Back button + subtle Parent Fix pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.playGreen,
                            border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.90f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onGoBack() }
                                .testTag("kid_error_go_back_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Go Back to Games",
                                    tint = Color(0xFF042212),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "[A] Go Back to Games",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF042212)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.baseBackground.copy(alpha = 0.65f),
                            border = BorderStroke(1.25.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onRequestParentFix() }
                                .testTag("kid_error_parent_fix_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Parent Fix with PIN",
                                    tint = palette.starGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "[Y] Parent Fix",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepyRobotUnpluggedIllustration(
    primaryAccent: Color,
    secondaryAccent: Color,
    starGold: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "sleepyRobotIdle")
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robotBob"
    )
    val zFloat by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sleepyZFloat"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.44f
        val cy = h * 0.54f
        val bobY = sin(bobPhase) * (h * 0.025f)

        // Soft ambient pastel cloud glow behind robot
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryAccent.copy(alpha = 0.28f),
                    secondaryAccent.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = h * 0.65f
            ),
            radius = h * 0.65f,
            center = Offset(cx, cy)
        )

        // Little twinkling bedtime stars
        val stars = listOf(
            Offset(cx - h * 0.72f, cy - h * 0.28f) to 4.5f,
            Offset(cx + h * 0.86f, cy - h * 0.30f) to 5.5f,
            Offset(cx - h * 0.84f, cy + h * 0.14f) to 3.5f
        )
        stars.forEach { (pt, rad) ->
            drawCircle(color = starGold.copy(alpha = 0.78f), radius = rad, center = pt)
        }

        // Robot body (rounded cute torso)
        val bodyW = h * 0.44f
        val bodyH = h * 0.34f
        val bodyTop = cy + h * 0.08f + bobY
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF475569), Color(0xFF283447))
            ),
            topLeft = Offset(cx - bodyW / 2f, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(h * 0.10f, h * 0.10f)
        )
        drawRoundRect(
            color = primaryAccent.copy(alpha = 0.65f),
            topLeft = Offset(cx - bodyW / 2f, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
            style = Stroke(width = 2.5f)
        )
        // Little sleepy battery indicator on chest
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx - bodyW * 0.24f, bodyTop + bodyH * 0.32f),
            size = Size(bodyW * 0.48f, bodyH * 0.30f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = starGold.copy(alpha = 0.85f),
            topLeft = Offset(cx - bodyW * 0.20f, bodyTop + bodyH * 0.38f),
            size = Size(bodyW * 0.16f, bodyH * 0.18f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Robot antenna with glowing sleepy orb
        val headW = h * 0.54f
        val headH = h * 0.40f
        val headTop = cy - h * 0.34f + bobY
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(cx, headTop),
            end = Offset(cx, headTop - h * 0.11f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = starGold,
            radius = h * 0.048f,
            center = Offset(cx, headTop - h * 0.12f)
        )

        // Robot head (chubby friendly television-style head)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF64748B), Color(0xFF334155))
            ),
            topLeft = Offset(cx - headW / 2f, headTop),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(h * 0.13f, h * 0.13f)
        )
        drawRoundRect(
            color = primaryAccent.copy(alpha = 0.80f),
            topLeft = Offset(cx - headW / 2f, headTop),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(h * 0.13f, h * 0.13f),
            style = Stroke(width = 3f)
        )

        // Ear headphones / bolts
        drawRoundRect(
            color = secondaryAccent,
            topLeft = Offset(cx - headW / 2f - h * 0.055f, headTop + headH * 0.30f),
            size = Size(h * 0.06f, headH * 0.36f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = secondaryAccent,
            topLeft = Offset(cx + headW / 2f - h * 0.005f, headTop + headH * 0.30f),
            size = Size(h * 0.06f, headH * 0.36f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Dark OLED face visor
        val visorPadX = headW * 0.12f
        val visorPadY = headH * 0.16f
        drawRoundRect(
            color = Color(0xFF0B1120),
            topLeft = Offset(cx - headW / 2f + visorPadX, headTop + visorPadY),
            size = Size(headW - visorPadX * 2f, headH - visorPadY * 2f),
            cornerRadius = CornerRadius(h * 0.08f, h * 0.08f)
        )

        // Sleepy happy curved closed eyes ("u  u")
        val eyeY = headTop + headH * 0.46f
        val leftEyeX = cx - headW * 0.17f
        val rightEyeX = cx + headW * 0.17f
        val eyeSpan = headW * 0.10f
        listOf(leftEyeX, rightEyeX).forEach { ex ->
            val eyePath = Path().apply {
                moveTo(ex - eyeSpan, eyeY)
                quadraticTo(ex, eyeY + h * 0.065f, ex + eyeSpan, eyeY)
            }
            drawPath(
                path = eyePath,
                color = primaryAccent,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
        }
        // Soft rosy cheeks
        drawCircle(
            color = Color(0xFFFB7185).copy(alpha = 0.45f),
            radius = h * 0.032f,
            center = Offset(leftEyeX - eyeSpan * 0.5f, eyeY + h * 0.07f)
        )
        drawCircle(
            color = Color(0xFFFB7185).copy(alpha = 0.45f),
            radius = h * 0.032f,
            center = Offset(rightEyeX + eyeSpan * 0.5f, eyeY + h * 0.07f)
        )
        // Cute tiny "o" yawn mouth
        drawCircle(
            color = primaryAccent.copy(alpha = 0.85f),
            radius = h * 0.025f,
            center = Offset(cx, headTop + headH * 0.67f),
            style = Stroke(width = 2.8f)
        )

        // Right arm holding a cute unplugged gamepad
        val padCx = cx + headW * 0.78f
        val padCy = cy + h * 0.12f + bobY * 0.7f
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(cx + bodyW * 0.45f, bodyTop + bodyH * 0.28f),
            end = Offset(padCx - h * 0.14f, padCy),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )

        // Cute rounded gamepad silhouette
        val padW = h * 0.40f
        val padH = h * 0.22f
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(padCx - padW / 2f, padCy - padH / 2f),
            size = Size(padW, padH),
            cornerRadius = CornerRadius(padH * 0.5f, padH * 0.5f)
        )
        drawRoundRect(
            color = secondaryAccent,
            topLeft = Offset(padCx - padW / 2f, padCy - padH / 2f),
            size = Size(padW, padH),
            cornerRadius = CornerRadius(padH * 0.5f, padH * 0.5f),
            style = Stroke(width = 2.5f)
        )
        // Mini D-pad on left of controller
        val dpadX = padCx - padW * 0.24f
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(dpadX - 6f, padCy),
            end = Offset(dpadX + 6f, padCy),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(dpadX, padCy - 6f),
            end = Offset(dpadX, padCy + 6f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )
        // Mini colorful A/B buttons on right of controller
        drawCircle(
            color = Color(0xFF34D399),
            radius = 4f,
            center = Offset(padCx + padW * 0.20f, padCy + 4f)
        )
        drawCircle(
            color = starGold,
            radius = 4f,
            center = Offset(padCx + padW * 0.28f, padCy - 4f)
        )

        // Wavy unplugged cord dangling from top of controller with 2-prong plug
        val cordStart = Offset(padCx, padCy - padH / 2f)
        val plugPos = Offset(padCx + h * 0.34f, padCy - h * 0.20f)
        val cordPath = Path().apply {
            moveTo(cordStart.x, cordStart.y)
            cubicTo(
                cordStart.x + h * 0.04f,
                cordStart.y - h * 0.24f,
                plugPos.x - h * 0.12f,
                plugPos.y + h * 0.14f,
                plugPos.x,
                plugPos.y
            )
        }
        drawPath(
            path = cordPath,
            color = Color(0xFF94A3B8),
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Plug body + metallic prongs (clearly unplugged!)
        drawRoundRect(
            color = primaryAccent,
            topLeft = Offset(plugPos.x - 4f, plugPos.y - 9f),
            size = Size(16f, 18f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(plugPos.x + 12f, plugPos.y - 4f),
            end = Offset(plugPos.x + 21f, plugPos.y - 4f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(plugPos.x + 12f, plugPos.y + 4f),
            end = Offset(plugPos.x + 21f, plugPos.y + 4f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )

        // Floating animated vector "Z" sleep glyphs rising near robot head
        val zAlpha1 = (1f - zFloat).coerceIn(0.15f, 0.95f)
        val z1x = cx + headW * 0.42f + zFloat * 14f
        val z1y = headTop - h * 0.02f - zFloat * 18f
        drawSleepyZGlyph(
            topLeft = Offset(z1x, z1y),
            glyphSize = 11f,
            color = starGold.copy(alpha = zAlpha1)
        )
        val z2Phase = (zFloat + 0.5f) % 1f
        val zAlpha2 = (1f - z2Phase).coerceIn(0.15f, 0.95f)
        drawSleepyZGlyph(
            topLeft = Offset(cx + headW * 0.54f + z2Phase * 12f, headTop - h * 0.12f - z2Phase * 16f),
            glyphSize = 8.5f,
            color = primaryAccent.copy(alpha = zAlpha2)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSleepyZGlyph(
    topLeft: Offset,
    glyphSize: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(topLeft.x, topLeft.y)
        lineTo(topLeft.x + glyphSize, topLeft.y)
        lineTo(topLeft.x, topLeft.y + glyphSize)
        lineTo(topLeft.x + glyphSize, topLeft.y + glyphSize)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
