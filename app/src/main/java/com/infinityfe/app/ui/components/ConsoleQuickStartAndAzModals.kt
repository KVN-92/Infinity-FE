package com.infinityfe.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LaunchIgnitionOverlayState
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.domain.AlphabetJumpBucket
import com.infinityfe.app.domain.AlphabetQuickJumpIndex
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.jumpToAlphabetBucket
import com.infinityfe.app.ui.viewmodel.openChildModeHandoffSheet
import com.infinityfe.app.ui.viewmodel.openSurpriseMeRoulette
import com.infinityfe.app.ui.viewmodel.resumeLastPlayedGame
import com.infinityfe.app.ui.viewmodel.setAmoledBlackoutActive

private data class StartQuickActionRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null,
    val accent: Color
)

@Composable
fun StartQuickMenuHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val visible = uiState.coordinator.activeOverlayModalKey == "start_quick_menu_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler { viewModel.setActiveOverlayModal(null) }
        val accent = LocalAccentColor.current
        val secondary = LocalSecondaryAccentColor.current
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val lastPlayedGame = remember(uiState.allGames) {
            uiState.allGames.filter { it.lastPlayedAt > 0L }.maxByOrNull { it.lastPlayedAt }
        }
        val items = remember(lastPlayedGame?.id, lastPlayedGame?.title, uiState.allGamesCount, uiState.settings.guestModeLocked) {
            listOf(
                StartQuickActionRow(
                    id = "resume",
                    title = if (lastPlayedGame != null) "Resume ${lastPlayedGame.title}" else "Resume Last Game",
                    subtitle = if (lastPlayedGame != null) {
                        "Jump right back into your most recent session"
                    } else {
                        "Launch a game first to enable 1-tap instant resume"
                    },
                    icon = Icons.Rounded.PlayArrow,
                    badge = if (lastPlayedGame != null) "READY" else null,
                    accent = InfinityColors.EnabledGreen
                ),
                StartQuickActionRow(
                    id = "roulette",
                    title = "Surprise Me Roulette",
                    subtitle = "Spin a random pick from your current view or unplayed backlog",
                    icon = Icons.Rounded.Casino,
                    badge = "${uiState.allGamesCount}",
                    accent = InfinityColors.TrophyGold
                ),
                StartQuickActionRow(
                    id = "stats",
                    title = "Library & Playtime Stats",
                    subtitle = "Played percentage, top consoles, most-played games & backlog status",
                    icon = Icons.Rounded.BarChart,
                    accent = InfinityColors.HolographicCyan
                ),
                StartQuickActionRow(
                    id = "shortcuts",
                    title = "AYN Thor Controller Shortcut Map",
                    subtitle = "Visual guide to L3, R3, Hold X, Hold Y, shoulders & Guest Lock chord",
                    icon = Icons.Rounded.Gamepad,
                    accent = InfinityColors.HolographicViolet
                ),
                StartQuickActionRow(
                    id = "child_mode",
                    title = "Hand Off to Child Mode",
                    subtitle = "Lock to parent-approved games & apps with 4-digit Parent PIN",
                    icon = Icons.Rounded.ChildCare,
                    badge = "3 PROFILES",
                    accent = InfinityColors.WizardCoral
                ),
                StartQuickActionRow(
                    id = "settings",
                    title = "Open Full Settings",
                    subtitle = if (uiState.settings.guestModeLocked) {
                        "Guest Lock is ON (Hold L1+R1+Select+Start to unlock edits)"
                    } else {
                        "Configure folders, emulators, themes, Save Vault & Health Doctor"
                    },
                    icon = Icons.Rounded.Settings,
                    accent = InfinityColors.SettingsAccent
                )
            )
        }
        var focusedIndex by remember { mutableIntStateOf(0) }

        fun triggerRow(index: Int) {
            when (items.getOrNull(index)?.id) {
                "resume" -> viewModel.resumeLastPlayedGame()
                "roulette" -> {
                    viewModel.setActiveOverlayModal(null)
                    viewModel.openSurpriseMeRoulette()
                }
                "stats" -> viewModel.setActiveOverlayModal("library_stats_modal")
                "shortcuts" -> viewModel.setActiveOverlayModal("thor_shortcut_map_modal")
                "child_mode" -> viewModel.openChildModeHandoffSheet()
                "settings" -> {
                    viewModel.setActiveOverlayModal(null)
                    viewModel.selectSection(FrontendSection.SETTINGS)
                }
            }
        }

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.UP, ModalGamepadCommand.LEFT -> {
                    focusedIndex = (focusedIndex - 1).mod(items.size)
                }
                ModalGamepadCommand.DOWN, ModalGamepadCommand.RIGHT -> {
                    focusedIndex = (focusedIndex + 1).mod(items.size)
                }
                ModalGamepadCommand.CONFIRM -> triggerRow(focusedIndex)
                ModalGamepadCommand.BACK -> viewModel.setActiveOverlayModal(null)
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.setActiveOverlayModal(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                secondaryAccent = secondary,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("start_quick_menu_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QUICK COMMAND DECK",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Fast actions, discovery tools, and Child Mode handoff",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        if (uiState.settings.guestModeLocked) {
                            InfinityPillBadge(
                                text = "GUEST LOCK",
                                leadingIcon = Icons.Rounded.Lock,
                                accent = InfinityColors.Warning,
                                filled = true
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(null) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(8.dp),
                            modifier = Modifier.testTag("start_quick_menu_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Quick Menu",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    items.forEachIndexed { idx, row ->
                        val selected = idx == focusedIndex
                        ConsoleFocusItem(
                            focusKey = "quick_menu_${row.id}",
                            isSelected = selected,
                            isControllerMode = isControllerMode,
                            accent = row.accent,
                            focusedScale = 1.02f,
                            onFocused = { focusedIndex = idx },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusedIndex = idx
                                    triggerRow(idx)
                                }
                                .testTag("quick_menu_row_${row.id}")
                        ) { isFocused ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                InfinityIconBadge(
                                    icon = row.icon,
                                    accent = row.accent,
                                    isFocused = isFocused,
                                    size = 38.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (row.badge != null) {
                                    InfinityPillBadge(
                                        text = row.badge,
                                        accent = row.accent,
                                        compact = true,
                                        monospace = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlphabetQuickJumpHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val visible = uiState.coordinator.activeOverlayModalKey == "az_jump_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler { viewModel.setActiveOverlayModal(null) }
        val accent = LocalAccentColor.current
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val isRomm = uiState.coordinator.activeSection == FrontendSection.ROMM_SERVER
        val buckets: List<AlphabetJumpBucket> = remember(
            isRomm,
            uiState.displayedGames,
            uiState.displayedRommRoms
        ) {
            if (isRomm) {
                AlphabetQuickJumpIndex.buildBuckets(uiState.displayedRommRoms) { it.name }
            } else {
                AlphabetQuickJumpIndex.buildBuckets(uiState.displayedGames) { it.title }
            }
        }
        val firstEnabled = remember(buckets) {
            buckets.indexOfFirst { it.isEnabled }.coerceAtLeast(0)
        }
        var focusedIdx by remember(firstEnabled) { mutableIntStateOf(firstEnabled) }
        val cols = 9

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0 || buckets.isEmpty()) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.LEFT -> focusedIdx = (focusedIdx - 1).mod(buckets.size)
                ModalGamepadCommand.RIGHT -> focusedIdx = (focusedIdx + 1).mod(buckets.size)
                ModalGamepadCommand.UP -> focusedIdx = (focusedIdx - cols).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusedIdx = (focusedIdx + cols).coerceAtMost(buckets.lastIndex)
                ModalGamepadCommand.CONFIRM -> {
                    val bucket = buckets.getOrNull(focusedIdx)
                    if (bucket != null && bucket.isEnabled) {
                        viewModel.jumpToAlphabetBucket(bucket.firstIndex)
                    }
                }
                ModalGamepadCommand.BACK -> viewModel.setActiveOverlayModal(null)
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.setActiveOverlayModal(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("alphabet_quick_jump_modal")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "A–Z QUICK JUMP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Select a letter or press L1 / R1 while browsing to skip pages",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityPillBadge(text = "R3", accent = accent, monospace = true)
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cols),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp)
                    ) {
                        itemsIndexed(
                            items = buckets,
                            key = { _, b -> "az_bucket_${b.letter}" }
                        ) { idx, bucket ->
                            val selected = idx == focusedIdx
                            ConsoleFocusItem(
                                focusKey = "az_${bucket.letter}",
                                isSelected = selected,
                                isControllerMode = isControllerMode,
                                accent = if (bucket.isEnabled) accent else InfinityColors.TextMuted,
                                focusedScale = 1.08f,
                                onFocused = { focusedIdx = idx },
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable(enabled = bucket.isEnabled) {
                                        viewModel.jumpToAlphabetBucket(bucket.firstIndex)
                                    }
                                    .testTag("az_cell_${bucket.letter}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Text(
                                        text = bucket.letter.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bucket.isEnabled) {
                                            InfinityColors.TextPrimary
                                        } else {
                                            InfinityColors.TextMuted.copy(alpha = 0.42f)
                                        }
                                    )
                                    if (bucket.count > 0) {
                                        Text(
                                            text = bucket.count.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontFamily = InfinityMonoFont,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThorControllerShortcutMapHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val visible = uiState.coordinator.activeOverlayModalKey == "thor_shortcut_map_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler { viewModel.setActiveOverlayModal(null) }
        val accent = LocalAccentColor.current

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.BACK, ModalGamepadCommand.CONFIRM -> {
                    viewModel.setActiveOverlayModal(null)
                }
                else -> Unit
            }
        }

        val bindings = remember {
            listOf(
                "L2 / R2" to "Switch Top Navigation Pages (Library, RomM, RA, Downloads, Settings)",
                "L1 / R1" to "Fast Page Skip in large game lists • Cycle console folders / sub-tabs",
                "L3 (Left Stick Click)" to "Cycle Sort Order (Title, Last Played, Playtime, Release Year)",
                "R3 (Right Stick Click)" to "Open # A–Z Alphabet Quick-Jump Grid",
                "A / B" to "Confirm / Launch Game • Step Back one level",
                "X / Hold X" to "Cycle 3D Stage, Grid & List views • Hold X to toggle Favorite heart",
                "Y / Hold Y (2s)" to "Instant Global Search • Hold 2s to Swap Top & Bottom Displays",
                "Select" to "Contextual Page Options & Filters Menu",
                "Start" to "Quick Command Deck (Resume, Roulette, Stats, Child Mode, Settings)",
                "L1 + R1 + Select + Start" to "4-Button Chord: Toggle Guest Mode Destructive Edit Lock"
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.setActiveOverlayModal(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("thor_shortcut_map_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "AYN THOR CONTROLLER SHORTCUT MAP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Hardware shortcuts across Display 0 Top Stage & Display 1 Companion",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(null) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Shortcut Map",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    bindings.forEach { (chord, desc) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(InfinityColors.ObsidianContainer.copy(alpha = 0.72f))
                                .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            InfinityPillBadge(
                                text = chord,
                                accent = accent,
                                filled = true,
                                monospace = true
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CoverZoomLaunchIgnitionOverlay(
    overlay: LaunchIgnitionOverlayState?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = overlay != null,
        enter = fadeIn(animationSpec = tween(110)),
        exit = fadeOut(animationSpec = tween(140)),
        modifier = modifier
    ) {
        val current = overlay ?: return@AnimatedVisibility
        val accent = InfinityColors.parseHexColorOrNull(current.accentHex) ?: LocalAccentColor.current
        val context = LocalContext.current
        val scale by animateFloatAsState(
            targetValue = 1.18f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "launchCoverZoom"
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.34f),
                            InfinityColors.OledBlack.copy(alpha = 0.94f)
                        )
                    )
                )
                .testTag("cover_zoom_launch_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            ) {
                InfinityCard(
                    isFocused = true,
                    accent = accent,
                    cornerRadius = 18.dp,
                    modifier = Modifier.size(width = 168.dp, height = 220.dp)
                ) {
                    val req = remember(current.coverArtPath) {
                        artworkImageRequest(context, current.coverArtPath, 420, 420)
                    }
                    if (req != null) {
                        AsyncImage(
                            model = req,
                            contentDescription = current.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gamepad,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }
                InfinityPillBadge(
                    text = "LAUNCHING • ${current.platformName.uppercase()}",
                    accent = accent,
                    filled = true,
                    monospace = true
                )
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
    }
}

@Composable
fun AmoledBlackoutAndNightScrimOverlay(
    isAmoledBlackoutActive: Boolean,
    nightModeDimEnabled: Boolean,
    onWakeFromBlackout: () -> Unit
) {
    if (nightModeDimEnabled && !isAmoledBlackoutActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .background(Color.Black.copy(alpha = 0.36f))
                .testTag("night_mode_extra_dim_scrim")
        )
    }

    AnimatedVisibility(
        visible = isAmoledBlackoutActive,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onWakeFromBlackout() }
                .testTag("amoled_idle_blackout_overlay")
        )
    }
}
