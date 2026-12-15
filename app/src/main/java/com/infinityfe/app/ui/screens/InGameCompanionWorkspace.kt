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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.WalkthroughGuideEntry
import com.infinityfe.app.data.prefs.parseCsvPaths
import com.infinityfe.app.display.ActiveGameSession
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.domain.ChildPlaytimeStatus
import com.infinityfe.app.domain.ParentalChildSandboxEngine
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Estimates remaining battery playtime on an AYN Thor Max (8000 mAh / ~30.8 Wh battery).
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_quick_controls_strip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 6.dp)
        ) {
            val brightnessLocked = activeChildProfile?.lockBrightnessSlider == true
            Icon(
                imageVector = Icons.Rounded.Brightness6,
                contentDescription = if (brightnessLocked) "Brightness Locked" else "Brightness",
                tint = if (brightnessLocked) InfinityColors.TextMuted else InfinityColors.TextSecondary,
                modifier = Modifier.size(15.dp)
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
                    thumbColor = InfinityColors.TextPrimary,
                    activeTrackColor = InfinityColors.TextPrimary,
                    inactiveTrackColor = InfinityColors.TrackGraphite,
                    disabledThumbColor = InfinityColors.TextMuted,
                    disabledActiveTrackColor = InfinityColors.TextMuted.copy(alpha = 0.45f),
                    disabledInactiveTrackColor = InfinityColors.TrackGraphite
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .testTag("companion_brightness_slider")
            )

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = InfinityColors.TextSecondary,
                modifier = Modifier.size(15.dp)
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
                    .height(22.dp)
            )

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
        FramelessHairlineDivider(alpha = 0.07f)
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
            .size(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(InfinityColors.ObsidianElevated.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = InfinityColors.TextPrimary,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
fun InGameCompanionPowerWorkspace(
    session: ActiveGameSession,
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
    activeChildProfile: ChildProfileConfig?,
    childPlaytimeStatus: ChildPlaytimeStatus?,
    onEndSession: () -> Unit,
    isCompact: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    modifier: Modifier = Modifier,
    walkthroughGuide: WalkthroughGuideEntry? = null,
    onPickWalkthroughGuide: ((Uri) -> Unit)? = null,
    onClearWalkthroughGuide: (() -> Unit)? = null,
    onUpdateWalkthroughScroll: ((Int) -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current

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
                    .padding(horizontal = 12.dp, vertical = 6.dp)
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
    val pickTextGuideLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickWalkthroughGuide?.invoke(uri)
        }
    }

    val workspaceTabs = remember(raDetail?.earnedCount, raDetail?.achievements?.size) {
        val trophyCount = raDetail?.let { "${it.earnedCount}/${it.achievements.size}" }
        listOf(
            FramelessTabItem(
                id = 0,
                label = "Trophies",
                countText = trophyCount,
                icon = Icons.Rounded.EmojiEvents,
                testTag = "companion_workspace_tab_0"
            ),
            FramelessTabItem(
                id = 1,
                label = "Map & Guide",
                icon = Icons.Rounded.Map,
                testTag = "companion_workspace_tab_1"
            ),
            FramelessTabItem(
                id = 2,
                label = "Notes",
                icon = Icons.Rounded.EditNote,
                testTag = "companion_workspace_tab_2"
            )
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        CompanionQuickControlsAndMediaStrip(
            activeChildProfile = null,
            showMediaButtons = true,
            compact = isCompact
        )

        // Glowing Underline Workspace Tabs
        FramelessUnderlineTabBar(
            tabs = workspaceTabs,
            selectedId = tabIndex,
            onSelect = onSelectTab,
            accent = if (tabIndex == 0) InfinityColors.TrophyGold else accent,
            compact = true,
            drawBottomHairline = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        // Active Flush Tab Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            when (tabIndex) {
                0 -> CompanionAchievementsTab(
                    raDetail = raDetail,
                    plannedIds = plannedAchievementIds
                )
                1 -> CompanionMapAndWalkthroughTab(
                    gameId = session.gameId,
                    referenceImages = remember(referenceImagePathsRaw, matchedScreenshots) {
                        parseCsvPaths(referenceImagePathsRaw) + matchedScreenshots
                    },
                    onAddImage = if (onAttachReferenceImage != null) {
                        {
                            pickRefImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    } else null,
                    walkthroughGuide = walkthroughGuide,
                    onPickWalkthrough = if (onPickWalkthroughGuide != null) {
                        {
                            pickTextGuideLauncher.launch(arrayOf("text/plain", "text/markdown", "text/*"))
                        }
                    } else null,
                    onClearWalkthrough = onClearWalkthroughGuide,
                    onUpdateWalkthroughScroll = onUpdateWalkthroughScroll,
                    buttonGlyphStyle = buttonGlyphStyle,
                    activeTextEditId = activeTextEditId,
                    onBeginTextEdit = onBeginTextEdit,
                    onEndTextEdit = onEndTextEdit,
                    onTouchInput = onTouchInput
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SESSION NOTES & CODES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextMuted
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
private fun CompanionMapAndWalkthroughTab(
    gameId: Long,
    referenceImages: List<String>,
    onAddImage: (() -> Unit)?,
    walkthroughGuide: WalkthroughGuideEntry?,
    onPickWalkthrough: (() -> Unit)?,
    onClearWalkthrough: (() -> Unit)?,
    onUpdateWalkthroughScroll: ((Int) -> Unit)?,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit
) {
    val accent = LocalAccentColor.current
    var showTextGuideMode by remember(gameId, walkthroughGuide?.uri != null, referenceImages.isNotEmpty()) {
        mutableStateOf(walkthroughGuide != null || referenceImages.isEmpty())
    }
    val subTabs = remember(referenceImages.size) {
        listOf(
            FramelessTabItem(
                id = true,
                label = "Text Guide",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                testTag = "companion_guide_mode_text"
            ),
            FramelessTabItem(
                id = false,
                label = "Maps",
                countText = referenceImages.size.takeIf { it > 0 }?.toString(),
                icon = Icons.Rounded.Map,
                testTag = "companion_guide_mode_maps"
            )
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FramelessUnderlineTabBar(
                tabs = subTabs,
                selectedId = showTextGuideMode,
                onSelect = { showTextGuideMode = it },
                accent = accent,
                compact = true,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (showTextGuideMode && walkthroughGuide != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onPickWalkthrough != null) {
                        ConsoleOsActionButton(
                            label = "Change",
                            leadingIcon = Icons.Rounded.UploadFile,
                            accent = accent,
                            primary = false,
                            compact = true,
                            onClick = onPickWalkthrough
                        )
                    }
                    if (onClearWalkthrough != null) {
                        ConsoleOsActionButton(
                            label = "Clear",
                            leadingIcon = Icons.Rounded.Close,
                            accent = InfinityColors.SteamSteel,
                            primary = false,
                            compact = true,
                            onClick = onClearWalkthrough
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (showTextGuideMode) {
                CompanionWalkthroughTextReader(
                    gameId = gameId,
                    walkthroughGuide = walkthroughGuide,
                    onPickWalkthrough = onPickWalkthrough,
                    onUpdateWalkthroughScroll = onUpdateWalkthroughScroll,
                    buttonGlyphStyle = buttonGlyphStyle,
                    activeTextEditId = activeTextEditId,
                    onBeginTextEdit = onBeginTextEdit,
                    onEndTextEdit = onEndTextEdit,
                    onTouchInput = onTouchInput
                )
            } else {
                CompanionZoomableMapTab(
                    referenceImages = referenceImages,
                    onAddImage = onAddImage
                )
            }
        }
    }
}

@OptIn(FlowPreview::class)
@Composable
private fun CompanionWalkthroughTextReader(
    gameId: Long,
    walkthroughGuide: WalkthroughGuideEntry?,
    onPickWalkthrough: (() -> Unit)?,
    onUpdateWalkthroughScroll: ((Int) -> Unit)?,
    buttonGlyphStyle: ButtonGlyphStyle,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (walkthroughGuide == null || walkthroughGuide.uri.isBlank()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .testTag("companion_walkthrough_empty")
        ) {
            Text(
                text = "Open a .TXT or .MD walkthrough file for searchable in-game reading with automatic scroll bookmarking.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = InfinityColors.TextSecondary
            )
            if (onPickWalkthrough != null) {
                Spacer(Modifier.height(10.dp))
                ConsoleOsActionButton(
                    label = "Open .TXT / .MD Guide",
                    leadingIcon = Icons.Rounded.UploadFile,
                    accent = accent,
                    primary = true,
                    compact = true,
                    onClick = onPickWalkthrough
                )
            }
        }
        return
    }

    var lines by remember(walkthroughGuide.uri) { mutableStateOf<List<String>>(emptyList()) }
    var loadFailed by remember(walkthroughGuide.uri) { mutableStateOf(false) }

    LaunchedEffect(walkthroughGuide.uri) {
        loadFailed = false
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val rawUri = walkthroughGuide.uri
                if (rawUri.startsWith("/")) {
                    val file = File(rawUri)
                    if (file.isFile) file.readLines() else emptyList()
                } else {
                    context.contentResolver.openInputStream(Uri.parse(rawUri))
                        ?.bufferedReader()
                        ?.use { it.readLines() }
                        .orEmpty()
                }
            }.getOrNull()
        }
        if (loaded.isNullOrEmpty()) {
            lines = emptyList()
            loadFailed = true
        } else {
            lines = loaded
        }
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = walkthroughGuide.scrollOffset.coerceAtLeast(0)
    )
    var searchQuery by remember(walkthroughGuide.uri) { mutableStateOf("") }
    var activeMatchCursor by remember(walkthroughGuide.uri, searchQuery) { mutableIntStateOf(0) }

    val matchingLineIndices = remember(lines, searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) emptyList()
        else lines.mapIndexedNotNull { idx, line ->
            if (line.contains(q, ignoreCase = true)) idx else null
        }
    }

    LaunchedEffect(walkthroughGuide.uri, lines.size) {
        if (lines.isNotEmpty() && walkthroughGuide.scrollOffset > 0) {
            listState.scrollToItem(walkthroughGuide.scrollOffset.coerceIn(0, lines.lastIndex))
        }
    }

    LaunchedEffect(listState, walkthroughGuide.uri, lines.size) {
        if (lines.isEmpty() || onUpdateWalkthroughScroll == null) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .debounce(500L)
            .collect { lineIndex ->
                onUpdateWalkthroughScroll(lineIndex)
            }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("companion_walkthrough_reader")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ControllerTextFieldRow(
                    fieldId = "companion_guide_search_$gameId",
                    label = "Search Guide",
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = activeTextEditId == "companion_guide_search_$gameId",
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = "Find boss, item, chapter...",
                    singleLine = true,
                    onTouchInput = onTouchInput
                )
            }
            if (matchingLineIndices.isNotEmpty()) {
                val safeCursor = activeMatchCursor.coerceIn(0, matchingLineIndices.lastIndex)
                Text(
                    text = "${safeCursor + 1}/${matchingLineIndices.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                SmallMediaTransportButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    description = "Previous Match",
                    onClick = {
                        val prev = if (safeCursor - 1 < 0) matchingLineIndices.lastIndex else safeCursor - 1
                        activeMatchCursor = prev
                        coroutineScope.launch {
                            listState.animateScrollToItem(matchingLineIndices[prev])
                        }
                    }
                )
                SmallMediaTransportButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    description = "Next Match",
                    onClick = {
                        val next = (safeCursor + 1) % matchingLineIndices.size
                        activeMatchCursor = next
                        coroutineScope.launch {
                            listState.animateScrollToItem(matchingLineIndices[next])
                        }
                    }
                )
            }
        }

        if (loadFailed) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Unable to read guide file. Tap Change to re-attach your .TXT or .MD guide.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = InfinityColors.TextSecondary
                )
            }
        } else {
            val activeMatchLine = matchingLineIndices.getOrNull(activeMatchCursor)
            val matchedSet = remember(matchingLineIndices) { matchingLineIndices.toHashSet() }
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(
                    items = lines,
                    key = { idx, _ -> "guide_line_$idx" }
                ) { idx, line ->
                    val isActiveHit = idx == activeMatchLine
                    val isHit = idx in matchedSet
                    val isMarkdownHeader = line.startsWith("#")
                    Text(
                        text = if (line.isBlank()) " " else line,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = if (isMarkdownHeader) 15.sp else 13.5.sp,
                            lineHeight = 19.5.sp
                        ),
                        fontWeight = if (isMarkdownHeader || isActiveHit) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            isActiveHit -> InfinityColors.TextPrimary
                            isMarkdownHeader -> accent
                            isHit -> InfinityColors.SteamCoolBlue
                            else -> InfinityColors.TextPrimary.copy(alpha = 0.90f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isActiveHit) {
                                    Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent.copy(alpha = 0.24f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                } else if (isHit) {
                                    Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(InfinityColors.SteamCoolBlue.copy(alpha = 0.12f))
                                        .padding(horizontal = 4.dp)
                                } else {
                                    Modifier
                                }
                            )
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
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Connect RetroAchievements to track live trophies and missables for this game.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = InfinityColors.TextSecondary
            )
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

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(sorted, key = { "comp_ra_ach_${it.id}" }) { ach ->
            val isMissable = ach.type?.equals("missable", ignoreCase = true) == true
            val accentStripe = when {
                ach.isEarned -> InfinityColors.DownloadsSecondary
                isMissable -> InfinityColors.Warning
                else -> InfinityColors.TrophyGold.copy(alpha = 0.55f)
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(accentStripe)
                    )
                    Icon(
                        imageVector = if (ach.isEarned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (ach.isEarned) InfinityColors.DownloadsSecondary else InfinityColors.TrophyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isMissable && !ach.isEarned) {
                                Text(
                                    text = "MISSABLE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InfinityMonoFont,
                                        fontSize = 10.5.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.Warning
                                )
                            }
                        }
                        Text(
                            text = ach.description,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 17.5.sp
                            ),
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${ach.points}p",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TrophyGold
                    )
                }
                FramelessHairlineDivider(alpha = 0.06f)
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
    var offset by remember(selectedIdx) { mutableStateOf(Offset.Zero) }

    if (referenceImages.isEmpty()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Attach a world map, manual page, or move list image for pinch-to-zoom reference.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = InfinityColors.TextSecondary
            )
            if (onAddImage != null) {
                Spacer(Modifier.height(8.dp))
                ConsoleOsActionButton(
                    label = "Add Map Image",
                    leadingIcon = Icons.Rounded.AddPhotoAlternate,
                    accent = accent,
                    primary = true,
                    compact = true,
                    onClick = onAddImage
                )
            }
        }
        return
    }

    val activePath = referenceImages.getOrElse(selectedIdx.coerceIn(0, referenceImages.lastIndex)) { referenceImages.first() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(InfinityColors.OledBlack)
            .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(10.dp))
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
