package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal fun settingsCategoryRailWord(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY -> "Library"
    SettingsCategory.EMULATORS -> "Emulators"
    SettingsCategory.DISPLAY -> "Display"
    SettingsCategory.CONTROLS -> "Controls"
    SettingsCategory.AUDIO -> "Audio"
    SettingsCategory.ONLINE -> "Online"
    SettingsCategory.SYSTEM -> "System"
}

/**
 * Slim matte-slate SteamOS left category rail for the 7 direct tabs
 * (Library, Emulators, Display, Controls, Audio, Online, System) plus a quick Search button.
 * Selecting or focusing any category previews or enters its controls immediately with zero
 * intermediate subpage card grids.
 */
@Composable
internal fun SettingsLeftCategoryRail(
    uiState: InfinityUiState,
    activeCategory: SettingsCategory,
    isRailFocused: Boolean,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val railWidth = if (metrics.isCompactDisplay) 144.dp else 166.dp
    val activeAccent = settingsCategoryAccentColor(activeCategory)

    Column(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.SmokedGlassSheetTop.copy(alpha = 0.94f),
                        InfinityColors.SmokedGlassSheetBottom.copy(alpha = 0.98f)
                    )
                )
            )
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)
            .testTag("settings_left_category_rail"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            com.infinityfe.app.ui.components.HudGlowingInfinityMark(
                accent = activeAccent
            )
            Text(
                text = "Settings",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = 13.5.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(InfinityColors.TopLitRimWhite.copy(alpha = 0.14f))
        )

        Spacer(modifier = Modifier.height(2.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SettingsCategory.entries.forEach { category ->
                val isSelected = category == activeCategory
                val isFocused = isRailFocused && isControllerMode && isSelected
                val catAccent = settingsCategoryAccentColor(category)
                val catSecondary = settingsCategorySecondaryColor(category)
                val railShape = RoundedCornerShape(10.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(railShape)
                        .background(
                            when {
                                isFocused -> Brush.horizontalGradient(
                                    listOf(catAccent.copy(alpha = 0.24f), catSecondary.copy(alpha = 0.14f))
                                )
                                isSelected -> Brush.horizontalGradient(
                                    listOf(catAccent.copy(alpha = 0.15f), catSecondary.copy(alpha = 0.08f))
                                )
                                else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (isFocused || isSelected) {
                                Modifier.border(
                                    width = if (isFocused) 1.6.dp else 1.dp,
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            catAccent.copy(alpha = if (isFocused) 0.96f else 0.62f),
                                            catSecondary.copy(alpha = if (isFocused) 0.88f else 0.44f)
                                        )
                                    ),
                                    shape = railShape
                                )
                            } else Modifier
                        )
                        .focusProperties { canFocus = false }
                        .clickable {
                            actions.onTouchInput()
                            actions.onSelectCategory(category)
                        }
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = "${settingsCategoryRailWord(category)}. ${category.description}"
                        }
                        .testTag("settings_category_${category.name.lowercase()}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(vertical = 8.dp)
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.verticalGradient(listOf(catAccent, catSecondary))
                                )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            imageVector = settingsCategoryIcon(category),
                            contentDescription = null,
                            tint = when {
                                isFocused || isSelected -> catAccent
                                else -> catAccent.copy(alpha = 0.78f)
                            },
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = settingsCategoryRailWord(category),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(InfinityColors.TopLitRimWhite.copy(alpha = 0.12f))
        )

        Surface(
            shape = RoundedCornerShape(9.dp),
            color = InfinityColors.SmokedGlassTop,
            border = BorderStroke(0.8.dp, InfinityColors.TopLitRimWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .focusProperties { canFocus = false }
                .clickable {
                    actions.onTouchInput()
                    actions.onOpenSettingsSearch()
                }
                .testTag("settings_search_trigger_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search Settings",
                    tint = InfinityColors.TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
