package com.infinityfe.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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

const val WIZARD_INTRO_DURATION_MS: Long = 3_500L
const val WIZARD_OUTRO_DURATION_MS: Long = 2_000L
const val SCREEN_MODE_TRANSITION_DURATION_MS: Long = 620L

private val CinematicEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val CinematicEaseInOut = CubicBezierEasing(0.37f, 0f, 0.22f, 1f)
private val IntroLogoViolet = Color(0xFFA855F7)
private val OutroBloomMint = Color(0xFF34D399)

/**
 * First-launch / wizard-entry cinematic overlay (~3.5s):
 * Minimalist glowing full Infinity Launcher lockup rising over deep matte slate (`#080A0E`)
 * with zero orbital particle clutter. All animated properties run in draw/graphicsLayer phases.
 */
@Composable
fun SetupWizardIntroOverlay(
    isCompanion: Boolean,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {}
) {
    val revealProgress = remember { Animatable(0f) }
    val captionAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_450, easing = CinematicEaseOut)
            )
        }
        launch {
            delay(620L)
            captionAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = LinearOutSlowInEasing)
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

    val cyan = InfinityColors.ElectricCyan

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(InfinityColors.ObsidianBase)
            .testTag(if (isCompanion) "wizard_intro_overlay_companion" else "wizard_intro_overlay_top")
    ) {
        // Minimalist breathing violet-to-cyan radial pool + cross-hinge light kiss
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = revealProgress.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.46f
            val haloRadius = (size.minDimension * (0.48f + p * 0.42f)).coerceAtLeast(1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IntroLogoViolet.copy(alpha = 0.24f * p),
                        cyan.copy(alpha = 0.14f * p),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(cx, cy)
            )

            // Shared hinge ambient glow linking Display 0 bottom edge into Display 1 top edge
            val hingeY = if (isCompanion) -size.height * 0.04f else size.height * 1.04f
            val hingeRadius = (size.width * 0.62f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = 0.16f * p),
                        IntroLogoViolet.copy(alpha = 0.08f * p),
                        Color.Transparent
                    ),
                    center = Offset(cx, hingeY),
                    radius = hingeRadius
                ),
                radius = hingeRadius,
                center = Offset(cx, hingeY)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    val p = revealProgress.value
                    val lift = 1f + (1f - overlayAlpha.value) * 0.03f
                    val s = (0.86f + p * 0.14f) * lift
                    scaleX = s
                    scaleY = s
                    alpha = (p * 1.35f).coerceIn(0f, 1f)
                }
        ) {
            InfinityFullLogoLockup(
                width = if (isCompanion) 168.dp else 256.dp,
                showAmbientHalo = true,
                haloAlpha = 0.28f,
                contentDescriptionText = "Infinity Launcher"
            )
            Spacer(modifier = Modifier.height(if (isCompanion) 12.dp else 18.dp))
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = captionAlpha.value
                    translationY = (1f - captionAlpha.value) * 10f
                }
            ) {
                Text(
                    text = if (isCompanion) "COMPANION DISPLAY SYNCED" else "CONSOLE SETUP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        letterSpacing = 2.6.sp,
                        fontSize = if (isCompanion) 9.5.sp else 11.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextSecondary.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Synced Setup Wizard completion outro (~2.0s):
 * Smooth cyan-to-mint radial bloom dissolving cleanly into your game library across both screens.
 */
@Composable
fun SetupWizardOutroOverlay(
    isCompanion: Boolean,
    modifier: Modifier = Modifier
) {
    val bloomProgress = remember { Animatable(0f) }
    val fadeAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            bloomProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_700, easing = CinematicEaseOut)
            )
        }
        delay(520L)
        fadeAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 1_480, easing = CinematicEaseInOut)
        )
    }

    val cyan = InfinityColors.ElectricCyan
    val mint = OutroBloomMint

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = fadeAlpha.value }
            .testTag(if (isCompanion) "wizard_outro_overlay_companion" else "wizard_outro_overlay_top")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = bloomProgress.value
            val veilAlpha = (0.94f - p * 0.72f).coerceIn(0f, 0.94f)
            drawRect(color = InfinityColors.ObsidianBase.copy(alpha = veilAlpha))

            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxR = size.maxDimension * 0.78f

            // Smooth cyan-to-mint radial bloom opening straight into Local Library
            val bloomR = (maxR * (0.16f + p * 0.98f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.28f * (1f - p)).coerceAtLeast(0f)),
                        cyan.copy(alpha = (0.42f * (1f - p * 0.58f)).coerceAtLeast(0f)),
                        mint.copy(alpha = (0.30f * (1f - p * 0.52f)).coerceAtLeast(0f)),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = bloomR
                ),
                radius = bloomR,
                center = Offset(cx, cy)
            )

            // Single refined cyan-to-mint whisper bloom halo ring
            val ringR = (maxR * (0.14f + p * 0.72f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(cyan, mint, cyan),
                    center = Offset(cx, cy)
                ),
                radius = ringR,
                center = Offset(cx, cy),
                alpha = (0.55f * (1f - p)).coerceIn(0f, 0.55f),
                style = Stroke(width = (2.5.dp.toPx() * (1f - p * 0.5f)).coerceAtLeast(1f))
            )
        }

        // Compact Infinity emblem gliding softly into the library
        Box(
            modifier = Modifier.graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                val p = bloomProgress.value
                val zoomScale = 0.94f + p * 0.34f
                scaleX = zoomScale
                scaleY = zoomScale
                alpha = (1f - p * 1.12f).coerceIn(0f, 1f)
            }
        ) {
            InfinityBrandMark(
                width = if (isCompanion) 104.dp else 148.dp,
                height = if (isCompanion) 54.dp else 76.dp,
                accent = cyan,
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
    val primary = InfinityColors.ElectricCyan
    val secondary = OutroBloomMint

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = curtainAlpha.value }
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.94f))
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
                val dualFactor = if (isTargetingDual) p else (1f - p)
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.24f),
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
                    fontSize = 11.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
        }
    }
}
