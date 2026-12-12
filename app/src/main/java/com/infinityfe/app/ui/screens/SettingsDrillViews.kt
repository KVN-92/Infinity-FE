package com.infinityfe.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.HeaderShortcutIconButton
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.SettingsCategoryIllustration
import com.infinityfe.app.ui.components.SettingsSubcategoryIllustration
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
private fun rememberExact3x2CardHeight(
    availableContainerHeight: Dp,
    verticalPadding: Dp,
    verticalSpacing: Dp
): Dp {
    val density = LocalDensity.current
    return remember(availableContainerHeight, verticalPadding, verticalSpacing, density) {
        with(density) {
            val availablePx = availableContainerHeight.roundToPx()
            val padPx = verticalPadding.roundToPx() * 2
            val gapPx = verticalSpacing.roundToPx()
            val rowPx = ((availablePx - padPx - gapPx) / UiTokens.SettingsGridVisibleRows)
                .coerceAtLeast(64.dp.roundToPx())
            rowPx.toDp()
        }
    }
}

@Composable
internal fun SettingsCategoriesView(
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val categoryFocusActive = isActivePane && isControllerMode && !coord.settingsDetailFocused

    val activeCategory = coord.focusedSettingsCategory
    val activeAccent = settingsCategoryAccentColor(activeCategory)
    val activeSecondary = settingsCategorySecondaryColor(activeCategory)

    val categories = SettingsCategory.entries
    val gridColumns = UiTokens.SettingsGridColumns
    val gridState = rememberLazyGridState()

    val gridHorizontalSpacing = UiTokens.settingsCategoryGridSpacing(metrics)
    val gridVerticalSpacing = UiTokens.settingsGridVerticalSpacing(metrics)
    val gridHorizontalPadding = UiTokens.settingsCategoryGridHorizontalPadding(metrics)
    val gridVerticalPadding = UiTokens.settingsCategoryGridVerticalPadding(metrics)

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

    val headerSubtitle = remember(activeCategory, categoryFocusActive) {
        if (categoryFocusActive) {
            "${activeCategory.label} • ${activeCategory.description}"
        } else {
            activeCategory.description
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(activeAccent, secondaryAccent = activeSecondary)
    ) {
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
                tint = activeAccent,
                modifier = Modifier.size(if (metrics.isCompactDisplay) 19.dp else 21.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = headerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HeaderShortcutIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search Settings",
                shortcutGlyph = glyphs.search,
                glyphGeneration = uiState.settings.resolvedGlyphGeneration,
                accentColor = activeAccent,
                buttonTestTag = "settings_search_trigger_button",
                onClick = {
                    actions.onTouchInput()
                    actions.onOpenSettingsSearch()
                }
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val cardHeight = rememberExact3x2CardHeight(
                availableContainerHeight = maxHeight,
                verticalPadding = gridVerticalPadding,
                verticalSpacing = gridVerticalSpacing
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                userScrollEnabled = false,
                contentPadding = PaddingValues(
                    horizontal = gridHorizontalPadding,
                    vertical = gridVerticalPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing),
                verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_categories_grid")
            ) {
                items(
                    items = categories,
                    key = { com.infinityfe.app.ui.components.LazyLayoutKeys.settingsCategoryTile(it.name) },
                    contentType = { "settings_category_card" }
                ) { category ->
                    val isFocused = categoryFocusActive && category == coord.focusedSettingsCategory
                    val cardAccent = settingsCategoryAccentColor(category)
                    val cardSecondary = settingsCategorySecondaryColor(category)
                    val isSingleMode = uiState.settings.screenMode == ScreenMode.FORCE_SINGLE
                    val cardLabel = if (isSingleMode && category == SettingsCategory.DISPLAY) "Screens" else category.label
                    SettingsVisualGridCard(
                        focusKey = "settings_category_card_${category.name}",
                        label = cardLabel,
                        contentDescriptionText = "$cardLabel. ${category.description}",
                        cardColor = cardAccent,
                        secondaryCardColor = cardSecondary,
                        isFocused = isFocused,
                        isControllerMode = isControllerMode,
                        canAutoRequestFocus = categoryFocusActive,
                        onFocused = { actions.onFocusCategory(category) },
                        onClick = {
                            actions.onTouchInput()
                            actions.onSelectCategory(category)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight)
                            .testTag("settings_category_${category.name.lowercase()}")
                    ) { activeFocus, fillProgress ->
                        SettingsCategoryIllustration(
                            category = category,
                            accentColor = cardAccent,
                            secondaryColor = cardSecondary,
                            isFocused = activeFocus,
                            fillProgress = fillProgress,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (metrics.isCompactDisplay) 5.dp else 10.dp,
                                    vertical = if (metrics.isCompactDisplay) 4.dp else 6.dp
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsVisualGridCard(
    focusKey: Any,
    label: String,
    contentDescriptionText: String,
    cardColor: Color,
    secondaryCardColor: Color = cardColor,
    isFocused: Boolean,
    isControllerMode: Boolean,
    canAutoRequestFocus: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    illustration: @Composable BoxScope.(isFocused: Boolean, fillProgress: Float) -> Unit
) {
    val metrics = LocalThorDisplayMetrics.current
    val cardShape = RoundedCornerShape(UiTokens.SettingsCategoryCardCornerRadius)
    val baseFontSize = UiTokens.settingsCategoryLabelFontSize(metrics)
    val minFontSize = UiTokens.settingsCategoryLabelMinFontSize(metrics)

    // Dark smoked obsidian glass behind the artwork; dimmed charcoal + gunmetal hairline when unfocused in controller mode
    val restingTop = Color(0xFF0A0C13).copy(alpha = if (isControllerMode) 0.78f else 0.90f)
    val restingBottom = Color(0xFF07080E).copy(alpha = if (isControllerMode) 0.84f else 0.94f)
    val focusedTop = lerp(Color(0xFF0C101A), cardColor, 0.08f).copy(alpha = 0.96f)
    val focusedBottom = Color(0xFF070910).copy(alpha = 0.98f)
    val restingRim = if (isControllerMode) Color(0xFF232836) else cardColor.copy(alpha = 0.34f)
    val restingRimSecondary = if (isControllerMode) Color(0xFF1A1E29) else secondaryCardColor.copy(alpha = 0.28f)

    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = cardColor,
        secondaryAccent = secondaryCardColor,
        shape = cardShape,
        focusedScale = UiTokens.SettingsCategoryCardFocusedScale,
        containerColor = restingTop,
        containerBottomColor = restingBottom,
        focusedContainerColor = focusedTop,
        focusedContainerBottomColor = focusedBottom,
        restingBorderColor = restingRim,
        restingSecondaryBorderColor = restingRimSecondary,
        canAutoRequestFocus = canAutoRequestFocus,
        bringIntoViewOnFocus = false,
        onFocused = onFocused,
        modifier = modifier
            .pointerInput(focusKey) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Enter) {
                            onFocused()
                        }
                    }
                }
            }
            .semantics {
                role = Role.Button
                selected = isFocused
                contentDescription = contentDescriptionText
            }
    ) { activeFocus ->
        val fillProgress by animateFloatAsState(
            targetValue = if (!isControllerMode || activeFocus) 1f else 0f,
            animationSpec = ConsoleMotion.MicroFloatSpec,
            label = "settingsTileColorFillProgress"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dark smoked obsidian glass chamber with subtle ambient radial glow on hover/color
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = if (metrics.isCompactDisplay) 6.dp else 10.dp,
                        end = if (metrics.isCompactDisplay) 6.dp else 10.dp,
                        top = if (metrics.isCompactDisplay) 6.dp else 8.dp,
                        bottom = 3.dp
                    )
                    .clip(RoundedCornerShape(11.dp))
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0A0D16).copy(alpha = lerpFloat(0.66f, 0.88f, fillProgress)),
                                    Color(0xFF06080E).copy(alpha = lerpFloat(0.72f, 0.92f, fillProgress))
                                )
                            )
                        )
                        if (fillProgress > 0.02f) {
                            val glowAlpha = (if (activeFocus) 0.16f else 0.08f) * fillProgress
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        cardColor.copy(alpha = glowAlpha),
                                        secondaryCardColor.copy(alpha = glowAlpha * 0.45f),
                                        Color.Transparent
                                    ),
                                    radius = size.minDimension * 0.72f
                                ),
                                radius = size.minDimension * 0.72f
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                illustration(activeFocus, fillProgress)
            }

            val dividerLeftColor = lerp(Color(0xFF282E3E), cardColor, fillProgress)
                .copy(alpha = lerpFloat(0.32f, if (activeFocus) 0.86f else 0.50f, fillProgress))
            val dividerRightColor = lerp(Color(0xFF222736), secondaryCardColor, fillProgress)
                .copy(alpha = lerpFloat(0.24f, if (activeFocus) 0.76f else 0.42f, fillProgress))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                dividerLeftColor,
                                dividerRightColor,
                                Color.Transparent
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(Color(0xFF0A0C13), cardColor, 0.06f * fillProgress)
                                    .copy(alpha = lerpFloat(0.70f, 0.90f, fillProgress)),
                                Color(0xFF07080D).copy(alpha = lerpFloat(0.82f, 0.95f, fillProgress))
                            )
                        )
                    )
                    .padding(
                        horizontal = if (metrics.isCompactDisplay) 6.dp else 10.dp,
                        vertical = if (metrics.isCompactDisplay) 5.dp else 6.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                AutoFitSettingsCardLabel(
                    text = label,
                    baseFontSize = baseFontSize,
                    minFontSize = minFontSize,
                    isFocused = activeFocus,
                    fillProgress = fillProgress,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AutoFitSettingsCardLabel(
    text: String,
    baseFontSize: TextUnit,
    minFontSize: TextUnit,
    isFocused: Boolean,
    fillProgress: Float,
    modifier: Modifier = Modifier
) {
    var fontSize by remember(text, baseFontSize) { mutableStateOf(baseFontSize) }
    val lineHeight = (fontSize.value * 1.18f).sp
    val labelAlpha = lerpFloat(0.68f, if (isFocused) 1.0f else 0.94f, fillProgress)
    Text(
        text = text,
        fontFamily = InfinityDisplayFont,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.Bold,
        color = InfinityColors.TextPrimary.copy(alpha = labelAlpha),
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layoutResult ->
            if (layoutResult.hasVisualOverflow && fontSize.value > minFontSize.value) {
                fontSize = (fontSize.value - 0.75f).coerceAtLeast(minFontSize.value).sp
            }
        },
        modifier = modifier
    )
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
    val categoryAccent = settingsCategoryAccentColor(category)
    val categorySecondary = settingsCategorySecondaryColor(category)
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val isSingleScreenMode = uiState.settings.screenMode == ScreenMode.FORCE_SINGLE
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val subcategories = category.visibleSubcategories(includeDock = !isSingleScreenMode)
    val gridColumns = UiTokens.SettingsGridColumns
    val gridHorizontalSpacing = UiTokens.settingsCategoryGridSpacing(metrics)
    val gridVerticalSpacing = UiTokens.settingsGridVerticalSpacing(metrics)
    val gridHorizontalPadding = UiTokens.settingsCategoryGridHorizontalPadding(metrics)
    val gridVerticalPadding = UiTokens.settingsCategoryGridVerticalPadding(metrics)
    val gridState = rememberLazyGridState()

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
            settingsDetailFocused = isActivePane && coord.settingsDetailFocused && !modalOverlayActive,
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

    LaunchedEffect(isActivePane, gridColumns) {
        if (isActivePane) {
            actions.onSetSettingsCategoryGridColumns(gridColumns)
        }
    }

    val focusedSub = subcategories.getOrNull(coord.focusedSettingsItemIndex)
    val focusedSubtitle = remember(focusedSub, subcategoryFocusActive, uiState, category) {
        if (subcategoryFocusActive && focusedSub != null) {
            val badge = subcategoryStatusBadge(focusedSub, uiState)
            if (badge.isNotBlank()) "${focusedSub.label} • $badge • ${focusedSub.description}"
            else focusedSub.description
        } else {
            category.description
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(categoryAccent, secondaryAccent = categorySecondary)
    ) {
        SettingsSubcategoriesTopHeader(
            category = category,
            subtitle = focusedSubtitle,
            categoryAccent = categoryAccent,
            categorySecondary = categorySecondary,
            searchGlyph = glyphs.search,
            isControllerMode = isControllerMode,
            onOpenSearch = {
                actions.onTouchInput()
                actions.onOpenSettingsSearch()
            },
            onBackToCategories = {
                actions.onTouchInput()
                actions.onNavigateBack()
            },
            visibleCount = subcategories.size,
            isSingleScreenMode = isSingleScreenMode
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val cardHeight = rememberExact3x2CardHeight(
                availableContainerHeight = maxHeight,
                verticalPadding = gridVerticalPadding,
                verticalSpacing = gridVerticalSpacing
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                state = gridState,
                userScrollEnabled = false,
                contentPadding = PaddingValues(
                    horizontal = gridHorizontalPadding,
                    vertical = gridVerticalPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing),
                verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing),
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
                    SettingsVisualGridCard(
                        focusKey = "settings_subcategory_card_${sub.name}",
                        label = sub.label,
                        contentDescriptionText = "${sub.label}. $statusBadge. ${sub.description}",
                        cardColor = subAccent,
                        secondaryCardColor = subSecondary,
                        isFocused = isFocused,
                        isControllerMode = isControllerMode,
                        canAutoRequestFocus = subcategoryFocusActive,
                        onFocused = { actions.onFocusSettingsDetailItem(index) },
                        onClick = {
                            actions.onTouchInput()
                            actions.onSelectSubcategory(sub)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight)
                            .testTag("settings_subcard_${sub.name.lowercase()}")
                    ) { activeFocus, fillProgress ->
                        SettingsSubcategoryIllustration(
                            subcategory = sub,
                            accentColor = subAccent,
                            secondaryColor = subSecondary,
                            isFocused = activeFocus,
                            fillProgress = fillProgress,
                            isSingleScreenMode = isSingleScreenMode,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (metrics.isCompactDisplay) 5.dp else 10.dp,
                                    vertical = if (metrics.isCompactDisplay) 4.dp else 6.dp
                                )
                        )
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
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

@Composable
private fun SettingsSubcategoriesTopHeader(
    category: SettingsCategory,
    subtitle: String,
    categoryAccent: Color,
    categorySecondary: Color,
    searchGlyph: String,
    isControllerMode: Boolean,
    onOpenSearch: () -> Unit,
    onBackToCategories: () -> Unit,
    visibleCount: Int = category.subcategories.size,
    isSingleScreenMode: Boolean = false
) {
    val metrics = LocalThorDisplayMetrics.current
    val horizontalPadding = UiTokens.settingsCategoryGridHorizontalPadding(metrics)
    val headerCategoryLabel = if (isSingleScreenMode && category == SettingsCategory.DISPLAY) "Screens" else category.label
    Surface(
        color = InfinityColors.GlassSurfaceTop,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = horizontalPadding,
                        vertical = if (metrics.isCompactDisplay) 5.dp else 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isControllerMode) {
                    ConsoleOsActionButton(
                        label = "Categories",
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        accent = categoryAccent,
                        primary = false,
                        compact = true,
                        onClick = onBackToCategories,
                        modifier = Modifier.testTag("settings_subcategories_back_button")
                    )
                }
                InfinityIconBadge(
                    icon = settingsCategoryIcon(category),
                    accent = categoryAccent,
                    size = 24.dp,
                    iconSize = 14.dp,
                    shape = RoundedCornerShape(7.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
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
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = headerCategoryLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HeaderShortcutIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search Settings",
                    shortcutGlyph = searchGlyph,
                    glyphGeneration = LocalButtonGlyphGeneration.current,
                    accentColor = categoryAccent,
                    onClick = onOpenSearch
                )
                if (!metrics.isCompactDisplay) {
                    InfinityPillBadge(
                        text = "$visibleCount MENUS",
                        accent = categoryAccent,
                        secondaryAccent = categorySecondary,
                        filled = false
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                categoryAccent.copy(alpha = 0.65f),
                                categorySecondary.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}
