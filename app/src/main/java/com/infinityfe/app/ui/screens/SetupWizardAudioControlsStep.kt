package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Step 7 of 8 — Sound & Controls (Frameless Hairline Redesign).
 * - Left column (`col = 0`, `row = 0..2`): Flush hairline slider rows with thin glowing tracks,
 *   live `tnum` percentages, `[A]` adjust-lock + `[LB]/[RB]` stepping, and a subtle 4-bar
 *   animated soundwave cue beside Music Volume (active strictly while audible; 0 FPS when muted).
 * - Right column (`col = 1..2`, `row = 0` & `row = 2`): Borderless 2×2 hairline grid displaying
 *   matte dome button caps for Generic (AYN), Xbox, PlayStation, and Switch.
 */
@Composable
internal fun WizardSoundAndControlsStep(
    scope: WizardFocusScope,
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    compactWidth: Boolean,
    compact: Boolean,
    glyphConfirm: String
) {
    val accent = LocalAccentColor.current
    val secondary = LocalSecondaryAccentColor.current
    val view = LocalView.current
    val settings = uiState.settings
    val wiz = uiState.coordinator.setupWizard
    val glyphs = buttonGlyphsFor(
        generation = LocalButtonGlyphGeneration.current,
        swapConfirmBack = LocalSwapConfirmBackButtons.current
    )
    val isStepEdited = 7 in wiz.editedSteps

    val musicEnabled = settings.homeMusicEnabled
    val rawMusicVolume = settings.musicVolume.coerceIn(0f, 1f)
    val musicVolume = if (musicEnabled) rawMusicVolume else 0f
    val uiSoundVolume = settings.uiSoundVolume.coerceIn(0f, 1f)
    val hapticStrength = if (settings.hapticFeedbackEnabled) {
        settings.hapticVibrationStrength.coerceIn(0f, 1f)
    } else {
        0f
    }
    val selectedGlyphStyle = settings.buttonGlyphStyle
    val isAdjustingSlider = wiz.isAdjustingSlider

    fun updateMusicVolume(target: Float, fromStep: Boolean = false) {
        val clamped = target.coerceIn(0f, 1f)
        if (fromStep && abs(clamped - musicVolume) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(view)
            return
        }
        viewModel.setHomeMusicEnabled(clamped > 0.005f)
        viewModel.setMusicVolume(clamped)
        viewModel.markWizardStepEdited(7)
    }

    fun updateUiSoundVolume(target: Float, fromStep: Boolean = false) {
        val clamped = target.coerceIn(0f, 1f)
        if (fromStep && abs(clamped - uiSoundVolume) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(view)
            return
        }
        viewModel.setUiSoundVolume(clamped)
        viewModel.markWizardStepEdited(7)
        if (clamped > 0.005f) {
            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM, previewVolumeOverride = clamped)
        }
    }

    fun updateHapticStrength(target: Float, fromStep: Boolean = false) {
        val clamped = target.coerceIn(0f, 1f)
        if (fromStep && abs(clamped - hapticStrength) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(view)
            return
        }
        viewModel.setHapticFeedbackEnabled(clamped > 0.005f)
        viewModel.setHapticVibrationStrength(clamped)
        viewModel.markWizardStepEdited(7)
        if (clamped > 0.005f) {
            ControllerFeedback.dispatchHapticTestBuzz(view, clamped)
        }
    }

    WizardStepScaffold(
        compact = compact,
        scrollable = false,
        footer = {
            val (idxNext, focusNext) = scope.register("wiz_audio_continue", row = 4, col = 0) {
                viewModel.advanceWizardStep()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAdjustingSlider) {
                        "Adjusting level — use ◀/▶ or [${glyphs.bumpers}], press [$glyphConfirm] when done"
                    } else {
                        "Press [$glyphConfirm] on any slider to lock ◀/▶ adjust (0% = Off), or [${glyphs.bumpers}] to quick-step"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAdjustingSlider) InfinityColors.ElectricCyan else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                WizardSmartContinuePill(
                    isEdited = isStepEdited,
                    buttonGlyph = glyphConfirm,
                    startGlyph = glyphs.start,
                    isFocused = focusNext,
                    accent = accent,
                    onClick = {
                        viewModel.onTouchInput()
                        scope.onSelectIndex(idxNext)
                        viewModel.advanceWizardStep()
                    },
                    modifier = Modifier.testTag("wizard_step7_continue_button")
                )
            }
        }
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("wizard_sound_controls_step")
        ) {
            // LEFT COLUMN: 3 Flush Hairline Slider Rows (col = 0, row = 0..2)
            Column(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                val musicCyan = Color(0xFF00E5FF)
                val menuSoundsViolet = Color(0xFFA855F7)
                val vibrationMint = Color(0xFF34D399)

                WizardFramelessSliderRow(
                    keyPrefix = "wiz_music_vol",
                    title = "Background Music",
                    subtitle = if (musicVolume > 0.005f) "Ambient menu music (fades after 2m idle)" else "Muted — raise above 0% to preview",
                    icon = Icons.Rounded.MusicNote,
                    value = musicVolume,
                    accent = musicCyan,
                    secondaryAccent = Color(0xFF38BDF8),
                    row = 0,
                    isAdjusting = isAdjustingSlider,
                    showSoundwaveBars = true,
                    glyphConfirm = glyphConfirm,
                    bumpersGlyph = glyphs.bumpers,
                    scope = scope,
                    compact = compact,
                    drawBottomHairline = true,
                    onTouchInput = viewModel::onTouchInput,
                    onToggleAdjust = { viewModel.setWizardAdjustingSlider(!isAdjustingSlider) },
                    onSetAdjusting = { viewModel.setWizardAdjustingSlider(it) },
                    onValueChange = { next -> updateMusicVolume(next, fromStep = false) },
                    onStepDelta = { delta -> updateMusicVolume(musicVolume + delta * 0.10f, fromStep = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("wizard_music_volume_slider")
                )

                WizardFramelessSliderRow(
                    keyPrefix = "wiz_ui_sound_vol",
                    title = "Menu Sound Volume",
                    subtitle = "Subtle watch ticks & confirmation cues (0% = Off)",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    value = uiSoundVolume,
                    accent = menuSoundsViolet,
                    secondaryAccent = Color(0xFFC084FC),
                    row = 1,
                    isAdjusting = isAdjustingSlider,
                    showSoundwaveBars = false,
                    glyphConfirm = glyphConfirm,
                    bumpersGlyph = glyphs.bumpers,
                    scope = scope,
                    compact = compact,
                    drawBottomHairline = true,
                    onTouchInput = viewModel::onTouchInput,
                    onToggleAdjust = { viewModel.setWizardAdjustingSlider(!isAdjustingSlider) },
                    onSetAdjusting = { viewModel.setWizardAdjustingSlider(it) },
                    onValueChange = { next -> updateUiSoundVolume(next, fromStep = false) },
                    onStepDelta = { delta -> updateUiSoundVolume(uiSoundVolume + delta * 0.10f, fromStep = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("wizard_ui_sound_volume_slider")
                )

                WizardFramelessSliderRow(
                    keyPrefix = "wiz_haptic_level",
                    title = "Vibration Level",
                    subtitle = "Tactile rumble on navigation & boundaries (0% = Off)",
                    icon = Icons.Rounded.Vibration,
                    value = hapticStrength,
                    accent = vibrationMint,
                    secondaryAccent = Color(0xFF6EE7B7),
                    row = 2,
                    isAdjusting = isAdjustingSlider,
                    showSoundwaveBars = false,
                    glyphConfirm = glyphConfirm,
                    bumpersGlyph = glyphs.bumpers,
                    scope = scope,
                    compact = compact,
                    drawBottomHairline = false,
                    onTouchInput = viewModel::onTouchInput,
                    onToggleAdjust = { viewModel.setWizardAdjustingSlider(!isAdjustingSlider) },
                    onSetAdjusting = { viewModel.setWizardAdjustingSlider(it) },
                    onValueChange = { next -> updateHapticStrength(next, fromStep = false) },
                    onStepDelta = { delta -> updateHapticStrength(hapticStrength + delta * 0.10f, fromStep = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("wizard_haptic_vibration_slider")
                )
            }

            FramelessVerticalHairline(
                alpha = 0.10f,
                modifier = Modifier
                    .padding(horizontal = if (compactWidth) 8.dp else 14.dp, vertical = 8.dp)
                    .fillMaxHeight()
            )

            // RIGHT COLUMN: Borderless 2x2 Hairline Button Cap Grid (col = 1..2, row = 0 & 2)
            Column(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Button Icons",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = if (compact) 12.sp else 13.5.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                    Text(
                        text = glyphStyleDisplayName(selectedGlyphStyle).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                FramelessHairlineDivider(alpha = 0.08f)

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    WizardGlyphHairlineCell(
                        style = ButtonGlyphStyle.GENERIC,
                        title = "Android",
                        subtitle = "AYN Dark Dome Caps",
                        cellAccent = Color.White,
                        isSelected = selectedGlyphStyle == ButtonGlyphStyle.GENERIC,
                        row = 0,
                        col = 1,
                        scope = scope,
                        compact = compact,
                        onTouchInput = viewModel::onTouchInput,
                        onSelect = {
                            viewModel.setButtonGlyphStyle(ButtonGlyphStyle.GENERIC)
                            viewModel.markWizardStepEdited(7)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("wizard_glyph_generic")
                    )
                    FramelessVerticalHairline(
                        alpha = 0.08f,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .fillMaxHeight()
                    )
                    WizardGlyphHairlineCell(
                        style = ButtonGlyphStyle.XBOX,
                        title = "Xbox",
                        subtitle = "ABXY Color Caps",
                        cellAccent = Color(0xFF22C55E),
                        isSelected = selectedGlyphStyle == ButtonGlyphStyle.XBOX,
                        row = 0,
                        col = 2,
                        scope = scope,
                        compact = compact,
                        onTouchInput = viewModel::onTouchInput,
                        onSelect = {
                            viewModel.setButtonGlyphStyle(ButtonGlyphStyle.XBOX)
                            viewModel.markWizardStepEdited(7)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("wizard_glyph_xbox")
                    )
                }

                FramelessHairlineDivider(alpha = 0.08f)

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    WizardGlyphHairlineCell(
                        style = ButtonGlyphStyle.PLAYSTATION,
                        title = "PlayStation",
                        subtitle = "Cross · Circle · Square",
                        cellAccent = Color(0xFF60A5FA),
                        isSelected = selectedGlyphStyle == ButtonGlyphStyle.PLAYSTATION,
                        row = 2,
                        col = 1,
                        scope = scope,
                        compact = compact,
                        onTouchInput = viewModel::onTouchInput,
                        onSelect = {
                            viewModel.setButtonGlyphStyle(ButtonGlyphStyle.PLAYSTATION)
                            viewModel.markWizardStepEdited(7)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("wizard_glyph_playstation")
                    )
                    FramelessVerticalHairline(
                        alpha = 0.08f,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .fillMaxHeight()
                    )
                    WizardGlyphHairlineCell(
                        style = ButtonGlyphStyle.NINTENDO,
                        title = "Nintendo",
                        subtitle = "BAYX Switch Caps",
                        cellAccent = Color(0xFFEF4444),
                        isSelected = selectedGlyphStyle == ButtonGlyphStyle.NINTENDO,
                        row = 2,
                        col = 2,
                        scope = scope,
                        compact = compact,
                        onTouchInput = viewModel::onTouchInput,
                        onSelect = {
                            viewModel.setButtonGlyphStyle(ButtonGlyphStyle.NINTENDO)
                            viewModel.markWizardStepEdited(7)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("wizard_glyph_nintendo")
                    )
                }
            }
        }
    }
}

internal fun glyphStyleDisplayName(style: ButtonGlyphStyle): String = when (style) {
    ButtonGlyphStyle.GENERIC -> "Android"
    ButtonGlyphStyle.XBOX -> "Xbox"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation"
    ButtonGlyphStyle.NINTENDO -> "Switch"
}

@Composable
private fun WizardFramelessSliderRow(
    keyPrefix: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    value: Float,
    accent: Color,
    secondaryAccent: Color,
    row: Int,
    isAdjusting: Boolean,
    showSoundwaveBars: Boolean,
    glyphConfirm: String,
    bumpersGlyph: String,
    scope: WizardFocusScope,
    compact: Boolean,
    drawBottomHairline: Boolean,
    onTouchInput: () -> Unit,
    onToggleAdjust: () -> Unit,
    onSetAdjusting: (Boolean) -> Unit,
    onValueChange: (Float) -> Unit,
    onStepDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = (value.coerceIn(0f, 1f) * 100f).roundToInt()
    val (idx, isFocused) = scope.register(
        key = keyPrefix,
        row = row,
        col = 0,
        onStep = onStepDelta
    ) {
        onToggleAdjust()
    }
    val activeAdjust = isFocused && isAdjusting
    val activeAccent = accent
    val readoutText = if (pct == 0) "OFF" else "$pct%"

    WizardFramelessRow(
        focusKey = "${keyPrefix}_row",
        isFocused = isFocused,
        isControllerMode = scope.isControllerMode,
        accent = activeAccent,
        secondaryAccent = secondaryAccent,
        statusBarColor = if (activeAdjust) activeAccent else null,
        isHighlighted = activeAdjust,
        drawBottomHairline = drawBottomHairline,
        onFocused = { scope.onSelectIndex(idx) },
        onClick = {
            onTouchInput()
            scope.onSelectIndex(idx)
        },
        modifier = modifier
    ) { focused ->
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (pct > 0 || activeAdjust) activeAccent else InfinityColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = if (compact) 11.5.sp else 12.5.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showSoundwaveBars && value > 0.005f) {
                            AnimatedMusicSoundwaveBars(
                                level = value,
                                primary = activeAccent,
                                secondary = secondaryAccent
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = if (compact) 10.sp else 11.sp),
                        color = if (activeAdjust) activeAccent.copy(alpha = 0.90f) else InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeAdjust) {
                    Text(
                        text = "◀ $readoutText ▶",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = activeAccent
                    )
                } else {
                    if (focused) {
                        Text(
                            text = "$glyphConfirm / $bumpersGlyph",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 9.5.sp
                            ),
                            color = InfinityColors.TextMuted
                        )
                    }
                    Text(
                        text = readoutText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 12.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (pct > 0) activeAccent else InfinityColors.TextMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = if (activeAdjust) 0.10f else 0.04f))
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            scope.onSelectIndex(idx)
                            onSetAdjusting(false)
                            onStepDelta(-1)
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $title",
                        tint = if (activeAdjust) activeAccent else InfinityColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Slider(
                    value = value.coerceIn(0f, 1f),
                    onValueChange = { next ->
                        onTouchInput()
                        scope.onSelectIndex(idx)
                        onSetAdjusting(false)
                        onValueChange(next)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = if (activeAdjust) activeAccent else Color.White,
                        activeTrackColor = activeAccent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .focusProperties { canFocus = false }
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = if (activeAdjust) 0.10f else 0.04f))
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            scope.onSelectIndex(idx)
                            onSetAdjusting(false)
                            onStepDelta(+1)
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $title",
                        tint = if (activeAdjust) activeAccent else InfinityColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Subtle 4-bar animated equalizer beside Music Volume.
 * Only composed when `musicVolume > 0.005f` so muted/idle states remain strictly 0 FPS.
 */
@Composable
private fun AnimatedMusicSoundwaveBars(
    level: Float,
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "musicPreviewSoundwave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "musicWavePhase"
    )
    val clampedLevel = level.coerceIn(0.15f, 1f)
    Canvas(
        modifier = modifier
            .size(width = 18.dp, height = 12.dp)
            .testTag("wizard_music_soundwave_bars")
    ) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
        val brush = Brush.verticalGradient(listOf(primary, secondary))
        val phaseOffsets = floatArrayOf(0f, 1.4f, 2.7f, 4.1f)
        for (i in 0 until barCount) {
            val wave = 0.5f + 0.5f * sin(phase + phaseOffsets[i])
            val h = size.height * (0.24f + 0.76f * wave * clampedLevel)
            val x = i * (barW + gap)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )
        }
    }
}

@Composable
private fun WizardGlyphHairlineCell(
    style: ButtonGlyphStyle,
    title: String,
    subtitle: String,
    cellAccent: Color,
    isSelected: Boolean,
    row: Int,
    col: Int,
    scope: WizardFocusScope,
    compact: Boolean,
    onTouchInput: () -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val generation = ButtonGlyphGeneration.defaultFor(style)
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val styleGlyphs = buttonGlyphsFor(generation, swapConfirmBack = swapConfirmBack)
    val (idx, isFocused) = scope.register("wiz_glyph_${style.name}", row = row, col = col) {
        onSelect()
    }
    val focusRequester = remember("wiz_glyph_cell_${style.name}") { FocusRequester() }
    LaunchedEffect(isFocused, scope.isControllerMode) {
        if (scope.isControllerMode && isFocused) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val activeFocus = scope.isControllerMode && isFocused
    val capSize = if (compact) 25.dp else 29.dp
    val bgColor by animateColorAsState(
        targetValue = when {
            activeFocus -> lerp(InfinityColors.GlassSurfaceFocusedTop, cellAccent, 0.16f).copy(alpha = 0.72f)
            isSelected -> cellAccent.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "glyphCellBg"
    )

    Row(
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { if (it.isFocused && !isFocused && scope.isControllerMode) scope.onSelectIndex(idx) }
            .focusable()
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onTouchInput()
                scope.onSelectIndex(idx)
                onSelect()
            }
            .padding(vertical = if (compact) 6.dp else 9.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(start = 2.dp, top = 6.dp, bottom = 6.dp)
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(if (activeFocus || isSelected) cellAccent else Color.Transparent)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = if (compact) 8.dp else 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 10.5.sp else 12.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected || activeFocus) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSelected) {
                    Text(
                        text = "● ACTIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = cellAccent
                    )
                }
            }

            // Bare matte dome button caps resting directly on the frameless surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ButtonGlyphCap(
                    key = styleGlyphs.confirm,
                    style = style,
                    generation = generation,
                    accent = cellAccent,
                    highlighted = isSelected || activeFocus,
                    capSize = capSize
                )
                ButtonGlyphCap(
                    key = styleGlyphs.back,
                    style = style,
                    generation = generation,
                    accent = cellAccent,
                    highlighted = isSelected || activeFocus,
                    capSize = capSize
                )
                ButtonGlyphCap(
                    key = styleGlyphs.favorite,
                    style = style,
                    generation = generation,
                    accent = cellAccent,
                    highlighted = isSelected || activeFocus,
                    capSize = capSize
                )
                ButtonGlyphCap(
                    key = styleGlyphs.search,
                    style = style,
                    generation = generation,
                    accent = cellAccent,
                    highlighted = isSelected || activeFocus,
                    capSize = capSize
                )
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.5.sp else 10.sp),
                color = if (isSelected) InfinityColors.TextSecondary else InfinityColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
