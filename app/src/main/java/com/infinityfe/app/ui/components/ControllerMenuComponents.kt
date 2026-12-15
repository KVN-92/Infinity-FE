package com.infinityfe.app.ui.components

import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.input.ButtonGlyphRole
import kotlin.math.roundToInt
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.input.resolveButtonGlyphRole
import com.infinityfe.app.ui.screens.LocalSettingsAdjustingControl
import com.infinityfe.app.ui.screens.LocalSettingsTwoColumnMode
import com.infinityfe.app.ui.screens.settingsFocusableTileFallback
import com.infinityfe.app.ui.screens.settingsFullWidthSpan
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalSwapConfirmBackButtons
import com.infinityfe.app.ui.theme.UiTokens
import kotlinx.coroutines.delay

fun highContrastOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.42f) InfinityColors.OledBlack else Color.White

fun Modifier.neonCornerBrackets(
    color: Color = InfinityColors.NeonCyan,
    secondaryColor: Color = InfinityColors.HolographicViolet,
    strokeDp: Dp = 2.5.dp,
    bracketLengthDp: Dp = 14.dp,
    insetDp: Dp = 1.5.dp
): Modifier = drawWithContent {
    drawContent()
    val stroke = strokeDp.toPx()
    val glowStroke = stroke * 2.4f
    val len = bracketLengthDp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.28f)
    val inset = insetDp.toPx()
    val right = size.width - inset
    val bottom = size.height - inset

    fun drawBracket(cornerX: Float, cornerY: Float, dx: Float, dy: Float, tint: Color) {
        val hEnd = Offset(cornerX + dx * len, cornerY)
        val vEnd = Offset(cornerX, cornerY + dy * len)
        val corner = Offset(cornerX, cornerY)
        drawLine(
            color = tint.copy(alpha = 0.28f),
            start = corner,
            end = hEnd,
            strokeWidth = glowStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.28f),
            start = corner,
            end = vEnd,
            strokeWidth = glowStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = corner,
            end = hEnd,
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = corner,
            end = vEnd,
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }

    drawBracket(inset, inset, 1f, 1f, color)
    drawBracket(right, inset, -1f, 1f, color)
    drawBracket(inset, bottom, 1f, -1f, secondaryColor)
    drawBracket(right, bottom, -1f, -1f, secondaryColor)
}

@Composable
fun NeonGradientActionPill(
    label: String,
    onClick: () -> Unit,
    accent: Color = LocalAccentColor.current,
    leadingIcon: ImageVector? = null,
    buttonGlyph: String? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    val pillShape = RoundedCornerShape(999.dp)
    val textColor = if (enabled) Color.White else InfinityColors.TextMuted
    val gradStart = lerp(accent, Color(0xFF0284C7), 0.22f)
    val gradEnd = secondaryAccent
    Box(
        modifier = modifier
            .drawBehind {
                if (enabled) {
                    val cr = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), secondaryAccent.copy(alpha = 0.24f))
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
    ) {
        Surface(
            shape = pillShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.34f) else InfinityColors.HairlineBorder
            ),
            modifier = Modifier
                .clip(pillShape)
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(listOf(gradStart, gradEnd))
                    } else {
                        Brush.horizontalGradient(listOf(InfinityColors.ObsidianElevated, InfinityColors.ObsidianElevated))
                    }
                )
                .clickable(enabled = enabled) {
                    onClick()
                    InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                if (!buttonGlyph.isNullOrBlank()) {
                    ButtonGlyphCap(
                        key = buttonGlyph,
                        accent = accent,
                        highlighted = enabled,
                        capSize = 18.dp,
                        compact = true
                    )
                }
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun showAndroidSoftKeyboard(view: View, forceExplicit: Boolean = true) {
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
    val targetView = view.findFocus() ?: view
    if (!targetView.hasFocus()) {
        runCatching { targetView.requestFocus() }
    }
    val flags = if (forceExplicit) InputMethodManager.SHOW_IMPLICIT else 0
    imm.showSoftInput(targetView, flags)
    targetView.post {
        imm.showSoftInput(targetView, InputMethodManager.SHOW_IMPLICIT)
        imm.showSoftInput(targetView, 0)
    }
    targetView.postDelayed({
        imm.showSoftInput(targetView, InputMethodManager.SHOW_IMPLICIT)
        imm.showSoftInput(targetView, 0)
    }, 60L)
}

internal fun hideAndroidSoftKeyboard(view: View) {
    val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
    val targetView = view.findFocus() ?: view
    imm.hideSoftInputFromWindow(targetView.windowToken, 0)
    view.windowToken?.let { imm.hideSoftInputFromWindow(it, 0) }
}

object PasswordVisibilityRegistry {
    private val visibilityByField = mutableStateMapOf<String, Boolean>()
    var focusedPasswordFieldId by mutableStateOf<String?>(null)
        private set

    fun isVisible(fieldId: String): Boolean = visibilityByField[fieldId] == true

    fun toggle(fieldId: String): Boolean {
        val next = !(visibilityByField[fieldId] == true)
        visibilityByField[fieldId] = next
        return next
    }

    fun onFocusStateChanged(fieldId: String, active: Boolean) {
        if (active) {
            focusedPasswordFieldId = fieldId
        } else if (focusedPasswordFieldId == fieldId) {
            focusedPasswordFieldId = null
        }
    }

    fun toggleFocusedIfPresent(): Boolean {
        val target = focusedPasswordFieldId ?: return false
        toggle(target)
        return true
    }
}

/**
 * Tracks window bounds of mounted text fields and whether any text box is currently editing.
 * Prevents controller->touch mode switches from clearing focus mid-tap and powers tap-outside
 * keyboard dismissal without breaking direct switching from one text box to another.
 */
object ActiveTextFieldBoundsRegistry {
    private val boundsByField = java.util.concurrent.ConcurrentHashMap<String, Rect>()

    @Volatile
    var activeEditingFieldId: String? = null
        private set

    val isAnyEditing: Boolean
        get() = activeEditingFieldId != null

    fun setEditingField(fieldId: String, editing: Boolean) {
        if (editing) {
            activeEditingFieldId = fieldId
        } else if (activeEditingFieldId == fieldId) {
            activeEditingFieldId = null
        }
    }

    fun updateBounds(fieldId: String, boundsInWindow: Rect) {
        boundsByField[fieldId] = boundsInWindow
    }

    fun removeField(fieldId: String) {
        boundsByField.remove(fieldId)
        if (activeEditingFieldId == fieldId) {
            activeEditingFieldId = null
        }
    }

    fun containsAnyField(windowPoint: Offset, slopPx: Float = 12f): Boolean {
        for (rect in boundsByField.values) {
            if (windowPoint.x >= rect.left - slopPx &&
                windowPoint.x <= rect.right + slopPx &&
                windowPoint.y >= rect.top - slopPx &&
                windowPoint.y <= rect.bottom + slopPx
            ) {
                return true
            }
        }
        return false
    }
}

/**
 * Dismisses the active soft keyboard and clears text-edit mode whenever the user taps anywhere
 * outside registered text boxes, without consuming the tap so buttons remain responsive.
 */
fun Modifier.dismissTextEditOnOutsideTap(
    activeTextEditId: String?,
    onEndTextEdit: (String?) -> Unit
): Modifier = composed {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val currentActiveId by rememberUpdatedState(activeTextEditId)
    val currentOnEndEdit by rememberUpdatedState(onEndTextEdit)
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }

    this
        .onGloballyPositioned { coords ->
            rootOriginInWindow = coords.positionInWindow()
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val activeId = currentActiveId ?: continue
                    val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() } ?: continue
                    val windowPoint = rootOriginInWindow + down.position
                    if (!ActiveTextFieldBoundsRegistry.containsAnyField(windowPoint)) {
                        keyboardController?.hide()
                        hideAndroidSoftKeyboard(view)
                        runCatching { focusManager.clearFocus(force = true) }
                        currentOnEndEdit(activeId)
                    }
                }
            }
        }
}

enum class ConnectionTestPhase {
    IDLE,
    CONNECTING,
    SUCCESS,
    ERROR
}

data class ServiceConnectionStatus(
    val phase: ConnectionTestPhase = ConnectionTestPhase.IDLE,
    val message: String = ""
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun ControllerTextFieldEditEffect(
    fieldId: String,
    isEditing: Boolean,
    activeTextEditId: String? = null,
    isTextFieldPositioned: Boolean,
    isTextFieldFocused: Boolean,
    bringIntoViewOnFocus: Boolean,
    focusRequester: FocusRequester,
    bringIntoViewRequester: BringIntoViewRequester,
    onEndEdit: (String?) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val currentBringIntoView by rememberUpdatedState(bringIntoViewOnFocus)
    val currentIsEditing by rememberUpdatedState(isEditing)
    val currentActiveEditId by rememberUpdatedState(activeTextEditId)
    val currentIsFieldFocused by rememberUpdatedState(isTextFieldFocused)
    val currentImeVisible by rememberUpdatedState(WindowInsets.isImeVisible)

    var imeWasVisible by remember(fieldId) { mutableStateOf(false) }
    var wasEditing by remember(fieldId) { mutableStateOf(false) }
    var editArmedAtMs by remember(fieldId) { mutableLongStateOf(0L) }

    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isEditing, imeVisible) {
        if (!isEditing) {
            imeWasVisible = false
        } else if (imeVisible) {
            delay(140L)
            if (currentIsEditing && System.currentTimeMillis() - editArmedAtMs >= 120L) {
                imeWasVisible = true
            }
        } else if (imeWasVisible && System.currentTimeMillis() - editArmedAtMs >= 320L) {
            imeWasVisible = false
            focusManager.clearFocus(force = true)
            onEndEdit(fieldId)
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            wasEditing = true
            imeWasVisible = false
            editArmedAtMs = System.currentTimeMillis()
        } else if (wasEditing) {
            wasEditing = false
            imeWasVisible = false
            if (currentActiveEditId == null) {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                hideAndroidSoftKeyboard(view)
            }
        }
    }

    LaunchedEffect(isEditing, isTextFieldPositioned) {
        if (!isEditing || !isTextFieldPositioned) return@LaunchedEffect
        withFrameNanos { }
        if (currentBringIntoView) {
            runCatching { bringIntoViewRequester.bringIntoView() }
        }
        for (attempt in 0 until 7) {
            if (!currentIsEditing) break
            if (!view.hasFocus()) {
                runCatching { view.requestFocus() }
            }
            val focusedOk = runCatching {
                focusRequester.requestFocus()
                true
            }.getOrDefault(false)
            keyboardController?.show()
            showAndroidSoftKeyboard(view = view, forceExplicit = attempt >= 1)
            if (focusedOk && currentIsFieldFocused && currentImeVisible) {
                break
            }
            delay(40L)
        }
    }
}

/**
 * Intercepts KeyEvent.ACTION_DOWN (repeatCount == 0) for KEYCODE_BUTTON_A and KEYCODE_DPAD_CENTER
 * when a text field or its focusable wrapper holds focus, requesting focus on the underlying
 * text field and explicitly showing the software keyboard via LocalSoftwareKeyboardController
 * and InputMethodManager fallback. Also intercepts KEYCODE_BUTTON_B and KEYCODE_BACK to cleanly
 * dismiss the soft keyboard without losing focus order.
 */
fun Modifier.controllerTextFieldActivation(
    focusRequester: FocusRequester,
    keyboardController: SoftwareKeyboardController?,
    view: View,
    onActivate: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    enabled: Boolean = true
): Modifier = this.onPreviewKeyEvent { keyEvent ->
    if (!enabled) return@onPreviewKeyEvent false
    val native = keyEvent.nativeKeyEvent
    if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) {
        when (native.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_DPAD_CENTER -> {
                onActivate?.invoke()
                if (!view.hasFocus()) {
                    runCatching { view.requestFocus() }
                }
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
                showAndroidSoftKeyboard(view = view, forceExplicit = true)
                view.post {
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                    showAndroidSoftKeyboard(view = view, forceExplicit = true)
                }
                true
            }
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE -> {
                val insets = ViewCompat.getRootWindowInsets(view)
                val isImeVisible = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true
                keyboardController?.hide()
                hideAndroidSoftKeyboard(view)
                if (isImeVisible) {
                    true
                } else {
                    if (onDismiss != null) {
                        onDismiss.invoke()
                        true
                    } else {
                        true
                    }
                }
            }
            else -> false
        }
    } else {
        false
    }
}

/**
 * Reusable controller-friendly container wrapper for text input fields
 * (OutlinedTextField, TextField, BasicTextField).
 */
@Composable
fun ControllerTextFieldWrapper(
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    isEditing: Boolean = true,
    onActivate: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current

    BackHandler(enabled = isEditing) {
        val insets = ViewCompat.getRootWindowInsets(view)
        val isImeVisible = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true
        keyboardController?.hide()
        hideAndroidSoftKeyboard(view)
        if (!isImeVisible) {
            onDismiss?.invoke()
        }
    }

    Box(
        modifier = modifier
            .controllerTextFieldActivation(
                focusRequester = focusRequester,
                keyboardController = keyboardController,
                view = view,
                onActivate = onActivate,
                onDismiss = {
                    keyboardController?.hide()
                    hideAndroidSoftKeyboard(view)
                    onDismiss?.invoke()
                },
                enabled = isEditing
            )
    ) {
        content()
    }
}

@Composable
fun ConsoleActionBadge(
    text: String,
    accent: Color = LocalAccentColor.current,
    solid: Boolean = true,
    modifier: Modifier = Modifier
) {
    val glyphGeneration = LocalButtonGlyphGeneration.current
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val glyphs = remember(glyphGeneration, swapConfirmBack) {
        buttonGlyphsFor(glyphGeneration, swapConfirmBack = swapConfirmBack)
    }
    val contentColor = if (solid) InfinityColors.TextPrimary else accent
    val trimmed = text.trim()

    val parsedBadge = remember(trimmed, glyphGeneration, swapConfirmBack) {
        val (prefixLabel, body) = if (trimmed.startsWith("EDITING • ")) {
            "EDITING • " to trimmed.removePrefix("EDITING • ").trimStart()
        } else {
            "" to trimmed
        }
        val activeFaceOrShoulderTokens = listOf(
            glyphs.confirm,
            glyphs.back,
            glyphs.favorite,
            glyphs.search,
            glyphs.leftBumper,
            glyphs.rightBumper,
            glyphs.bumpers,
            glyphs.leftTrigger,
            glyphs.rightTrigger,
            glyphs.triggers
        )
        val matched = activeFaceOrShoulderTokens.firstOrNull { token ->
            body.startsWith("$token ") && body.length > token.length + 1
        }
        if (matched != null) {
            val rest = body.removePrefix("$matched ").trimStart()
            Triple(prefixLabel, matched, rest)
        } else {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (solid) accent.copy(alpha = 0.24f) else accent.copy(alpha = 0.15f),
        border = BorderStroke(
            width = if (solid) 1.35.dp else 1.dp,
            color = if (solid) accent.copy(alpha = 0.92f) else accent.copy(alpha = 0.55f)
        ),
        modifier = modifier
    ) {
        if (parsedBadge != null) {
            val (prefixLabel, glyphKey, restText) = parsedBadge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
            ) {
                if (prefixLabel.isNotEmpty()) {
                    Text(
                        text = prefixLabel.trimEnd(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                val isHardwareGlyph = resolveButtonGlyphRole(glyphKey, glyphGeneration, swapConfirmBack = swapConfirmBack) != ButtonGlyphRole.OTHER
                if (isHardwareGlyph) {
                    ButtonGlyphCap(
                        key = glyphKey,
                        generation = glyphGeneration,
                        accent = accent,
                        highlighted = solid,
                        capSize = 19.5.dp,
                        compact = true
                    )
                } else {
                    Text(
                        text = glyphKey,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Text(
                    text = restText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
            )
        }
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
    restingContainerColor: Color = Color.Transparent,
    restingContainerBottomColor: Color = Color.Transparent,
    restingBorderColor: Color = InfinityColors.HairlineBorder,
    restingHaloAlpha: Float = 0f,
    fillWidth: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    val requester = remember { BringIntoViewRequester() }
    if (bringIntoViewOnFocus) {
        LaunchedEffect(isFocused) {
            if (isFocused) {
                androidx.compose.runtime.withFrameNanos { }
                runCatching { requester.bringIntoView() }
            }
        }
    }

    val focusProgressState = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "rowFocusProgress"
    )
    val leftBarHeight by animateDpAsState(
        targetValue = if (isFocused) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "rowLeftAccentBar"
    )

    if (!fillWidth) {
        // Inline button/pill variant (e.g. Connect button): sleek capsule with slim accent rim on focus
        val pillShape = RoundedCornerShape(10.dp)
        Box(
            modifier = modifier
                .settingsFocusableTileFallback()
                .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(requester) else Modifier)
                .clip(pillShape)
                .drawBehind {
                    val p = focusProgressState.value.coerceIn(0f, 1f)
                    val baseTop = if (restingContainerColor != Color.Transparent) restingContainerColor else InfinityColors.GlassSurfaceTop
                    val baseBot = if (restingContainerBottomColor != Color.Transparent) restingContainerBottomColor else InfinityColors.GlassSurfaceBottom
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lerp(baseTop, lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.20f), p),
                                lerp(baseBot, lerp(InfinityColors.GlassSurfaceFocusedBottom, secondaryAccent, 0.14f), p)
                            )
                        )
                    )
                }
                .drawWithContent {
                    drawContent()
                    val p = focusProgressState.value.coerceIn(0f, 1f)
                    val outline = pillShape.createOutline(size, layoutDirection, this)
                    val baseW = if (restingHaloAlpha > 0f) 1.1.dp.toPx() else 0.85.dp.toPx()
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(restingBorderColor, accent, p),
                                lerp(InfinityColors.HairlineBorder, secondaryAccent, p)
                            )
                        ),
                        style = Stroke(width = lerpFloat(baseW, 1.75.dp.toPx(), p))
                    )
                }
                .focusProperties { canFocus = false }
                .then(
                    if (onClick != null) {
                        Modifier.clickable(enabled = enabled) {
                            onClick()
                            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                        }
                    } else Modifier
                )
        ) {
            content()
        }
    } else {
        // Flush hairline row with soft borderless focus fill + slim 3dp left vertical accent bar
        val rowShape = RoundedCornerShape(8.dp)
        Column(
            modifier = modifier
                .settingsFocusableTileFallback()
                .fillMaxWidth()
                .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(requester) else Modifier)
                .focusProperties { canFocus = false }
                .then(
                    if (onClick != null) {
                        Modifier.clickable(enabled = enabled) {
                            onClick()
                            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                        }
                    } else Modifier
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .drawBehind {
                        val p = focusProgressState.value.coerceIn(0f, 1f)
                        if (p > 0.01f || restingContainerColor != Color.Transparent) {
                            val focusFill = lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.16f).copy(alpha = 0.72f)
                            drawRect(color = lerp(restingContainerColor, focusFill, p))
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .width(3.dp)
                        .height(leftBarHeight)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isFocused) {
                                Brush.verticalGradient(listOf(accent, secondaryAccent))
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                )
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
            }
            HorizontalDivider(
                color = Color.White.copy(alpha = if (isFocused) 0.12f else 0.07f),
                thickness = 1.dp
            )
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
    InfinitySectionHeader(
        title = title,
        subtitle = subtitle,
        accent = accent,
        modifier = modifier
            .settingsFullWidthSpan(focusableSlots = 0)
            .fillMaxWidth()
            .padding(
                top = UiTokens.SettingsSectionHeaderTopPadding,
                bottom = UiTokens.SettingsSectionHeaderBottomPadding
            )
    )
}

@Composable
fun ConsoleActionRow(
    title: String,
    subtitle: String? = null,
    valueBadge: String? = null,
    icon: ImageVector? = null,
    iconOverlayButtonGlyph: String? = null,
    isFocused: Boolean = false,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    accent: Color = LocalAccentColor.current,
    actionBadgeLabel: String? = null,
    secondaryBadgeLabel: String? = null,
    bringIntoViewOnFocus: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveTint = if (isDestructive) InfinityColors.Danger else accent
    val glyphGen = LocalButtonGlyphGeneration.current
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val resolvedActionBadgeLabel = actionBadgeLabel ?: "${buttonGlyphsFor(glyphGen, swapConfirmBack = swapConfirmBack).confirm} Open"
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
                .heightIn(min = UiTokens.SettingsItemMinHeight)
                .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = UiTokens.SettingsItemVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Box(modifier = Modifier.size(38.dp)) {
                    InfinityIconBadge(
                        icon = icon,
                        accent = effectiveTint,
                        isFocused = isFocused,
                        size = 36.dp,
                        iconSize = 18.dp,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    if (!iconOverlayButtonGlyph.isNullOrBlank()) {
                        ButtonGlyphCap(
                            key = iconOverlayButtonGlyph,
                            generation = glyphGen,
                            accent = effectiveTint,
                            highlighted = true,
                            capSize = 15.dp,
                            compact = true,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp
                    ),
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
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp
                        ),
                        color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.88f) else InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!valueBadge.isNullOrBlank()) {
                InfinityPillBadge(
                    text = valueBadge,
                    accent = effectiveTint,
                    filled = isFocused
                )
            }
            if (isFocused && !secondaryBadgeLabel.isNullOrBlank()) {
                ConsoleActionBadge(text = secondaryBadgeLabel, accent = effectiveTint, solid = false)
            }
            if (isFocused && enabled) {
                ConsoleActionBadge(text = resolvedActionBadgeLabel, accent = effectiveTint, solid = true)
            }
        }
    }
}

@Composable
fun AnimatedNeonToggle(
    checked: Boolean,
    enabled: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    val checkedProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "toggleProgress"
    )

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 22.dp)
            .clip(CircleShape)
            .drawBehind {
                val p = checkedProgressState.value.coerceIn(0f, 1f)
                val offTrack = Color.White.copy(alpha = if (enabled) 0.10f else 0.05f)
                val onTrackStart = if (enabled) accent.copy(alpha = 0.86f) else offTrack
                val onTrackEnd = if (enabled) lerp(accent, secondaryAccent, 0.35f).copy(alpha = 0.78f) else offTrack

                val offBorder = Color.White.copy(alpha = if (enabled) 0.22f else 0.10f)
                val onBorderStart = if (enabled) accent.copy(alpha = 0.96f) else offBorder
                val onBorderEnd = if (enabled) Color.White.copy(alpha = 0.35f) else offBorder
                val borderW = if (enabled) lerpFloat(0.85.dp.toPx(), 1.15.dp.toPx(), p) else 0.8.dp.toPx()

                val cornerR = size.height / 2f
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(lerp(offTrack, onTrackStart, p), lerp(offTrack, onTrackEnd, p))
                    ),
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(lerp(offBorder, onBorderStart, p), lerp(offBorder, onBorderEnd, p))
                    ),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                    style = Stroke(width = borderW)
                )

                val thumbDiameter = 16.dp.toPx()
                val pad = 3.dp.toPx()
                val thumbX = lerpFloat(pad, size.width - pad - thumbDiameter, p) + thumbDiameter / 2f
                val thumbY = size.height / 2f
                if (enabled && p > 0.25f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f * p),
                        radius = thumbDiameter * 0.68f,
                        center = Offset(thumbX, thumbY)
                    )
                }
                val offThumb = if (enabled) Color.White.copy(alpha = 0.72f) else InfinityColors.TextMuted
                val onThumb = if (enabled) Color.White else InfinityColors.TextMuted
                drawCircle(
                    color = lerp(offThumb, onThumb, p),
                    radius = thumbDiameter / 2f,
                    center = Offset(thumbX, thumbY)
                )
            }
            .focusProperties { canFocus = false }
            .clickable(enabled = enabled) {
                onCheckedChange(!checked)
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
            }
    )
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
    confirmGlyph: String? = null,
    bringIntoViewOnFocus: Boolean = true,
    modifier: Modifier = Modifier
) {
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val resolvedConfirmGlyph = confirmGlyph ?: buttonGlyphsFor(LocalButtonGlyphGeneration.current, swapConfirmBack = swapConfirmBack).confirm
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
                .heightIn(min = UiTokens.SettingsItemMinHeight)
                .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = UiTokens.SettingsItemVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isEnabledActive = checked && enabled
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        !enabled -> InfinityColors.TextMuted
                        isEnabledActive -> InfinityColors.EnabledLabelTint
                        else -> InfinityColors.TextPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp
                        ),
                        color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.88f) else InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isEnabledActive) {
                InfinityPillBadge(
                    text = "ON",
                    accent = InfinityColors.EnabledGreen,
                    filled = false,
                    compact = true
                )
            }
            if (isFocused && enabled) {
                ConsoleActionBadge(
                    text = "$resolvedConfirmGlyph ${if (checked) "Off" else "On"}",
                    accent = accent,
                    solid = true
                )
            }
            AnimatedNeonToggle(
                checked = checked,
                enabled = enabled,
                accent = InfinityColors.EnabledGreen,
                onCheckedChange = onCheckedChange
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
    leadingIcon: ImageVector? = null,
    secondaryBadgeLabel: String? = null,
    bringIntoViewOnFocus: Boolean = true,
    playStepSound: Boolean = true,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdjusting = isFocused && LocalSettingsAdjustingControl.current
    val isTwoColumn = LocalSettingsTwoColumnMode.current
    val confirmGlyph = buttonGlyphsFor(LocalButtonGlyphGeneration.current).confirm
    var lastDirection by remember { mutableIntStateOf(1) }
    val triggerStep: (Int) -> Unit = { delta ->
        lastDirection = if (delta >= 0) 1 else -1
        onStep(delta)
    }

    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = if (isAdjusting) InfinityColors.ActiveSelectionPaleYellow else accent,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        onClick = { triggerStep(1) },
        modifier = modifier.semantics {
            role = Role.Button
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = UiTokens.SettingsItemMinHeight)
                .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = UiTokens.SettingsItemVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                InfinityIconBadge(
                    icon = leadingIcon,
                    accent = accent,
                    isFocused = isFocused,
                    size = 36.dp,
                    iconSize = 19.dp,
                    shape = RoundedCornerShape(9.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp
                        ),
                        color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.88f) else InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val glyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
            if (isAdjusting) {
                ConsoleActionBadge(
                    text = "◄ ► • $confirmGlyph Done",
                    accent = InfinityColors.ActiveSelectionPaleYellow,
                    solid = true
                )
            } else if (isFocused && isTwoColumn) {
                ConsoleActionBadge(
                    text = "$confirmGlyph Adjust • ${glyphs.bumpers}",
                    accent = accent,
                    solid = false
                )
            } else if (isFocused && !secondaryBadgeLabel.isNullOrBlank()) {
                ConsoleActionBadge(text = secondaryBadgeLabel, accent = accent, solid = false)
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                    isAdjusting -> InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.22f)
                    isFocused -> InfinityColors.ObsidianBase.copy(alpha = 0.90f)
                    else -> InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.08f)
                },
                border = BorderStroke(
                    width = if (isAdjusting) 1.6.dp else 1.dp,
                    color = when {
                        isAdjusting -> InfinityColors.ActiveSelectionPaleYellow
                        isFocused -> accent
                        else -> InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.34f)
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = {
                            triggerStep(-1)
                            if (playStepSound) {
                                InfinityAudioBridge.playUiSound(UiSoundKind.MOVE_LEFT)
                            }
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous",
                            tint = if (isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (swatchColor != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, InfinityColors.TextPrimary.copy(alpha = 0.6f), CircleShape)
                        )
                    }
                    AnimatedContent(
                        targetState = currentValue,
                        transitionSpec = {
                            val dir = if (lastDirection >= 0) 1 else -1
                            (slideInHorizontally(tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { dir * it / 3 } +
                                fadeIn(tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing)))
                                .togetherWith(
                                    slideOutHorizontally(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -dir * it / 3 } +
                                        fadeOut(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                                )
                                .using(SizeTransform(clip = false))
                        },
                        label = "stepperValueSlide"
                    ) { targetVal ->
                        Box(
                            modifier = Modifier.widthIn(min = 48.dp, max = 160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = targetVal,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isFocused) accent else InfinityColors.ActiveSelectionPaleYellow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            triggerStep(1)
                            if (playStepSound) {
                                InfinityAudioBridge.playUiSound(UiSoundKind.MOVE_RIGHT)
                            }
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next",
                            tint = if (isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    isFocused: Boolean = false,
    accent: Color = LocalAccentColor.current,
    confirmGlyph: String? = null,
    stepFraction: Float = 0.10f,
    bringIntoViewOnFocus: Boolean = true,
    playStepSound: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isAdjusting = isFocused && LocalSettingsAdjustingControl.current
    val isTwoColumn = LocalSettingsTwoColumnMode.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val clamped = value.coerceIn(0f, 1f)
    val isMuted = clamped <= 0.005f
    val percentInt = (clamped * 100f).roundToInt()
    val readoutText = if (isMuted) "Off" else "$percentInt%"
    val resolvedConfirmGlyph = confirmGlyph ?: buttonGlyphsFor(LocalButtonGlyphGeneration.current).confirm
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleSliderFill"
    )
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var trackWidthPx by remember { mutableIntStateOf(1) }

    fun snapTouchFraction(rawX: Float): Float {
        val ratio = (rawX / trackWidthPx.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        return ((ratio * 20f).roundToInt() / 20f).coerceIn(0f, 1f)
    }

    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = if (isAdjusting) InfinityColors.ActiveSelectionPaleYellow else accent,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        onClick = onToggleMute,
        modifier = modifier.semantics {
            role = Role.Button
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = UiTokens.SettingsItemMinHeight)
                .padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                InfinityIconBadge(
                    icon = leadingIcon,
                    accent = accent,
                    isFocused = isFocused,
                    size = 30.dp,
                    iconSize = 15.dp,
                    shape = RoundedCornerShape(9.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val sliderGlyphs = buttonGlyphsFor(LocalButtonGlyphGeneration.current)
            if (isAdjusting) {
                ConsoleActionBadge(
                    text = "◄ ► • $resolvedConfirmGlyph Done",
                    accent = InfinityColors.ActiveSelectionPaleYellow,
                    solid = true
                )
            } else if (isFocused) {
                ConsoleActionBadge(
                    text = if (isTwoColumn) "$resolvedConfirmGlyph / ${sliderGlyphs.bumpers}" else "$resolvedConfirmGlyph ${if (isMuted) "Unmute" else "Mute"}",
                    accent = accent,
                    solid = false
                )
            }

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = when {
                    isAdjusting -> InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.20f)
                    isFocused -> InfinityColors.ObsidianBase.copy(alpha = 0.92f)
                    else -> InfinityColors.GlassSurfaceTop
                },
                border = BorderStroke(
                    width = if (isAdjusting) 1.6.dp else 1.dp,
                    color = when {
                        isAdjusting -> InfinityColors.ActiveSelectionPaleYellow
                        isFocused -> accent
                        else -> InfinityColors.BorderSubtle
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (((clamped - stepFraction) * 20f).roundToInt() / 20f).coerceIn(0f, 1f)
                            currentOnValueChange(next)
                            if (playStepSound) {
                                InfinityAudioBridge.playUiSound(UiSoundKind.MOVE_LEFT)
                            }
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Decrease $title",
                            tint = if (isAdjusting) InfinityColors.ActiveSelectionPaleYellow else if (isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(if (isTwoColumn) 74.dp else 106.dp)
                            .height(28.dp)
                            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                            .pointerInput(title) {
                                detectTapGestures { offset ->
                                    val snapped = snapTouchFraction(offset.x)
                                    currentOnValueChange(snapped)
                                }
                            }
                            .pointerInput("$title-drag") {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val snapped = snapTouchFraction(change.position.x)
                                    currentOnValueChange(snapped)
                                }
                            }
                            .drawBehind {
                                val trackH = 4.dp.toPx()
                                val trackTop = (size.height - trackH) / 2f
                                val corner = CornerRadius(trackH / 2f, trackH / 2f)
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.14f),
                                    topLeft = Offset(0f, trackTop),
                                    size = Size(size.width, trackH),
                                    cornerRadius = corner
                                )
                                val fillW = (size.width * animatedFill).coerceIn(0f, size.width)
                                if (fillW > 1f) {
                                    // Soft glowing bloom under the active slim track
                                    val glowH = 9.dp.toPx()
                                    val glowTop = (size.height - glowH) / 2f
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                accent.copy(alpha = 0.26f),
                                                lerp(accent, secondaryAccent, 0.45f).copy(alpha = 0.34f)
                                            )
                                        ),
                                        topLeft = Offset(0f, glowTop),
                                        size = Size(fillW, glowH),
                                        cornerRadius = CornerRadius(glowH / 2f, glowH / 2f)
                                    )
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(accent, lerp(accent, secondaryAccent, 0.45f))
                                        ),
                                        topLeft = Offset(0f, trackTop),
                                        size = Size(fillW, trackH),
                                        cornerRadius = corner
                                    )
                                }
                                val thumbR = if (isFocused) 6.4.dp.toPx() else 5.2.dp.toPx()
                                val thumbX = fillW.coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
                                val thumbCenter = Offset(thumbX, size.height / 2f)
                                if (!isMuted) {
                                    drawCircle(
                                        color = accent.copy(alpha = if (isFocused) 0.34f else 0.18f),
                                        radius = thumbR * 1.75f,
                                        center = thumbCenter
                                    )
                                }
                                drawCircle(
                                    color = if (isMuted) InfinityColors.TextMuted else Color.White,
                                    radius = thumbR,
                                    center = thumbCenter
                                )
                                drawCircle(
                                    color = if (isMuted) InfinityColors.BorderSubtle else accent.copy(alpha = 0.88f),
                                    radius = thumbR,
                                    center = thumbCenter,
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                    )

                    IconButton(
                        onClick = {
                            val next = (((clamped + stepFraction) * 20f).roundToInt() / 20f).coerceIn(0f, 1f)
                            currentOnValueChange(next)
                            if (playStepSound) {
                                InfinityAudioBridge.playUiSound(UiSoundKind.MOVE_RIGHT)
                            }
                        },
                        modifier = Modifier
                            .size(26.dp)
                            .focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Increase $title",
                            tint = if (isAdjusting) InfinityColors.ActiveSelectionPaleYellow else if (isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    InfinityPillBadge(
                        text = readoutText,
                        accent = if (isMuted) InfinityColors.TextMuted else accent,
                        filled = isFocused && !isMuted,
                        modifier = Modifier.widthIn(min = 46.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConsoleSubpageCardRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    statusBadge: String? = null,
    statusColor: Color = LocalAccentColor.current,
    isFocused: Boolean = false,
    accent: Color = LocalAccentColor.current,
    confirmGlyph: String? = null,
    bringIntoViewOnFocus: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedConfirmGlyph = confirmGlyph ?: buttonGlyphsFor(LocalButtonGlyphGeneration.current).confirm
    val chevronOffsetDpState = animateFloatAsState(
        targetValue = if (isFocused) 4f else 0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "subpageChevronOffset"
    )
    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.Button
            selected = isFocused
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = UiTokens.SettingsItemMinHeight)
                .padding(horizontal = UiTokens.SettingsItemHorizontalPadding, vertical = UiTokens.SettingsItemVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfinityIconBadge(
                icon = icon,
                accent = accent,
                isFocused = isFocused,
                size = 28.dp,
                iconSize = 15.dp,
                shape = RoundedCornerShape(8.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!statusBadge.isNullOrBlank()) {
                InfinityPillBadge(
                    text = statusBadge,
                    accent = statusColor,
                    filled = false
                )
            }
            if (isFocused) {
                ConsoleActionBadge(
                    text = "$resolvedConfirmGlyph Open",
                    accent = accent,
                    solid = true
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (isFocused) accent else InfinityColors.TextMuted,
                modifier = Modifier
                    .graphicsLayer { translationX = chevronOffsetDpState.value * density }
                    .size(18.dp)
            )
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
    nextFieldId: String? = null,
    onDone: (() -> Unit)? = null,
    leadingIcon: ImageVector? = Icons.Rounded.Edit,
    showClearButton: Boolean = true,
    accent: Color? = null,
    accentOverride: Color? = null,
    onTouchInput: () -> Unit = {},
    bringIntoViewOnFocus: Boolean = true,
    modifier: Modifier = Modifier
) {
    val resolvedAccent = accent ?: accentOverride ?: LocalAccentColor.current
    val accent = resolvedAccent
    val secondaryAccent = LocalSecondaryAccentColor.current
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration)
    val isEditing = activeTextEditId == fieldId
    val focusRequester = remember(fieldId) { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val requester = remember(fieldId) { BringIntoViewRequester() }
    val showSecret = isPassword && PasswordVisibilityRegistry.isVisible(fieldId)
    var isTextFieldPositioned by remember(fieldId) { mutableStateOf(false) }
    var isTextFieldFocused by remember(fieldId) { mutableStateOf(false) }

    DisposableEffect(fieldId, isPassword, isFocused, isEditing) {
        PasswordVisibilityRegistry.onFocusStateChanged(
            fieldId = fieldId,
            active = isPassword && (isFocused || isEditing)
        )
        onDispose {
            PasswordVisibilityRegistry.onFocusStateChanged(fieldId = fieldId, active = false)
        }
    }

    DisposableEffect(fieldId, isEditing) {
        ActiveTextFieldBoundsRegistry.setEditingField(fieldId, isEditing)
        onDispose {
            ActiveTextFieldBoundsRegistry.removeField(fieldId)
        }
    }

    LaunchedEffect(isEditing) {
        if (!isEditing) {
            isTextFieldPositioned = false
            isTextFieldFocused = false
        }
    }

    ControllerTextFieldEditEffect(
        fieldId = fieldId,
        isEditing = isEditing,
        activeTextEditId = activeTextEditId,
        isTextFieldPositioned = isTextFieldPositioned,
        isTextFieldFocused = isTextFieldFocused,
        bringIntoViewOnFocus = bringIntoViewOnFocus,
        focusRequester = focusRequester,
        bringIntoViewRequester = requester,
        onEndEdit = onEndEdit
    )

    if (bringIntoViewOnFocus) {
        LaunchedEffect(isFocused) {
            if (isFocused) {
                runCatching { requester.bringIntoView() }
            }
        }
    }

    BackHandler(enabled = isEditing) {
        keyboardController?.hide()
        hideAndroidSoftKeyboard(view)
        focusManager.clearFocus(force = true)
        onEndEdit(fieldId)
    }

    val resolvedImeAction = when {
        !singleLine -> imeAction
        nextFieldId != null && imeAction == ImeAction.Done -> ImeAction.Next
        else -> imeAction
    }

    val focusProgressState = animateFloatAsState(
        targetValue = if (isFocused || isEditing) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "textFieldFocus"
    )
    val leftBarHeight by animateDpAsState(
        targetValue = if (isFocused || isEditing) 22.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "textFieldLeftBar"
    )

    val rowShape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .settingsFocusableTileFallback()
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                ActiveTextFieldBoundsRegistry.updateBounds(fieldId, coords.boundsInWindow())
            }
            .then(if (bringIntoViewOnFocus) Modifier.bringIntoViewRequester(requester) else Modifier)
            .clip(rowShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                if (p > 0.01f) {
                    drawRect(
                        color = lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.14f)
                            .copy(alpha = (if (isEditing) 0.74f else 0.56f) * p)
                    )
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onTouchInput()
                if (!isEditing) {
                    onBeginEdit(fieldId)
                } else {
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                    showAndroidSoftKeyboard(view = view, forceExplicit = true)
                }
            }
            .controllerTextFieldActivation(
                focusRequester = focusRequester,
                keyboardController = keyboardController,
                view = view,
                onActivate = {
                    onTouchInput()
                    if (!isEditing) {
                        onBeginEdit(fieldId)
                    }
                },
                onDismiss = {
                    keyboardController?.hide()
                    hideAndroidSoftKeyboard(view)
                    focusManager.clearFocus(force = true)
                    onEndEdit(fieldId)
                },
                enabled = isFocused || isEditing
            )
            .testTag(if (isEditing) "text_edit_$fieldId" else "text_row_$fieldId")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .width(3.dp)
                    .height(leftBarHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (isFocused || isEditing) {
                            Brush.verticalGradient(listOf(accent, secondaryAccent))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 10.dp, top = 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (isEditing || isFocused) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.35.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = if (isEditing || isFocused) accent else InfinityColors.TextSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isEditing) {
                        ConsoleActionBadge(
                            text = "${glyphs.back} Done",
                            accent = accent,
                            solid = true
                        )
                    } else if (isFocused) {
                        ConsoleActionBadge(
                            text = "${glyphs.confirm} Type",
                            accent = accent,
                            solid = true
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = "Edit $label",
                            tint = InfinityColors.TextMuted.copy(alpha = 0.64f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Clean borderless underline input row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (singleLine) 38.dp else (36 * minLines).dp)
                        .padding(top = 2.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onTouchInput()
                                if (!isEditing) {
                                    onBeginEdit(fieldId)
                                } else {
                                    runCatching { focusRequester.requestFocus() }
                                    keyboardController?.show()
                                    showAndroidSoftKeyboard(view = view, forceExplicit = true)
                                }
                            },
                        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                    ) {
                        if (!isEditing) {
                            val displayText = when {
                                value.isEmpty() -> placeholder.ifBlank { "Tap or press ${glyphs.confirm} to type..." }
                                isPassword && !showSecret -> "•".repeat(value.length.coerceAtMost(32))
                                else -> value
                            }
                            Text(
                                text = displayText,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Medium
                                ),
                                color = if (value.isEmpty()) InfinityColors.TextMuted else InfinityColors.TextPrimary,
                                maxLines = if (singleLine) 1 else maxLines,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder.ifBlank { "Tap or press ${glyphs.confirm} to type..." },
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                    color = InfinityColors.TextMuted,
                                    maxLines = if (singleLine) 1 else maxLines,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = value,
                                onValueChange = onValueChange,
                                singleLine = singleLine,
                                minLines = minLines,
                                maxLines = maxLines,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = InfinityColors.TextPrimary
                                ),
                                cursorBrush = SolidColor(accent),
                                visualTransformation = if (isPassword && !showSecret) {
                                    PasswordVisualTransformation('•')
                                } else {
                                    VisualTransformation.None
                                },
                                keyboardOptions = KeyboardOptions(
                                    imeAction = resolvedImeAction,
                                    keyboardType = keyboardType
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = {
                                        if (nextFieldId != null) {
                                            onBeginEdit(nextFieldId)
                                        } else {
                                            keyboardController?.hide()
                                            hideAndroidSoftKeyboard(view)
                                            focusManager.clearFocus(force = true)
                                            onEndEdit(fieldId)
                                        }
                                    },
                                    onDone = {
                                        keyboardController?.hide()
                                        hideAndroidSoftKeyboard(view)
                                        focusManager.clearFocus(force = true)
                                        onEndEdit(fieldId)
                                        onDone?.invoke()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { isTextFieldPositioned = true }
                                    .onFocusChanged { isTextFieldFocused = it.isFocused }
                                    .focusRequester(focusRequester)
                            )
                        }
                    }

                    if (isPassword) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isFocused || isEditing) {
                                ButtonGlyphCap(
                                    key = glyphs.favorite,
                                    generation = glyphGeneration,
                                    accent = accent,
                                    highlighted = showSecret,
                                    capSize = 15.dp,
                                    compact = true
                                )
                            }
                            IconButton(
                                onClick = {
                                    onTouchInput()
                                    PasswordVisibilityRegistry.toggle(fieldId)
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .focusProperties { canFocus = false }
                                    .testTag("toggle_password_$fieldId")
                            ) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showSecret) "Hide $label" else "Show $label",
                                    tint = if (showSecret) accent else InfinityColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (showClearButton && value.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onTouchInput()
                                onValueChange("")
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .focusProperties { canFocus = false }
                                .testTag("clear_$fieldId")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear $label",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (isEditing) {
                        IconButton(
                            onClick = {
                                onTouchInput()
                                keyboardController?.hide()
                                hideAndroidSoftKeyboard(view)
                                focusManager.clearFocus(force = true)
                                onEndEdit(fieldId)
                                onDone?.invoke()
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .focusProperties { canFocus = false }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Done Editing",
                                tint = InfinityColors.Success,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Glowing underline stroke
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isEditing || isFocused) 2.dp else 1.dp)
                        .background(
                            when {
                                isEditing -> Brush.horizontalGradient(listOf(accent, secondaryAccent))
                                isFocused -> Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), secondaryAccent.copy(alpha = 0.55f)))
                                else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.08f)))
                            }
                        )
                )

                if (!supportingText.isNullOrBlank()) {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
fun InlineServiceConnectBar(
    buttonLabel: String,
    status: ServiceConnectionStatus,
    isFocused: Boolean,
    onConnect: () -> Unit,
    accent: Color = LocalAccentColor.current,
    confirmGlyph: String? = null,
    idleHint: String = "Saves right away and checks your login",
    enabled: Boolean = true,
    onTouchInput: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glyphGeneration = LocalButtonGlyphGeneration.current
    val glyphs = remember(glyphGeneration) { buttonGlyphsFor(glyphGeneration) }
    val resolvedConfirmGlyph = confirmGlyph ?: glyphs.confirm
    val isConnecting = status.phase == ConnectionTestPhase.CONNECTING
    val effectiveEnabled = enabled && !isConnecting

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ConsoleFocusRowShell(
            isFocused = isFocused,
            accent = accent,
            restingBorderColor = accent.copy(alpha = 0.62f),
            restingContainerColor = InfinityColors.semanticGlassTop(accent, 0.28f),
            restingContainerBottomColor = InfinityColors.semanticGlassBottom(accent, strength = 0.18f),
            restingHaloAlpha = 0.14f,
            fillWidth = false,
            onClick = {
                if (effectiveEnabled) {
                    onTouchInput()
                    onConnect()
                }
            }
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (isFocused) {
                    ButtonGlyphCap(
                        key = resolvedConfirmGlyph,
                        generation = glyphGeneration,
                        accent = accent,
                        highlighted = true,
                        capSize = 17.dp,
                        compact = true
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = if (isConnecting) "Connecting..." else buttonLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (effectiveEnabled || isConnecting) Color.White else InfinityColors.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        val (bannerAccent, bannerIcon, bannerText) = when (status.phase) {
            ConnectionTestPhase.CONNECTING -> Triple(
                accent,
                null,
                status.message.ifBlank { "Saving and testing your connection..." }
            )
            ConnectionTestPhase.SUCCESS -> Triple(
                InfinityColors.Success,
                Icons.Rounded.CheckCircle,
                status.message.ifBlank { "Connected! Your login works." }
            )
            ConnectionTestPhase.ERROR -> Triple(
                InfinityColors.Danger,
                Icons.Rounded.ErrorOutline,
                status.message.ifBlank { "Could not connect — check your login details." }
            )
            ConnectionTestPhase.IDLE -> Triple(
                InfinityColors.TextSecondary,
                Icons.Rounded.Info,
                status.message.ifBlank { idleHint }
            )
        }

        val isIdle = status.phase == ConnectionTestPhase.IDLE
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isIdle) {
                InfinityColors.GlassSurfaceTop.copy(alpha = 0.72f)
            } else {
                InfinityColors.semanticGlassTop(bannerAccent, 0.24f)
            },
            border = BorderStroke(
                width = if (isIdle) 1.dp else 1.35.dp,
                color = if (isIdle) {
                    InfinityColors.HairlineBorder
                } else {
                    bannerAccent.copy(alpha = 0.72f)
                }
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .focusProperties { canFocus = false }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status.phase == ConnectionTestPhase.CONNECTING) {
                    CircularProgressIndicator(
                        color = bannerAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (bannerIcon != null) {
                    Icon(
                        imageVector = bannerIcon,
                        contentDescription = null,
                        tint = if (isIdle) InfinityColors.TextMuted else bannerAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    fontWeight = if (isIdle) FontWeight.Normal else FontWeight.SemiBold,
                    color = when (status.phase) {
                        ConnectionTestPhase.SUCCESS -> Color(0xFFD1FAE5)
                        ConnectionTestPhase.ERROR -> Color(0xFFFECACA)
                        ConnectionTestPhase.CONNECTING -> InfinityColors.TextPrimary
                        ConnectionTestPhase.IDLE -> InfinityColors.TextSecondary
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onTouchInput: () -> Unit = {},
    onDone: (() -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val glyphs = buttonGlyphsFor(glyphGeneration, swapConfirmBack = LocalSwapConfirmBackButtons.current)
    val isEditing = activeTextEditId == fieldId
    val focusRequester = remember(fieldId) { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    val requester = remember(fieldId) { BringIntoViewRequester() }
    var isTextFieldPositioned by remember(fieldId) { mutableStateOf(false) }
    var isTextFieldFocused by remember(fieldId) { mutableStateOf(false) }

    LaunchedEffect(isEditing) {
        if (!isEditing) {
            isTextFieldPositioned = false
            isTextFieldFocused = false
        }
    }

    ControllerTextFieldEditEffect(
        fieldId = fieldId,
        isEditing = isEditing,
        activeTextEditId = activeTextEditId,
        isTextFieldPositioned = isTextFieldPositioned,
        isTextFieldFocused = isTextFieldFocused,
        bringIntoViewOnFocus = true,
        focusRequester = focusRequester,
        bringIntoViewRequester = requester,
        onEndEdit = onEndEdit
    )

    LaunchedEffect(isFocused) {
        if (isFocused) {
            requester.bringIntoView()
        }
    }

    BackHandler(enabled = isEditing) {
        keyboardController?.hide()
        hideAndroidSoftKeyboard(view)
        focusManager.clearFocus(force = true)
        onEndEdit(fieldId)
    }

    DisposableEffect(fieldId, isEditing) {
        ActiveTextFieldBoundsRegistry.setEditingField(fieldId, isEditing)
        onDispose {
            ActiveTextFieldBoundsRegistry.removeField(fieldId)
        }
    }

    val secondaryAccent = LocalSecondaryAccentColor.current
    val activeUnderline = isEditing || isFocused || query.isNotEmpty()
    Column(
        modifier = modifier
            .heightIn(min = 38.dp)
            .onGloballyPositioned { coords ->
                ActiveTextFieldBoundsRegistry.updateBounds(fieldId, coords.boundsInWindow())
            }
            .bringIntoViewRequester(requester)
            .then(
                if (!isEditing) {
                    Modifier
                        .clickable {
                            onTouchInput()
                            onBeginEdit(fieldId)
                        }
                        .controllerTextFieldActivation(
                            focusRequester = focusRequester,
                            keyboardController = keyboardController,
                            view = view,
                            onActivate = {
                                onTouchInput()
                                onBeginEdit(fieldId)
                            },
                            enabled = isFocused
                        )
                } else {
                    Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onTouchInput()
                            runCatching { focusRequester.requestFocus() }
                            keyboardController?.show()
                            showAndroidSoftKeyboard(view = view, forceExplicit = true)
                        }
                        .controllerTextFieldActivation(
                            focusRequester = focusRequester,
                            keyboardController = keyboardController,
                            view = view,
                            onActivate = onTouchInput,
                            onDismiss = {
                                keyboardController?.hide()
                                hideAndroidSoftKeyboard(view)
                                onEndEdit(fieldId)
                            }
                        )
                }
            )
            .testTag("search_bar_$fieldId"),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 34.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (activeUnderline) accent else InfinityColors.TextMuted,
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
                                keyboardController?.hide()
                                hideAndroidSoftKeyboard(view)
                                onEndEdit(fieldId)
                                onDone?.invoke()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { isTextFieldPositioned = true }
                            .onFocusChanged { isTextFieldFocused = it.isFocused }
                            .focusRequester(focusRequester)
                            .controllerTextFieldActivation(
                                focusRequester = focusRequester,
                                keyboardController = keyboardController,
                                view = view,
                                onActivate = onTouchInput,
                                onDismiss = {
                                    keyboardController?.hide()
                                    hideAndroidSoftKeyboard(view)
                                    onEndEdit(fieldId)
                                }
                            )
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isEditing || isFocused) 2.dp else 1.dp)
                .background(
                    when {
                        isEditing || isFocused -> Brush.horizontalGradient(listOf(accent, secondaryAccent))
                        query.isNotEmpty() -> Brush.horizontalGradient(listOf(accent.copy(alpha = 0.72f), secondaryAccent.copy(alpha = 0.45f)))
                        else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f)))
                    }
                )
        )
    }
}

@Composable
fun ConsoleModalBackdrop(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onTouchInput: () -> Unit = {},
    maxWidthDp: Int = 620,
    maxHeightFraction: Float = 0.92f,
    fullScreen: Boolean = false,
    animateOnMount: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val visibleState = remember { MutableTransitionState(!animateOnMount).apply { targetState = true } }
    BackHandler(onBack = onDismiss)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.ModalScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onTouchInput()
                onDismiss()
            }
            .padding(
                horizontal = if (fullScreen) 0.dp else 14.dp,
                vertical = if (fullScreen) 0.dp else 10.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = ConsoleMotion.modalEnterTransition(),
            exit = ConsoleMotion.modalExitTransition()
        ) {
            val modalShape = RoundedCornerShape(if (fullScreen) 0.dp else 16.dp)
            Box(
                modifier = if (fullScreen) {
                    Modifier
                        .fillMaxSize()
                        .background(InfinityColors.OledBlack)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                } else {
                    Modifier
                        .fillMaxWidth(0.96f)
                        .widthIn(max = maxWidthDp.dp)
                        .heightIn(max = 680.dp)
                        .fillMaxHeight(maxHeightFraction)
                        .drawBehind {
                            val outline = modalShape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.24f),
                                        secondaryAccent.copy(alpha = 0.20f)
                                    )
                                ),
                                style = Stroke(width = 5.5.dp.toPx())
                            )
                        }
                        .clip(modalShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.tintedGlassTop(accent, focused = true).copy(alpha = 0.96f),
                                    InfinityColors.ModalSurfaceBottom
                                )
                            )
                        )
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.85f),
                                    secondaryAccent.copy(alpha = 0.64f)
                                )
                            ),
                            shape = modalShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), content = content)
            }
        }
    }
}

data class ConsoleOptionItem(
    val id: String,
    val label: String,
    val subtitle: String? = null,
    val isDestructive: Boolean = false,
    val icon: ImageVector? = null,
    val assignedButtonGlyph: String? = null
)

@Composable
fun ConsoleOptionsOverlay(
    title: String,
    options: List<ConsoleOptionItem>,
    isControllerMode: Boolean,
    focusedIndex: Int,
    buttonGlyphStyle: ButtonGlyphStyle,
    onSelectOption: (ConsoleOptionItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onTouchInput: () -> Unit = {},
    animateOnMount: Boolean = true
) {
    val accent = LocalAccentColor.current
    val glyphGeneration = if (buttonGlyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(buttonGlyphStyle)
    }
    val swapConfirmBack = LocalSwapConfirmBackButtons.current
    val glyphs = buttonGlyphsFor(glyphGeneration, swapConfirmBack = swapConfirmBack)
    val visibleState = remember { MutableTransitionState(!animateOnMount).apply { targetState = true } }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.ModalScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onTouchInput()
                onDismiss()
            }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = ConsoleMotion.modalEnterTransition(),
            exit = ConsoleMotion.modalExitTransition()
        ) {
            val modalShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .clip(modalShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.ModalSurfaceTop,
                                InfinityColors.ModalSurfaceBottom
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = InfinityColors.HairlineTopRim,
                        shape = modalShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .testTag("console_options_overlay")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                onTouchInput()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .focusProperties { canFocus = false }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = InfinityColors.HairlineBorder, thickness = 0.75.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        options.forEachIndexed { idx, opt ->
                            val focused = isControllerMode && idx == focusedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
                            val secondaryBadge = opt.assignedButtonGlyph?.takeIf { it.isNotBlank() }?.let { "$it Key" }
                            ConsoleActionRow(
                                title = opt.label,
                                subtitle = opt.subtitle,
                                icon = opt.icon,
                                iconOverlayButtonGlyph = opt.assignedButtonGlyph,
                                secondaryBadgeLabel = secondaryBadge,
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
                }
            }
        }
    }
}

