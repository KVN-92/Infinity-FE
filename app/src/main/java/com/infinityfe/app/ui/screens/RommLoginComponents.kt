package com.infinityfe.app.ui.screens

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.DEFAULT_MAX_ARTWORK_DECODE_PX
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop

fun rommImageRequest(
    context: Context,
    url: String?,
    authHeader: String?,
    targetWidthPx: Int? = null,
    targetHeightPx: Int? = null
): ImageRequest? {
    if (url.isNullOrBlank()) return null
    val resolvedWidthPx = targetWidthPx?.takeIf { it > 0 } ?: DEFAULT_MAX_ARTWORK_DECODE_PX
    val resolvedHeightPx = targetHeightPx?.takeIf { it > 0 } ?: DEFAULT_MAX_ARTWORK_DECODE_PX
    val builder = ImageRequest.Builder(context)
        .data(url)
        .size(resolvedWidthPx, resolvedHeightPx)
        .precision(Precision.INEXACT)
        .allowHardware(true)
        .crossfade(160)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
    if (!authHeader.isNullOrBlank()) {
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

    val secondaryAccent = LocalSecondaryAccentColor.current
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 34.dp, bottom = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        val isSplitLayout = maxWidth >= 560.dp

        @Composable
        fun RommHeroPanel(panelModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.SmokedGlassBottom,
                border = BorderStroke(
                    0.85.dp,
                    Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.TopLitRimWhite,
                            accent.copy(alpha = 0.24f),
                            InfinityColors.HairlineBorder
                        )
                    )
                ),
                modifier = panelModifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.semanticGlassTop(accent, 0.20f),
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                        .padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSplitLayout) 50.dp else 42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.34f),
                                            secondaryAccent.copy(alpha = 0.14f),
                                            InfinityColors.ObsidianBase
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxSize()
                            ) {}
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(if (isSplitLayout) 26.dp else 22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            InfinityPillBadge(
                                text = "SELF-HOSTED LIBRARY",
                                accent = accent,
                                filled = false,
                                compact = true,
                                monospace = true
                            )
                            Text(
                                text = "RomM Server",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }

                    Text(
                        text = "Browse your home collection, pull box art automatically, and download ROMs directly to your console folders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.ObsidianBase.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "URL FORMAT HINTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "LAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextMuted
                                )
                                Text(
                                    text = "http://192.168.1.50:8080",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TLS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextMuted
                                )
                                Text(
                                    text = "https://romm.example.com",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val statusTint = when (liveStatus.phase) {
                        ConnectionTestPhase.CONNECTING -> accent
                        ConnectionTestPhase.ERROR -> InfinityColors.Danger
                        else -> InfinityColors.TextMuted
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusTint.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp)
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
                                !errorMessage.isNullOrBlank() -> "Connection failed — check URL or sign-in"
                                else -> "Ready to connect • Supports OAuth & rmm_ tokens"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!errorMessage.isNullOrBlank()) InfinityColors.Danger else InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        @Composable
        fun RommGlassForm(formModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.SmokedGlassBottom,
                border = BorderStroke(
                    0.85.dp,
                    Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.TopLitRimWhite,
                            InfinityColors.HairlineBorder
                        )
                    )
                ),
                modifier = formModifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.SmokedGlassTop,
                                    InfinityColors.SmokedGlassBottom
                                )
                            )
                        )
                        .padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SERVER SIGN-IN",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        InfinityPillBadge(
                            text = if (authMode == RommAuthMode.CREDENTIALS) "PASSWORD" else "API TOKEN",
                            accent = InfinityColors.ActiveSelectionPaleYellow,
                            filled = false,
                            compact = true,
                            monospace = true
                        )
                    }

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
                    ConsoleFocusItem(
                        focusKey = "romm_auth_mode_switcher",
                        isSelected = isAuthSwitcherFocused,
                        isControllerMode = isControllerMode,
                        accent = accent,
                        shape = RoundedCornerShape(12.dp),
                        focusedScale = 1.015f,
                        containerColor = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                        containerBottomColor = InfinityColors.ObsidianBase.copy(alpha = 0.84f),
                        restingBorderColor = InfinityColors.HairlineBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("romm_auth_pill_switcher")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShoulderBumperStepCap(
                                isLeft = true,
                                canStep = authMode != RommAuthMode.CREDENTIALS,
                                accent = accent,
                                glyphStyle = buttonGlyphStyle,
                                onStep = { authMode = RommAuthMode.CREDENTIALS },
                                testTag = "romm_auth_pill_lb"
                            )
                            listOf(
                                RommAuthMode.CREDENTIALS to ("Credentials" to Icons.Rounded.Person),
                                RommAuthMode.API_TOKEN to ("API Token (rmm_...)" to Icons.Rounded.VpnKey)
                            ).forEach { (mode, labelAndIcon) ->
                                val (pillLabel, pillIcon) = labelAndIcon
                                val isModeActive = authMode == mode
                                val pillBg by animateColorAsState(
                                    targetValue = if (isModeActive) accent.copy(alpha = 0.22f) else Color.Transparent,
                                    label = "rommAuthPillBg"
                                )
                                val pillBorder by animateColorAsState(
                                    targetValue = if (isModeActive) accent.copy(alpha = 0.75f) else Color.Transparent,
                                    label = "rommAuthPillBorder"
                                )
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = pillBg,
                                    border = BorderStroke(1.dp, pillBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            onTouchInput()
                                            authMode = mode
                                        }
                                        .testTag("romm_auth_pill_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(
                                            imageVector = pillIcon,
                                            contentDescription = null,
                                            tint = if (isModeActive) accent else InfinityColors.TextMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = pillLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isModeActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isModeActive) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            ShoulderBumperStepCap(
                                isLeft = false,
                                canStep = authMode != RommAuthMode.API_TOKEN,
                                accent = accent,
                                glyphStyle = buttonGlyphStyle,
                                onStep = { authMode = RommAuthMode.API_TOKEN },
                                testTag = "romm_auth_pill_rb"
                            )
                        }
                    }

                    if (authMode == RommAuthMode.CREDENTIALS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
        }

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 940.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RommHeroPanel(Modifier.weight(0.41f))
                RommGlassForm(Modifier.weight(0.59f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RommHeroPanel(Modifier.fillMaxWidth())
                RommGlassForm(Modifier.fillMaxWidth())
            }
        }
    }
}
