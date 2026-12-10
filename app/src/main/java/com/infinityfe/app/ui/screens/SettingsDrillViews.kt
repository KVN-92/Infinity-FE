package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSubpageCardRow
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.SettingsCategoryIllustration
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal fun settingsCategoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.LIBRARY -> Icons.Rounded.FolderOpen
    SettingsCategory.DISPLAY -> Icons.Rounded.Devices
    SettingsCategory.ACCOUNTS -> Icons.Rounded.AccountCircle
    SettingsCategory.EMULATORS -> Icons.Rounded.SportsEsports
    SettingsCategory.CONTROLS -> Icons.Rounded.Gamepad
}

internal fun settingsSubcategoryIcon(subcategory: SettingsSubcategory): ImageVector = when (subcategory) {
    SettingsSubcategory.STORAGE_AND_FOLDERS -> Icons.Rounded.FolderOpen
    SettingsSubcategory.PLATFORM_FOLDERS -> Icons.Rounded.FolderSpecial
    SettingsSubcategory.LIBRARY_SCANNING -> Icons.Rounded.Refresh
    SettingsSubcategory.ARTWORK_AND_SCRAPING -> Icons.Rounded.PhotoLibrary
    SettingsSubcategory.BACKUP_AND_RESTORE -> Icons.Rounded.Backup
    SettingsSubcategory.DISPLAY_MODE -> Icons.Rounded.Monitor
    SettingsSubcategory.IN_GAME_COMPANION -> Icons.Rounded.Devices
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> Icons.Rounded.Apps
    SettingsSubcategory.DISPLAY_DIAGNOSTICS -> Icons.Rounded.Devices
    SettingsSubcategory.ROMM_ACCOUNT -> Icons.Rounded.AccountCircle
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> Icons.Rounded.AccountCircle
    SettingsSubcategory.ARTWORK_SCRAPERS -> Icons.Rounded.PhotoLibrary
    SettingsSubcategory.EMULATOR_AUTO_SETUP -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> Icons.Rounded.SportsEsports
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> Icons.Rounded.Apps
    SettingsSubcategory.SYSTEM_PERMISSIONS -> Icons.Rounded.Security
    SettingsSubcategory.SYSTEM_LAUNCHER -> Icons.Rounded.Home
    SettingsSubcategory.DIAGNOSTICS_LOGS -> Icons.Rounded.Description
    SettingsSubcategory.CONTROLLER_MAPPING -> Icons.Rounded.Gamepad
    SettingsSubcategory.ANALOG_SENSITIVITY -> Icons.Rounded.Tune
    SettingsSubcategory.APPEARANCE_AND_THEME -> Icons.Rounded.Palette
}

internal fun settingsCategoryAccentColor(category: SettingsCategory): Color = when (category) {
    SettingsCategory.LIBRARY -> InfinityColors.AuroraLime
    SettingsCategory.DISPLAY -> InfinityColors.NeonCyan
    SettingsCategory.ACCOUNTS -> InfinityColors.NeonMagenta
    SettingsCategory.EMULATORS -> InfinityColors.NeonViolet
    SettingsCategory.CONTROLS -> InfinityColors.AuroraGold
}

@Composable
internal fun SettingsCategoriesView(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val categoryFocusActive = isActivePane && isControllerMode && !coord.settingsDetailFocused

    val categories = SettingsCategory.entries
    val gridColumns = UiTokens.settingsCategoryGridColumns(metrics)
    val gridSpacing = UiTokens.settingsCategoryGridSpacing(metrics)
    val gridHorizontalPadding = UiTokens.settingsCategoryGridHorizontalPadding(metrics)
    val gridVerticalPadding = UiTokens.settingsCategoryGridVerticalPadding(metrics)
    val gridState = rememberLazyGridState()

    LaunchedEffect(isActivePane, coord.settingsDetailFocused) {
        if (isActivePane && !coord.settingsDetailFocused) {
            actions.onUpdateFocusedSettingsMeta(null)
        }
    }

    LaunchedEffect(isActivePane, gridColumns) {
        if (isActivePane) {
            actions.onSetSettingsCategoryGridColumns(gridColumns)
        }
    }

    LaunchedEffect(coord.focusedSettingsCategory, categoryFocusActive, gridColumns) {
        if (categoryFocusActive) {
            val focusedIndex = categories.indexOf(coord.focusedSettingsCategory)
            if (focusedIndex >= 0) {
                gridState.smartCenterScrollToItem(focusedIndex)
            }
        }
    }

    val summaries = remember(
        uiState.allGamesCount,
        uiState.platforms,
        uiState.emulatorScanResult,
        uiState.settings.screenMode,
        uiState.isVerticalTestActive,
        uiState.settings.dynamicAccentEnabled,
        uiState.settings.buttonGlyphStyle,
        uiState.settings.buttonGlyphGeneration,
        uiState.rommState.isConnected,
        uiState.raState.isLoggedIn,
        uiState.androidApps.size
    ) {
        val scan = uiState.emulatorScanResult
        val emuOverrides = uiState.platforms.count { it.platform.defaultEmulatorId != null }
        val connectedServices = (if (uiState.rommState.isConnected) 1 else 0) +
            (if (uiState.raState.isLoggedIn) 1 else 0)
        mapOf(
            SettingsCategory.LIBRARY to "${uiState.allGamesCount} ROMs",
            SettingsCategory.DISPLAY to when {
                uiState.isVerticalTestActive -> "Portrait Test"
                uiState.settings.screenMode == ScreenMode.AUTO_DUAL -> "Dual Screen"
                else -> "Single Screen"
            },
            SettingsCategory.ACCOUNTS to if (connectedServices > 0) "$connectedServices connected" else "Setup",
            SettingsCategory.EMULATORS to when {
                scan.detectedCoreCount > 0 -> "${scan.detectedCoreCount} cores • ${uiState.androidApps.size} apps"
                emuOverrides > 0 -> "$emuOverrides set • ${uiState.androidApps.size} apps"
                else -> "${uiState.androidApps.size} apps"
            },
            SettingsCategory.CONTROLS to "${uiState.settings.resolvedGlyphGeneration.shortLabel} • ${if (uiState.settings.dynamicAccentEnabled) "Dynamic" else "Fixed"}"
        )
    }

    val activeCategory = coord.focusedSettingsCategory
    val headerSubtitle = remember(activeCategory, summaries, categoryFocusActive) {
        if (categoryFocusActive) {
            val summary = summaries[activeCategory].orEmpty()
            if (summary.isNotBlank()) {
                "${activeCategory.label} • $summary • ${activeCategory.subcategories.size} menus"
            } else {
                activeCategory.description
            }
        } else {
            "Configure your frontend experience"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent, secondaryAccent = InfinityColors.AuroraEmerald)
    ) {
        // Header Bar: Gear icon + SETTINGS • Choose a Category + dynamic subtitle + 5 CATEGORIES pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = gridHorizontalPadding,
                    vertical = if (metrics.isCompactDisplay) 5.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = InfinityColors.TextSecondary,
                modifier = Modifier.size(if (metrics.isCompactDisplay) 19.dp else 21.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "• Choose a Category",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = headerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!metrics.isCompactDisplay) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InfinityColors.GlassSurfaceBottom,
                    border = BorderStroke(1.2.dp, InfinityColors.AuroraEmerald.copy(alpha = 0.72f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = InfinityColors.NeonViolet,
                            modifier = Modifier.size(12.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = InfinityColors.NeonCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = InfinityColors.AuroraGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${categories.size} CATEGORIES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        ConsoleScrollIndicatorsBox(
            gridState = gridState,
            accent = InfinityColors.AuroraEmerald,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                contentPadding = PaddingValues(
                    horizontal = gridHorizontalPadding,
                    vertical = gridVerticalPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                verticalArrangement = Arrangement.spacedBy(gridSpacing),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_categories_grid")
            ) {
                items(
                    items = categories,
                    key = { it.name },
                    contentType = { "settings_category_card" }
                ) { category ->
                    val isFocused = categoryFocusActive && category == coord.focusedSettingsCategory
                    val categoryColor = settingsCategoryAccentColor(category)
                    SettingsCategoryGridCard(
                        category = category,
                        categoryColor = categoryColor,
                        isFocused = isFocused,
                        isControllerMode = isControllerMode,
                        canAutoRequestFocus = categoryFocusActive,
                        confirmGlyph = glyphs.confirm,
                        onFocused = { actions.onFocusCategory(category) },
                        onClick = {
                            actions.onTouchInput()
                            actions.onSelectCategory(category)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryGridCard(
    category: SettingsCategory,
    categoryColor: Color,
    isFocused: Boolean,
    isControllerMode: Boolean,
    canAutoRequestFocus: Boolean,
    confirmGlyph: String,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val cardShape = RoundedCornerShape(UiTokens.SettingsCategoryCardCornerRadius)
    val cardAspect = UiTokens.settingsCategoryCardAspectRatio(metrics)
    val minHeight = UiTokens.settingsCategoryCardMinHeight(metrics)
    val maxHeight = UiTokens.settingsCategoryCardMaxHeight(metrics)
    val labelFontSize = UiTokens.settingsCategoryLabelFontSize(metrics)
    val labelLineHeight = UiTokens.settingsCategoryLabelLineHeight(metrics)
    val focusAccent = if (isFocused) categoryColor else categoryColor.copy(alpha = 0.85f)
    val secondaryAccent = if (isFocused) InfinityColors.AuroraCyan else InfinityColors.AuroraViolet

    ConsoleFocusItem(
        focusKey = "settings_category_card_${category.name}",
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = focusAccent,
        secondaryAccent = secondaryAccent,
        shape = cardShape,
        focusedScale = UiTokens.SettingsCategoryCardFocusedScale,
        canAutoRequestFocus = canAutoRequestFocus,
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(cardAspect)
            .heightIn(min = minHeight, max = maxHeight)
            .testTag("settings_category_${category.name.lowercase()}")
            .semantics {
                role = Role.Button
                selected = isFocused
                contentDescription = "${category.label}. ${category.description}"
            }
    ) { activeFocus ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper focal chamber: bespoke pictured illustration + minimal focus badge
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = if (metrics.isCompactDisplay) 8.dp else 10.dp,
                        end = if (metrics.isCompactDisplay) 8.dp else 10.dp,
                        top = if (metrics.isCompactDisplay) 7.dp else 8.dp,
                        bottom = 3.dp
                    )
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassInnerChamberTop.copy(alpha = if (activeFocus) 0.78f else 0.56f),
                                InfinityColors.GlassInnerChamberBottom.copy(alpha = if (activeFocus) 0.70f else 0.48f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                SettingsCategoryIllustration(
                    category = category,
                    accentColor = categoryColor,
                    isFocused = activeFocus,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (metrics.isCompactDisplay) 6.dp else 10.dp,
                            vertical = if (metrics.isCompactDisplay) 4.dp else 6.dp
                        )
                )

                if (activeFocus) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                    ) {
                        ConsoleActionBadge(
                            text = confirmGlyph,
                            accent = categoryColor,
                            solid = true
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(categoryColor.copy(alpha = 0.65f))
                    )
                }
            }

            // Subtle luminous separator above bottom-anchored label plate
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                if (activeFocus) categoryColor.copy(alpha = 0.65f) else InfinityColors.GlassRimHighlight.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Bottom-anchored category name with guaranteed clean fit on 6.0" & 3.92"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.ObsidianContainer.copy(alpha = if (activeFocus) 0.76f else 0.52f),
                                InfinityColors.ObsidianBase.copy(alpha = if (activeFocus) 0.90f else 0.72f)
                            )
                        )
                    )
                    .padding(
                        horizontal = if (metrics.isCompactDisplay) 8.dp else 10.dp,
                        vertical = if (metrics.isCompactDisplay) 6.dp else 7.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = category.label,
                    fontFamily = InfinityDisplayFont,
                    fontSize = labelFontSize,
                    lineHeight = labelLineHeight,
                    fontWeight = if (activeFocus) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (activeFocus) InfinityColors.TextPrimary else InfinityColors.TextPrimary.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun SettingsSubcategoriesView(
    category: SettingsCategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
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
            settingsDetailFocused = isActivePane && coord.settingsDetailFocused && !modalOverlayActive,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(category) {
        if (coord.focusedSettingsItemIndex == 0) {
            scrollState.scrollTo(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        SettingsSubcategoriesTopHeader(
            category = category,
            isControllerMode = isControllerMode,
            onBackToCategories = {
                actions.onTouchInput()
                actions.onNavigateBack()
            }
        )

        ConsoleScrollIndicatorsBox(
            scrollState = scrollState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(
                        horizontal = UiTokens.SettingsListHorizontalPadding,
                        vertical = UiTokens.SettingsListVerticalPadding
                    ),
                verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
            ) {
                category.subcategories.forEachIndexed { index, sub ->
                    val statusBadge = subcategoryStatusBadge(sub, uiState)
                    val isFocused = focusScope.item(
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
                        ),
                        onStep = { delta ->
                            if (delta > 0) actions.onSelectSubcategory(sub)
                        }
                    ) {
                        actions.onSelectSubcategory(sub)
                    }
                    ConsoleSubpageCardRow(
                        title = sub.label,
                        subtitle = sub.description,
                        statusBadge = statusBadge,
                        statusColor = subcategoryStatusColor(sub, uiState, accent),
                        icon = settingsSubcategoryIcon(sub),
                        isFocused = isFocused,
                        confirmGlyph = glyphs.confirm,
                        onClick = {
                            actions.onTouchInput()
                            actions.onSelectSubcategory(sub)
                        },
                        modifier = Modifier.testTag("settings_subcard_${sub.name.lowercase()}")
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    BindSettingsFocusEffects(
        paneKey = category,
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

@Composable
private fun SettingsSubcategoriesTopHeader(
    category: SettingsCategory,
    isControllerMode: Boolean,
    onBackToCategories: () -> Unit
) {
    val accent = LocalAccentColor.current
    Surface(
        color = InfinityColors.GlassSurfaceTop,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UiTokens.SettingsListHorizontalPadding, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isControllerMode) {
                    ConsoleOsActionButton(
                        label = "Categories",
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        accent = accent,
                        primary = false,
                        compact = true,
                        onClick = onBackToCategories,
                        modifier = Modifier.testTag("settings_subcategories_back_button")
                    )
                }
                InfinityIconBadge(
                    icon = settingsCategoryIcon(category),
                    accent = accent,
                    size = 24.dp,
                    iconSize = 14.dp,
                    shape = RoundedCornerShape(7.dp)
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = InfinityColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                InfinityPillBadge(
                    text = "${category.subcategories.size} MENUS",
                    accent = accent,
                    filled = false
                )
            }
            HorizontalDivider(thickness = 1.dp, color = InfinityColors.BorderSubtle)
        }
    }
}

private fun subcategoryMetaKey(sub: SettingsSubcategory): String = when (sub) {
    SettingsSubcategory.PLATFORM_FOLDERS -> "lib_sub_platform_folders"
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> "disp_sub_bottom_dock"
    SettingsSubcategory.DISPLAY_DIAGNOSTICS -> "disp_sub_diagnostics"
    SettingsSubcategory.ROMM_ACCOUNT -> "acc_sub_romm"
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> "acc_sub_ra"
    SettingsSubcategory.ARTWORK_SCRAPERS -> "acc_sub_scrapers"
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> "emu_manage_all"
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "sys_sub_android_apps"
    SettingsSubcategory.SYSTEM_PERMISSIONS -> "sys_sub_permissions"
    SettingsSubcategory.DIAGNOSTICS_LOGS -> "sys_sub_logs"
    else -> "sub_${sub.name.lowercase()}"
}

private fun subcategoryStatusColor(
    sub: SettingsSubcategory,
    uiState: InfinityUiState,
    defaultAccent: Color
): Color = when (sub) {
    SettingsSubcategory.SYSTEM_PERMISSIONS -> {
        val perms = uiState.systemPermissions
        when {
            !perms.allFilesAccess -> InfinityColors.Warning
            perms.grantedCount == perms.totalCount -> InfinityColors.Success
            else -> defaultAccent
        }
    }
    SettingsSubcategory.STORAGE_AND_FOLDERS -> {
        if (!uiState.systemPermissions.allFilesAccess) InfinityColors.Warning else defaultAccent
    }
    else -> defaultAccent
}

private fun subcategoryStatusBadge(sub: SettingsSubcategory, uiState: InfinityUiState): String = when (sub) {
    SettingsSubcategory.STORAGE_AND_FOLDERS -> {
        val hasRom = uiState.settings.romRootPath != null || uiState.settings.romRootTreeUri != null
        val hasAllFiles = uiState.systemPermissions.allFilesAccess
        when {
            !hasAllFiles -> "Permission Needed"
            hasRom -> "Configured"
            else -> "Unset"
        }
    }
    SettingsSubcategory.PLATFORM_FOLDERS -> {
        val custom = uiState.platforms.count { it.platform.customFolderPath != null || it.platform.customTreeUri != null }
        if (custom == 0) "ES-DE Defaults" else "$custom overrides"
    }
    SettingsSubcategory.LIBRARY_SCANNING -> {
        if (uiState.scanProgress.isScanning) "Scanning..." else "${uiState.allGamesCount} ROMs"
    }
    SettingsSubcategory.ARTWORK_AND_SCRAPING -> {
        when {
            uiState.scrapeProgress.isScraping -> "Scraping..."
            uiState.settings.autoImportLocalMedia -> "Auto-Import On"
            else -> "Manual"
        }
    }
    SettingsSubcategory.BACKUP_AND_RESTORE -> "${uiState.collections.size} collections"
    SettingsSubcategory.DISPLAY_MODE -> {
        val mode = if (uiState.settings.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen"
        if (uiState.settings.isScreenSwapped) "$mode • Swapped" else mode
    }
    SettingsSubcategory.IN_GAME_COMPANION -> {
        if (uiState.settings.companionEnabled) {
            if (uiState.settings.companionDimOled) "OLED Blackout" else "Enabled"
        } else {
            "Disabled"
        }
    }
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> {
        val slotCount = uiState.settings.bottomDockSlotCount.coerceIn(
            UiTokens.MIN_DOCK_SLOTS,
            UiTokens.MAX_DOCK_SLOTS
        )
        val pinned = uiState.settings.bottomDockPackages.take(slotCount).count { it.isNotBlank() }
        "$pinned/$slotCount pinned"
    }
    SettingsSubcategory.DISPLAY_DIAGNOSTICS -> "${uiState.topology.allDisplays.size} displays"
    SettingsSubcategory.ROMM_ACCOUNT -> if (uiState.rommState.isConnected) "Connected" else "Offline"
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> {
        if (uiState.raState.isLoggedIn) uiState.raState.username else "Signed Out"
    }
    SettingsSubcategory.ARTWORK_SCRAPERS -> {
        if (uiState.settings.steamGridDbApiKey.isNotBlank() || uiState.settings.screenScraperUser.isNotBlank()) {
            "Keys Set"
        } else {
            "Libretro Default"
        }
    }
    SettingsSubcategory.EMULATOR_AUTO_SETUP -> {
        val scan = uiState.emulatorScanResult
        if (uiState.isScanningEmulators) "Scanning..." else "${scan.detectedCoreCount} cores • ${scan.detectedStandaloneCount} apps"
    }
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> {
        val overrides = uiState.platforms.count { it.platform.defaultEmulatorId != null }
        if (overrides > 0) "$overrides custom • ${uiState.platforms.size}" else "${uiState.platforms.size} consoles"
    }
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "${uiState.androidApps.size} apps • ${uiState.appFolders.size} folders"
    SettingsSubcategory.SYSTEM_PERMISSIONS -> {
        val perms = uiState.systemPermissions
        if (!perms.allFilesAccess) {
            "Action Needed • ${perms.grantedCount}/${perms.totalCount}"
        } else {
            "${perms.grantedCount}/${perms.totalCount} Granted"
        }
    }
    SettingsSubcategory.SYSTEM_LAUNCHER -> if (uiState.isDefaultHomeLauncher) "Active Default" else "Not Default"
    SettingsSubcategory.DIAGNOSTICS_LOGS -> "${uiState.diagnosticLogs.size} events"
    SettingsSubcategory.CONTROLLER_MAPPING -> {
        val glyph = uiState.settings.resolvedGlyphGeneration.shortLabel
        if (uiState.settings.swapConfirmBackButtons) "$glyph • Swapped" else glyph
    }
    SettingsSubcategory.ANALOG_SENSITIVITY -> "${(uiState.settings.analogDeadzone * 100).toInt()}% Deadzone"
    SettingsSubcategory.APPEARANCE_AND_THEME -> {
        if (uiState.settings.dynamicAccentEnabled) {
            "Dynamic Art"
        } else {
            NEON_THEME_SWATCHES.firstOrNull { (hex, _) ->
                uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
            }?.second ?: uiState.settings.fixedAccentHex
        }
    }
}
