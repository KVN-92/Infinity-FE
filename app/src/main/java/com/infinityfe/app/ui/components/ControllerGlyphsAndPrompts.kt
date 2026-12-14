package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.ui.input.ButtonGlyphCapShape
import com.infinityfe.app.ui.input.ButtonGlyphRole
import com.infinityfe.app.ui.input.PlayStationSymbol
import com.infinityfe.app.ui.input.buttonGlyphVisualSpec
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.input.resolveButtonGlyphRole
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun ButtonGlyphSymbolCanvas(
    symbol: PlayStationSymbol,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Dp = 1.65.dp
) {
    Canvas(modifier = modifier) {
        val strokePx = strokeWidthDp.toPx()
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        when (symbol) {
            PlayStationSymbol.CROSS -> {
                val inset = minDim * 0.25f
                drawLine(
                    color = color,
                    start = Offset(inset, inset),
                    end = Offset(w - inset, h - inset),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(w - inset, inset),
                    end = Offset(inset, h - inset),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
            PlayStationSymbol.CIRCLE -> {
                drawCircle(
                    color = color,
                    radius = minDim * 0.30f,
                    center = Offset(w / 2f, h / 2f),
                    style = stroke
                )
            }
            PlayStationSymbol.SQUARE -> {
                val inset = minDim * 0.24f
                drawRect(
                    color = color,
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    style = stroke
                )
            }
            PlayStationSymbol.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.73f)
                    lineTo(w * 0.22f, h * 0.73f)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
            }
        }
    }
}

@Composable
fun ButtonGlyphCap(
    key: String,
    modifier: Modifier = Modifier,
    style: ButtonGlyphStyle = LocalButtonGlyphStyle.current,
    generation: ButtonGlyphGeneration = if (style == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(style)
    },
    accent: Color = LocalAccentColor.current,
    highlighted: Boolean = false,
    capSize: Dp = 25.dp,
    compact: Boolean = false,
    swapConfirmBack: Boolean = LocalSwapConfirmBackButtons.current,
    contentTintOverride: Color? = null,
    containerColorOverride: Color? = null,
    borderColorOverride: Color? = null
) {
    val trimmed = key.trim()
    val spec = remember(trimmed, generation, accent, highlighted, swapConfirmBack) {
        buttonGlyphVisualSpec(
            key = trimmed,
            generation = generation,
            fallbackAccent = accent,
            highlighted = highlighted,
            swapConfirmBack = swapConfirmBack
        )
    }
    val containerColor = containerColorOverride ?: spec.capContainerColor
    val borderColor = borderColorOverride ?: spec.capBorderColor
    val contentTint = contentTintOverride ?: spec.contentColor
    val strokeWidth = if (capSize >= 28.dp) 1.55.dp else 1.3.dp

    @Composable
    fun CapGlyphLabel(fontScale: Float = 0.54f) {
        val symbol = spec.psSymbol
        if (symbol != null) {
            val symbolStroke = (capSize.value * 0.088f).coerceIn(1.45f, 3.0f).dp
            ButtonGlyphSymbolCanvas(
                symbol = symbol,
                color = contentTint,
                strokeWidthDp = symbolStroke,
                modifier = Modifier
                    .fillMaxSize()
                    .padding((capSize.value * 0.10f).dp)
            )
        } else {
            val fontSp = (capSize.value * fontScale).coerceIn(9.0f, 22f).sp
            Text(
                text = trimmed,
                fontFamily = if (trimmed == "+" || trimmed == "-") InfinityMonoFont else InfinityDisplayFont,
                fontSize = fontSp,
                lineHeight = fontSp,
                fontWeight = FontWeight.Black,
                color = contentTint,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    when {
        spec.capShape == ButtonGlyphCapShape.BEVEL_NES_FRAME && trimmed.length <= 2 -> {
            // Classic NES square pad frame with inset crimson round button
            val nesFrameSize = capSize * 1.04f
            Surface(
                shape = RoundedCornerShape((capSize.value * 0.18f).dp),
                color = containerColor,
                border = BorderStroke(1.1.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier.size(nesFrameSize)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(spec.secondarySurfaceColor ?: spec.accentColor)
                ) {
                    CapGlyphLabel(fontScale = 0.50f)
                }
            }
        }

        spec.capShape == ButtonGlyphCapShape.KIDNEY_HORIZONTAL && trimmed.length <= 2 -> {
            // GameCube horizontal curved kidney (Y button)
            Surface(
                shape = RoundedCornerShape(
                    topStart = 999.dp,
                    topEnd = 999.dp,
                    bottomStart = (capSize.value * 0.34f).dp,
                    bottomEnd = (capSize.value * 0.34f).dp
                ),
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier
                    .width(capSize * 1.32f)
                    .height(capSize * 0.86f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CapGlyphLabel(fontScale = 0.48f)
                }
            }
        }

        spec.capShape == ButtonGlyphCapShape.KIDNEY_VERTICAL && trimmed.length <= 2 -> {
            // GameCube vertical curved kidney (X button)
            Surface(
                shape = RoundedCornerShape(
                    topStart = 999.dp,
                    bottomStart = 999.dp,
                    topEnd = (capSize.value * 0.34f).dp,
                    bottomEnd = (capSize.value * 0.34f).dp
                ),
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier
                    .width(capSize * 0.88f)
                    .height(capSize * 1.18f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CapGlyphLabel(fontScale = 0.48f)
                }
            }
        }

        spec.isCircularCap && trimmed.length <= 2 -> {
            val isJewel = spec.capShape == ButtonGlyphCapShape.JEWEL_DOME
            val isFrosted = spec.capShape == ButtonGlyphCapShape.FROSTED_CIRCLE
            val isAynMatte = spec.capShape == ButtonGlyphCapShape.AYN_MATTE_DOME
            val hasConcaveRing = spec.capShape == ButtonGlyphCapShape.CIRCLE && spec.secondarySurfaceColor != null
            Surface(
                shape = CircleShape,
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier.size(capSize)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            if (isAynMatte) {
                                // Physical AYN Thor / AYN Odin dark-matte chamfered dome cap
                                spec.secondarySurfaceColor?.let { dish ->
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                containerColor,
                                                dish
                                            ),
                                            center = Offset(size.width * 0.5f, size.height * 0.44f),
                                            radius = (size.minDimension * 0.52f).coerceAtLeast(1f)
                                        )
                                    )
                                }
                                spec.sheenHighlightColor?.let { sheen ->
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(sheen, Color.Transparent),
                                            startY = 0f,
                                            endY = size.height * 0.52f
                                        ),
                                        radius = size.minDimension * 0.41f,
                                        center = Offset(size.width * 0.5f, size.height * 0.34f)
                                    )
                                }
                                drawCircle(
                                    color = borderColor.copy(alpha = 0.24f),
                                    radius = size.minDimension * 0.42f,
                                    style = Stroke(width = 0.85.dp.toPx())
                                )
                            } else if (isJewel) {
                                val radialTint = spec.secondarySurfaceColor ?: spec.accentColor.copy(alpha = 0.24f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(radialTint, Color.Transparent),
                                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                                        radius = (size.minDimension * 0.5f).coerceAtLeast(1f)
                                    )
                                )
                                spec.sheenHighlightColor?.let { sheen ->
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(sheen, Color.Transparent),
                                            startY = 0f,
                                            endY = size.height * 0.48f
                                        ),
                                        radius = size.minDimension * 0.36f,
                                        center = Offset(size.width * 0.5f, size.height * 0.30f)
                                    )
                                }
                            } else if (isFrosted) {
                                drawCircle(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            spec.sheenHighlightColor ?: Color.White.copy(alpha = 0.20f),
                                            Color.Transparent,
                                            spec.secondarySurfaceColor ?: Color.White.copy(alpha = 0.08f)
                                        ),
                                        start = Offset.Zero,
                                        end = Offset(size.width, size.height)
                                    )
                                )
                            } else if (hasConcaveRing) {
                                spec.secondarySurfaceColor?.let { dish ->
                                    drawCircle(
                                        color = dish,
                                        radius = size.minDimension * 0.34f,
                                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                                    )
                                }
                            }
                        }
                ) {
                    CapGlyphLabel(fontScale = if (isAynMatte) 0.56f else 0.54f)
                }
            }
        }

        else -> {
            // Proportional capsule / AYN sculpted shoulder, trigger, & stadium-pill caps (~30% larger)
            val pillShape = when (spec.capShape) {
                ButtonGlyphCapShape.AYN_SYSTEM_PILL -> RoundedCornerShape(999.dp)
                ButtonGlyphCapShape.AYN_BUMPER -> RoundedCornerShape(
                    topStart = (capSize.value * 0.42f).dp,
                    topEnd = (capSize.value * 0.42f).dp,
                    bottomStart = (capSize.value * 0.20f).dp,
                    bottomEnd = (capSize.value * 0.20f).dp
                )
                ButtonGlyphCapShape.AYN_TRIGGER -> RoundedCornerShape(
                    topStart = (capSize.value * 0.24f).dp,
                    topEnd = (capSize.value * 0.24f).dp,
                    bottomStart = (capSize.value * 0.46f).dp,
                    bottomEnd = (capSize.value * 0.46f).dp
                )
                else -> RoundedCornerShape((capSize.value * 0.30f).coerceIn(5f, 9f).dp)
            }
            val isAynHardwareCap = spec.capShape == ButtonGlyphCapShape.AYN_BUMPER ||
                spec.capShape == ButtonGlyphCapShape.AYN_TRIGGER ||
                spec.capShape == ButtonGlyphCapShape.AYN_SYSTEM_PILL
            val hPad = ((capSize.value * if (compact) 0.36f else 0.42f)).coerceIn(6f, 11f).dp
            val vPad = ((capSize.value * if (compact) 0.14f else 0.17f)).coerceIn(2.2f, 4.5f).dp
            val pillFontSp = (capSize.value * 0.50f).coerceIn(10.5f, 18f).sp
            Surface(
                shape = pillShape,
                color = containerColor,
                border = BorderStroke(if (isAynHardwareCap) 1.25.dp else 1.15.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .drawBehind {
                            if (isAynHardwareCap) {
                                spec.sheenHighlightColor?.let { sheen ->
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(sheen, Color.Transparent),
                                            startY = 0f,
                                            endY = size.height * 0.55f
                                        )
                                    )
                                }
                            }
                        }
                        .padding(horizontal = hPad, vertical = vPad)
                ) {
                    val symbol = spec.psSymbol
                    if (symbol != null) {
                        val symSize = (capSize.value * 0.72f).coerceIn(13f, 22f).dp
                        ButtonGlyphSymbolCanvas(
                            symbol = symbol,
                            color = contentTint,
                            strokeWidthDp = if (compact) 1.55.dp else 1.75.dp,
                            modifier = Modifier.size(symSize)
                        )
                    } else {
                        Text(
                            text = trimmed,
                            fontFamily = if (isAynHardwareCap) InfinityDisplayFont else InfinityMonoFont,
                            fontSize = pillFontSp,
                            lineHeight = pillFontSp,
                            fontWeight = FontWeight.ExtraBold,
                            color = contentTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

data class ButtonPrompt(
    val key: String,
    val label: String,
    val highlighted: Boolean = false
)

fun contextButtonPromptsFor(
    uiState: InfinityUiState,
    inDetailModal: Boolean = false
): List<ButtonPrompt> {
    val glyphs = buttonGlyphsFor(
        generation = uiState.settings.resolvedGlyphGeneration,
        swapConfirmBack = uiState.settings.swapConfirmBackButtons
    )
    val coord = uiState.coordinator
    val l1r1Key = glyphs.bumpers
    val selectKey = glyphs.select
    val startKey = glyphs.start

    if (coord.activeTextEditId != null) {
        return listOf(
            ButtonPrompt("Enter", "Done", highlighted = true),
            ButtonPrompt(glyphs.back, "Close Keyboard")
        )
    }

    if (coord.gameSwitchPrompt != null) {
        return listOf(
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Cancel"),
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true)
        )
    }

    if (coord.launchFallback != null) {
        return listOf(
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Dismiss"),
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true)
        )
    }

    if (coord.activePageOptionsMenu != null ||
        coord.quickCollectionPickerGameId != null ||
        coord.rommOptionsRomId != null ||
        coord.isHiddenGamesModalOpen
    ) {
        return listOf(
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Close"),
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true)
        )
    }

    if (inDetailModal) {
        val confirmLabel = when (coord.detailModalFocusIndex) {
            0 -> "Pick Player"
            1 -> "Collections"
            2, 3 -> "Keyboard"
            else -> "Select"
        }
        return listOf(
            ButtonPrompt(glyphs.leftBumper, "Hide"),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.back, "Close"),
            ButtonPrompt(glyphs.confirm, confirmLabel, highlighted = true)
        )
    }

    if (coord.isAppDrawerOpen && coord.appDrawerControllerFocused) {
        if (coord.appDrawerActionMenuPackage != null) {
            return listOf(
                ButtonPrompt(startKey, "Close"),
                ButtonPrompt(glyphs.back, "Back"),
                ButtonPrompt(glyphs.confirm, "Apply", highlighted = true)
            )
        }
        if (coord.pageSearchBarFocused) {
            return listOf(
                ButtonPrompt(startKey, "Close"),
                ButtonPrompt(glyphs.back, if (coord.appDrawerSearchQuery.isNotBlank()) "Clear" else "Close"),
                ButtonPrompt(glyphs.confirm, "Type", highlighted = true)
            )
        }
        return listOf(
            ButtonPrompt(startKey, "Close"),
            ButtonPrompt(glyphs.search, "Search"),
            ButtonPrompt(glyphs.favorite, "Pin"),
            ButtonPrompt(glyphs.back, if (coord.appDrawerSearchQuery.isNotBlank()) "Clear" else "Close"),
            ButtonPrompt(
                glyphs.confirm,
                if (coord.appDrawerAssigningDockSlot != null) "Assign" else "Open",
                highlighted = true
            )
        )
    }

    return when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                parseCustomFolderId(coord.openedConsoleId) != null
            val inCollectionsFolder = coord.openedConsoleId == com.infinityfe.app.display.COLLECTIONS_FOLDER_ID ||
                coord.localLibraryViewMode == com.infinityfe.app.display.LocalLibraryViewMode.COLLECTIONS
            when {
                isAndroidOrCustomFolderOpen -> if (coord.pageSearchBarFocused) {
                    listOf(
                        ButtonPrompt(selectKey, "Pages"),
                        ButtonPrompt(startKey, "Controls"),
                        ButtonPrompt(glyphs.back, if (coord.androidAppSearchQuery.isNotBlank()) "Clear" else "Back"),
                        ButtonPrompt(glyphs.confirm, "Type", highlighted = true)
                    )
                } else {
                    listOf(
                        ButtonPrompt(l1r1Key, "Tab"),
                        ButtonPrompt(selectKey, "Pages"),
                        ButtonPrompt(startKey, "Controls"),
                        ButtonPrompt(glyphs.search, "Search"),
                        ButtonPrompt(glyphs.favorite, "Favorite"),
                        ButtonPrompt(glyphs.back, "Back"),
                        ButtonPrompt(glyphs.confirm, "Open", highlighted = true)
                    )
                }
                coord.openedConsoleId == null -> if (coord.pageSearchBarFocused) {
                    listOf(
                        ButtonPrompt(selectKey, "Pages"),
                        ButtonPrompt(startKey, "Controls"),
                        ButtonPrompt(glyphs.back, if (coord.searchQuery.isNotBlank()) "Clear" else "Close"),
                        ButtonPrompt(glyphs.confirm, "Type", highlighted = true)
                    )
                } else {
                    listOf(
                        ButtonPrompt(selectKey, "Pages"),
                        ButtonPrompt(startKey, "Controls"),
                        ButtonPrompt(glyphs.search, "Search"),
                        ButtonPrompt(glyphs.favorite, "View"),
                        ButtonPrompt(glyphs.confirm, "Open", highlighted = true)
                    )
                }
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.back, if (coord.searchQuery.isNotBlank()) "Clear" else "Back"),
                    ButtonPrompt(glyphs.confirm, "Type", highlighted = true)
                )
                else -> listOf(
                    ButtonPrompt(l1r1Key, if (inCollectionsFolder) "Collection" else "Page"),
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.search, "Search"),
                    ButtonPrompt(glyphs.favorite, "Details / Hold Fav"),
                    ButtonPrompt(glyphs.back, "Back"),
                    ButtonPrompt(glyphs.confirm, "Play / Hold Player", highlighted = true)
                )
            }
        }

        FrontendSection.ROMM_SERVER -> {
            val romm = uiState.rommState
            when {
                !romm.isConnected -> {
                    val focusedLogin = coord.rommLoginFocusIndex
                    val lastLoginIndex = (coord.rommLoginItemCount - 1).coerceAtLeast(0)
                    val isSignInRow = focusedLogin >= lastLoginIndex && coord.rommLoginItemCount > 0
                    val isAuthStepper = focusedLogin == 1
                    listOf(
                        ButtonPrompt(l1r1Key, "Auth Mode"),
                        ButtonPrompt(selectKey, "Pages"),
                        ButtonPrompt(startKey, "Controls"),
                        ButtonPrompt(
                            glyphs.confirm,
                            when {
                                isSignInRow -> "Connect"
                                isAuthStepper -> "Auth"
                                else -> "Type"
                            },
                            highlighted = true
                        )
                    )
                }
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.back, if (romm.searchQuery.isNotBlank()) "Clear" else "Back"),
                    ButtonPrompt(glyphs.confirm, "Type", highlighted = true)
                )
                romm.openedPlatformId == null && romm.searchQuery.isBlank() -> listOf(
                    ButtonPrompt(l1r1Key, "Brand"),
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.search, "Search"),
                    ButtonPrompt(glyphs.favorite, "View"),
                    ButtonPrompt(glyphs.confirm, "Browse", highlighted = true)
                )
                else -> listOf(
                    ButtonPrompt(
                        l1r1Key,
                        if (romm.openedPlatformId == com.infinityfe.app.romm.ROMM_COLLECTIONS_ID && romm.searchQuery.isBlank()) {
                            "Collection"
                        } else {
                            "Page"
                        }
                    ),
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.search, "Search"),
                    ButtonPrompt(glyphs.favorite, "View"),
                    ButtonPrompt(glyphs.back, if (romm.searchQuery.isNotBlank()) "Clear" else "Back"),
                    ButtonPrompt(glyphs.confirm, "Options", highlighted = true)
                )
            }
        }

        FrontendSection.RETRO_ACHIEVEMENTS -> {
            val ra = uiState.raState
            when {
                !ra.isLoggedIn -> listOf(
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(
                        glyphs.confirm,
                        if (coord.raLoginFocusIndex >= 2) "Login" else "Type",
                        highlighted = true
                    )
                )
                ra.selectedGameId != null -> listOf(
                    ButtonPrompt(l1r1Key, "Filter"),
                    ButtonPrompt("L3", "Sort"),
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.back, "Back"),
                    ButtonPrompt(glyphs.confirm, "Track", highlighted = true)
                )
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(selectKey, "Pages"),
                    ButtonPrompt(startKey, "Controls"),
                    ButtonPrompt(glyphs.back, "Clear"),
                    ButtonPrompt(glyphs.confirm, "Type", highlighted = true)
                )
                else -> buildList {
                    add(ButtonPrompt(l1r1Key, "Tab"))
                    add(ButtonPrompt(selectKey, "Pages"))
                    add(ButtonPrompt(startKey, "Controls"))
                    add(ButtonPrompt(glyphs.search, "Search"))
                    if (ra.activeSubTab == RaSubTab.WANT_TO_PLAY) {
                        add(ButtonPrompt(glyphs.favorite, "Remove"))
                    } else if (ra.activeSubTab == RaSubTab.MY_GAMES) {
                        add(ButtonPrompt(glyphs.favorite, "Filter"))
                    }
                    if (ra.searchQuery.isNotBlank()) {
                        add(ButtonPrompt(glyphs.back, "Clear"))
                    }
                    add(ButtonPrompt(glyphs.confirm, "Open", highlighted = true))
                }
            }
        }

        FrontendSection.DOWNLOADS -> {
            val activeAction = coord.downloadsActionFocusIndex != null
            val selectedDl = if (!activeAction && coord.selectedScrapeGameId == null) {
                uiState.downloads.firstOrNull { it.entity.id == coord.selectedDownloadId }
                    ?: uiState.downloads.firstOrNull()
            } else null
            val confirmLabel = when {
                activeAction -> "Run"
                selectedDl != null -> when (selectedDl.statusEnum) {
                    com.infinityfe.app.downloads.DownloadStatus.DOWNLOADING,
                    com.infinityfe.app.downloads.DownloadStatus.QUEUED -> "Pause"
                    com.infinityfe.app.downloads.DownloadStatus.PAUSED -> "Resume"
                    com.infinityfe.app.downloads.DownloadStatus.FAILED,
                    com.infinityfe.app.downloads.DownloadStatus.CANCELLED -> "Retry"
                    com.infinityfe.app.downloads.DownloadStatus.COMPLETED -> "Play"
                }
                coord.selectedScrapeGameId != null -> if (uiState.scrapeProgress.isScraping) "Stop" else "Remove"
                else -> "Select"
            }
            val xLabel = when {
                selectedDl != null && selectedDl.statusEnum in listOf(
                    com.infinityfe.app.downloads.DownloadStatus.DOWNLOADING,
                    com.infinityfe.app.downloads.DownloadStatus.QUEUED,
                    com.infinityfe.app.downloads.DownloadStatus.PAUSED
                ) -> "Stop"
                coord.selectedScrapeGameId != null -> if (uiState.scrapeProgress.isScraping) "Stop" else "Remove"
                else -> "Delete"
            }
            listOf(
                ButtonPrompt(l1r1Key, "Tab"),
                ButtonPrompt(selectKey, "Pages"),
                ButtonPrompt(startKey, "Controls"),
                ButtonPrompt(glyphs.favorite, xLabel),
                ButtonPrompt(glyphs.confirm, confirmLabel, highlighted = true)
            )
        }

        FrontendSection.SETTINGS -> buildList {
            val meta = coord.focusedSettingsItemMeta
            val isOptionsMenu = coord.selectedSettingsSubcategory != null
            val isCategoriesLevel = !coord.settingsDetailFocused && !isOptionsMenu
            val isTwoColumnGrid = coord.settingsGridPositions?.values?.any { it.second > 0 } == true
            if (isOptionsMenu && coord.isAdjustingSettingsControl) {
                add(ButtonPrompt("◄ ►", "Adjust"))
                add(ButtonPrompt(glyphs.back, "Done"))
                add(ButtonPrompt(glyphs.confirm, "Done", highlighted = true))
            } else {
                val confirmText = when {
                    isCategoriesLevel -> "Browse"
                    !isOptionsMenu -> "Open"
                    meta == null -> "Select"
                    meta.kind == SettingsControlKind.TEXT_FIELD -> "Type"
                    meta.kind == SettingsControlKind.TOGGLE -> "Toggle"
                    meta.kind == SettingsControlKind.STEPPER -> if (isTwoColumnGrid) "Adjust" else "Step"
                    meta.opensSubpage -> "Open"
                    else -> "Select"
                }
                if (isOptionsMenu && coord.selectedSettingsSubcategory?.supportsScopeJump == true) {
                    add(ButtonPrompt(l1r1Key, if (coord.selectedSettingsSubcategory == SettingsSubcategory.CHILD_AND_GUEST_MODE) "Child Tab" else "Filter"))
                }
                add(ButtonPrompt(selectKey, "Pages"))
                add(ButtonPrompt(startKey, "Controls"))
                add(ButtonPrompt(glyphs.search, "Search"))
                if (isOptionsMenu) {
                    meta?.secondaryLabel?.let { add(ButtonPrompt(glyphs.favorite, it.substringBefore(" "))) }
                    add(ButtonPrompt(glyphs.back, "Back"))
                } else if (!isCategoriesLevel) {
                    add(ButtonPrompt(glyphs.back, "Rail"))
                }
                add(ButtonPrompt(glyphs.confirm, confirmText, highlighted = true))
            }
        }
    }
}

internal fun partitionAndOrderBottomPrompts(
    prompts: List<ButtonPrompt>,
    glyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    glyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(glyphStyle),
    swapConfirmBack: Boolean = false
): Pair<List<ButtonPrompt>, List<ButtonPrompt>> {
    fun leftRank(key: String): Int? {
        return when (resolveButtonGlyphRole(key, glyphGeneration, swapConfirmBack = swapConfirmBack)) {
            ButtonGlyphRole.BUMPER -> 0
            ButtonGlyphRole.TRIGGER -> 2
            ButtonGlyphRole.SELECT -> 4
            else -> null
        }
    }

    fun rightRank(key: String): Int? {
        val normalized = key.trim()
        val directRank = when (resolveButtonGlyphRole(normalized, glyphGeneration, swapConfirmBack = swapConfirmBack)) {
            ButtonGlyphRole.START -> 0
            ButtonGlyphRole.SEARCH -> 2
            ButtonGlyphRole.FAVORITE -> 4
            ButtonGlyphRole.BACK -> 6
            ButtonGlyphRole.CONFIRM -> 8
            else -> null
        }
        if (directRank != null) return directRank
        if (normalized.startsWith("Hold ", ignoreCase = true)) {
            val base = normalized.removePrefix("Hold ").removePrefix("hold ").trim()
            val baseRank = when (resolveButtonGlyphRole(base, glyphGeneration, swapConfirmBack = swapConfirmBack)) {
                ButtonGlyphRole.START -> 1
                ButtonGlyphRole.SEARCH -> 3
                ButtonGlyphRole.FAVORITE -> 5
                ButtonGlyphRole.BACK -> 7
                ButtonGlyphRole.CONFIRM -> 9
                else -> null
            }
            if (baseRank != null) return baseRank
        }
        return if (normalized.equals("Enter", ignoreCase = true)) 10 else null
    }

    val leftIndexed = mutableListOf<Triple<Int, Int, ButtonPrompt>>()
    val rightIndexed = mutableListOf<Triple<Int, Int, ButtonPrompt>>()

    prompts.forEachIndexed { originalIndex, prompt ->
        val rRank = rightRank(prompt.key)
        if (rRank != null) {
            rightIndexed.add(Triple(rRank, originalIndex, prompt))
        } else {
            val lRank = leftRank(prompt.key) ?: 7
            leftIndexed.add(Triple(lRank, originalIndex, prompt))
        }
    }

    val leftOrdered = leftIndexed
        .sortedWith(compareBy<Triple<Int, Int, ButtonPrompt>> { it.first }.thenBy { it.second })
        .map { it.third }
    val rightOrdered = rightIndexed
        .sortedWith(compareBy<Triple<Int, Int, ButtonPrompt>> { it.first }.thenBy { it.second })
        .map { it.third }
    return leftOrdered to rightOrdered
}

/**
 * Event-driven 1.2-second idle-reveal floating frosted bottom-corner prompt pills.
 * Stays completely hidden while the user is actively browsing (zero height reserved), then slowly
 * fades in place over ~1.4s (zero vertical slide) after [idleRevealDelayMs] (default 1,200ms)
 * without input, and softly fades out over ~0.4s as soon as activity resumes.
 */
const val MINIMALIST_PROMPT_IDLE_REVEAL_MS: Long = 1_200L

@Composable
fun IdleRevealFloatingPromptBar(
    prompts: List<ButtonPrompt>,
    modifier: Modifier = Modifier,
    idleRevealDelayMs: Long = MINIMALIST_PROMPT_IDLE_REVEAL_MS,
    forceHidden: Boolean = false
) {
    val isUserActive by remember(idleRevealDelayMs) {
        com.infinityfe.app.display.UserInteractionThrottle.observeUserActive(
            idleTimeoutMs = idleRevealDelayMs
        )
    }.collectAsState(initial = true)

    val visible = !forceHidden && !isUserActive && prompts.isNotEmpty()
    val accent = LocalAccentColor.current
    val glyphStyle = LocalButtonGlyphStyle.current
    val glyphGeneration = LocalButtonGlyphGeneration.current
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val metrics = LocalThorDisplayMetrics.current
    val (leftPrompts, rightPrompts) = remember(prompts, glyphStyle, glyphGeneration, swapConfirmBack) {
        partitionAndOrderBottomPrompts(prompts, glyphStyle, glyphGeneration, swapConfirmBack)
    }
    val orderedPrompts = remember(leftPrompts, rightPrompts) {
        leftPrompts + rightPrompts
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 1_400, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)),
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (metrics.isCompactDisplay) 10.dp else 14.dp,
                vertical = if (metrics.isCompactHeight) 8.dp else 11.dp
            )
    ) {
        val capSize = UiTokens.bottomGlyphCapSize(metrics)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("idle_floating_prompt_bar")
                .clearAndSetSemantics {
                    contentDescription = orderedPrompts.joinToString(", ") { "${it.key}: ${it.label}" }
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leftPrompts.isNotEmpty()) {
                FloatingPromptCornerPill(
                    prompts = leftPrompts,
                    accent = accent,
                    glyphStyle = glyphStyle,
                    glyphGeneration = glyphGeneration,
                    swapConfirmBack = swapConfirmBack,
                    capSize = capSize
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }
            if (rightPrompts.isNotEmpty()) {
                FloatingPromptCornerPill(
                    prompts = rightPrompts,
                    accent = accent,
                    glyphStyle = glyphStyle,
                    glyphGeneration = glyphGeneration,
                    swapConfirmBack = swapConfirmBack,
                    capSize = capSize
                )
            }
        }
    }
}

@Composable
private fun FloatingPromptCornerPill(
    prompts: List<ButtonPrompt>,
    accent: Color,
    glyphStyle: ButtonGlyphStyle,
    glyphGeneration: ButtonGlyphGeneration,
    swapConfirmBack: Boolean,
    capSize: Dp
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 0.9.dp,
            brush = Brush.verticalGradient(listOf(InfinityColors.HairlineTopRim, InfinityColors.HairlineBottomRim))
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    listOf(InfinityColors.GlassSurfaceTop, InfinityColors.GlassSurfaceBottom)
                )
            )
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            prompts.forEach { prompt ->
                GlyphHint(
                    key = prompt.key,
                    label = prompt.label,
                    highlighted = prompt.highlighted,
                    accent = accent,
                    glyphStyle = glyphStyle,
                    glyphGeneration = glyphGeneration,
                    swapConfirmBack = swapConfirmBack,
                    capSize = capSize
                )
            }
        }
    }
}

@Composable
fun ButtonPromptBar(
    prompts: List<ButtonPrompt>,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphStyle = LocalButtonGlyphStyle.current
    val glyphGeneration = LocalButtonGlyphGeneration.current
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val metrics = LocalThorDisplayMetrics.current
    val (leftPrompts, rightPrompts) = remember(prompts, glyphStyle, glyphGeneration, swapConfirmBack) {
        partitionAndOrderBottomPrompts(prompts, glyphStyle, glyphGeneration, swapConfirmBack)
    }
    val orderedPrompts = remember(leftPrompts, rightPrompts) {
        leftPrompts + rightPrompts
    }

    Column(
        modifier = modifier
            .testTag("button_prompt_bar")
            .clearAndSetSemantics {
                contentDescription = orderedPrompts.joinToString(", ") { "${it.key}: ${it.label}" }
            }
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.GlassSurfaceTop,
                        InfinityColors.GlassSurfaceBottom
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(InfinityColors.HairlineTopRim)
        )
        val horizontalPad = UiTokens.bottomGlyphBarHorizontalPadding(metrics)
        val itemSpacing = UiTokens.bottomGlyphBarItemSpacing(metrics)
        val capSize = UiTokens.bottomGlyphCapSize(metrics)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad, vertical = if (metrics.isCompactHeight) 5.dp else 7.dp)
        ) {
            val minRowWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = minRowWidth),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftPrompts.forEach { prompt ->
                        GlyphHint(
                            key = prompt.key,
                            label = prompt.label,
                            highlighted = prompt.highlighted,
                            accent = accent,
                            glyphStyle = glyphStyle,
                            glyphGeneration = glyphGeneration,
                            swapConfirmBack = swapConfirmBack,
                            capSize = capSize
                        )
                    }
                }
                if (leftPrompts.isNotEmpty() && rightPrompts.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(if (metrics.isCompactDisplay) 8.dp else 12.dp))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rightPrompts.forEach { prompt ->
                        GlyphHint(
                            key = prompt.key,
                            label = prompt.label,
                            highlighted = prompt.highlighted,
                            accent = accent,
                            glyphStyle = glyphStyle,
                            glyphGeneration = glyphGeneration,
                            swapConfirmBack = swapConfirmBack,
                            capSize = capSize
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlyphHint(
    key: String,
    label: String,
    highlighted: Boolean,
    accent: Color,
    glyphStyle: ButtonGlyphStyle,
    glyphGeneration: ButtonGlyphGeneration,
    swapConfirmBack: Boolean = LocalSwapConfirmBackButtons.current,
    capSize: Dp = 18.5.dp
) {
    val trimmedKey = key.trim()
    val isHoldPrompt = trimmedKey.startsWith("Hold ", ignoreCase = true)
    val baseKey = if (isHoldPrompt) trimmedKey.drop(5).trim() else trimmedKey
    val role = resolveButtonGlyphRole(baseKey, glyphGeneration, swapConfirmBack = swapConfirmBack)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.5.dp)
    ) {
        if (isHoldPrompt && role != ButtonGlyphRole.OTHER) {
            val holdBorderColor = (if (highlighted) accent else InfinityColors.TextSecondary).copy(alpha = 0.48f)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = InfinityColors.SurfaceCard,
                border = BorderStroke(1.dp, holdBorderColor)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 5.dp, end = 3.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "Hold",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (highlighted) accent else InfinityColors.TextSecondary
                    )
                    ButtonGlyphCap(
                        key = baseKey,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = accent,
                        highlighted = highlighted,
                        capSize = (capSize - 1.5.dp).coerceAtLeast(14.dp),
                        compact = true,
                        swapConfirmBack = swapConfirmBack
                    )
                }
            }
        } else if (role != ButtonGlyphRole.OTHER) {
            ButtonGlyphCap(
                key = trimmedKey,
                style = glyphStyle,
                generation = glyphGeneration,
                accent = accent,
                highlighted = highlighted,
                capSize = capSize,
                compact = true,
                swapConfirmBack = swapConfirmBack
            )
        } else {
            val navKeyColor = if (highlighted) accent else InfinityColors.TextSecondary
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = InfinityColors.SurfaceCard,
                border = BorderStroke(1.1.dp, navKeyColor.copy(alpha = 0.58f))
            ) {
                Text(
                    text = trimmedKey,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, lineHeight = 13.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = navKeyColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, lineHeight = 14.sp),
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlighted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Active controller-style shoulder bumper (`[LB]` / `[RB]` / `[L1]` / `[R1]` / `[L]` / `[R]`)
 * badge flanking top-pill sub-page bars across Pages 1–4.
 * Dims subtly when stopped at the first/last pill edge and plays the dull boundary bump on tap
 * at an edge (or steps cleanly + plays tab switch pluck when available).
 */
@Composable
fun ShoulderBumperStepCap(
    isLeft: Boolean,
    canStep: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    glyphStyle: ButtonGlyphStyle = LocalButtonGlyphStyle.current,
    glyphGeneration: ButtonGlyphGeneration = if (glyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(glyphStyle)
    },
    capSize: Dp = 19.5.dp,
    testTag: String? = null
) {
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val glyphs = remember(glyphGeneration, swapConfirmBack) {
        buttonGlyphsFor(glyphGeneration, swapConfirmBack = swapConfirmBack)
    }
    val keyLabel = if (isLeft) glyphs.leftBumper else glyphs.rightBumper
    val view = LocalView.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .alpha(if (canStep) 1f else 0.36f)
            .clip(RoundedCornerShape(6.dp))
            .focusProperties { canFocus = false }
            .clickable {
                if (canStep) {
                    com.infinityfe.app.audio.InfinityAudioBridge.playUiSound(
                        if (isLeft) com.infinityfe.app.audio.UiSoundKind.TAB_PREV
                        else com.infinityfe.app.audio.UiSoundKind.TAB_NEXT
                    )
                    onStep()
                } else {
                    com.infinityfe.app.ui.input.ControllerFeedback.dispatchBoundaryBump(view = view)
                }
            }
            .padding(horizontal = 3.dp, vertical = 2.dp)
    ) {
        ButtonGlyphCap(
            key = keyLabel,
            style = glyphStyle,
            generation = glyphGeneration,
            accent = accent,
            highlighted = canStep,
            capSize = capSize,
            compact = true
        )
    }
}

