package com.infinityfe.app.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.computeThorDisplayMetrics

val LocalThorDisplayMetrics = staticCompositionLocalOf {
    computeThorDisplayMetrics(widthDp = 731, heightDp = 411)
}

fun TextStyle.scale(factor: Float): TextStyle {
    if (factor == 1f) return this
    val newFontSize = (fontSize.value * factor).sp
    val newLineHeight = if (lineHeight.value > 0) (lineHeight.value * factor).sp else lineHeight
    return copy(fontSize = newFontSize, lineHeight = newLineHeight)
}

fun Typography.scale(factor: Float): Typography {
    if (factor == 1f) return this
    return copy(
        displayLarge = displayLarge.scale(factor),
        displayMedium = displayMedium.scale(factor),
        displaySmall = displaySmall.scale(factor),
        headlineLarge = headlineLarge.scale(factor),
        headlineMedium = headlineMedium.scale(factor),
        headlineSmall = headlineSmall.scale(factor),
        titleLarge = titleLarge.scale(factor),
        titleMedium = titleMedium.scale(factor),
        titleSmall = titleSmall.scale(factor),
        bodyLarge = bodyLarge.scale(factor),
        bodyMedium = bodyMedium.scale(factor),
        bodySmall = bodySmall.scale(factor),
        labelLarge = labelLarge.scale(factor),
        labelMedium = labelMedium.scale(factor),
        labelSmall = labelSmall.scale(factor)
    )
}

@Composable
fun ProvideThorDisplayMetrics(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = computeThorDisplayMetrics(
            widthDp = maxWidth.value.toInt(),
            heightDp = maxHeight.value.toInt()
        )
        val currentTypography = MaterialTheme.typography
        val typographyScale = UiTokens.typographyScale(metrics)
        val scaledTypography = remember(currentTypography, typographyScale) {
            if (typographyScale == 1f) currentTypography else currentTypography.scale(typographyScale)
        }
        CompositionLocalProvider(LocalThorDisplayMetrics provides metrics) {
            MaterialTheme(
                typography = scaledTypography,
                content = content
            )
        }
    }
}
