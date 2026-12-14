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
import com.infinityfe.app.ui.theme.InfinityBrandWordmarkFont
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

private val BrandHaloViolet = Color(0xFFA855F7)
private val BrandHaloCyan = Color(0xFF00E5FF)

/**
 * Compact emblem-only Infinity mark (`img_infinity_logo_emblem.png`):
 * de-fringed glossy purple-to-cyan 3D Infinity loop with silver inner dual-screen brackets.
 * Used in the top-left HUD, Select page menu header, wizard top bar, and outro bloom.
 */
@Composable
fun InfinityBrandMark(
    modifier: Modifier = Modifier,
    width: Dp = 32.dp,
    height: Dp = 17.dp,
    @Suppress("UNUSED_PARAMETER") accent: Color = LocalAccentColor.current,
    showAmbientHalo: Boolean = false,
    contentDescriptionText: String? = "Infinity"
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = width, height = height)
            .then(
                if (showAmbientHalo) {
                    Modifier.drawBehind {
                        // Strictly bounded inside half-minDimension so offscreen/fade layers never clip a box edge
                        val radius = (minOf(size.width, size.height) * 0.49f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BrandHaloViolet.copy(alpha = 0.22f),
                                    BrandHaloCyan.copy(alpha = 0.12f),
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
 * Hero full brand lockup combining the freshly de-fringed 3D Infinity emblem PNG above
 * razor-sharp vector Orbitron `INFINITY` typography so scaling, fading, and transitions
 * remain 100% artifact-free at every resolution.
 */
@Composable
fun InfinityFullLogoLockup(
    modifier: Modifier = Modifier,
    width: Dp = 216.dp,
    showAmbientHalo: Boolean = false,
    haloAlpha: Float = 0.22f,
    contentDescriptionText: String? = "Infinity"
) {
    val density = LocalDensity.current
    val wordmarkFontSp = with(density) { (width * 0.142f).toSp() }
    val emblemWordmarkGap = (width * 0.055f).coerceIn(6.dp, 16.dp)

    androidx.compose.foundation.layout.Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(width)
            .semantics {
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                }
            }
            .then(
                if (showAmbientHalo && haloAlpha > 0.005f) {
                    Modifier.drawBehind {
                        // Strictly inside container bounds so animated/layered parents never crop a halo rectangle
                        val radius = (minOf(size.width, size.height) * 0.49f).coerceAtLeast(1f)
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.44f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BrandHaloViolet.copy(alpha = haloAlpha.coerceIn(0f, 0.34f)),
                                    BrandHaloCyan.copy(alpha = (haloAlpha * 0.62f).coerceIn(0f, 0.24f)),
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
            painter = painterResource(id = R.drawable.img_infinity_logo_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(width)
                .aspectRatio(788f / 413f)
        )
        androidx.compose.foundation.layout.Spacer(
            modifier = Modifier.size(width = 1.dp, height = emblemWordmarkGap)
        )
        Text(
            text = "INFINITY",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = InfinityBrandWordmarkFont,
                fontWeight = FontWeight.Bold,
                fontSize = wordmarkFontSp,
                lineHeight = wordmarkFontSp,
                letterSpacing = 0.24.em,
                color = InfinityColors.TextPrimary
            )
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
            text = "INFINITY",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = InfinityBrandWordmarkFont,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp,
                letterSpacing = 0.14.em,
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
