package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import kotlin.math.roundToInt

/**
 * Step 7 of 8 — Sound, Haptics & Button Glyphs.
 * 2-column layout:
 * - Left column: Live ambient music toggle + interactive 0–100% sliders for Music Volume,
 *   Haptic Audio Volume, and Haptic Vibration Level (with live audio & buzz feedback).
 * - Right column: 2×2 visual controller cards showing real colored A/B/X/Y caps for Xbox,
 *   PlayStation, Nintendo, and Generic glyph styles.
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
    val view = LocalView.current
    val settings = uiState.settings
    val wiz = uiState.coordinator.setupWizard
    val glyphs = buttonGlyphsFor(
        generation = LocalButtonGlyphGeneration.current,
        swapConfirmBack = com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons.current
    )
    val isStepEdited = 7 in wiz.editedSteps
    val rowSpacing = UiTokens.wizardRowSpacing(compactWidth)
    val sectionSpacing = UiTokens.wizardSectionSpacing(compact)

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
        if (fromStep && kotlin.math.abs(clamped - musicVolume) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(view)
            return
        }
        viewModel.setHomeMusicEnabled(clamped > 0.005f)
        viewModel.setMusicVolume(clamped)
        viewModel.markWizardStepEdited(7)
    }

    fun updateUiSoundVolume(target: Float, fromStep: Boolean = false) {
        val clamped = target.coerceIn(0f, 1f)
        if (fromStep && kotlin.math.abs(clamped - uiSoundVolume) < 0.001f) {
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
        if (fromStep && kotlin.math.abs(clamped - hapticStrength) < 0.001f) {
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
            val ctaAccent = wizardSmartContinueAccent(
                isEdited = isStepEdited,
                stepAccent = accent,
                isFocused = focusNext
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAdjustingSlider) {
                        "Adjusting slider — use ◀/▶ or [${glyphs.bumpers}], press [$glyphConfirm] when done"
                    } else {
                        "Press [$glyphConfirm] to adjust sliders with ◀/▶ (0% = Off), or [${glyphs.bumpers}] to step"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                    color = if (isAdjustingSlider) InfinityColors.ActiveSelectionPaleYellow else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                ConsoleFocusItem(
                    focusKey = "wiz_step7_next_btn",
                    isSelected = focusNext,
                    isControllerMode = scope.isControllerMode,
                    accent = ctaAccent,
                    shape = RoundedCornerShape(999.dp),
                    focusedScale = 1.05f,
                    onFocused = { scope.onSelectIndex(idxNext) }
                ) {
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
        }
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("wizard_sound_controls_step"),
            horizontalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            // LEFT COLUMN: 3 Interactive 0–100% Sliders where 0% is Off (col = 0)
            Column(
                modifier = Modifier
                    .weight(1.10f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing)
            ) {
                WizardInteractiveLevelSliderCard(
                    keyPrefix = "wiz_music_vol",
                    title = "Background Music Volume",
                    subtitle = if (musicVolume > 0.005f) "Ambient menu music (fades after 2m idle)" else "Off (raise above 0% to enable)",
                    icon = Icons.Rounded.MusicNote,
                    value = musicVolume,
                    accent = InfinityColors.SteamCoolBlue,
                    row = 0,
                    isAdjusting = isAdjustingSlider,
                    glyphConfirm = glyphConfirm,
                    bumpersGlyph = glyphs.bumpers,
                    scope = scope,
                    compactWidth = compactWidth,
                    compact = compact,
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

                WizardInteractiveLevelSliderCard(
                    keyPrefix = "wiz_ui_sound_vol",
                    title = "Menu Sound Volume",
                    subtitle = "SteamOS matte focus ticks & confirm cues (0% = Off)",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    value = uiSoundVolume,
                    accent = InfinityColors.SteamCoolBlue,
                    row = 1,
                    isAdjusting = isAdjustingSlider,
                    glyphConfirm = glyphConfirm,
                    bumpersGlyph = glyphs.bumpers,
                    scope = scope,
                    compactWidth = compactWidth,
                    compact = compact,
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

                WizardInteractiveLevelSliderCard(
                    keyPrefix = "wiz_haptic_level",
                    title = "Vibration Level",
                    subtitle = "Tactile handheld rumble on clicks & boundaries (0% = Off)",
                    icon = Icons.Rounded.Vibration,
                    value = hapticStrength,
                    accent = InfinityColors.SteamCoolBlue,
                    row = 2,
                    isAdjusting = isAdjustingSlider,
                    glyphConfirm = glyphConfirm,
                    bumpersGlyph = glyphs.bumpers,
                    scope = scope,
                    compactWidth = compactWidth,
                    compact = compact,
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

            // RIGHT COLUMN: 4 Button Glyph Styles (AYN, Xbox, PlayStation, Switch)
            InfinityCard(
                isHighlighted = false,
                accent = InfinityColors.SteamCoolBlue,
                cornerRadius = 16.dp,
                containerColor = InfinityColors.GlassSurfaceTop,
                containerBottomColor = InfinityColors.GlassSurfaceBottom,
                restingBorderColor = InfinityColors.HairlineBorder,
                contentPadding = PaddingValues(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = if (compact) 8.dp else 10.dp
                ),
                modifier = Modifier
                    .weight(0.90f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            InfinityIconBadge(
                                icon = Icons.Rounded.SportsEsports,
                                accent = InfinityColors.SteamCoolBlue,
                                isFocused = true,
                                size = if (compact) 26.dp else 30.dp,
                                iconSize = if (compact) 14.dp else 16.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Button Glyph Style",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = InfinityDisplayFont,
                                        fontSize = if (compact) 12.5.sp else 14.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Match your handheld face buttons",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        InfinityPillBadge(
                            text = glyphStyleDisplayName(selectedGlyphStyle),
                            accent = InfinityColors.SteamCoolBlue,
                            filled = true,
                            compact = true
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(rowSpacing)
                    ) {
                        WizardGlyphStyleVisualCard(
                            style = ButtonGlyphStyle.GENERIC,
                            title = "AYN",
                            subtitle = "AYN Matte Caps",
                            accent = Color.White,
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
                        WizardGlyphStyleVisualCard(
                            style = ButtonGlyphStyle.XBOX,
                            title = "Xbox",
                            subtitle = "ABXY Color Jewels",
                            accent = Color(0xFF22C55E),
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

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(rowSpacing)
                    ) {
                        WizardGlyphStyleVisualCard(
                            style = ButtonGlyphStyle.PLAYSTATION,
                            title = "PlayStation",
                            subtitle = "Cross • Circle • Square",
                            accent = Color(0xFF60A5FA),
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
                        WizardGlyphStyleVisualCard(
                            style = ButtonGlyphStyle.NINTENDO,
                            title = "Switch",
                            subtitle = "BAYX Switch Layout",
                            accent = Color(0xFFEF4444),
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
}

internal fun glyphStyleDisplayName(style: ButtonGlyphStyle): String = when (style) {
    ButtonGlyphStyle.GENERIC -> "AYN"
    ButtonGlyphStyle.XBOX -> "Xbox"
    ButtonGlyphStyle.PLAYSTATION -> "PlayStation"
    ButtonGlyphStyle.NINTENDO -> "Switch"
}

@Composable
private fun WizardInteractiveLevelSliderCard(
    keyPrefix: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    value: Float,
    accent: Color,
    row: Int,
    isAdjusting: Boolean,
    glyphConfirm: String,
    bumpersGlyph: String,
    scope: WizardFocusScope,
    compactWidth: Boolean,
    compact: Boolean,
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
    val activeAccent = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow else accent
    val readoutText = if (pct == 0) "OFF" else "$pct%"

    ConsoleFocusItem(
        focusKey = "${keyPrefix}_card",
        isSelected = isFocused,
        isControllerMode = scope.isControllerMode,
        accent = activeAccent,
        shape = RoundedCornerShape(14.dp),
        focusedScale = if (activeAdjust) 1.035f else 1.02f,
        containerColor = InfinityColors.GlassSurfaceTop,
        containerBottomColor = InfinityColors.GlassSurfaceBottom,
        focusedContainerColor = if (activeAdjust) {
            InfinityColors.semanticGlassTop(InfinityColors.ActiveSelectionPaleYellow, 0.28f)
        } else {
            InfinityColors.semanticGlassTop(accent, 0.24f)
        },
        focusedContainerBottomColor = if (activeAdjust) {
            InfinityColors.semanticGlassBottom(accent, strength = 0.20f)
        } else {
            InfinityColors.semanticGlassBottom(accent, strength = 0.16f)
        },
        restingBorderColor = accent.copy(alpha = 0.30f),
        bringIntoViewOnFocus = false,
        onFocused = { scope.onSelectIndex(idx) },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable {
                    onTouchInput()
                    scope.onSelectIndex(idx)
                }
                .padding(
                    horizontal = UiTokens.wizardCardHorizontalPadding(compactWidth),
                    vertical = if (compact) 4.dp else 6.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                InfinityIconBadge(
                    icon = icon,
                    accent = if (pct > 0 || activeAdjust) activeAccent else InfinityColors.TextMuted,
                    isFocused = isFocused,
                    size = if (compact) 24.dp else 28.dp,
                    iconSize = if (compact) 13.dp else 15.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            lineHeight = if (compact) 13.5.sp else 14.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 9.5.sp else 10.sp,
                            lineHeight = if (compact) 11.5.sp else 12.5.sp
                        ),
                        color = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.90f) else InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeAdjust) {
                    InfinityPillBadge(
                        text = "◀ $readoutText ▶",
                        accent = InfinityColors.ActiveSelectionPaleYellow,
                        filled = true,
                        compact = true,
                        monospace = true
                    )
                } else {
                    if (isFocused) {
                        InfinityPillBadge(
                            text = "$glyphConfirm Adjust • $bumpersGlyph",
                            accent = accent,
                            filled = false,
                            compact = true
                        )
                    }
                    InfinityPillBadge(
                        text = readoutText,
                        accent = if (pct > 0) accent else InfinityColors.TextMuted,
                        filled = isFocused && pct > 0,
                        compact = true,
                        monospace = true
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (activeAdjust) {
                        InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.22f)
                    } else {
                        InfinityColors.ObsidianElevated.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        width = if (activeAdjust) 1.4.dp else 1.dp,
                        color = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow else accent.copy(alpha = 0.42f)
                    ),
                    modifier = Modifier
                        .size(if (compact) 26.dp else 30.dp)
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            scope.onSelectIndex(idx)
                            onSetAdjusting(false)
                            onStepDelta(-1)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease $title",
                            tint = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow else accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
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
                        thumbColor = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow else Color.White,
                        activeTrackColor = activeAccent,
                        inactiveTrackColor = InfinityColors.ObsidianElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .focusProperties { canFocus = false }
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (activeAdjust) {
                        InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.22f)
                    } else {
                        InfinityColors.ObsidianElevated.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        width = if (activeAdjust) 1.4.dp else 1.dp,
                        color = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow else accent.copy(alpha = 0.42f)
                    ),
                    modifier = Modifier
                        .size(if (compact) 26.dp else 30.dp)
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            scope.onSelectIndex(idx)
                            onSetAdjusting(false)
                            onStepDelta(+1)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase $title",
                            tint = if (activeAdjust) InfinityColors.ActiveSelectionPaleYellow else accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardGlyphStyleVisualCard(
    style: ButtonGlyphStyle,
    title: String,
    subtitle: String,
    accent: Color,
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
    val swapConfirmBack = com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons.current
    val styleGlyphs = buttonGlyphsFor(generation, swapConfirmBack = swapConfirmBack)
    val (idx, focused) = scope.register("wiz_glyph_${style.name}", row = row, col = col) {
        onSelect()
    }
    val capSize = if (compact) 25.dp else 30.dp

    ConsoleFocusItem(
        focusKey = "wiz_glyph_card_${style.name}",
        isSelected = focused,
        isControllerMode = scope.isControllerMode,
        accent = accent,
        focusedScale = 1.03f,
        containerColor = if (isSelected) {
            InfinityColors.semanticGlassTop(accent, 0.24f)
        } else {
            InfinityColors.GlassSurfaceTop
        },
        containerBottomColor = if (isSelected) {
            InfinityColors.semanticGlassBottom(accent, strength = 0.15f)
        } else {
            InfinityColors.GlassSurfaceBottom
        },
        focusedContainerColor = InfinityColors.semanticGlassTop(accent, 0.32f),
        focusedContainerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.20f),
        restingBorderColor = if (isSelected) accent.copy(alpha = 0.80f) else InfinityColors.HairlineBorder,
        restingHaloAlpha = if (isSelected) 0.14f else 0f,
        bringIntoViewOnFocus = false,
        onFocused = { scope.onSelectIndex(idx) },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable {
                    onTouchInput()
                    scope.onSelectIndex(idx)
                    onSelect()
                }
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 7.dp else 9.dp),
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
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = if (compact) 11.5.sp else 13.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSelected) {
                    InfinityPillBadge(
                        text = "ACTIVE",
                        accent = accent,
                        filled = true,
                        compact = true
                    )
                }
            }

            // Real colored A / B / X / Y button caps in a sleek controller showcase tray
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.72f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected || focused) accent.copy(alpha = 0.45f) else InfinityColors.HairlineBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.08f), Color.Transparent)
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = if (compact) 6.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ButtonGlyphCap(
                        key = styleGlyphs.confirm,
                        style = style,
                        generation = generation,
                        accent = accent,
                        highlighted = true,
                        capSize = capSize
                    )
                    ButtonGlyphCap(
                        key = styleGlyphs.back,
                        style = style,
                        generation = generation,
                        accent = accent,
                        highlighted = true,
                        capSize = capSize
                    )
                    ButtonGlyphCap(
                        key = styleGlyphs.favorite,
                        style = style,
                        generation = generation,
                        accent = accent,
                        highlighted = true,
                        capSize = capSize
                    )
                    ButtonGlyphCap(
                        key = styleGlyphs.search,
                        style = style,
                        generation = generation,
                        accent = accent,
                        highlighted = true,
                        capSize = capSize
                    )
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.5.sp else 10.sp),
                color = if (isSelected) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
