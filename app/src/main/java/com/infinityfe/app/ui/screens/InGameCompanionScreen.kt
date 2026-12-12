package com.infinityfe.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Memory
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import android.os.SystemClock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ActiveGameSession
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.infinityfe.app.InfinityApplication
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun InGameCompanionScreen(
    session: ActiveGameSession,
    telemetry: DeviceTelemetry,
    isBlackout: Boolean,
    inputMode: InputMode = InputMode.CONTROLLER,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onToggleBlackout: () -> Unit,
    onSaveNotes: (Long, String) -> Unit,
    onEndSession: () -> Unit,
    onTogglePause: () -> Unit = {},
    onHeartbeat: () -> Unit = {},
    activeTextEditId: String? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val isCompact = metrics.isCompactHeight
    val isControllerMode = inputMode == InputMode.CONTROLLER
    val context = LocalContext.current
    val hardwareMonitor = remember(context) {
        (context.applicationContext as? InfinityApplication)?.container?.deviceTelemetryMonitor
    }
    val liveTelemetry by produceState(initialValue = telemetry, hardwareMonitor) {
        if (hardwareMonitor != null) {
            hardwareMonitor.observeLiveHardwareTelemetry(intervalMs = 5_000L).collect { sample ->
                value = sample
            }
        }
    }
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
                    detectTapGestures(onDoubleTap = { onToggleBlackout() })
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = telemetry.clockText.ifBlank { formatDurationTimer(elapsedSec) },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    color = InfinityColors.TextMuted.copy(alpha = 0.45f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isControllerMode) {
                        "Pure Black Mode • Press Start or double-tap to wake"
                    } else {
                        "Pure Black Mode • Double-tap to wake screen"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextMuted.copy(alpha = 0.35f)
                )
            }
        }
        return
    }

    var notesDraft by remember(session.gameId, session.notes) { mutableStateOf(session.notes) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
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
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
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
                            text = "PAUSED",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.Warning,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "COMPANION HUD • IN-GAME",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        letterSpacing = 1.2.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }

            if (!isControllerMode) {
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
                        label = "Dim Screen",
                        leadingIcon = Icons.Rounded.DarkMode,
                        accent = accent,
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
        }

        // Active Game Card
        val activeCardShape = RoundedCornerShape(12.dp)
        Surface(
            shape = activeCardShape,
            color = InfinityColors.GlassSurfaceTop,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.72f),
                        InfinityColors.HolographicViolet.copy(alpha = 0.56f)
                    )
                )
            ),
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
                            .width(if (isCompact) 50.dp else 64.dp)
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(7.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.platformName,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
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
                compact = isCompact,
                modifier = Modifier.weight(1f)
            )
            TelemetryTile(
                icon = Icons.Rounded.Memory,
                label = "Memory Used",
                value = if (liveTelemetry.ramTotalMb > 0L) "${liveTelemetry.ramUsedMb / 1024} / ${liveTelemetry.ramTotalMb / 1024} GB" else "—",
                compact = isCompact,
                modifier = Modifier.weight(1f)
            )
        }

        // Editable Notes / Guide Pad
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Game Notes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                if (!isControllerMode && notesDraft != session.notes) {
                    ConsoleOsActionButton(
                        label = "Save",
                        accent = accent,
                        primary = true,
                        compact = true,
                        onClick = { onSaveNotes(session.gameId, notesDraft) }
                    )
                }
            }
            ControllerTextFieldRow(
                fieldId = "companion_notes_${session.gameId}",
                label = "Game Notes",
                value = notesDraft,
                onValueChange = { notesDraft = it },
                activeTextEditId = activeTextEditId,
                onBeginEdit = onBeginTextEdit,
                onEndEdit = { fid ->
                    onEndTextEdit(fid)
                    if (notesDraft != session.notes) {
                        onSaveNotes(session.gameId, notesDraft)
                    }
                },
                isFocused = activeTextEditId == "companion_notes_${session.gameId}",
                buttonGlyphStyle = buttonGlyphStyle,
                placeholder = "Keep tips or puzzle codes handy...",
                singleLine = false,
                minLines = if (isCompact) 2 else 3,
                maxLines = if (isCompact) 4 else 8,
                onDone = { onSaveNotes(session.gameId, notesDraft) },
                onTouchInput = onTouchInput
            )
        }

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
                    ButtonPrompt("Start", "Dim Screen"),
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
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.GlassSurfaceTop,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accent.copy(alpha = 0.44f),
                    InfinityColors.HolographicViolet.copy(alpha = 0.28f)
                )
            )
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
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
            }
        }
    }
}
