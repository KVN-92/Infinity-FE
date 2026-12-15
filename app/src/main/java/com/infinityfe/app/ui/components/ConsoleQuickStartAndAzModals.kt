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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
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
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.jumpToAlphabetBucket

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
                                text = "A–Z Quick Jump",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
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
        val secondaryAccent = com.infinityfe.app.ui.theme.LocalSecondaryAccentColor.current
        val glyphGen = com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration.current
        val swapConfirmBack = com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons.current
        val glyphs = remember(glyphGen, swapConfirmBack) {
            com.infinityfe.app.ui.input.buttonGlyphsFor(glyphGen, swapConfirmBack = swapConfirmBack)
        }

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.BACK, ModalGamepadCommand.CONFIRM -> {
                    viewModel.setActiveOverlayModal(null)
                }
                else -> Unit
            }
        }

        val bindings = remember(glyphs) {
            listOf(
                Triple(glyphs.start, "Page Menu", "Open the Start side menu, Continue Playing & All Apps"),
                Triple(glyphs.select, "Page Options", "Open contextual filters, sorting, and tools"),
                Triple(glyphs.confirm, "Play / Hold Core", "Tap to launch immediately · Hold to pick emulator"),
                Triple(glyphs.back, "Step Back", "Return one level up or close active menu"),
                Triple(glyphs.search, "Global Search", "Search games across consoles and RomM"),
                Triple(glyphs.favorite, "View / Hold Favorite", "Cycle 3D, Grid & List views · Hold to favorite"),
                Triple(glyphs.bumpers, "Tabs & Page Skip", "Switch sub-tabs or skip pages while browsing"),
                Triple("L3", "Cycle Sort", "Switch Title, Recently Played, Recently Added & Year"),
                Triple("R3", "A–Z Quick Jump", "Open the alphabet jump grid in large catalogs")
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
                secondaryAccent = secondaryAccent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("thor_shortcut_map_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Controller Shortcuts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "Quick reference for hardware buttons across all screens",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(null) },
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Controller Shortcuts",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Clean 2-column button table with AYN matte caps only
                    bindings.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { (glyphKey, titleText, descText) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(InfinityColors.ObsidianContainer.copy(alpha = 0.84f))
                                        .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    ButtonGlyphCap(
                                        key = glyphKey,
                                        generation = glyphGen,
                                        accent = accent,
                                        highlighted = true,
                                        capSize = 24.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = descText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp
                                            ),
                                            color = InfinityColors.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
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
        enter = fadeIn(animationSpec = tween(100)),
        exit = fadeOut(animationSpec = tween(140)),
        modifier = modifier
    ) {
        val current = overlay ?: return@AnimatedVisibility
        val accent = InfinityColors.parseHexColorOrNull(current.accentHex) ?: LocalAccentColor.current
        val context = LocalContext.current
        val scale = remember(current.gameId) { androidx.compose.animation.core.Animatable(0.92f) }
        val barProgress = remember(current.gameId) { androidx.compose.animation.core.Animatable(0.08f) }
        LaunchedEffect(current.gameId) {
            scale.animateTo(
                targetValue = 1.15f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        LaunchedEffect(current.gameId) {
            barProgress.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.36f),
                            InfinityColors.ObsidianBase.copy(alpha = 0.96f)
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
                    scaleX = scale.value
                    scaleY = scale.value
                }
            ) {
                InfinityCard(
                    isFocused = true,
                    accent = accent,
                    cornerRadius = 16.dp,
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
                Text(
                    text = "LAUNCHING · ${current.platformName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = com.infinityfe.app.ui.theme.InfinityDisplayFont,
                        letterSpacing = 1.6.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.infinityfe.app.ui.theme.InfinityDisplayFont
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            // Cartridge-snap cyan-to-mint glowing loading bar along the bottom edge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barProgress.value.coerceIn(0.05f, 1f))
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent, InfinityColors.Success)
                            )
                        )
                        .testTag("launch_ignition_glow_bar")
                )
            }
        }
    }
}

@Composable
fun AmoledBlackoutAndNightScrimOverlay(
    isAmoledBlackoutActive: Boolean,
    nightModeDimEnabled: Boolean,
    onWakeFromBlackout: () -> Unit,
    clockText: String = "",
    showWakePrompt: Boolean = true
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
        enter = fadeIn(tween(420)),
        exit = fadeOut(tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onWakeFromBlackout() }
                .testTag("amoled_idle_blackout_overlay")
        ) {
            if (showWakePrompt) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    val use24Hour = com.infinityfe.app.ui.theme.LocalUse24HourClock.current
                    val formattedIdleClock = remember(clockText, use24Hour) {
                        formatHudClockText(clockText, use24Hour)
                    }
                    if (formattedIdleClock.isNotBlank()) {
                        Text(
                            text = formattedIdleClock,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White.copy(alpha = 0.44f)
                        )
                    }
                    Text(
                        text = "Press any button or tap to wake",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.32f)
                    )
                }
            }
        }
    }
}
