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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
import com.infinityfe.app.ui.components.InfinityIconBadge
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
                                    artPrimary.copy(alpha = 0.18f),
                                    artSecondary.copy(alpha = 0.08f),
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
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .alpha(0.14f),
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
                                    InfinityColors.ObsidianBase.copy(alpha = 0.58f),
                                    InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                                    InfinityColors.ObsidianBase.copy(alpha = 0.84f)
                                )
                            )
                        )
                )
            }
        }

        // Layer 2: Editorial Spotlight Guide Card (18sp headline, 15sp body, category-matched stripe & icon badge, tip pill)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val emulatorTarget = coord.emulatorPickerTarget
            val targetStateKey = Triple(
                emulatorTarget != null,
                coord.focusedEmulatorPickerTitle ?: "",
                Triple(focusedCategory, activeSubpage, meta?.key ?: "")
            )
            val guideAccent = if (isEditingText) InfinityColors.Success else activeArtPrimary
            val guideSecondary = if (isEditingText) accent else activeArtSecondary
            val guideIcon = when {
                emulatorTarget != null -> Icons.Rounded.SportsEsports
                activeSubpage != null -> settingsSubcategoryIcon(activeSubpage)
                else -> settingsCategoryIcon(focusedCategory)
            }
            val guideShape = RoundedCornerShape(18.dp)

            Surface(
                shape = guideShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            guideAccent.copy(alpha = 0.84f),
                            guideSecondary.copy(alpha = 0.50f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(guideShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceFocusedTop.copy(alpha = 0.86f),
                                InfinityColors.GlassSurfaceFocusedBottom.copy(alpha = 0.92f)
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
                    val breadcrumb = if (emulatorTarget != null) {
                        "CHOOSE A GAME PLAYER"
                    } else {
                        buildString {
                            append(focusedCategory.label.uppercase())
                            if (activeSubpage != null) append("  ›  ${activeSubpage.label.uppercase()}")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Category color-matched glowing vertical accent stripe
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            guideAccent,
                                            guideSecondary,
                                            guideAccent.copy(alpha = 0.45f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Editorial Header: Color-matched Icon Badge + Breadcrumb + Large 18sp Headline + Control Kind Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InfinityIconBadge(
                                    icon = guideIcon,
                                    accent = guideAccent,
                                    isFocused = true,
                                    size = 38.dp,
                                    iconSize = 21.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = breadcrumb,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = guideAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = guide.headline.ifBlank { focusedCategory.label },
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 18.sp,
                                            lineHeight = 22.sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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

                            // Large 15sp plain-English "What It Does" body with generous 22sp line height
                            Text(
                                text = guide.explanation,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                ),
                                color = InfinityColors.TextPrimary.copy(alpha = 0.96f)
                            )

                            // "Why It Helps" editorial callout block
                            val whyHelps = guide.whyItHelps
                            if (!whyHelps.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = guideAccent.copy(alpha = 0.11f),
                                    border = BorderStroke(1.dp, guideAccent.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = guideAccent,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(15.dp)
                                        )
                                        Text(
                                            text = "Why it helps: $whyHelps",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp
                                            ),
                                            color = InfinityColors.TextPrimary.copy(alpha = 0.90f)
                                        )
                                    }
                                }
                            }

                            // Live Current Value pill + Styled Quick Tip badge
                            if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Current Value:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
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
                                    color = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, guideAccent.copy(alpha = 0.48f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = guideAccent.copy(alpha = 0.22f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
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
                                                    text = "TIP",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.5.sp,
                                                        letterSpacing = 0.6.sp
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = guideAccent
                                                )
                                            }
                                        }
                                        Text(
                                            text = tipLine,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.5.sp,
                                                lineHeight = 17.sp
                                            ),
                                            color = InfinityColors.TextPrimary.copy(alpha = 0.94f),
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
