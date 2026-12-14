package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.HudGlowingInfinityMark
import com.infinityfe.app.ui.theme.ConsoleMotion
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
 * Flush full-height smoked frosted-glass Left Category Rail matching the `[Start]` Slide-Out Menu:
 * `0dp` top/left/bottom insets, bare signature-colored category icons, soft borderless focus/active
 * fills with slim `3dp` left vertical accent bars, and a clean borderless bottom `Search` row.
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
    val railWidth = if (metrics.isCompactDisplay) 156.dp else 184.dp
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
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Vertical + WindowInsetsSides.Start
                )
            )
            .padding(
                horizontal = if (metrics.isCompactDisplay) 8.dp else 10.dp,
                vertical = if (metrics.isCompactHeight) 10.dp else 14.dp
            )
            .testTag("settings_left_category_rail"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 8.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                HudGlowingInfinityMark(accent = activeAccent)
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 12.2.sp,
                        letterSpacing = 0.85.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1
                )
            }

            FramelessHairlineDivider(alpha = 0.08f, modifier = Modifier.padding(horizontal = 4.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 2.dp else 3.dp)
            ) {
                SettingsCategory.entries.forEach { category ->
                    val isSelected = category == activeCategory
                    val isFocused = isRailFocused && isControllerMode && isSelected
                    val catAccent = settingsCategoryAccentColor(category)
                    val catSecondary = settingsCategorySecondaryColor(category)

                    SettingsFlushRailRow(
                        icon = settingsCategoryIcon(category),
                        label = settingsCategoryRailWord(category),
                        contentDesc = "${settingsCategoryRailWord(category)}. ${category.description}",
                        rowAccent = catAccent,
                        rowSecondary = catSecondary,
                        isSelected = isSelected,
                        isFocused = isFocused,
                        compact = metrics.isCompactHeight,
                        testTag = "settings_category_${category.name.lowercase()}",
                        onClick = {
                            actions.onTouchInput()
                            actions.onSelectCategory(category)
                        }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 4.dp else 6.dp)) {
            FramelessHairlineDivider(alpha = 0.08f, modifier = Modifier.padding(horizontal = 4.dp))

            SettingsFlushRailRow(
                icon = Icons.Rounded.Search,
                label = "Search",
                contentDesc = "Search Settings",
                rowAccent = InfinityColors.SettingsAccent,
                rowSecondary = InfinityColors.SettingsSecondary,
                isSelected = coord.isSettingsSearchOpen,
                isFocused = false,
                compact = metrics.isCompactHeight,
                testTag = "settings_search_trigger_button",
                onClick = {
                    actions.onTouchInput()
                    actions.onOpenSettingsSearch()
                }
            )
        }
    }
}

@Composable
private fun SettingsFlushRailRow(
    icon: ImageVector,
    label: String,
    contentDesc: String,
    rowAccent: Color,
    rowSecondary: Color,
    isSelected: Boolean,
    isFocused: Boolean,
    compact: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val highlighted = isFocused || isSelected
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, rowAccent, 0.18f).copy(alpha = 0.74f)
            isSelected -> rowAccent.copy(alpha = 0.09f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "settingsRailRowBg"
    )
    val barHeight by animateDpAsState(
        targetValue = when {
            isFocused -> 22.dp
            isSelected -> 15.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "settingsRailRowBar"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 38.dp else 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = contentDesc
            }
            .testTag(testTag)
            .padding(
                start = 6.dp,
                end = 10.dp,
                top = if (compact) 5.dp else 7.dp,
                bottom = if (compact) 5.dp else 7.dp
            )
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (highlighted) {
                        Brush.verticalGradient(listOf(rowAccent, rowSecondary))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) rowAccent else rowAccent.copy(alpha = 0.76f),
            modifier = Modifier.size(18.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = 14.sp
            ),
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            color = if (highlighted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
