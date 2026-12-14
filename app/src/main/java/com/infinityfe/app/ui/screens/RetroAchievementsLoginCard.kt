package com.infinityfe.app.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.R
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import com.infinityfe.app.ui.components.StudioVignetteIllustration
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor

private val RaSignInGold = InfinityColors.TrophyGold
private val RaSignInAmber = Color(0xFFF59E0B)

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
            message = "Saves immediately and syncs your Hardcore mastery profile"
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
        fun RaEditorialIllustrationZone(zoneModifier: Modifier) {
            Column(
                modifier = zoneModifier,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioVignetteIllustration(
                    drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                    accent = RaSignInGold,
                    secondaryAccent = RaSignInAmber,
                    imageAlpha = 0.88f,
                    tintStrength = 0.20f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSplitLayout) 156.dp else 132.dp)
                )

                Text(
                    text = "HARDCORE MASTERY & TROPHIES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        letterSpacing = 0.9.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = RaSignInGold
                )

                Text(
                    text = "RetroAchievements",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = InfinityDisplayFont
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )

                Text(
                    text = "Track Hardcore completions, flag missable trophies before launch, and spotlight focused achievements live on the companion screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )

                FramelessHairlineDivider(alpha = 0.08f)

                FramelessHairlineStatStrip(
                    compact = true,
                    stats = listOf(
                        Triple("PORTAL", "RetroAchievements.org", null),
                        Triple("KEY PATH", "Settings → Web API Key", RaSignInGold)
                    )
                )

                val statusTint = when (liveStatus.phase) {
                    ConnectionTestPhase.CONNECTING -> accent
                    ConnectionTestPhase.ERROR -> InfinityColors.Danger
                    else -> RaSignInGold
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (isLoading) {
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
                            isLoading -> "Verifying key and loading achievements..."
                            !errorMessage.isNullOrBlank() -> "Sign-in failed — check username and Web API Key"
                            else -> "Encrypted locally via Android Keystore"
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
        fun RaFramelessFormZone(zoneModifier: Modifier) {
            Column(
                modifier = zoneModifier,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Player Sign-In",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InfinityDisplayFont
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "WEB API KEY",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        color = RaSignInGold
                    )
                }

                FramelessHairlineDivider(accent = RaSignInGold, alpha = 0.09f)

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

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RaEditorialIllustrationZone(Modifier.weight(0.42f))
                FramelessVerticalHairline(alpha = 0.10f)
                RaFramelessFormZone(Modifier.weight(0.58f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RaEditorialIllustrationZone(Modifier.fillMaxWidth())
                FramelessHairlineDivider(alpha = 0.10f)
                RaFramelessFormZone(Modifier.fillMaxWidth())
            }
        }
    }
}
