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
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
                    val p = revealProgress.value
                    val lift = 1f + (1f - overlayAlpha.value) * 0.03f
                    val s = (0.88f + p * 0.12f) * lift
                    scaleX = s
                    scaleY = s
                    alpha = (p * 1.35f).coerceIn(0f, 1f)
                }
        ) {
            InfinityFullLogoLockup(
                width = if (isCompanion) 168.dp else 248.dp,
                showAmbientHalo = false,
                contentDescriptionText = "Infinity"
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
 * Driven from a single shared monotonic [startElapsedMs] clock so Top and Bottom screens stay
 * phase-locked across independent Compose UI trees. Top renders the Infinity logo bloom;
 * Bottom mirrors the synced cyan-to-mint glow pulse wave only (no duplicate logo).
 */
@Composable
fun SetupWizardOutroOverlay(
    isCompanion: Boolean,
    startElapsedMs: Long = 0L,
    modifier: Modifier = Modifier
) {
    val fallbackStartMs = remember(startElapsedMs) {
        if (startElapsedMs > 0L) startElapsedMs
        else runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
    }
    var bloomProgress by remember(fallbackStartMs) { mutableFloatStateOf(0f) }
    var fadeAlpha by remember(fallbackStartMs) { mutableFloatStateOf(1f) }

    LaunchedEffect(fallbackStartMs) {
        while (true) {
            withFrameNanos {
                val now = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(fallbackStartMs)
                val elapsed = (now - fallbackStartMs).coerceAtLeast(0L)
                val bloomLinear = (elapsed.toFloat() / 1_700f).coerceIn(0f, 1f)
                bloomProgress = CinematicEaseOut.transform(bloomLinear)
                val fadeLinear = ((elapsed - 520L).coerceAtLeast(0L).toFloat() / 1_480f).coerceIn(0f, 1f)
                fadeAlpha = (1f - CinematicEaseInOut.transform(fadeLinear)).coerceIn(0f, 1f)
            }
            if (fadeAlpha <= 0.001f && bloomProgress >= 0.999f) break
        }
    }

    val cyan = InfinityColors.ElectricCyan
    val mint = OutroBloomMint

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .graphicsLayer { alpha = fadeAlpha }
            .testTag(if (isCompanion) "wizard_outro_overlay_companion" else "wizard_outro_overlay_top")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = bloomProgress
            val veilAlpha = (0.94f - p * 0.72f).coerceIn(0f, 0.94f)
            drawRect(color = InfinityColors.ObsidianBase.copy(alpha = veilAlpha))

            val cx = size.width * 0.5f
            val cy = if (isCompanion) size.height * 0.22f else size.height * 0.5f
            val maxR = size.maxDimension * if (isCompanion) 0.92f else 0.78f

            // Smooth cyan-to-mint radial bloom opening straight into Local Library
            val bloomR = (maxR * (0.16f + p * 0.98f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = ((if (isCompanion) 0.18f else 0.28f) * (1f - p)).coerceAtLeast(0f)),
                        cyan.copy(alpha = ((if (isCompanion) 0.36f else 0.42f) * (1f - p * 0.58f)).coerceAtLeast(0f)),
                        mint.copy(alpha = ((if (isCompanion) 0.26f else 0.30f) * (1f - p * 0.52f)).coerceAtLeast(0f)),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = bloomR
                ),
                radius = bloomR,
                center = Offset(cx, cy)
            )

            // Cross-hinge glow bridge linking Display 0 bottom edge into Display 1 top edge
            val hingeY = if (isCompanion) -size.height * 0.04f else size.height * 1.04f
            val hingeR = (size.width * (0.42f + p * 0.52f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = (0.34f * (1f - p * 0.55f)).coerceAtLeast(0f)),
                        mint.copy(alpha = (0.20f * (1f - p * 0.55f)).coerceAtLeast(0f)),
                        Color.Transparent
                    ),
                    center = Offset(cx, hingeY),
                    radius = hingeR
                ),
                radius = hingeR,
                center = Offset(cx, hingeY)
            )

            // Refined cyan-to-mint whisper bloom halo ring
            val ringR = (maxR * (0.14f + p * 0.72f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(cyan, mint, cyan),
                    center = Offset(cx, cy)
                ),
                radius = ringR,
                center = Offset(cx, cy),
                alpha = ((if (isCompanion) 0.42f else 0.55f) * (1f - p)).coerceIn(0f, 0.55f),
                style = Stroke(width = (2.5.dp.toPx() * (1f - p * 0.5f)).coerceAtLeast(1f))
            )
        }

        // Top screen shows the Infinity emblem blooming; Bottom screen mirrors the glow pulse wave only
        if (!isCompanion) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val p = bloomProgress
                    val zoomScale = 0.94f + p * 0.34f
                    scaleX = zoomScale
                    scaleY = zoomScale
                    alpha = (1f - p * 1.12f).coerceIn(0f, 1f)
                }
            ) {
                InfinityBrandMark(
                    width = 148.dp,
                    height = 76.dp,
                    accent = cyan,
                    showAmbientHalo = false,
                    contentDescriptionText = null
                )
            }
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
        // Full-screen ambient radial glow behind the morphing icon (never clipped by tight icon bounds)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.47f
            val glowR = (size.minDimension * 0.55f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.20f),
                        secondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(cx, cy)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.graphicsLayer {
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
