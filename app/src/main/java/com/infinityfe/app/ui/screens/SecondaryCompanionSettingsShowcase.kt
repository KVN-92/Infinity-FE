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

        // Layer 2: Full-Height Edge-to-Edge Editorial Settings Guide (22sp headline, 17.5sp body, 15sp callout, 14.5sp practical tip)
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
            val guideAccent = if (isEditingText) InfinityColors.Success else activeArtPrimary
            val guideSecondary = if (isEditingText) accent else activeArtSecondary
            val guideIcon = when {
                emulatorTarget != null -> Icons.Rounded.SportsEsports
                activeSubpage != null -> settingsSubcategoryIcon(activeSubpage)
                else -> settingsCategoryIcon(focusedCategory)
            }
            val guideShape = RoundedCornerShape(14.dp)

            Surface(
                shape = guideShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            guideAccent.copy(alpha = 0.86f),
                            guideSecondary.copy(alpha = 0.52f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(guideShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceFocusedTop.copy(alpha = 0.88f),
                                InfinityColors.GlassSurfaceFocusedBottom.copy(alpha = 0.94f)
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

                    Row(modifier = Modifier.fillMaxSize()) {
                        // Category color-matched glowing vertical accent stripe
                        Box(
                            modifier = Modifier
                                .width(6.dp)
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
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Editorial Header: Color-matched Icon Badge + Breadcrumb + Large 22sp Headline + Control Kind Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InfinityIconBadge(
                                    icon = guideIcon,
                                    accent = guideAccent,
                                    isFocused = true,
                                    size = 44.dp,
                                    iconSize = 24.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = breadcrumb,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            letterSpacing = 0.9.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = guideAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = guide.headline.ifBlank { focusedCategory.label },
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 22.sp,
                                            lineHeight = 26.sp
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

                            // Large 17.5sp plain-English "What It Does" body with generous 25sp line height
                            Text(
                                text = guide.explanation,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 17.5.sp,
                                    lineHeight = 25.sp
                                ),
                                color = InfinityColors.TextPrimary.copy(alpha = 0.97f)
                            )

                            // "Why It Helps" editorial callout block
                            val whyHelps = guide.whyItHelps
                            if (!whyHelps.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = guideAccent.copy(alpha = 0.13f),
                                    border = BorderStroke(1.2.dp, guideAccent.copy(alpha = 0.36f)),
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
                                                .size(18.dp)
                                        )
                                        Text(
                                            text = "Why it helps: $whyHelps",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 15.sp,
                                                lineHeight = 21.sp
                                            ),
                                            color = InfinityColors.TextPrimary.copy(alpha = 0.94f)
                                        )
                                    }
                                }
                            }

                            // Live Current Value pill
                            if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Current Setting:",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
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

                            // Practical Handheld Tip card
                            val tipLine = guide.tip
                            if (!tipLine.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = InfinityColors.ObsidianBase.copy(alpha = 0.78f),
                                    border = BorderStroke(1.2.dp, guideAccent.copy(alpha = 0.54f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = guideAccent.copy(alpha = 0.24f),
                                            modifier = Modifier.padding(top = 1.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lightbulb,
                                                    contentDescription = null,
                                                    tint = guideAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "PRO TIP",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.5.sp,
                                                        letterSpacing = 0.6.sp
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = guideAccent
                                                )
                                            }
                                        }
                                        Text(
                                            text = tipLine,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = InfinityColors.TextPrimary.copy(alpha = 0.95f),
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
