package com.infinityfe.app.ui.screens

import android.net.Uri
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.StopCircle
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun InGameCompanionScreen(
    session: ActiveGameSession,
    telemetry: DeviceTelemetry,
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
    val secondaryAccent = LocalSecondaryAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val isCompact = metrics.isCompactHeight
    val isControllerMode = inputMode == InputMode.CONTROLLER
    val context = LocalContext.current
    val hardwareMonitor = remember(context) {
        (context.applicationContext as? InfinityApplication)?.container?.deviceTelemetryMonitor
    }
    var sampledTelemetry by remember(hardwareMonitor) { mutableStateOf<DeviceTelemetry?>(null) }
    LaunchedEffect(hardwareMonitor) {
        if (hardwareMonitor != null) {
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

    var notesDraft by remember(session.gameId, session.notes) { mutableStateOf(session.notes) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(
                accent = accent,
                secondaryAccent = secondaryAccent,
                topGlowStrength = 0.14f
            )
    ) {
        // 1. Flush Active Session Header Row (Mini Cover + Title/Emulator + Session Timer + Pause/End)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (isCompact) 6.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val art = artworkModel(session.coverArtPath ?: session.heroArtPath)
            if (art != null) {
                AsyncImage(
                    model = art,
                    contentDescription = session.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(if (isCompact) 36.dp else 44.dp)
                        .aspectRatio(0.76f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(InfinityColors.ObsidianElevated)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${session.platformName} · ${session.emulatorName}".uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (session.isPaused) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InfinityColors.Warning.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, InfinityColors.Warning.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = "PAUSED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 10.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.Warning,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (isCompact) 17.sp else 18.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Tabular Session Timer
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = formatDurationTimer(elapsedSec),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 14.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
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
                    label = "End",
                    leadingIcon = Icons.Rounded.StopCircle,
                    accent = InfinityColors.Danger,
                    primary = false,
                    compact = true,
                    onClick = onEndSession
                )
            }
        }

        FramelessHairlineDivider(accent = accent, alpha = 0.09f)

        // 2. Unboxed Monospace Live Session Telemetry Strip
        val isTempHot = liveTelemetry.batteryTempCelsius >= 70f
        FramelessHairlineStatStrip(
            stats = listOf(
                Triple(
                    "BATTERY",
                    "${liveTelemetry.batteryPercent}%${if (liveTelemetry.isCharging) " ⚡" else ""}",
                    if (liveTelemetry.isCharging) InfinityColors.DownloadsSecondary else null
                ),
                Triple(
                    "TEMP",
                    if (liveTelemetry.batteryTempCelsius > 0f) {
                        String.format(Locale.US, "%.1f°C", liveTelemetry.batteryTempCelsius)
                    } else "—",
                    if (isTempHot) InfinityColors.Danger else null
                ),
                Triple(
                    "MEMORY",
                    if (liveTelemetry.ramTotalMb > 0L) {
                        "${liveTelemetry.ramUsedMb / 1024} / ${liveTelemetry.ramTotalMb / 1024} GB"
                    } else "—",
                    null
                ),
                Triple(
                    "EST. PLAYTIME",
                    estimateRemainingBatteryPlaytimeLabel(liveTelemetry),
                    accent
                )
            ),
            compact = true,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
        FramelessHairlineDivider(alpha = 0.07f)

        // 3. Flush 3-Tab Power Workspace (Trophies | Map & Guide | Notes) + Quick Brightness/Volume/Media + Child Mode View
        InGameCompanionPowerWorkspace(
            session = session,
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
                    ButtonPrompt(glyphs.back, "End Session")
                )
            )
        }
    }
}
