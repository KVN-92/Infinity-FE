package com.infinityfe.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.ui.components.ConsoleCard
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityTheme
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

@Preview(
    name = "AYN Thor Top 6.0\" (1920x1080 16:9)",
    device = "spec:width=1920px,height=1080px,dpi=420,orientation=landscape",
    showBackground = true,
    backgroundColor = 0xFF000000
)
annotation class ThorTopPreview

@Preview(
    name = "AYN Thor Bottom 3.92\" (1240x1080 31:27)",
    device = "spec:width=1240px,height=1080px,dpi=420,orientation=landscape",
    showBackground = true,
    backgroundColor = 0xFF000000
)
annotation class ThorBottomPreview

@ThorTopPreview
@ThorBottomPreview
annotation class ThorDualPreviews

@ThorDualPreviews
@Composable
private fun ThorScreenChromePreview() {
    InfinityTheme {
        ProvideThorDisplayMetrics {
            val metrics = LocalThorDisplayMetrics.current
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InfinityColors.OledBlack)
            ) {
                StatusHudBar(
                    activeSection = FrontendSection.LOCAL_LIBRARY,
                    onSelectSection = {},
                    telemetry = DeviceTelemetry(
                        batteryPercent = 88,
                        isCharging = false,
                        clockText = "12:00"
                    ),
                    isDualScreen = true,
                    isSplitPreview = false
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${metrics.widthDp}x${metrics.heightDp} dp • ${metrics.screenClass.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = InfinityColors.TextSecondary
                        )
                        ConsoleCard(
                            console = ConsoleTileInfo(
                                id = "snes",
                                displayName = "Super Nintendo Entertainment System",
                                shortName = "SNES",
                                manufacturer = "Nintendo",
                                releaseYear = 1990,
                                accentHex = "#8B5CF6",
                                gameCount = 42,
                                totalPlaytimeSeconds = 7200L,
                                usesDualScreen = false,
                                previewCovers = emptyList(),
                                kind = ConsoleTileKind.ROM_PLATFORM
                            ),
                            isSelected = true,
                            onClick = {},
                            modifier = Modifier.width(metrics.carouselCardWidthDp.dp)
                        )
                    }
                }
            }
        }
    }
}
