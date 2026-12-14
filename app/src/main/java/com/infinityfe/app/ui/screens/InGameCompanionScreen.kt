package com.infinityfe.app.ui.screens

import android.net.Uri
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.InfinityApplication
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.WalkthroughGuideEntry
import com.infinityfe.app.display.ActiveGameSession
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun InGameCompanionScreen(
    session: ActiveGameSession,
    telemetry: DeviceTelemetry,
    isBlackout: Boolean,
    onToggleBlackout: () -> Unit,
    onSaveNotes: (Long, String) -> Unit,
    onEndSession: () -> Unit,
    modifier: Modifier = Modifier,
    inputMode: InputMode = InputMode.CONTROLLER,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onTogglePause: () -> Unit = {},
    onHeartbeat: () -> Unit = {},
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    tabIndex: Int = 0,
    onSelectTab: (Int) -> Unit = {},
    raDetail: com.infinityfe.app.retroachievements.RaGameDetail? = null,
    plannedAchievementIds: Set<Int> = emptySet(),
    referenceImagePathsRaw: String? = null,
    matchedScreenshots: List<String> = emptyList(),
    onAttachReferenceImage: ((Uri) -> Unit)? = null,
    walkthroughGuide: WalkthroughGuideEntry? = null,
    onPickWalkthroughGuide: ((Uri) -> Unit)? = null,
    onClearWalkthroughGuide: (() -> Unit)? = null,
    onUpdateWalkthroughScroll: ((Int) -> Unit)? = null,
    activeChildProfile: com.infinityfe.app.data.prefs.ChildProfileConfig? = null,
    childPlaytimeStatus: com.infinityfe.app.domain.ChildPlaytimeStatus? = null
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val isCompact = metrics.isCompactHeight
    val isControllerMode = inputMode == InputMode.CONTROLLER
    val context = LocalContext.current
    val hardwareMonitor = remember(context) {
        (context.applicationContext as? InfinityApplication)?.container?.deviceTelemetryMonitor
    }
    var sampledTelemetry by remember(hardwareMonitor) { mutableStateOf<DeviceTelemetry?>(null) }
    LaunchedEffect(hardwareMonitor, isBlackout) {
        if (hardwareMonitor != null && !isBlackout) {
            hardwareMonitor.observeLiveHardwareTelemetry(intervalMs = 5_000L).collect { sample ->
                sampledTelemetry = sample
            }
        }
    }
    val liveTelemetry = sampledTelemetry ?: telemetry
    var elapsedSec by remember(
        session.gameId,
        session.isPaused,
        session.accumulatedActiveSeconds,
        session.lastResumedElapsedMs,
        session.lastResumedWallMs
    ) {
        val wallNow = System.currentTimeMillis()
        val elapsedNow = runCatching { SystemClock.elapsedRealtime() }
            .getOrDefault(0L)
            .let { if (it > 0L) it else wallNow }
        mutableLongStateOf(
            session.currentActiveSeconds(nowElapsedMs = elapsedNow, nowWallMs = wallNow)
        )
    }

    LaunchedEffect(
        session.gameId,
        session.isPaused,
        session.accumulatedActiveSeconds,
        session.lastResumedElapsedMs,
        session.lastResumedWallMs
    ) {
        while (true) {
            val wallNow = System.currentTimeMillis()
            val elapsedNow = runCatching { SystemClock.elapsedRealtime() }
                .getOrDefault(0L)
                .let { if (it > 0L) it else wallNow }
            elapsedSec = session.currentActiveSeconds(nowElapsedMs = elapsedNow, nowWallMs = wallNow)
            delay(1000L)
        }
    }

    LaunchedEffect(session.gameId, session.isPaused) {
        if (!session.isPaused) {
            while (true) {
                delay(30_000L)
                onHeartbeat()
            }
        }
    }

    if (isBlackout) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(InfinityColors.OledBlack)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onToggleBlackout() })
                }
                .testTag("in_game_companion_blackout"),
            contentAlignment = Alignment.Center
        ) {
            // Pure #000000 OLED Blackout — single tap anywhere (or press Start) to wake
        }
        return
    }

    var notesDraft by remember(session.gameId, session.notes) { mutableStateOf(session.notes) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.ObsidianBase)
            .padding(if (isCompact) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
    ) {
        // Companion Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InfinityColors.ObsidianCapsule,
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = InfinityColors.TextSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = formatDurationTimer(elapsedSec),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InfinityMonoFont,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
                if (session.isPaused) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.Warning.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, InfinityColors.Warning.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Paused",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.Warning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ConsoleOsActionButton(
                    label = if (session.isPaused) "Resume" else "Pause",
                    leadingIcon = if (session.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    accent = accent,
                    primary = false,
                    compact = true,
                    onClick = onTogglePause
                )
                ConsoleOsActionButton(
                    label = "OLED Off",
                    leadingIcon = Icons.Rounded.DarkMode,
                    accent = InfinityColors.SteamSteel,
                    primary = false,
                    compact = true,
                    onClick = onToggleBlackout
                )
                ConsoleOsActionButton(
                    label = "End",
                    leadingIcon = Icons.Rounded.StopCircle,
                    accent = InfinityColors.Danger,
                    primary = false,
                    compact = true,
                    onClick = onEndSession
                )
            }
        }

        // Active Game Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.GlassSurfaceTop,
            border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(if (isCompact) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val art = artworkModel(session.coverArtPath ?: session.heroArtPath)
                if (art != null) {
                    AsyncImage(
                        model = art,
                        contentDescription = session.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(if (isCompact) 46.dp else 58.dp)
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(7.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.platformName,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = session.title,
                        style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = session.emulatorName,
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Live Telemetry Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TelemetryTile(
                icon = if (liveTelemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                label = "Battery",
                value = "${liveTelemetry.batteryPercent}%",
                compact = isCompact,
                modifier = Modifier.weight(1f)
            )
            TelemetryTile(
                icon = Icons.Rounded.Thermostat,
                label = "Temp",
                value = if (liveTelemetry.batteryTempCelsius > 0f) String.format(Locale.US, "%.1f°C", liveTelemetry.batteryTempCelsius) else "—",
                isHot = liveTelemetry.batteryTempCelsius >= 70f,
                compact = isCompact,
                modifier = Modifier.weight(1f)
            )
            TelemetryTile(
                icon = Icons.Rounded.Memory,
                label = "Memory",
                value = if (liveTelemetry.ramTotalMb > 0L) "${liveTelemetry.ramUsedMb / 1024} / ${liveTelemetry.ramTotalMb / 1024} GB" else "—",
                compact = isCompact,
                modifier = Modifier.weight(1f)
            )
        }

        // 3-Tab Power Workspace (Trophies | Map & Guide | Notes) + Quick Brightness/Volume/Media + Child Mode View
        InGameCompanionPowerWorkspace(
            session = session,
            telemetry = liveTelemetry,
            tabIndex = tabIndex,
            onSelectTab = onSelectTab,
            raDetail = raDetail,
            plannedAchievementIds = plannedAchievementIds,
            referenceImagePathsRaw = referenceImagePathsRaw,
            matchedScreenshots = matchedScreenshots,
            notesDraft = notesDraft,
            onNotesDraftChange = { notesDraft = it },
            onSaveNotes = { onSaveNotes(session.gameId, notesDraft) },
            onAttachReferenceImage = onAttachReferenceImage,
            walkthroughGuide = walkthroughGuide,
            onPickWalkthroughGuide = onPickWalkthroughGuide,
            onClearWalkthroughGuide = onClearWalkthroughGuide,
            onUpdateWalkthroughScroll = onUpdateWalkthroughScroll,
            activeChildProfile = activeChildProfile,
            childPlaytimeStatus = childPlaytimeStatus,
            onEndSession = onEndSession,
            isCompact = isCompact,
            buttonGlyphStyle = buttonGlyphStyle,
            activeTextEditId = activeTextEditId,
            onBeginTextEdit = onBeginTextEdit,
            onEndTextEdit = onEndTextEdit,
            onTouchInput = onTouchInput,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        if (isControllerMode) {
            val glyphGeneration = if (buttonGlyphStyle == com.infinityfe.app.ui.theme.LocalButtonGlyphStyle.current) {
                com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration.current
            } else {
                ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
            }
            val glyphs = buttonGlyphsFor(glyphGeneration)
            ButtonPromptBar(
                prompts = listOf(
                    ButtonPrompt(glyphs.favorite, if (session.isPaused) "Resume" else "Pause"),
                    ButtonPrompt("Start", "OLED Off"),
                    ButtonPrompt(glyphs.back, "End Session")
                )
            )
        }
    }
}

@Composable
private fun TelemetryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isHot: Boolean = false,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.GlassSurfaceTop,
        border = BorderStroke(
            width = 1.dp,
            color = if (isHot) InfinityColors.Danger else InfinityColors.HairlineBorder
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 5.dp else 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isHot) InfinityColors.Danger else InfinityColors.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isHot) InfinityColors.Danger else InfinityColors.TextPrimary
                )
            }
        }
    }
}
