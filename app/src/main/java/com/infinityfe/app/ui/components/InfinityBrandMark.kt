package com.infinityfe.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.infinityfe.app.R
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor

private val BrandHaloViolet = Color(0xFFA855F7)
private val BrandHaloCyan = Color(0xFF00E5FF)

/**
 * Compact emblem-only Infinity Launcher mark (`img_infinity_logo_emblem.png`):
 * glossy purple-to-cyan 3D Infinity loop with silver inner dual-screen brackets.
 * Used in the top-left HUD, Start navigation menu header, wizard top bar, and outro bloom.
 */
@Composable
fun InfinityBrandMark(
    modifier: Modifier = Modifier,
    width: Dp = 32.dp,
    height: Dp = 17.dp,
    @Suppress("UNUSED_PARAMETER") accent: Color = LocalAccentColor.current,
    showAmbientHalo: Boolean = false,
    contentDescriptionText: String? = "Infinity Launcher"
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = width, height = height)
            .then(
                if (showAmbientHalo) {
                    Modifier.drawBehind {
                        val radius = (maxOf(size.width, size.height) * 0.85f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BrandHaloViolet.copy(alpha = 0.22f),
                                    BrandHaloCyan.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = radius
                            ),
                            radius = radius,
                            center = Offset(size.width * 0.5f, size.height * 0.5f)
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_infinity_logo_emblem),
            contentDescription = contentDescriptionText,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Hero full brand lockup (`img_infinity_logo_lockup.png`):
 * glossy purple-to-cyan 3D Infinity emblem + silver inner brackets + white `INFINITY LAUNCHER` wordmark.
 * Featured on Startup Wizard Opening Cinematic, Step 1 Welcome, and Settings -> About.
 */
@Composable
fun InfinityFullLogoLockup(
    modifier: Modifier = Modifier,
    width: Dp = 216.dp,
    showAmbientHalo: Boolean = true,
    haloAlpha: Float = 0.24f,
    contentDescriptionText: String? = "Infinity Launcher"
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(width)
            .aspectRatio(1024f / 840f)
            .then(
                if (showAmbientHalo && haloAlpha > 0.005f) {
                    Modifier.drawBehind {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.36f
                        val radius = (size.width * 0.68f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BrandHaloViolet.copy(alpha = haloAlpha.coerceIn(0f, 0.42f)),
                                    BrandHaloCyan.copy(alpha = (haloAlpha * 0.65f).coerceIn(0f, 0.30f)),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = radius
                            ),
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_infinity_logo_lockup),
            contentDescription = contentDescriptionText,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun InfinityStylizedWordmark(
    modifier: Modifier = Modifier,
    letterHeight: Dp = 12.dp,
    color: Color = Color.White,
    @Suppress("UNUSED_PARAMETER") glowColor: Color = InfinityColors.SteamWhite,
    contentDescriptionText: String? = "Infinity Launcher"
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { (letterHeight * 0.96f).toSp() }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.semantics {
            if (contentDescriptionText != null) {
                contentDescription = contentDescriptionText
            }
        }
    ) {
        Text(
            text = "INFINITY LAUNCHER",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = InfinityDisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp,
                letterSpacing = 0.09.em,
                color = color
            )
        )
    }
}

/**
 * Compact Infinity emblem paired optionally with the Orbitron wordmark.
 */
@Composable
fun InfinityBrandWordmark(
    compact: Boolean = false,
    accent: Color = LocalAccentColor.current,
    showWordmark: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp),
        modifier = modifier
    ) {
        InfinityBrandMark(
            width = if (compact) 28.dp else 32.dp,
            height = if (compact) 15.dp else 17.dp,
            accent = accent
        )
        if (showWordmark) {
            InfinityStylizedWordmark(
                letterHeight = if (compact) 10.5.dp else 11.5.dp,
                glowColor = accent
            )
        }
    }
}
