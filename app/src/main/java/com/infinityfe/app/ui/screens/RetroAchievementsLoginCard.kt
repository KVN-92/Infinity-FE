package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor

@Composable
internal fun RaLoginCard(
    initialUsername: String,
    initialApiKey: String,
    isLoading: Boolean,
    errorMessage: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    focusIndex: Int,
    activateNonce: Int,
    activeTextEditId: String?,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onLogin: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var apiKey by remember(initialApiKey) { mutableStateOf(initialApiKey) }
    val safeFocus = focusIndex.coerceIn(0, 2)

    val currentSafeFocus by rememberUpdatedState(safeFocus)
    val currentUsername by rememberUpdatedState(username)
    val currentApiKey by rememberUpdatedState(apiKey)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentOnBeginTextEdit by rememberUpdatedState(onBeginTextEdit)
    val currentOnLogin by rememberUpdatedState(onLogin)

    var handledActivateNonce by remember { mutableIntStateOf(activateNonce) }
    LaunchedEffect(activateNonce) {
        if (activateNonce > handledActivateNonce) {
            handledActivateNonce = activateNonce
            when (currentSafeFocus) {
                0 -> currentOnBeginTextEdit("ra_login_user")
                1 -> currentOnBeginTextEdit("ra_login_key")
                else -> if (!currentIsLoading) {
                    currentOnLogin(currentUsername, currentApiKey)
                }
            }
        }
    }

    val liveStatus = when {
        isLoading -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.CONNECTING,
            message = "Saving and signing in as ${username.ifBlank { "player" }}..."
        )
        !errorMessage.isNullOrBlank() -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.ERROR,
            message = errorMessage
        )
        else -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = "Saves right away and syncs your RetroAchievements profile"
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val isSplitLayout = maxWidth >= 560.dp

        @Composable
        fun RaTrophyShowcasePanel(panelModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.ObsidianContainer,
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = panelModifier
            ) {
                Column(
                    modifier = Modifier.padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InfinityIconBadge(
                            icon = Icons.Rounded.EmojiEvents,
                            accent = InfinityColors.TextPrimary,
                            size = if (isSplitLayout) 48.dp else 42.dp,
                            iconSize = if (isSplitLayout) 24.dp else 20.dp,
                            cornerRadius = 10.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Achievement tracker",
                                style = MaterialTheme.typography.labelMedium,
                                color = InfinityColors.TextSecondary
                            )
                            Text(
                                text = "RetroAchievements",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Hardcore Mastery", "Missables", "Want to Play").forEach { tag ->
                            InfinityPillBadge(
                                text = tag,
                                accent = InfinityColors.TextSecondary,
                                filled = false,
                                compact = true
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InfinityColors.ObsidianBase,
                        border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "How to get your Web API key",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextSecondary
                            )
                            Text(
                                text = "1. Sign in at RetroAchievements.org → Settings",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = "2. Copy your Web API Key under the Keys section",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary
                            )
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
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusTint.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (isLoading) {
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
                                isLoading -> "Verifying key and loading achievements..."
                                !errorMessage.isNullOrBlank() -> "Sign-in failed — check username and Web API Key"
                                else -> "Encrypted locally on device via Android Keystore"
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
        fun RaGoldGlassForm(formModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.ObsidianContainer,
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = formModifier
            ) {
                Column(
                    modifier = Modifier.padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Player sign-in",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        InfinityPillBadge(
                            text = "Web API Key",
                            accent = InfinityColors.TextSecondary,
                            filled = false,
                            compact = true
                        )
                    }

                    ControllerTextFieldRow(
                        fieldId = "ra_login_user",
                        label = "RetroAchievements Username",
                        value = username,
                        onValueChange = { username = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 0,
                        buttonGlyphStyle = buttonGlyphStyle,
                        leadingIcon = Icons.Rounded.Person,
                        placeholder = "Enter RA username",
                        nextFieldId = "ra_login_key",
                        onTouchInput = onTouchInput
                    )

                    ControllerTextFieldRow(
                        fieldId = "ra_login_key",
                        label = "Personal Web API Key",
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 1,
                        buttonGlyphStyle = buttonGlyphStyle,
                        leadingIcon = Icons.Rounded.VpnKey,
                        isPassword = true,
                        placeholder = "Paste 32-character web key",
                        onDone = { onLogin(username, apiKey) },
                        onTouchInput = onTouchInput
                    )

                    InlineServiceConnectBar(
                        buttonLabel = "Sign In",
                        status = liveStatus,
                        isFocused = isControllerMode && safeFocus == 2,
                        accent = accent,
                        onTouchInput = onTouchInput,
                        onConnect = { onLogin(username, apiKey) }
                    )
                }
            }
        }

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RaTrophyShowcasePanel(Modifier.weight(0.42f))
                RaGoldGlassForm(Modifier.weight(0.58f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RaTrophyShowcasePanel(Modifier.fillMaxWidth())
                RaGoldGlassForm(Modifier.fillMaxWidth())
            }
        }
    }
}
