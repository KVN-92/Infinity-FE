package com.infinityfe.app.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.infinityfe.app.display.computeThorDisplayMetrics

val LocalThorDisplayMetrics = staticCompositionLocalOf {
    computeThorDisplayMetrics(widthDp = 731, heightDp = 411)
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
        CompositionLocalProvider(LocalThorDisplayMetrics provides metrics) {
            content()
        }
    }
}
