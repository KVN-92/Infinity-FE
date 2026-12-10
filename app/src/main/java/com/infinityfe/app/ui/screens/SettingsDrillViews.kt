package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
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
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.SettingsCategoryIllustration
import com.infinityfe.app.ui.components.SettingsSubcategoryIllustration
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.LocalAccentColor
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
    val accent = InfinityColors.SettingsAccent
    val secondaryAccent = InfinityColors.SettingsSecondary
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val categoryFocusActive = isActivePane && isControllerMode && !coord.settingsDetailFocused

    val categories = SettingsCategory.entries
    val gridColumns = UiTokens.SettingsGridColumns
    val pageSize = (gridColumns * UiTokens.SettingsGridVisibleRows).coerceAtLeast(1)
    val pages = remember(categories, pageSize) { categories.chunked(pageSize) }
    val pageCount = pages.size.coerceAtLeast(1)
    val focusedIndex = categories.indexOf(coord.focusedSettingsCategory).coerceAtLeast(0)
    val currentPage = (focusedIndex / pageSize).coerceIn(0, pageCount - 1)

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

    val activeCategory = coord.focusedSettingsCategory
    val headerSubtitle = remember(activeCategory, currentPage, pageCount, categoryFocusActive) {
        if (categoryFocusActive) {
            "${activeCategory.label} • ${activeCategory.description}"
        } else {
            "Page ${currentPage + 1} of $pageCount • ${activeCategory.label}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent, secondaryAccent = secondaryAccent)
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
                        text = "Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "• Page ${currentPage + 1} of $pageCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = InfinityColors.TextSecondary,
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

            SettingsPageIndicatorDots(
                pageCount = pageCount,
                currentPage = currentPage,
                accent = accent,
                onSelectPage = { targetPage ->
                    actions.onTouchInput()
                    val firstOnPage = pages.getOrNull(targetPage)?.firstOrNull()
                    if (firstOnPage != null) {
                        actions.onFocusCategory(firstOnPage)
                    }
                }
            )

            Surface(
                color = InfinityColors.ObsidianCapsule,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .focusProperties { canFocus = false }
                    .clickable {
                        actions.onTouchInput()
                        actions.onOpenSettingsSearch()
                    }
                    .testTag("settings_search_trigger_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search Settings",
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${glyphs.search} Search",
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.TextPrimary
                    )
                }
            }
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

            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 3 else -fullWidth / 3 }
                    ) + fadeIn(tween(180))
                    val slideOut = slideOutHorizontally(
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> if (forward) -fullWidth / 3 else fullWidth / 3 }
                    ) + fadeOut(tween(140))
                    slideIn togetherWith slideOut
                },
                label = "settingsCategoryPageSnapTransition",
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                val pageCategories = pages.getOrNull(pageIdx).orEmpty()
                val pageGridState = rememberLazyGridState()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    state = pageGridState,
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
                        items = pageCategories,
                        key = { it.name },
                        contentType = { "settings_category_card" }
                    ) { category ->
                        val isFocused = categoryFocusActive && category == coord.focusedSettingsCategory
                        SettingsVisualGridCard(
                            focusKey = "settings_category_card_${category.name}",
                            label = category.label,
                            contentDescriptionText = "${category.label}. ${category.description}",
                            cardColor = accent,
                            secondaryCardColor = secondaryAccent,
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
                        ) { activeFocus ->
                            SettingsCategoryIllustration(
                                category = category,
                                accentColor = Color.Unspecified,
                                isFocused = activeFocus,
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
}

@Composable
private fun SettingsPageIndicatorDots(
    pageCount: Int,
    currentPage: Int,
    accent: Color,
    onSelectPage: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(InfinityColors.ObsidianCapsule)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("settings_category_page_dots")
    ) {
        for (page in 0 until pageCount) {
            val active = page == currentPage
            Box(
                modifier = Modifier
                    .height(7.dp)
                    .width(if (active) 20.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (active) accent else InfinityColors.HairlineBorderFocus)
                    .focusProperties { canFocus = false }
                    .clickable { onSelectPage(page) }
                    .testTag("settings_page_dot_${page + 1}")
            )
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
    illustration: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val metrics = LocalThorDisplayMetrics.current
    val cardShape = RoundedCornerShape(UiTokens.SettingsCategoryCardCornerRadius)
    val baseFontSize = UiTokens.settingsCategoryLabelFontSize(metrics)
    val minFontSize = UiTokens.settingsCategoryLabelMinFontSize(metrics)
    ConsoleFocusItem(
        focusKey = focusKey,
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = cardColor,
        secondaryAccent = secondaryCardColor,
        shape = cardShape,
        focusedScale = UiTokens.SettingsCategoryCardFocusedScale,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal tile face: clean illustration chamber (zero clutter pills/dots) + title below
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
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(InfinityColors.GlassInnerChamberTop, cardColor, if (activeFocus) 0.10f else 0.03f)
                                    .copy(alpha = if (activeFocus) 0.86f else 0.66f),
                                InfinityColors.GlassInnerChamberBottom.copy(alpha = if (activeFocus) 0.82f else 0.60f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                illustration(activeFocus)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                cardColor.copy(alpha = if (activeFocus) 0.72f else 0.24f),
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
                                lerp(InfinityColors.ObsidianContainer, cardColor, if (activeFocus) 0.10f else 0.03f)
                                    .copy(alpha = if (activeFocus) 0.88f else 0.68f),
                                InfinityColors.ObsidianBase.copy(alpha = if (activeFocus) 0.94f else 0.82f)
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
    modifier: Modifier = Modifier
) {
    var fontSize by remember(text, baseFontSize) { mutableStateOf(baseFontSize) }
    val lineHeight = (fontSize.value * 1.18f).sp
    Text(
        text = text,
        fontFamily = InfinityDisplayFont,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.Bold,
        color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextPrimary.copy(alpha = 0.92f),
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
    val categoryAccent = InfinityColors.SettingsAccent
    val categorySecondary = InfinityColors.SettingsSecondary
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val subcategories = category.subcategories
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
            searchGlyph = glyphs.search,
            isControllerMode = isControllerMode,
            onOpenSearch = {
                actions.onTouchInput()
                actions.onOpenSettingsSearch()
            },
            onBackToCategories = {
                actions.onTouchInput()
                actions.onNavigateBack()
            }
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
                    key = { _, sub -> sub.name },
                    contentType = { _, _ -> "settings_subcategory_card" }
                ) { index, sub ->
                    val isFocused = subcategoryFocusActive && coord.focusedSettingsItemIndex == index
                    val statusBadge = subcategoryStatusBadge(sub, uiState)
                    SettingsVisualGridCard(
                        focusKey = "settings_subcategory_card_${sub.name}",
                        label = sub.label,
                        contentDescriptionText = "${sub.label}. $statusBadge. ${sub.description}",
                        cardColor = categoryAccent,
                        secondaryCardColor = categorySecondary,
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
                    ) { activeFocus ->
                        SettingsSubcategoryIllustration(
                            subcategory = sub,
                            accentColor = Color.Unspecified,
                            isFocused = activeFocus,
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
    searchGlyph: String,
    isControllerMode: Boolean,
    onOpenSearch: () -> Unit,
    onBackToCategories: () -> Unit
) {
    val metrics = LocalThorDisplayMetrics.current
    val horizontalPadding = UiTokens.settingsCategoryGridHorizontalPadding(metrics)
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
                            text = category.label,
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
                Surface(
                    color = InfinityColors.ObsidianCapsule,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .focusProperties { canFocus = false }
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search Settings",
                            tint = categoryAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$searchGlyph Search",
                            style = MaterialTheme.typography.labelMedium,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
                if (!metrics.isCompactDisplay) {
                    InfinityPillBadge(
                        text = "${category.subcategories.size} MENUS",
                        accent = categoryAccent,
                        filled = false
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = InfinityColors.BorderSubtle)
        }
    }
}
