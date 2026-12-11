package com.infinityfe.app.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.SettingsCategoryIllustration
import com.infinityfe.app.ui.components.SettingsSubcategoryIllustration
import com.infinityfe.app.ui.components.categoryColorTriad
import com.infinityfe.app.ui.components.subcategoryColorTriad
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

sealed interface CompanionBackdropArt {
    data class CategoryArt(val category: SettingsCategory) : CompanionBackdropArt
    data class SubcategoryArt(val subcategory: SettingsSubcategory) : CompanionBackdropArt
}

fun resolveCompanionSettingsBackdropArt(coord: DualScreenUiState): CompanionBackdropArt {
    coord.selectedSettingsSubcategory?.let { openSub ->
        return CompanionBackdropArt.SubcategoryArt(openSub)
    }
    coord.selectedSettingsCategory?.let { openCategory ->
        val hoveredSub = openCategory.subcategories.getOrNull(coord.focusedSettingsItemIndex)
        return if (hoveredSub != null) {
            CompanionBackdropArt.SubcategoryArt(hoveredSub)
        } else {
            CompanionBackdropArt.CategoryArt(openCategory)
        }
    }
    return CompanionBackdropArt.CategoryArt(coord.focusedSettingsCategory)
}

@Composable
fun SettingsTopShowcasePane(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val focusedCategory = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val activeSubpage = coord.selectedSettingsSubcategory
    val meta = coord.focusedSettingsItemMeta
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val isEditingText = coord.activeTextEditId != null && meta?.fieldId == coord.activeTextEditId
    val backdropArt = remember(
        coord.selectedSettingsCategory,
        coord.selectedSettingsSubcategory,
        coord.focusedSettingsCategory,
        coord.focusedSettingsItemIndex
    ) {
        resolveCompanionSettingsBackdropArt(coord)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .focusProperties { canFocus = false }
    ) {
        // Layer 1: Locked edge-to-edge full-bleed color-filled Category or Subcategory illustration
        val isSingleScreenMode = uiState.settings.screenMode == com.infinityfe.app.data.prefs.ScreenMode.FORCE_SINGLE
        val (activeArtPrimary, activeArtSecondary, _) = when (backdropArt) {
            is CompanionBackdropArt.CategoryArt -> categoryColorTriad(backdropArt.category)
            is CompanionBackdropArt.SubcategoryArt -> subcategoryColorTriad(backdropArt.subcategory)
        }
        AnimatedContent(
            targetState = backdropArt,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            label = "companionSettingsBlurredBackdrop",
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("companion_settings_blurred_backdrop")
        ) { targetArt ->
            val (artPrimary, artSecondary, _) = when (targetArt) {
                is CompanionBackdropArt.CategoryArt -> categoryColorTriad(targetArt.category)
                is CompanionBackdropArt.SubcategoryArt -> subcategoryColorTriad(targetArt.subcategory)
            }
            val blurRadius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 5.5.dp else 0.dp
            val artAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.20f else 0.14f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    artPrimary.copy(alpha = 0.14f),
                                    artSecondary.copy(alpha = 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.74f
                            scaleY = 1.74f
                        }
                        .blur(radius = blurRadius)
                        .alpha(artAlpha),
                    contentAlignment = Alignment.Center
                ) {
                    when (targetArt) {
                        is CompanionBackdropArt.CategoryArt -> SettingsCategoryIllustration(
                            category = targetArt.category,
                            accentColor = artPrimary,
                            secondaryColor = artSecondary,
                            isFocused = true,
                            fillProgress = 1f,
                            modifier = Modifier.fillMaxSize()
                        )
                        is CompanionBackdropArt.SubcategoryArt -> SettingsSubcategoryIllustration(
                            subcategory = targetArt.subcategory,
                            accentColor = artPrimary,
                            secondaryColor = artSecondary,
                            isFocused = true,
                            fillProgress = 1f,
                            isSingleScreenMode = isSingleScreenMode,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.ObsidianBase.copy(alpha = 0.62f),
                                    InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                                    InfinityColors.ObsidianBase.copy(alpha = 0.82f)
                                )
                            )
                        )
                )
            }
        }

        // Layer 2: Centered Plain-English Guide Card & Current Value ONLY (locked to full-screen stage)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val emulatorTarget = coord.emulatorPickerTarget
            val targetStateKey = Triple(
                emulatorTarget != null,
                coord.focusedEmulatorPickerTitle ?: "",
                Triple(focusedCategory, activeSubpage, meta?.key ?: "")
            )
            val guideAccent = if (isEditingText) InfinityColors.Success else activeArtPrimary
            val guideShape = RoundedCornerShape(18.dp)

            Surface(
                shape = guideShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        if (isEditingText) {
                            listOf(InfinityColors.Success.copy(alpha = 0.76f), accent.copy(alpha = 0.48f))
                        } else {
                            listOf(guideAccent.copy(alpha = 0.74f), activeArtSecondary.copy(alpha = 0.48f))
                        }
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(guideShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceFocusedTop.copy(alpha = 0.78f),
                                InfinityColors.GlassSurfaceFocusedBottom.copy(alpha = 0.86f)
                            )
                        )
                    )
                    .testTag("companion_settings_plain_english_guide")
            ) {
                AnimatedContent(
                    targetState = targetStateKey,
                    transitionSpec = { ConsoleMotion.crossfadeTransition() },
                    label = "companionSettingsInspector"
                ) { (_, _, _) ->
                    val guide = if (emulatorTarget != null) {
                        friendlyExplanationForEmulator(
                            title = coord.focusedEmulatorPickerTitle ?: "Game Player Choice",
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
                    val headerTitle = if (emulatorTarget != null) {
                        "Choose a Game Player"
                    } else {
                        buildString {
                            append(focusedCategory.label)
                            if (activeSubpage != null) append(" › ${activeSubpage.label}")
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = guideAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = guide.headline.ifBlank { headerTitle },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (emulatorTarget != null) {
                                CompanionBadge(text = "PLAYER", color = guideAccent, filled = true)
                            } else if (coord.settingsDetailFocused && meta != null) {
                                val badgeLabel = when {
                                    isEditingText -> "TYPING"
                                    meta.opensSubpage -> "MENU"
                                    meta.kind == SettingsControlKind.TEXT_FIELD -> "TEXT"
                                    meta.kind == SettingsControlKind.STEPPER -> "CHOICE"
                                    meta.kind == SettingsControlKind.TOGGLE -> "SWITCH"
                                    meta.kind == SettingsControlKind.ACTION -> "BUTTON"
                                    else -> "INFO"
                                }
                                CompanionBadge(
                                    text = badgeLabel,
                                    color = if (isEditingText) InfinityColors.Success else guideAccent,
                                    filled = true
                                )
                            }
                        }

                        Text(
                            text = guide.explanation,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp
                            ),
                            color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Current:",
                                    style = MaterialTheme.typography.labelMedium,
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
                                shape = RoundedCornerShape(10.dp),
                                color = InfinityColors.ObsidianBase.copy(alpha = 0.58f),
                                border = BorderStroke(1.dp, guideAccent.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = guideAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tipLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
