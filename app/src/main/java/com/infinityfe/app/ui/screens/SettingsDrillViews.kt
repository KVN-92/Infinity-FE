package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal fun settingsCategoryRailWord(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY -> "Library"
    SettingsCategory.DISPLAY -> "Screens"
    SettingsCategory.ACCOUNTS -> "Services"
    SettingsCategory.EMULATORS -> "Emulators"
    SettingsCategory.CONTROLS -> "Controls"
    SettingsCategory.ABOUT -> "System"
}

/**
 * Slim smoked-glass left category rail with crisp icon + 1-word label on every row,
 * glowing frosted pill + thin luminous left accent bar on the active/focused category,
 * and a quick Search pill tucked cleanly at the bottom.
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
                        InfinityColors.SmokedGlassSheetTop.copy(alpha = 0.90f),
                        InfinityColors.SmokedGlassSheetBottom.copy(alpha = 0.94f)
                    )
                )
            )
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)
            .testTag("settings_left_category_rail"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Minimalist header crest inside rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = activeAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = InfinityDisplayFont,
                    letterSpacing = 1.1.sp,
                    fontSize = 11.5.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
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
                val railShape = RoundedCornerShape(11.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(railShape)
                        .background(
                            when {
                                isFocused -> Brush.horizontalGradient(
                                    listOf(catAccent.copy(alpha = 0.24f), catAccent.copy(alpha = 0.08f))
                                )
                                isSelected -> Brush.horizontalGradient(
                                    listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.04f))
                                )
                                else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .then(
                            if (isFocused || isSelected) {
                                Modifier.border(
                                    width = if (isFocused) 1.3.dp else 0.8.dp,
                                    color = if (isFocused) catAccent.copy(alpha = 0.90f) else InfinityColors.TopLitRimWhite,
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
                            role = Role.Button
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
                                .background(catAccent)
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
                                isFocused -> catAccent
                                isSelected -> InfinityColors.TextPrimary
                                else -> InfinityColors.TextSecondary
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

        // Compact Search Settings pill at bottom of rail
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InfinityColors.SmokedGlassTop,
            border = BorderStroke(0.8.dp, InfinityColors.TopLitRimWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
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
                    tint = activeAccent,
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

/**
 * Full-height right detail pane showing the active category's subcategories as clean
 * smoked-glass cards with crisp icons, status pills, and inline descriptions.
 */
@Composable
internal fun SettingsCategorySubmenuPane(
    category: SettingsCategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier
) {
    val categoryAccent = settingsCategoryAccentColor(category)
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val isSingleScreenMode = uiState.settings.screenMode == ScreenMode.FORCE_SINGLE
    val subcategories = category.visibleSubcategories(includeDock = !isSingleScreenMode)

    val subcategoryFocusActive = isActivePane &&
        isControllerMode &&
        coord.settingsDetailFocused &&
        !modalOverlayActive

    val registry = remember(category) { SettingsDetailFocusRegistry() }
    val focusScope = remember(
        registry,
        isControllerMode,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex,
        isActivePane,
        modalOverlayActive
    ) {
        DetailFocusScope(
            registry = registry,
            isControllerMode = isControllerMode,
            settingsDetailFocused = subcategoryFocusActive,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }

    subcategories.forEachIndexed { index, sub ->
        val statusBadge = subcategoryStatusBadge(sub, uiState)
        focusScope.item(
            key = subcategoryMetaKey(sub),
            order = (index + 1) * 10,
            meta = FocusedSettingsItemMeta(
                key = subcategoryMetaKey(sub),
                title = sub.label,
                description = sub.description,
                currentValue = statusBadge,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Open",
                opensSubpage = true
            )
        ) {
            actions.onSelectSubcategory(sub)
        }
    }

    LaunchedEffect(isActivePane, coord.settingsDetailFocused) {
        if (isActivePane && !coord.settingsDetailFocused) {
            actions.onUpdateFocusedSettingsMeta(null)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Slim category header keeping right edge clear of borderless floating HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 148.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (isSingleScreenMode && category == SettingsCategory.DISPLAY) "Screens" else category.label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = 19.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.description,
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(InfinityColors.TopLitRimWhite.copy(alpha = 0.14f))
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val gridColumns = if (maxWidth >= 460.dp) 2 else 1
            LaunchedEffect(isActivePane, gridColumns) {
                if (isActivePane) {
                    actions.onSetSettingsCategoryGridColumns(gridColumns)
                }
            }
            val gridState = rememberLazyGridState()
            LaunchedEffect(subcategoryFocusActive, coord.focusedSettingsItemIndex, subcategories.size) {
                if (subcategoryFocusActive && coord.focusedSettingsItemIndex in subcategories.indices) {
                    gridState.animateScrollToItem(coord.focusedSettingsItemIndex)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_subcategories_grid")
            ) {
                itemsIndexed(
                    items = subcategories,
                    key = { _, sub -> com.infinityfe.app.ui.components.LazyLayoutKeys.settingsSubcategoryTile(sub.name) },
                    contentType = { _, _ -> "settings_subcategory_card" }
                ) { index, sub ->
                    val isFocused = subcategoryFocusActive && coord.focusedSettingsItemIndex == index
                    val statusBadge = subcategoryStatusBadge(sub, uiState)
                    val subAccent = settingsSubcategoryAccentColor(sub)
                    val subSecondary = settingsSubcategorySecondaryColor(sub)
                    ConsoleFocusItem(
                        focusKey = "settings_subcategory_card_${sub.name}",
                        isSelected = isFocused,
                        isControllerMode = isControllerMode,
                        accent = subAccent,
                        secondaryAccent = subSecondary,
                        shape = RoundedCornerShape(14.dp),
                        focusedScale = 1.025f,
                        canAutoRequestFocus = subcategoryFocusActive,
                        onFocused = { actions.onFocusSettingsDetailItem(index) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_subcard_${sub.name.lowercase()}")
                    ) { activeFocus ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                                .clickable {
                                    actions.onTouchInput()
                                    actions.onSelectSubcategory(sub)
                                }
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InfinityIconBadge(
                                    icon = settingsCategoryIcon(category),
                                    accent = subAccent,
                                    isFocused = activeFocus,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = sub.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                        fontWeight = if (activeFocus) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (statusBadge.isNotBlank()) {
                                        InfinityPillBadge(
                                            text = statusBadge,
                                            accent = if (activeFocus) subAccent else categoryAccent,
                                            filled = activeFocus,
                                            compact = true
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = if (activeFocus) subAccent else InfinityColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = sub.description,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                color = if (activeFocus) InfinityColors.TextPrimary.copy(alpha = 0.86f) else InfinityColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    BindSettingsFocusEffects(
        paneKey = category,
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane && coord.settingsDetailFocused,
        modalOverlayActive = modalOverlayActive
    )
}
