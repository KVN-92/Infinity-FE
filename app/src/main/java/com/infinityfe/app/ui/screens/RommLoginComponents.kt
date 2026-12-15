package com.infinityfe.app.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.infinityfe.app.R
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.DEFAULT_MAX_ARTWORK_DECODE_PX
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineFocusRow
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import com.infinityfe.app.ui.components.StudioVignetteIllustration
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.UiTokens

fun rommImageRequest(
    context: Context,
    url: String?,
    authHeader: String?,
    targetWidthPx: Int? = null,
    targetHeightPx: Int? = null,
    serverBaseUrl: String? = null
): ImageRequest? {
    val rawUrl = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val normalizedUrl = if (rawUrl.startsWith("//")) "https:$rawUrl" else rawUrl
    val resolvedWidthPx = targetWidthPx?.takeIf { it > 0 } ?: DEFAULT_MAX_ARTWORK_DECODE_PX
    val resolvedHeightPx = targetHeightPx?.takeIf { it > 0 } ?: DEFAULT_MAX_ARTWORK_DECODE_PX
    val builder = ImageRequest.Builder(context)
        .data(normalizedUrl)
        .size(resolvedWidthPx, resolvedHeightPx)
        .precision(Precision.INEXACT)
        .allowHardware(true)
        .crossfade(160)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .addHeader("User-Agent", "InfinityFE/1.0 (Android)")
    if (!authHeader.isNullOrBlank() &&
        com.infinityfe.app.romm.shouldAttachRommAuthHeader(normalizedUrl, serverBaseUrl)
    ) {
        builder.addHeader("Authorization", authHeader)
    }
    return builder.build()
}

@Composable
internal fun RommLoginCard(
    initialUrl: String,
    initialAuthMode: RommAuthMode,
    initialUsername: String,
    initialPassword: String,
    initialToken: String,
    isConnecting: Boolean,
    errorMessage: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    focusIndex: Int,
    activateNonce: Int,
    stepNonce: Int,
    activeTextEditId: String?,
    onSetItemCount: (Int) -> Unit,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onConnect: (String, RommAuthMode, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
    authModeOverride: RommAuthMode? = null,
    onSelectAuthMode: (RommAuthMode) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    var serverUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var authMode by remember(initialAuthMode) { mutableStateOf(authModeOverride ?: initialAuthMode) }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    var apiToken by remember(initialToken) { mutableStateOf(initialToken) }

    LaunchedEffect(authModeOverride) {
        if (authModeOverride != null && authModeOverride != authMode) {
            authMode = authModeOverride
        }
    }
    LaunchedEffect(authMode) {
        onSelectAuthMode(authMode)
    }

    val itemCount = if (authMode == RommAuthMode.CREDENTIALS) 5 else 4
    val safeFocus = focusIndex.coerceIn(0, itemCount - 1)
    LaunchedEffect(itemCount) {
        onSetItemCount(itemCount)
    }

    val currentSafeFocus by rememberUpdatedState(safeFocus)
    val currentAuthMode by rememberUpdatedState(authMode)
    val currentServerUrl by rememberUpdatedState(serverUrl)
    val currentUsername by rememberUpdatedState(username)
    val currentPassword by rememberUpdatedState(password)
    val currentApiToken by rememberUpdatedState(apiToken)
    val currentIsConnecting by rememberUpdatedState(isConnecting)
    val currentOnBeginTextEdit by rememberUpdatedState(onBeginTextEdit)
    val currentOnConnect by rememberUpdatedState(onConnect)

    var handledActivateNonce by remember { mutableIntStateOf(activateNonce) }
    LaunchedEffect(activateNonce) {
        if (activateNonce > handledActivateNonce) {
            handledActivateNonce = activateNonce
            val focus = currentSafeFocus
            val mode = currentAuthMode
            when {
                focus == 0 -> currentOnBeginTextEdit("romm_login_url")
                focus == 1 -> authMode = if (mode == RommAuthMode.CREDENTIALS) RommAuthMode.API_TOKEN else RommAuthMode.CREDENTIALS
                mode == RommAuthMode.CREDENTIALS && focus == 2 -> currentOnBeginTextEdit("romm_login_user")
                mode == RommAuthMode.CREDENTIALS && focus == 3 -> currentOnBeginTextEdit("romm_login_pass")
                mode == RommAuthMode.API_TOKEN && focus == 2 -> currentOnBeginTextEdit("romm_login_token")
                else -> if (!currentIsConnecting) {
                    currentOnConnect(currentServerUrl, mode, currentUsername, currentPassword, currentApiToken)
                }
            }
        }
    }

    var handledStepNonce by remember { mutableIntStateOf(stepNonce) }
    LaunchedEffect(stepNonce) {
        if (stepNonce > handledStepNonce) {
            handledStepNonce = stepNonce
            if (currentSafeFocus == 1) {
                authMode = if (currentAuthMode == RommAuthMode.CREDENTIALS) RommAuthMode.API_TOKEN else RommAuthMode.CREDENTIALS
            }
        }
    }

    val connectIdx = itemCount - 1
    val liveStatus = when {
        isConnecting -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.CONNECTING,
            message = "Saving and connecting to ${serverUrl.ifBlank { "RomM server" }}..."
        )
        !errorMessage.isNullOrBlank() -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.ERROR,
            message = errorMessage
        )
        else -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = "Credentials save automatically and verify against your RomM server"
        )
    }

    val authTabs = remember {
        listOf(
            FramelessTabItem(
                id = RommAuthMode.CREDENTIALS,
                label = "Credentials",
                icon = Icons.Rounded.Person,
                testTag = "romm_auth_pill_credentials"
            ),
            FramelessTabItem(
                id = RommAuthMode.API_TOKEN,
                label = "API Token (rmm_...)",
                icon = Icons.Rounded.VpnKey,
                testTag = "romm_auth_pill_api_token"
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        val isSplitLayout = maxWidth >= 560.dp

        @Composable
        fun RommEditorialIllustrationZone(zoneModifier: Modifier) {
            Column(
                modifier = zoneModifier,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioVignetteIllustration(
                    drawableRes = R.drawable.img_studio_romm_cloud_blade,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    imageAlpha = 0.88f,
                    tintStrength = 0.18f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSplitLayout) 156.dp else 132.dp)
                )

                Text(
                    text = "SELF-HOSTED CLOUD LIBRARY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        letterSpacing = 0.9.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )

                Text(
                    text = "RomM Server",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = InfinityDisplayFont
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )

                Text(
                    text = "Browse your personal cloud archive, stream box art seamlessly, and pull games straight into your device console folders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )

                FramelessHairlineDivider(alpha = 0.08f)

                FramelessHairlineStatStrip(
                    compact = true,
                    stats = listOf(
                        Triple("LAN", "http://192.168.1.50:8080", null),
                        Triple("TLS", "https://romm.example.com", accent)
                    )
                )

                val statusTint = when (liveStatus.phase) {
                    ConnectionTestPhase.CONNECTING -> accent
                    ConnectionTestPhase.ERROR -> InfinityColors.Danger
                    else -> InfinityColors.DownloadsSecondary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(12.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusTint)
                        )
                    }
                    Text(
                        text = when {
                            isConnecting -> "Connecting to server..."
                            !errorMessage.isNullOrBlank() -> "Connection failed — verify URL or credentials"
                            else -> "Ready • Supports password & rmm_ personal tokens"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        color = if (!errorMessage.isNullOrBlank()) InfinityColors.Danger else InfinityColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        @Composable
        fun RommFramelessFormZone(zoneModifier: Modifier) {
            Column(
                modifier = zoneModifier,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Server Sign-In",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InfinityDisplayFont
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = if (authMode == RommAuthMode.CREDENTIALS) "PASSWORD" else "API TOKEN",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }

                FramelessHairlineDivider(accent = accent, alpha = 0.09f)

                val nextAfterUrl = if (authMode == RommAuthMode.CREDENTIALS) "romm_login_user" else "romm_login_token"
                ControllerTextFieldRow(
                    fieldId = "romm_login_url",
                    label = "Server Web Address",
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && safeFocus == 0,
                    buttonGlyphStyle = buttonGlyphStyle,
                    leadingIcon = Icons.Rounded.Edit,
                    placeholder = UiTokens.RommUrlPlaceholder,
                    keyboardType = KeyboardType.Uri,
                    nextFieldId = nextAfterUrl,
                    onTouchInput = onTouchInput
                )

                val isAuthSwitcherFocused = isControllerMode && safeFocus == 1
                FramelessHairlineFocusRow(
                    focusKey = "romm_auth_mode_switcher",
                    isSelected = isAuthSwitcherFocused,
                    isControllerMode = isControllerMode,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    canAutoRequestFocus = false,
                    minHeight = 46.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("romm_auth_pill_switcher")
                ) {
                    FramelessUnderlineTabBar(
                        tabs = authTabs,
                        selectedId = authMode,
                        onSelect = { mode ->
                            onTouchInput()
                            authMode = mode
                        },
                        accent = accent,
                        secondaryAccent = secondaryAccent,
                        showShoulderBumpers = true,
                        onStepPrevious = {
                            onTouchInput()
                            authMode = RommAuthMode.CREDENTIALS
                        },
                        onStepNext = {
                            onTouchInput()
                            authMode = RommAuthMode.API_TOKEN
                        },
                        lbTestTag = "romm_auth_pill_lb",
                        rbTestTag = "romm_auth_pill_rb",
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (authMode == RommAuthMode.CREDENTIALS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ControllerTextFieldRow(
                            fieldId = "romm_login_user",
                            label = "Username",
                            value = username,
                            onValueChange = { username = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && safeFocus == 2,
                            buttonGlyphStyle = buttonGlyphStyle,
                            leadingIcon = Icons.Rounded.Person,
                            placeholder = "RomM username",
                            nextFieldId = "romm_login_pass",
                            onTouchInput = onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                        ControllerTextFieldRow(
                            fieldId = "romm_login_pass",
                            label = "Password",
                            value = password,
                            onValueChange = { password = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && safeFocus == 3,
                            buttonGlyphStyle = buttonGlyphStyle,
                            leadingIcon = Icons.Rounded.Lock,
                            isPassword = true,
                            placeholder = "Enter password",
                            onDone = { onConnect(serverUrl, authMode, username, password, apiToken) },
                            onTouchInput = onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    ControllerTextFieldRow(
                        fieldId = "romm_login_token",
                        label = "Personal Access Token",
                        value = apiToken,
                        onValueChange = { apiToken = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 2,
                        buttonGlyphStyle = buttonGlyphStyle,
                        leadingIcon = Icons.Rounded.VpnKey,
                        isPassword = true,
                        placeholder = "rmm_...",
                        onDone = { onConnect(serverUrl, authMode, username, password, apiToken) },
                        onTouchInput = onTouchInput
                    )
                }

                InlineServiceConnectBar(
                    buttonLabel = "Connect to RomM",
                    status = liveStatus,
                    isFocused = isControllerMode && safeFocus == connectIdx,
                    accent = accent,
                    onTouchInput = onTouchInput,
                    onConnect = {
                        onConnect(serverUrl, authMode, username, password, apiToken)
                    }
                )
            }
        }

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RommEditorialIllustrationZone(Modifier.weight(0.42f))
                FramelessVerticalHairline(alpha = 0.10f)
                RommFramelessFormZone(Modifier.weight(0.58f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RommEditorialIllustrationZone(Modifier.fillMaxWidth())
                FramelessHairlineDivider(alpha = 0.10f)
                RommFramelessFormZone(Modifier.fillMaxWidth())
            }
        }
    }
}
