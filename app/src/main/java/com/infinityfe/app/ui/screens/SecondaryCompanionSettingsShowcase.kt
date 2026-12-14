package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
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
            .background(InfinityColors.ObsidianBase)
            .focusProperties { canFocus = false }
    ) {
        // Layer 1: Clean subtle monochrome SteamOS watermark icon backdrop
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                InfinityColors.SteamCoolBlue.copy(alpha = 0.10f),
                                InfinityColors.ObsidianBase
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = watermarkIcon,
                    contentDescription = null,
                    tint = InfinityColors.TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 12.dp)
                        .size(168.dp)
                        .alpha(0.045f)
                )
            }
        }

        // Layer 2: Full-Height Editorial Settings Guide with clean SteamOS typography and standard Material icons
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            val emulatorTarget = coord.emulatorPickerTarget
            val targetStateKey = Triple(
                emulatorTarget != null,
                coord.focusedEmulatorPickerTitle ?: "",
                Triple(focusedCategory, activeSubpage, meta?.key ?: "")
            )
            val guideAccent = if (isEditingText) InfinityColors.Success else InfinityColors.SteamCoolBlue
            val guideSecondary = InfinityColors.SteamSteel
            val guideIcon = when {
                emulatorTarget != null -> Icons.Rounded.SportsEsports
                activeSubpage != null -> settingsSubcategoryIcon(activeSubpage)
                else -> settingsCategoryIcon(focusedCategory)
            }
            val guideShape = RoundedCornerShape(14.dp)

            Surface(
                shape = guideShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(guideShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.SmokedGlassTop,
                                InfinityColors.SmokedGlassBottom
                            )
                        )
                    )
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
                        "Choose Emulator"
                    } else {
                        buildString {
                            append(focusedCategory.label)
                            if (activeSubpage != null && activeSubpage.label != focusedCategory.label) {
                                append("  ›  ${activeSubpage.label}")
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            guideAccent,
                                            guideSecondary.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InfinityIconBadge(
                                    icon = guideIcon,
                                    accent = InfinityColors.TextPrimary,
                                    isFocused = false,
                                    size = 42.dp,
                                    iconSize = 22.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = breadcrumb,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InfinityColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = guide.headline.ifBlank { focusedCategory.label },
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 21.sp,
                                            lineHeight = 25.sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (emulatorTarget != null) {
                                    CompanionBadge(text = "Emulator", color = guideSecondary, filled = false)
                                } else if (coord.settingsDetailFocused && meta != null) {
                                    val badgeLabel = when {
                                        isEditingText -> "Typing"
                                        meta.opensSubpage -> "Page"
                                        meta.kind == SettingsControlKind.TEXT_FIELD -> "Text"
                                        meta.kind == SettingsControlKind.STEPPER -> "Option"
                                        meta.kind == SettingsControlKind.TOGGLE -> "Toggle"
                                        meta.kind == SettingsControlKind.ACTION -> "Action"
                                        else -> "Info"
                                    }
                                    CompanionBadge(
                                        text = badgeLabel,
                                        color = if (isEditingText) InfinityColors.Success else guideSecondary,
                                        filled = isEditingText
                                    )
                                }
                            }

                            Text(
                                text = guide.explanation,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp
                                ),
                                color = InfinityColors.TextPrimary.copy(alpha = 0.96f)
                            )

                            val whyHelps = guide.whyItHelps
                            if (!whyHelps.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = InfinityColors.ObsidianElevated,
                                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = guideAccent,
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .size(17.dp)
                                        )
                                        Text(
                                            text = "Why it helps: $whyHelps",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 20.5.sp
                                            ),
                                            color = InfinityColors.TextPrimary.copy(alpha = 0.93f)
                                        )
                                    }
                                }
                            }

                            if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Current Setting:",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = InfinityColors.TextSecondary
                                    )
                                    CompanionBadge(
                                        text = meta.currentValue,
                                        color = guideAccent,
                                        filled = true
                                    )
                                }
                            }

                            val tipLine = guide.tip
                            if (!tipLine.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = InfinityColors.ObsidianBase.copy(alpha = 0.84f),
                                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = InfinityColors.ObsidianElevated,
                                            modifier = Modifier.padding(top = 1.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lightbulb,
                                                    contentDescription = null,
                                                    tint = guideAccent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Tip",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InfinityColors.TextPrimary
                                                )
                                            }
                                        }
                                        Text(
                                            text = tipLine,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 19.5.sp
                                            ),
                                            color = InfinityColors.TextSecondary,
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
    }
}
