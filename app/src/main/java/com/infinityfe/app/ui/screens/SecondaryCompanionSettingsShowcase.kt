package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.viewmodel.InfinityUiState

sealed interface CompanionBackdropArt {
    data class CategoryArt(val category: SettingsCategory) : CompanionBackdropArt
    data class SubcategoryArt(val subcategory: SettingsSubcategory) : CompanionBackdropArt
}

fun resolveCompanionSettingsBackdropArt(coord: DualScreenUiState): CompanionBackdropArt {
    coord.selectedSettingsSubcategory?.let { openSub ->
        return CompanionBackdropArt.SubcategoryArt(openSub)
    }
    return CompanionBackdropArt.CategoryArt(coord.selectedSettingsCategory ?: coord.focusedSettingsCategory)
}

/**
 * Clean borderless manual page for Display 1 (3.92" Companion) while navigating the 7-tab
 * Settings screen on Display 0, featuring seamless cross-hinge category glow, a subtle corner
 * icon watermark, large editorial typography, and a glowing live-value pill.
 */
@Composable
fun SettingsTopShowcasePane(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val coord = uiState.coordinator
    val focusedCategory = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val activeSubpage = coord.selectedSettingsSubcategory
    val meta = coord.focusedSettingsItemMeta
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val isEditingText = coord.activeTextEditId != null && meta?.fieldId == coord.activeTextEditId
    val categoryAccent = settingsCategoryAccentColor(focusedCategory)
    val guideAccent = if (isEditingText) InfinityColors.Success else categoryAccent

    val backdropArt = remember(
        coord.selectedSettingsCategory,
        coord.selectedSettingsSubcategory,
        coord.focusedSettingsCategory
    ) {
        resolveCompanionSettingsBackdropArt(coord)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .companionHingeBridgedBackdrop(
                accent = guideAccent,
                secondaryAccent = InfinityColors.SteamSteel
            )
            .focusProperties { canFocus = false }
    ) {
        // Layer 1: Subtle borderless corner category icon watermark
        AnimatedContent(
            targetState = backdropArt,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            label = "companionSettingsBlurredBackdrop",
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("companion_settings_blurred_backdrop")
        ) { targetArt ->
            val watermarkIcon = when (targetArt) {
                is CompanionBackdropArt.CategoryArt -> settingsCategoryIcon(targetArt.category)
                is CompanionBackdropArt.SubcategoryArt -> settingsSubcategoryIcon(targetArt.subcategory)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = watermarkIcon,
                    contentDescription = null,
                    tint = guideAccent,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 10.dp)
                        .size(164.dp)
                        .alpha(0.055f)
                )
            }
        }

        // Layer 2: Clean Borderless Editorial Manual Page with Glowing Live-Value Pill
        val emulatorTarget = coord.emulatorPickerTarget
        val targetStateKey = Triple(
            emulatorTarget != null,
            coord.focusedEmulatorPickerTitle ?: "",
            Triple(focusedCategory, activeSubpage, meta?.key ?: "")
        )
        val guideIcon = when {
            emulatorTarget != null -> Icons.Rounded.SportsEsports
            activeSubpage != null -> settingsSubcategoryIcon(activeSubpage)
            else -> settingsCategoryIcon(focusedCategory)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("companion_settings_plain_english_guide")
        ) {
            AnimatedContent(
                targetState = targetStateKey,
                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                modifier = Modifier.fillMaxSize(),
                label = "companionSettingsInspector"
            ) { (_, _, _) ->
                val guide = if (emulatorTarget != null) {
                    friendlyExplanationForEmulator(
                        title = coord.focusedEmulatorPickerTitle ?: "Emulator Choice",
                        subtitle = coord.focusedEmulatorPickerSubtitle ?: ""
                    )
                } else {
                    plainEnglishGuideFor(
                        category = focusedCategory,
                        subcategory = activeSubpage,
                        focusedMeta = meta,
                        isDetailFocused = coord.settingsDetailFocused,
                        isEditingText = isEditingText,
                        glyphs = glyphs
                    )
                }
                val breadcrumb = if (emulatorTarget != null) {
                    "CHOOSE EMULATOR"
                } else {
                    buildString {
                        append(focusedCategory.label.uppercase())
                        if (activeSubpage != null && activeSubpage.label != focusedCategory.label) {
                            append("  ›  ${activeSubpage.label.uppercase()}")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Header zone with bare colored category icon, headline, and glowing live-value pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = guideIcon,
                            contentDescription = null,
                            tint = guideAccent,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = breadcrumb,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = guideAccent.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = guide.headline.ifBlank { focusedCategory.label },
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = 21.sp,
                                    lineHeight = 25.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val livePillText = when {
                            emulatorTarget != null -> "Emulator"
                            isEditingText -> "Typing…"
                            coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank() -> meta.currentValue
                            coord.settingsDetailFocused && meta != null -> when {
                                meta.opensSubpage -> "Subpage"
                                meta.kind == SettingsControlKind.TEXT_FIELD -> "Input"
                                meta.kind == SettingsControlKind.STEPPER -> "Option"
                                meta.kind == SettingsControlKind.TOGGLE -> "Toggle"
                                meta.kind == SettingsControlKind.ACTION -> "Action"
                                else -> null
                            }
                            else -> null
                        }
                        if (!livePillText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = guideAccent.copy(alpha = 0.16f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            guideAccent.copy(alpha = 0.78f),
                                            guideAccent.copy(alpha = 0.36f)
                                        )
                                    )
                                ),
                                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            ) {
                                Text(
                                    text = livePillText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = InfinityMonoFont,
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    FramelessHairlineDivider(accent = guideAccent, alpha = 0.10f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = guide.explanation,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 23.sp
                            ),
                            color = InfinityColors.TextPrimary.copy(alpha = 0.95f)
                        )

                        val whyHelps = guide.whyItHelps
                        if (!whyHelps.isNullOrBlank()) {
                            FramelessHairlineDivider(alpha = 0.07f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(guideAccent)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = guideAccent,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = "Why it helps: $whyHelps",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    ),
                                    color = InfinityColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val tipLine = guide.tip
                        if (!tipLine.isNullOrBlank()) {
                            FramelessHairlineDivider(alpha = 0.07f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = guideAccent,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = tipLine,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.5.sp
                                    ),
                                    color = InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
