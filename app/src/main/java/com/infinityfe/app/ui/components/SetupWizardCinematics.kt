package com.infinityfe.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

const val WIZARD_INTRO_DURATION_MS: Long = 3_500L
const val WIZARD_OUTRO_DURATION_MS: Long = 2_000L
const val SCREEN_MODE_TRANSITION_DURATION_MS: Long = 620L

private val CinematicEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val CinematicEaseInOut = CubicBezierEasing(0.37f, 0f, 0.22f, 1f)

/**
 * First-launch / wizard-entry cinematic overlay (~3.5s):
 * Zero-recomposition GPU-driven transition — all animated values are read exclusively inside
 * [graphicsLayer] and [Canvas] draw scopes while offscreen-compositing the brand emblem.
 */
@Composable
fun SetupWizardIntroOverlay(
    isCompanion: Boolean,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {}
) {
    val bloomProgress = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val ringRotation = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            ringRotation.animateTo(
                targetValue = 260f,
                animationSpec = tween(durationMillis = WIZARD_INTRO_DURATION_MS.toInt(), easing = LinearEasing)
            )
        }
        launch {
            bloomProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_550, easing = CinematicEaseOut)
            )
        }
        launch {
            delay(680L)
            wordmarkAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = LinearOutSlowInEasing)
            )
        }
        delay(2_420L)
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 1_080, easing = CinematicEaseInOut)
        )
        if (!isCompanion) {
            onFinished()
        }
    }

    val primary = InfinityColors.NeonCyan
    val secondary = InfinityColors.CyberPurple
    val gold = InfinityColors.TrophyGold
    val palette = InfinityColors.PrismaticRibbonColors

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF03050B))
            .testTag(if (isCompanion) "wizard_intro_overlay_companion" else "wizard_intro_overlay_top")
    ) {
        // Expanding radial nebula glow + counter-rotating holographic rings + stardust (draw-phase only)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bloom = bloomProgress.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxR = size.minDimension * 0.54f

            // Ambient bloom halo
            val haloRadius = (maxR * (0.42f + bloom * 0.96f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.34f * bloom),
                        secondary.copy(alpha = 0.18f * bloom),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(cx, cy)
            )

            // Outer glowing bloom ring
            val ringRadius = maxR * (0.36f + bloom * 0.34f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(primary, secondary, gold.copy(alpha = 0.72f), primary),
                    center = Offset(cx, cy)
                ),
                radius = ringRadius,
                center = Offset(cx, cy),
                alpha = 0.56f * bloom,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Inner shimmering halo ring
            val innerRing = maxR * (0.24f + bloom * 0.22f)
            drawCircle(
                color = primary.copy(alpha = 0.30f * bloom),
                radius = innerRing,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // 12 orbital luminous dust points drifting outward smoothly
            val baseAngle = Math.toRadians(ringRotation.value.toDouble())
            for (i in 0 until 12) {
                val angle = baseAngle + (i * (Math.PI * 2.0 / 12.0))
                val dist = maxR * (0.26f + bloom * (0.36f + (i % 3) * 0.08f))
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist).toFloat()
                val dotR = (if (i % 2 == 0) 2.5.dp else 1.7.dp).toPx() * bloom
                drawCircle(
                    color = palette[i % palette.size].copy(alpha = 0.72f * bloom),
                    radius = dotR,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    val bloom = bloomProgress.value
                    val dissolveLift = 1f + (1f - overlayAlpha.value) * 0.05f
                    val s = (0.70f + bloom * 0.30f) * dissolveLift
                    scaleX = s
                    scaleY = s
                    alpha = (bloom * 1.45f).coerceIn(0f, 1f)
                }
        ) {
            InfinityBrandMark(
                width = if (isCompanion) 118.dp else 168.dp,
                height = if (isCompanion) 66.dp else 94.dp,
                accent = primary,
                showAmbientHalo = true,
                contentDescriptionText = "Infinity Launcher Ribbon Emblem"
            )
            Spacer(modifier = Modifier.height(if (isCompanion) 12.dp else 16.dp))
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = (1f - wordmarkAlpha.value) * 14f
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    InfinityStylizedWordmark(
                        letterHeight = if (isCompanion) 15.dp else 20.dp,
                        glowColor = primary
                    )
                    Text(
                        text = if (isCompanion) "COMPANION DISPLAY SYNCED" else "CONSOLE SETUP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            letterSpacing = 2.4.sp,
                            fontSize = if (isCompanion) 10.sp else 11.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextSecondary.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Synced Setup Wizard completion outro (~2.0s):
 * Smooth, zero-recomposition GPU glow bloom + slow velvet dissolve into Home.
 * Runs simultaneously across Display 0 and Display 1.
 */
@Composable
fun SetupWizardOutroOverlay(
    isCompanion: Boolean,
    modifier: Modifier = Modifier
) {
    val burstProgress = remember { Animatable(0f) }
    val fadeAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_750, easing = CinematicEaseOut)
            )
        }
        delay(520L)
        fadeAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 1_480, easing = CinematicEaseInOut)
        )
    }

    val primary = InfinityColors.NeonCyan
    val secondary = InfinityColors.CyberPurple
    val gold = InfinityColors.TrophyGold

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = fadeAlpha.value }
            .testTag(if (isCompanion) "wizard_outro_overlay_companion" else "wizard_outro_overlay_top")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = burstProgress.value
            val veilAlpha = (0.94f - p * 0.68f).coerceIn(0f, 0.94f)
            drawRect(color = Color(0xFF040711).copy(alpha = veilAlpha))

            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxR = size.maxDimension * 0.72f

            // Expanding radial light burst matching the Fmaj9 shimmer
            val burstR = (maxR * (0.14f + p * 0.96f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.42f * (1f - p)).coerceAtLeast(0f)),
                        primary.copy(alpha = (0.40f * (1f - p * 0.65f)).coerceAtLeast(0f)),
                        secondary.copy(alpha = (0.24f * (1f - p * 0.55f)).coerceAtLeast(0f)),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = burstR
                ),
                radius = burstR,
                center = Offset(cx, cy)
            )

            // Primary shockwave ring
            val waveR = maxR * (0.18f + p * 0.85f)
            drawCircle(
                brush = Brush.sweepGradient(listOf(primary, gold, secondary, primary), center = Offset(cx, cy)),
                radius = waveR,
                center = Offset(cx, cy),
                alpha = (1f - p).coerceIn(0f, 1f),
                style = Stroke(width = (4.5.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1f))
            )

            // Secondary harmonic shimmer ring
            val wave2R = maxR * (0.10f + p * 0.64f)
            drawCircle(
                color = gold.copy(alpha = (0.62f * (1f - p)).coerceIn(0f, 1f)),
                radius = wave2R,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Smoothly soaring GPU-cached Infinity Emblem into Home
        Box(
            modifier = Modifier.graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                val p = burstProgress.value
                val zoomScale = 0.90f + p * 0.44f
                scaleX = zoomScale
                scaleY = zoomScale
                alpha = (1f - p * 1.08f).coerceIn(0f, 1f)
            }
        ) {
            InfinityBrandMark(
                width = if (isCompanion) 108.dp else 152.dp,
                height = if (isCompanion) 60.dp else 84.dp,
                accent = primary,
                showAmbientHalo = true,
                contentDescriptionText = null
            )
        }
    }
}

/**
 * Smooth ~600ms dimmed OLED crossfade curtain with a morphing Dual↔Single handheld layout icon
 * whenever the user switches between Dual-Screen and Single-Screen modes.
 */
@Composable
fun ScreenModeTransitionOverlay(
    targetMode: ScreenMode?,
    modifier: Modifier = Modifier
) {
    var displayedMode by remember { mutableStateOf<ScreenMode?>(null) }
    val curtainAlpha = remember { Animatable(0f) }
    val morphProgress = remember { Animatable(0f) }

    LaunchedEffect(targetMode) {
        if (targetMode != null) {
            displayedMode = targetMode
            morphProgress.snapTo(0f)
            launch {
                morphProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = CinematicEaseOut)
                )
            }
            curtainAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing)
            )
        } else if (displayedMode != null) {
            curtainAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360, easing = CinematicEaseInOut)
            )
            displayedMode = null
        }
    }

    val activeMode = displayedMode ?: return
    val isTargetingDual = activeMode == ScreenMode.AUTO_DUAL
    val primary = InfinityColors.NeonCyan
    val secondary = InfinityColors.CyberPurple

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = curtainAlpha.value }
            .background(Color(0xFF04060D).copy(alpha = 0.92f))
            .testTag("screen_mode_transition_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                val s = 0.92f + morphProgress.value * 0.08f
                scaleX = s
                scaleY = s
            }
        ) {
            Canvas(modifier = Modifier.size(width = 112.dp, height = 84.dp)) {
                val p = morphProgress.value
                // Morph parameter: 0f = single wide screen, 1f = stacked dual screens
                val dualFactor = if (isTargetingDual) p else (1f - p)
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f

                // Soft glow behind the morphing display icon
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.28f),
                            secondary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(cx, cy)
                )

                val topW = size.width * (0.80f - dualFactor * 0.10f)
                val topH = size.height * (0.56f - dualFactor * 0.16f)
                val topY = cy - topH * 0.5f - dualFactor * (size.height * 0.19f)
                val cr = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                val strokeW = 2.dp.toPx()

                // Primary display panel
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF152038), Color(0xFF0A101E)),
                        startY = topY,
                        endY = topY + topH
                    ),
                    topLeft = Offset(cx - topW * 0.5f, topY),
                    size = Size(topW, topH),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(primary, secondary)),
                    topLeft = Offset(cx - topW * 0.5f, topY),
                    size = Size(topW, topH),
                    cornerRadius = cr,
                    style = Stroke(width = strokeW)
                )

                // Secondary companion panel emerging/retracting cleanly beneath
                if (dualFactor > 0.04f) {
                    val botW = topW * 0.68f
                    val botH = size.height * 0.30f * dualFactor
                    val botY = topY + topH + 7.dp.toPx() * dualFactor
                    val botCr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    drawRoundRect(
                        color = Color(0xFF0E1629).copy(alpha = dualFactor),
                        topLeft = Offset(cx - botW * 0.5f, botY),
                        size = Size(botW, botH),
                        cornerRadius = botCr
                    )
                    drawRoundRect(
                        color = primary.copy(alpha = 0.82f * dualFactor),
                        topLeft = Offset(cx - botW * 0.5f, botY),
                        size = Size(botW, botH),
                        cornerRadius = botCr,
                        style = Stroke(width = strokeW * 0.9f)
                    )
                }
            }

            Text(
                text = if (isTargetingDual) "DUAL-SCREEN MODE" else "SINGLE-SCREEN MODE",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = InfinityDisplayFont,
                    letterSpacing = 2.2.sp,
                    fontSize = 11.5.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
        }
    }
}
