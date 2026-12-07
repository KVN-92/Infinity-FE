package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import kotlinx.coroutines.yield

fun highContrastOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.42f) InfinityColors.OledBlack else Color.White

@Composable
fun ConsoleActionBadge(
    text: String,
    accent: Color = LocalAccentColor.current,
    solid: Boolean = true,
    modifier: Modifier = Modifier
) {
    val contentColor = if (solid) highContrastOnAccent(accent) else accent
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (solid) accent else accent.copy(alpha = 0.16f),
        border = if (solid) null else BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleFocusRowShell(
    isFocused: Boolean,
    accent: Color = LocalAccentColor.current,
    bringIntoViewOnFocus: Boolean = true,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val requester = remember { BringIntoViewRequester() }
    if (bringIntoViewOnFocus) {
        LaunchedEffect(isFocused) {
            if (isFocused) {
                requester.bringIntoView()
            }
        }
    }

    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = if (isFocused) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceObsidian,
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) accent else InfinityColors.BorderSubtle
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(requester) else Modifier)
            .clip(shape)
            .focusProperties { canFocus = false }
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                        .background(accent)
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}

@Composable
fun ConsoleSettingsSectionHeader(
    title: String,
    subtitle: String? = null,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.semantics { heading() }
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary,
                modifier = Modifier.padding(start = 11.dp)
            )
        }
        HorizontalDivider(
            color = InfinityColors.BorderSubtle,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun ConsoleActionRow(
    title: String,
    subtitle: String? = null,
    valueBadge: String? = null,
    icon: ImageVector? = null,
    isFocused: Boolean = false,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    accent: Color = LocalAccentColor.current,
    actionBadgeLabel: String = "A Open",
    secondaryBadgeLabel: String? = null,
    bringIntoViewOnFocus: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveTint = if (isDestructive) InfinityColors.Danger else accent
    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = effectiveTint,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics {
            role = Role.Button
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (isFocused) effectiveTint else effectiveTint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, effectiveTint.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isFocused) highContrastOnAccent(effectiveTint) else effectiveTint,
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        !enabled -> InfinityColors.TextMuted
                        isDestructive && isFocused -> InfinityColors.Danger
                        else -> InfinityColors.TextPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!valueBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.dp, InfinityColors.BorderSubtle)
                ) {
                    Text(
                        text = valueBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isFocused) effectiveTint else InfinityColors.TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (isFocused && !secondaryBadgeLabel.isNullOrBlank()) {
                ConsoleActionBadge(text = secondaryBadgeLabel, accent = effectiveTint, solid = false)
            }
            if (isFocused && enabled) {
                ConsoleActionBadge(text = actionBadgeLabel, accent = effectiveTint, solid = true)
            }
        }
    }
}

@Composable
fun ConsoleToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isFocused: Boolean = false,
    enabled: Boolean = true,
    accent: Color = LocalAccentColor.current,
    confirmGlyph: String = "A",
    bringIntoViewOnFocus: Boolean = true,
    modifier: Modifier = Modifier
) {
    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        onClick = { onCheckedChange(!checked) },
        enabled = enabled,
        modifier = modifier.semantics {
            role = Role.Switch
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (enabled) InfinityColors.TextPrimary else InfinityColors.TextMuted
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextSecondary
                    )
                }
            }
            if (isFocused && enabled) {
                ConsoleActionBadge(
                    text = "$confirmGlyph ${if (checked) "Off" else "On"}",
                    accent = accent,
                    solid = true
                )
            }
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.focusProperties { canFocus = false }
            )
        }
    }
}

@Composable
fun ConsoleStepperRow(
    title: String,
    currentValue: String,
    subtitle: String? = null,
    isFocused: Boolean = false,
    accent: Color = LocalAccentColor.current,
    swatchColor: Color? = null,
    secondaryBadgeLabel: String? = null,
    bringIntoViewOnFocus: Boolean = true,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        onClick = { onStep(1) },
        modifier = modifier.semantics {
            role = Role.Button
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isFocused && !secondaryBadgeLabel.isNullOrBlank()) {
                ConsoleActionBadge(text = secondaryBadgeLabel, accent = accent, solid = false)
            }

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isFocused) InfinityColors.OledBlack else InfinityColors.SurfaceElevated,
                border = BorderStroke(1.dp, if (isFocused) accent else InfinityColors.BorderSubtle)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                ) {
                    IconButton(
                        onClick = { onStep(-1) },
                        modifier = Modifier
                            .size(28.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous",
                            tint = if (isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (swatchColor != null) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, InfinityColors.TextPrimary.copy(alpha = 0.6f), CircleShape)
                        )
                    }
                    Text(
                        text = currentValue,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) accent else InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(min = 56.dp, max = 180.dp)
                    )
                    IconButton(
                        onClick = { onStep(1) },
                        modifier = Modifier
                            .size(28.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next",
                            tint = if (isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ControllerTextFieldRow(
    fieldId: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    activeTextEditId: String?,
    onBeginEdit: (String) -> Unit,
    onEndEdit: (String?) -> Unit,
    isFocused: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    placeholder: String = "",
    supportingText: String? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    imeAction: ImeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
    keyboardType: KeyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
    onDone: (() -> Unit)? = null,
    leadingIcon: ImageVector? = Icons.Rounded.Edit,
    onTouchInput: () -> Unit = {},
    bringIntoViewOnFocus: Boolean = true,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val isEditing = activeTextEditId == fieldId
    val focusRequester = remember(fieldId) { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val requester = remember(fieldId) { BringIntoViewRequester() }
    var showSecret by remember(fieldId) { mutableStateOf(false) }
    var imeWasVisible by remember(fieldId) { mutableStateOf(false) }

    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isEditing, imeVisible) {
        if (!isEditing) {
            imeWasVisible = false
        } else if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible) {
            imeWasVisible = false
            focusManager.clearFocus(force = true)
            onEndEdit(fieldId)
        }
    }

    var wasEditing by remember(fieldId) { mutableStateOf(false) }
    LaunchedEffect(isEditing) {
        if (isEditing) {
            wasEditing = true
            if (bringIntoViewOnFocus) {
                requester.bringIntoView()
            }
            yield()
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        } else if (wasEditing) {
            wasEditing = false
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    if (bringIntoViewOnFocus) {
        LaunchedEffect(isFocused) {
            if (isFocused) {
                requester.bringIntoView()
            }
        }
    }

    if (!isEditing) {
        val maskedPreview = when {
            value.isEmpty() -> placeholder.ifBlank { "Not set" }
            isPassword -> "•".repeat(value.length.coerceIn(4, 14))
            else -> value
        }
        ConsoleFocusRowShell(
            isFocused = isFocused,
            accent = accent,
            bringIntoViewOnFocus = false,
            onClick = {
                onTouchInput()
                onBeginEdit(fieldId)
            },
            modifier = modifier
                .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(requester) else Modifier)
                .testTag("text_row_$fieldId")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (leadingIcon != null) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isFocused) accent else accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (isFocused) highContrastOnAccent(accent) else accent,
                            modifier = Modifier.padding(7.dp).size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) accent else InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = maskedPreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (value.isNotEmpty()) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                        maxLines = if (singleLine) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!supportingText.isNullOrBlank()) {
                        Text(
                            text = supportingText,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isFocused) {
                    ConsoleActionBadge(
                        text = "${glyphs.confirm} Keyboard",
                        accent = accent,
                        solid = true
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Edit $label",
                        tint = InfinityColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceCard,
            border = BorderStroke(2.dp, accent),
            modifier = modifier
                .fillMaxWidth()
                .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(requester) else Modifier)
                .testTag("text_edit_$fieldId")
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ConsoleActionBadge(
                        text = "EDITING • ${glyphs.back} Close",
                        accent = accent,
                        solid = true
                    )
                    IconButton(
                        onClick = {
                            onTouchInput()
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onEndEdit(fieldId)
                            onDone?.invoke()
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Done Editing", tint = InfinityColors.Success, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = if (placeholder.isNotBlank()) {
                        { Text(placeholder) }
                    } else null,
                    supportingText = if (!supportingText.isNullOrBlank()) {
                        { Text(supportingText) }
                    } else null,
                    visualTransformation = if (isPassword && !showSecret) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    keyboardOptions = KeyboardOptions(
                        imeAction = imeAction,
                        keyboardType = keyboardType
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onEndEdit(fieldId)
                            onDone?.invoke()
                        }
                    ),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isPassword) {
                                IconButton(
                                    onClick = { showSecret = !showSecret },
                                    modifier = Modifier.focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showSecret) "Hide" else "Show"
                                    )
                                }
                            }
                            if (value.isNotEmpty()) {
                                IconButton(
                                    onClick = { onValueChange("") },
                                    modifier = Modifier.focusProperties { canFocus = false }
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ControllerSearchBar(
    fieldId: String,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    activeTextEditId: String?,
    onBeginEdit: (String) -> Unit,
    onEndEdit: (String?) -> Unit,
    isFocused: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onTouchInput: () -> Unit = {},
    onDone: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val isEditing = activeTextEditId == fieldId
    val focusRequester = remember(fieldId) { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val requester = remember(fieldId) { BringIntoViewRequester() }
    var imeWasVisible by remember(fieldId) { mutableStateOf(false) }

    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isEditing, imeVisible) {
        if (!isEditing) {
            imeWasVisible = false
        } else if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible) {
            imeWasVisible = false
            focusManager.clearFocus(force = true)
            onEndEdit(fieldId)
        }
    }

    var wasEditing by remember(fieldId) { mutableStateOf(false) }
    LaunchedEffect(isEditing) {
        if (isEditing) {
            wasEditing = true
            requester.bringIntoView()
            yield()
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        } else if (wasEditing) {
            wasEditing = false
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            requester.bringIntoView()
        }
    }

    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = when {
            isEditing -> InfinityColors.SurfaceCard
            isFocused -> accent.copy(alpha = 0.22f)
            else -> InfinityColors.SurfaceObsidian
        },
        border = BorderStroke(
            width = if (isEditing || isFocused) 2.dp else 1.dp,
            color = when {
                isEditing || isFocused -> accent
                query.isNotEmpty() -> accent.copy(alpha = 0.6f)
                else -> InfinityColors.BorderSubtle
            }
        ),
        modifier = modifier
            .height(40.dp)
            .bringIntoViewRequester(requester)
            .clip(shape)
            .then(
                if (!isEditing) {
                    Modifier
                        .focusProperties { canFocus = false }
                        .clickable {
                            onTouchInput()
                            onBeginEdit(fieldId)
                        }
                } else {
                    Modifier
                }
            )
            .testTag("search_bar_$fieldId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (isEditing || isFocused || query.isNotEmpty()) accent else InfinityColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (!isEditing) {
                    Text(
                        text = if (query.isNotEmpty()) query else placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (query.isNotEmpty()) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = InfinityColors.TextPrimary),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onEndEdit(fieldId)
                                onDone?.invoke()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
            }
            if (isEditing) {
                ConsoleActionBadge(
                    text = "${glyphs.back} Done",
                    accent = accent,
                    solid = true
                )
            } else if (isFocused) {
                ConsoleActionBadge(
                    text = "${glyphs.confirm} Search",
                    accent = accent,
                    solid = true
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onTouchInput()
                        onQueryChange("")
                    },
                    modifier = Modifier
                        .size(22.dp)
                        .focusProperties { canFocus = false }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = InfinityColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConsoleModalBackdrop(
    onDismiss: () -> Unit,
    onTouchInput: () -> Unit = {},
    maxWidthDp: Int = 560,
    maxHeightFraction: Float = 0.90f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = LocalAccentColor.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onTouchInput()
                onDismiss()
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = maxWidthDp.dp)
                .heightIn(max = 600.dp)
                .fillMaxHeight(maxHeightFraction)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .focusProperties { canFocus = false }
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

data class ConsoleOptionItem(
    val id: String,
    val label: String,
    val subtitle: String? = null,
    val isDestructive: Boolean = false
)

@Composable
fun ConsoleOptionsOverlay(
    title: String,
    subtitle: String? = null,
    options: List<ConsoleOptionItem>,
    isControllerMode: Boolean,
    focusedIndex: Int,
    buttonGlyphStyle: ButtonGlyphStyle,
    onSelectOption: (ConsoleOptionItem) -> Unit,
    onDismiss: () -> Unit,
    onTouchInput: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onTouchInput()
                onDismiss()
            }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .focusProperties { canFocus = false }
                .testTag("console_options_overlay")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!isControllerMode) {
                        IconButton(
                            onClick = {
                                onTouchInput()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .focusProperties { canFocus = false }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InfinityColors.TextSecondary)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEachIndexed { idx, opt ->
                        val focused = isControllerMode && idx == focusedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
                        ConsoleActionRow(
                            title = opt.label,
                            subtitle = opt.subtitle,
                            isFocused = focused,
                            isDestructive = opt.isDestructive,
                            accent = accent,
                            actionBadgeLabel = "${glyphs.confirm} Select",
                            onClick = {
                                onTouchInput()
                                onSelectOption(opt)
                            }
                        )
                    }
                }

                if (isControllerMode) {
                    ButtonPromptBar(
                        prompts = listOf(
                            ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
                            ButtonPrompt("D-Pad", "Choose"),
                            ButtonPrompt(glyphs.back, "Close")
                        )
                    )
                }
            }
        }
    }
}
