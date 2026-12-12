package com.infinityfe.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

const val WIZARD_INTRO_DURATION_MS: Long = 2_000L
const val WIZARD_OUTRO_DURATION_MS: Long = 980L

/**
 * First-launch / wizard-entry cinematic overlay (~2.0s):
 * Glowing Infinity ribbon emblem blooms from obsidian darkness, illuminates the wordmark,
 * and smoothly dissolves into the Welcome screen. Runs synchronously across Display 0 & Display 1.
 */
@Composable
fun SetupWizardIntroOverlay(
    isCompanion: Boolean,
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bloomProgress = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val ringRotation = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            ringRotation.animateTo(
                targetValue = 210f,
                animationSpec = tween(durationMillis = WIZARD_INTRO_DURATION_MS.toInt(), easing = LinearEasing)
            )
        }
        launch {
            bloomProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(360L)
            wordmarkAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        delay(1_380L)
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
        )
        if (!isCompanion) {
            onFinished()
        }
    }

    val primary = InfinityColors.NeonCyan
    val secondary = InfinityColors.CyberPurple
    val bloom = bloomProgress.value
    val dissolveLift = 1f + (1f - overlayAlpha.value) * 0.06f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF03050B))
            .testTag(if (isCompanion) "wizard_intro_overlay_companion" else "wizard_intro_overlay_top")
    ) {
        // Expanding radial nebula glow + counter-rotating holographic rings + stardust
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxR = size.minDimension * 0.52f

            // Ambient bloom halo
            val haloRadius = (maxR * (0.45f + bloom * 0.95f)).coerceAtLeast(1f)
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
            val ringRadius = maxR * (0.38f + bloom * 0.32f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(primary, secondary, InfinityColors.TrophyGold.copy(alpha = 0.7f), primary),
                    center = Offset(cx, cy)
                ),
                radius = ringRadius,
                center = Offset(cx, cy),
                alpha = 0.55f * bloom,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Inner shimmering halo ring
            val innerRing = maxR * (0.26f + bloom * 0.20f)
            drawCircle(
                color = primary.copy(alpha = 0.28f * bloom),
                radius = innerRing,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // 12 orbital luminous dust points blooming outward
            val baseAngle = Math.toRadians(ringRotation.value.toDouble())
            val palette = InfinityColors.PrismaticRibbonColors
            for (i in 0 until 12) {
                val angle = baseAngle + (i * (Math.PI * 2.0 / 12.0))
                val dist = maxR * (0.28f + bloom * (0.34f + (i % 3) * 0.08f))
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist).toFloat()
                val dotR = (if (i % 2 == 0) 2.6.dp else 1.8.dp).toPx() * bloom
                drawCircle(
                    color = palette[i % palette.size].copy(alpha = 0.75f * bloom),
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
                    val s = (0.62f + bloom * 0.38f) * dissolveLift
                    scaleX = s
                    scaleY = s
                }
        ) {
            InfinityBrandMark(
                width = if (isCompanion) 118.dp else 168.dp,
                height = if (isCompanion) 66.dp else 94.dp,
                accent = primary,
                showAmbientHalo = true,
                contentDescriptionText = "Infinity FE Ribbon Emblem"
            )
            Spacer(modifier = Modifier.height(if (isCompanion) 12.dp else 16.dp))
            Box(modifier = Modifier.graphicsLayer { alpha = wordmarkAlpha.value }) {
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
 * Synced Setup Wizard completion outro (~0.98s):
 * Radial glow burst + smooth scale zoom into Home matching the celebratory Fmaj9 outro chime.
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
                animationSpec = tween(durationMillis = 860, easing = FastOutSlowInEasing)
            )
        }
        delay(240L)
        fadeAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    val p = burstProgress.value
    val alpha = fadeAlpha.value
    val primary = InfinityColors.NeonCyan
    val secondary = InfinityColors.CyberPurple
    val gold = InfinityColors.TrophyGold

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { this.alpha = alpha }
            .background(Color(0xFF040711).copy(alpha = (1f - p * 0.72f).coerceIn(0f, 0.94f)))
            .testTag(if (isCompanion) "wizard_outro_overlay_companion" else "wizard_outro_overlay_top")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxR = size.maxDimension * 0.72f

            // Expanding radial light burst matching the Fmaj9 shimmer
            val burstR = (maxR * (0.14f + p * 0.96f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.45f * (1f - p)).coerceAtLeast(0f)),
                        primary.copy(alpha = (0.42f * (1f - p * 0.65f)).coerceAtLeast(0f)),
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
                style = Stroke(width = (5.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1f))
            )

            // Secondary harmonic shimmer ring
            val wave2R = maxR * (0.10f + p * 0.64f)
            drawCircle(
                color = gold.copy(alpha = (0.65f * (1f - p)).coerceIn(0f, 1f)),
                radius = wave2R,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Zooming Infinity Emblem soaring into Home
        Box(
            modifier = Modifier.graphicsLayer {
                val zoomScale = 0.88f + p * 0.54f
                scaleX = zoomScale
                scaleY = zoomScale
                this.alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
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
