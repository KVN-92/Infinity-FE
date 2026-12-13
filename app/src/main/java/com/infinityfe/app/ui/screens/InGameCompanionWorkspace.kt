package com.infinityfe.app.ui.screens

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.parseCsvPaths
import com.infinityfe.app.display.ActiveGameSession
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.domain.ChildPlaytimeStatus
import com.infinityfe.app.domain.ParentalChildSandboxEngine
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import kotlin.math.roundToInt

/**
 * Estimates remaining battery playtime on an AYN Thor Max (8000 mAh / ~30.8 Wh battery)
 * using live [DeviceTelemetry.powerWatts] when available or a realistic 7.5W gaming baseline.
 */
fun estimateRemainingBatteryPlaytimeLabel(telemetry: DeviceTelemetry): String {
    val pct = telemetry.batteryPercent.coerceIn(0, 100)
    if (pct <= 0) return "—"
    if (telemetry.isCharging) return "${pct}% (Charging)"
    val estimatedWatts = when {
        telemetry.batteryTempCelsius >= 41f -> 9.2f
        telemetry.batteryTempCelsius >= 37f -> 8.0f
        else -> 6.8f
    }
    val remainingWh = 30.8f * (pct / 100f)
    val totalMinutes = ((remainingWh / estimatedWatts) * 60f).roundToInt().coerceIn(5, 960)
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0) "~${h}h ${m}m left" else "~${m}m left"
}

@Composable
fun CompanionQuickControlsAndMediaStrip(
    activeChildProfile: ChildProfileConfig?,
    showMediaButtons: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalAccentColor.current
    val activity = context as? Activity
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxStreamVol = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    val maxAllowedVol = remember(maxStreamVol, activeChildProfile) {
        ParentalChildSandboxEngine.computeMaxAllowedVolumeIndex(maxStreamVol, activeChildProfile)
    }
    var currentVol by remember(audioManager, maxAllowedVol) {
        val raw = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxAllowedVol / 2)
        mutableFloatStateOf(raw.coerceIn(0, maxAllowedVol).toFloat())
    }
    var brightness by remember(activity) {
        val attr = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (attr in 0.05f..1f) attr else 0.72f)
    }

    fun dispatchMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    InfinityCard(
        accent = accent,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = if (compact) 5.dp else 7.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_quick_controls_strip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Brightness Slider (locked with padlock badge when profile.lockBrightnessSlider == true)
            val brightnessLocked = activeChildProfile?.lockBrightnessSlider == true
            Icon(
                imageVector = Icons.Rounded.Brightness6,
                contentDescription = if (brightnessLocked) "Brightness Locked" else "Brightness",
                tint = if (brightnessLocked) InfinityColors.TextMuted else InfinityColors.TrophyGold,
                modifier = Modifier.size(16.dp)
            )
            if (brightnessLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Brightness Locked by Parent",
                    tint = InfinityColors.Warning,
                    modifier = Modifier
                        .size(13.dp)
                        .testTag("companion_brightness_locked_icon")
                )
            }
            Slider(
                value = brightness,
                enabled = !brightnessLocked,
                onValueChange = { next ->
                    if (!brightnessLocked) {
                        val clamped = next.coerceIn(0.06f, 1f)
                        brightness = clamped
                        activity?.window?.let { win ->
                            val lp = win.attributes
                            lp.screenBrightness = clamped
                            win.attributes = lp
                        }
                    }
                },
                valueRange = 0.06f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = InfinityColors.TrophyGold,
                    activeTrackColor = InfinityColors.TrophyGold,
                    inactiveTrackColor = InfinityColors.TrackGraphite,
                    disabledThumbColor = InfinityColors.TextMuted,
                    disabledActiveTrackColor = InfinityColors.TextMuted.copy(alpha = 0.45f),
                    disabledInactiveTrackColor = InfinityColors.TrackGraphite
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .testTag("companion_brightness_slider")
            )

            // Safe Volume Slider (clamped in Child Mode)
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Slider(
                value = currentVol.coerceIn(0f, maxAllowedVol.toFloat()),
                onValueChange = { next ->
                    val targetIdx = next.roundToInt().coerceIn(0, maxAllowedVol)
                    currentVol = targetIdx.toFloat()
                    runCatching {
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0)
                    }
                },
                valueRange = 0f..maxAllowedVol.coerceAtLeast(1).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = InfinityColors.TrackGraphite
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
            )

            // Media Transport (Prev / Play-Pause / Next)
            if (showMediaButtons) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SmallMediaTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        description = "Previous Track",
                        onClick = { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
                    )
                    SmallMediaTransportButton(
                        icon = Icons.Rounded.PlayArrow,
                        description = "Play / Pause Media",
                        onClick = { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
                    )
                    SmallMediaTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        description = "Next Track",
                        onClick = { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallMediaTransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(InfinityColors.ObsidianElevated)
            .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = InfinityColors.TextPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun InGameCompanionPowerWorkspace(
    session: ActiveGameSession,
    telemetry: DeviceTelemetry,
    tabIndex: Int,
    onSelectTab: (Int) -> Unit,
    raDetail: RaGameDetail?,
    plannedAchievementIds: Set<Int>,
    referenceImagePathsRaw: String?,
    matchedScreenshots: List<String>,
    notesDraft: String,
    onNotesDraftChange: (String) -> Unit,
    onSaveNotes: () -> Unit,
    onAttachReferenceImage: ((Uri) -> Unit)?,
    sessionBreakReminderVisible: Boolean,
    onDismissBreakReminder: () -> Unit,
    activeChildProfile: ChildProfileConfig?,
    childPlaytimeStatus: ChildPlaytimeStatus?,
    onEndSession: () -> Unit,
    isCompact: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current

    // Kid-Friendly In-Game Companion Mode when Child Mode is active
    if (activeChildProfile != null) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
                .fillMaxSize()
                .testTag("kid_in_game_companion")
        ) {
            CompanionQuickControlsAndMediaStrip(
                activeChildProfile = activeChildProfile,
                showMediaButtons = false,
                compact = isCompact
            )
            InfinityCard(
                accent = InfinityColors.WizardCoral,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val req = remember(session.coverArtPath) {
                        artworkImageRequest(context, session.coverArtPath ?: session.heroArtPath, 280, 280)
                    }
                    if (req != null) {
                        AsyncImage(
                            model = req,
                            contentDescription = session.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 88.dp, height = 116.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        InfinityPillBadge(
                            text = "${activeChildProfile.name.uppercase()} • ${childPlaytimeStatus?.formattedRemaining() ?: "PLAYING"}",
                            accent = InfinityColors.WizardCoral,
                            filled = true
                        )
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        ConsoleOsActionButton(
                            label = "Return to Games",
                            leadingIcon = Icons.Rounded.StopCircle,
                            accent = InfinityColors.WizardCoral,
                            primary = true,
                            onClick = onEndSession
                        )
                    }
                }
            }
        }
        return
    }

    val pickRefImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAttachReferenceImage?.invoke(uri)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Optional Session Break Timer Alert Banner
        AnimatedVisibility(visible = sessionBreakReminderVisible) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(InfinityColors.TrophyGold.copy(alpha = 0.16f))
                    .border(1.dp, InfinityColors.TrophyGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("session_break_reminder_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassEmpty,
                        contentDescription = null,
                        tint = InfinityColors.TrophyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Break Timer Reached — Quick stretch & eye rest!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss Break Reminder",
                    tint = InfinityColors.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onDismissBreakReminder() }
                )
            }
        }

        // Quick Brightness + Volume + Media Transport Strip
        CompanionQuickControlsAndMediaStrip(
            activeChildProfile = null,
            showMediaButtons = true,
            compact = isCompact
        )

        // 3-Tab Header + Estimated Remaining Battery Playtime Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                val tabs = listOf(
                    Triple(0, "Trophies", Icons.Rounded.EmojiEvents),
                    Triple(1, "Map & Guide", Icons.Rounded.Map),
                    Triple(2, "Notes", Icons.Rounded.EditNote)
                )
                tabs.forEach { (idx, label, icon) ->
                    val selected = tabIndex == idx
                    val tabAccent = if (idx == 0) InfinityColors.TrophyGold else accent
                    InfinityCard(
                        isSelected = selected,
                        accent = tabAccent,
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        onClick = { onSelectTab(idx) },
                        modifier = Modifier.testTag("companion_workspace_tab_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) tabAccent else InfinityColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(6.dp))
            InfinityPillBadge(
                text = estimateRemainingBatteryPlaytimeLabel(telemetry),
                leadingIcon = Icons.Rounded.BatteryStd,
                accent = InfinityColors.EnabledGreen,
                compact = true,
                monospace = true
            )
        }

        // Active Tab Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (tabIndex) {
                0 -> CompanionAchievementsTab(
                    raDetail = raDetail,
                    plannedIds = plannedAchievementIds
                )
                1 -> CompanionZoomableMapTab(
                    referenceImages = remember(referenceImagePathsRaw, matchedScreenshots) {
                        parseCsvPaths(referenceImagePathsRaw) + matchedScreenshots
                    },
                    onAddImage = if (onAttachReferenceImage != null) {
                        {
                            pickRefImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    } else null
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Session Notes & Codes",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        if (notesDraft != session.notes) {
                            ConsoleOsActionButton(
                                label = "Save",
                                accent = accent,
                                primary = true,
                                compact = true,
                                onClick = onSaveNotes
                            )
                        }
                    }
                    ControllerTextFieldRow(
                        fieldId = "companion_notes_${session.gameId}",
                        label = "Game Notes",
                        value = notesDraft,
                        onValueChange = onNotesDraftChange,
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = { fid ->
                            onEndTextEdit(fid)
                            if (notesDraft != session.notes) {
                                onSaveNotes()
                            }
                        },
                        isFocused = activeTextEditId == "companion_notes_${session.gameId}",
                        buttonGlyphStyle = buttonGlyphStyle,
                        placeholder = "Keep boss tips, combos, or puzzle codes handy...",
                        singleLine = false,
                        minLines = if (isCompact) 2 else 3,
                        maxLines = if (isCompact) 5 else 8,
                        onDone = onSaveNotes,
                        onTouchInput = onTouchInput
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionAchievementsTab(
    raDetail: RaGameDetail?,
    plannedIds: Set<Int>
) {
    if (raDetail == null || raDetail.achievements.isEmpty()) {
        InfinityCard(
            accent = InfinityColors.TrophyGold,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Connect RetroAchievements to track live trophies, missables, and Next Up goals for this game.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
            }
        }
        return
    }

    val sorted = remember(raDetail.achievements, plannedIds) {
        raDetail.achievements.sortedWith(
            compareBy<com.infinityfe.app.retroachievements.RaAchievement> { it.isEarned }
                .thenByDescending { it.id in plannedIds }
                .thenByDescending { it.type?.equals("missable", ignoreCase = true) == true }
                .thenBy { it.displayOrder }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${raDetail.earnedCount} / ${raDetail.achievements.size} Unlocked",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TrophyGold
            )
            InfinityPillBadge(
                text = "${raDetail.earnedPoints} / ${raDetail.totalPoints} pts",
                accent = InfinityColors.TrophyGold,
                compact = true,
                monospace = true
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(sorted, key = { "comp_ra_ach_${it.id}" }) { ach ->
                val isPlanned = ach.id in plannedIds
                val isMissable = ach.type?.equals("missable", ignoreCase = true) == true
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(InfinityColors.ObsidianContainer.copy(alpha = 0.78f))
                        .border(
                            width = 1.dp,
                            color = when {
                                ach.isEarned -> InfinityColors.EnabledGreen.copy(alpha = 0.45f)
                                isPlanned -> InfinityColors.TrophyGold.copy(alpha = 0.55f)
                                isMissable -> InfinityColors.Warning.copy(alpha = 0.5f)
                                else -> InfinityColors.HairlineBorder
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = if (ach.isEarned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (ach.isEarned) InfinityColors.EnabledGreen else InfinityColors.TrophyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isMissable && !ach.isEarned) {
                                InfinityPillBadge(
                                    text = "MISSABLE",
                                    accent = InfinityColors.Warning,
                                    compact = true
                                )
                            } else if (isPlanned && !ach.isEarned) {
                                InfinityPillBadge(
                                    text = "NEXT UP",
                                    accent = InfinityColors.TrophyGold,
                                    compact = true
                                )
                            }
                        }
                        Text(
                            text = ach.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    InfinityPillBadge(
                        text = "${ach.points}p",
                        accent = InfinityColors.TrophyGold,
                        compact = true,
                        monospace = true
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionZoomableMapTab(
    referenceImages: List<String>,
    onAddImage: (() -> Unit)?
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    var selectedIdx by remember(referenceImages.size) { mutableIntStateOf(0) }
    var scale by remember(selectedIdx) { mutableFloatStateOf(1f) }
    var offset by remember(selectedIdx) { androidx.compose.runtime.mutableStateOf(Offset.Zero) }

    if (referenceImages.isEmpty()) {
        InfinityCard(
            accent = accent,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "Attach a world map, manual page, or move list image for pinch-to-zoom reference.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
                if (onAddImage != null) {
                    Spacer(Modifier.height(8.dp))
                    ConsoleOsActionButton(
                        label = "Add Map / Guide Image",
                        leadingIcon = Icons.Rounded.AddPhotoAlternate,
                        accent = accent,
                        primary = true,
                        compact = true,
                        onClick = onAddImage
                    )
                }
            }
        }
        return
    }

    val activePath = referenceImages.getOrElse(selectedIdx.coerceIn(0, referenceImages.lastIndex)) { referenceImages.first() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(InfinityColors.OledBlack)
            .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(12.dp))
            .clipToBounds()
            .pointerInput(activePath) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = nextScale
                    offset = if (nextScale <= 1.02f) {
                        Offset.Zero
                    } else {
                        Offset(
                            x = (offset.x + pan.x).coerceIn(-600f, 600f),
                            y = (offset.y + pan.y).coerceIn(-600f, 600f)
                        )
                    }
                }
            }
    ) {
        val req = remember(activePath) { artworkImageRequest(context, activePath, 960, 960) }
        if (req != null) {
            AsyncImage(
                model = req,
                contentDescription = "Zoomable Map or Guide",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            if (referenceImages.size > 1) {
                InfinityCard(
                    onClick = { selectedIdx = (selectedIdx + 1) % referenceImages.size },
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${selectedIdx + 1}/${referenceImages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextPrimary
                    )
                }
            }
            if (scale > 1.05f) {
                InfinityCard(
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    },
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomOutMap,
                        contentDescription = "Reset Zoom",
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (onAddImage != null) {
                InfinityCard(
                    onClick = onAddImage,
                    cornerRadius = 999.dp,
                    contentPadding = PaddingValues(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Add Map Image",
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
