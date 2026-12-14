package com.infinityfe.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.InlineServiceConnectBar
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.toConnectionStatus

@Composable
internal fun SettingsStandardDetailSubcategory(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    modifier: Modifier = Modifier,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val registry = remember(subcategory) { SettingsDetailFocusRegistry() }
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
    val detailScrollState = rememberScrollState()
    LaunchedEffect(subcategory) {
        detailScrollState.scrollTo(0)
    }

    ConsoleScrollIndicatorsBox(
        scrollState = detailScrollState,
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(detailScrollState)
                .padding(
                    horizontal = UiTokens.SettingsListHorizontalPadding,
                    vertical = UiTokens.SettingsListVerticalPadding
                )
        ) {
            SettingsResponsiveTwoColumnContainer(
                paneKey = subcategory,
                isActivePane = isActivePane,
                onGridPositionsChanged = actions.onUpdateSettingsGridPositions
            ) {
                when (subcategory) {
                    SettingsSubcategory.ONLINE_TAB -> {
                        OnlineServicesUnifiedMenu(
                            uiState = uiState,
                            actions = actions,
                            focusScope = focusScope,
                            glyphs = glyphs,
                            onRequestConfirm = onRequestConfirm
                        )
                    }
                    else -> Unit
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    BindSettingsFocusEffects(
        paneKey = subcategory,
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

@Composable
private fun OnlineServicesUnifiedMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: com.infinityfe.app.ui.input.ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    val coord = uiState.coordinator
    val serviceAccent = InfinityColors.SteamCoolBlue

    // ── 1. RomM Home Server ──────────────────────────────────────────────────
    var serverUrl by remember(uiState.settings.rommServerUrl) {
        mutableStateOf(uiState.settings.rommServerUrl)
    }
    var authMode by remember(uiState.settings.rommAuthMode) {
        mutableStateOf(uiState.settings.rommAuthMode)
    }
    var username by remember(uiState.settings.rommUsername) { mutableStateOf(uiState.settings.rommUsername) }
    var password by remember(uiState.settings.rommPassword) { mutableStateOf(uiState.settings.rommPassword) }
    var token by remember(uiState.settings.rommApiToken) { mutableStateOf(uiState.settings.rommApiToken) }
    val romm = uiState.rommState
    val connectRommAction = {
        actions.onConnectRomm(serverUrl, authMode, username, password, token)
    }

    ConsoleSettingsSectionHeader(
        title = "RomM Home Game Server",
        subtitle = if (romm.isConnected) {
            "Connected as ${romm.user?.username ?: "User"} • ${romm.platforms.size} consoles synced"
        } else {
            "Connect your personal RomM home server (or sign in directly on the RomM page)"
        }
    )

    val fUrl = focusScope.item(
        "romm_url_field", 10,
        meta = FocusedSettingsItemMeta(
            key = "romm_url_field",
            title = "RomM Web Address",
            description = "The web address where your personal RomM game library lives.",
            currentValue = serverUrl.ifBlank { "Not set" },
            kind = SettingsControlKind.TEXT_FIELD,
            confirmLabel = "Keyboard",
            hint = "Example: ${UiTokens.RommUrlPlaceholder} or https://romm.domain.com",
            fieldId = "settings_romm_url"
        )
    ) { actions.onBeginTextEdit("settings_romm_url") }
    ControllerTextFieldRow(
        fieldId = "settings_romm_url",
        label = "RomM Web Address",
        value = serverUrl,
        onValueChange = { serverUrl = it },
        activeTextEditId = coord.activeTextEditId,
        onBeginEdit = actions.onBeginTextEdit,
        onEndEdit = actions.onEndTextEdit,
        isFocused = fUrl,
        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
        placeholder = UiTokens.RommUrlPlaceholder,
        keyboardType = KeyboardType.Uri,
        nextFieldId = if (authMode == RommAuthMode.CREDENTIALS) "settings_romm_user" else "settings_romm_token",
        accent = serviceAccent,
        onTouchInput = actions.onTouchInput
    )

    val authModes = RommAuthMode.entries
    val authLabel = if (authMode == RommAuthMode.CREDENTIALS) "Username & Password" else "Personal Access Code"
    val fAuth = focusScope.item(
        "romm_auth_mode", 20,
        meta = FocusedSettingsItemMeta(
            key = "romm_auth_mode",
            title = "Sign-In Method",
            description = "Choose between your regular username and password or a RomM personal access code.",
            currentValue = authLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch"
        ),
        onStep = { delta ->
            authMode = authModes[(authModes.indexOf(authMode) + delta).mod(authModes.size)]
        }
    ) {
        authMode = authModes[(authModes.indexOf(authMode) + 1).mod(authModes.size)]
    }
    ConsoleStepperRow(
        title = "Sign-In Method",
        currentValue = authLabel,
        subtitle = "Switch between Username & Password or Personal Access Code",
        isFocused = fAuth,
        accent = serviceAccent,
        onStep = { delta ->
            actions.onTouchInput()
            authMode = authModes[(authModes.indexOf(authMode) + delta).mod(authModes.size)]
        }
    )

    if (authMode == RommAuthMode.CREDENTIALS) {
        val fUser = focusScope.item(
            "romm_user_field", 30,
            meta = FocusedSettingsItemMeta(
                key = "romm_user_field",
                title = "RomM Username",
                description = "Press Confirm to open the keyboard and type your RomM username.",
                currentValue = username.ifBlank { "Empty" },
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Keyboard",
                fieldId = "settings_romm_user"
            )
        ) { actions.onBeginTextEdit("settings_romm_user") }

        val fPass = focusScope.item(
            "romm_pass_field", 40,
            meta = FocusedSettingsItemMeta(
                key = "romm_pass_field",
                title = "RomM Password",
                description = "Tap the eye icon or press ${glyphs.favorite} anytime to see your password while typing.",
                currentValue = if (password.isNotEmpty()) "Entered" else "Empty",
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Keyboard",
                fieldId = "settings_romm_pass"
            )
        ) { actions.onBeginTextEdit("settings_romm_pass") }

        Row(
            modifier = Modifier
                .settingsFullWidthSpan(focusableSlots = 2)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ControllerTextFieldRow(
                fieldId = "settings_romm_user",
                label = "Username",
                value = username,
                onValueChange = { username = it },
                activeTextEditId = coord.activeTextEditId,
                onBeginEdit = actions.onBeginTextEdit,
                onEndEdit = actions.onEndTextEdit,
                isFocused = fUser,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                placeholder = "RomM username",
                nextFieldId = "settings_romm_pass",
                accent = serviceAccent,
                onTouchInput = actions.onTouchInput,
                modifier = Modifier.weight(1f)
            )
            ControllerTextFieldRow(
                fieldId = "settings_romm_pass",
                label = "Password",
                value = password,
                onValueChange = { password = it },
                activeTextEditId = coord.activeTextEditId,
                onBeginEdit = actions.onBeginTextEdit,
                onEndEdit = actions.onEndTextEdit,
                isFocused = fPass,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                isPassword = true,
                placeholder = "Enter password",
                accent = serviceAccent,
                onDone = connectRommAction,
                onTouchInput = actions.onTouchInput,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        val fTok = focusScope.item(
            "romm_token_field", 30,
            meta = FocusedSettingsItemMeta(
                key = "romm_token_field",
                title = "Personal Access Code",
                description = "Paste or type a RomM access code. Tap the eye icon or press ${glyphs.favorite} to reveal.",
                currentValue = if (token.isNotEmpty()) "Entered" else "Empty",
                kind = SettingsControlKind.TEXT_FIELD,
                confirmLabel = "Keyboard",
                fieldId = "settings_romm_token"
            )
        ) { actions.onBeginTextEdit("settings_romm_token") }
        ControllerTextFieldRow(
            fieldId = "settings_romm_token",
            label = "Personal Access Code",
            value = token,
            onValueChange = { token = it },
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fTok,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            isPassword = true,
            placeholder = "Paste access code",
            accent = serviceAccent,
            onDone = connectRommAction,
            onTouchInput = actions.onTouchInput
        )
    }

    val fConnectRomm = focusScope.item(
        "romm_connect", 60,
        meta = FocusedSettingsItemMeta(
            key = "romm_connect",
            title = if (romm.isConnected) "Test & Reconnect RomM" else "Connect to RomM",
            description = "Saves your RomM login immediately and tests the live server connection.",
            currentValue = if (romm.isConnected) "Connected" else serverUrl.ifBlank { "Not set" },
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (romm.isConnected) "Test" else "Connect"
        )
    ) { connectRommAction() }
    InlineServiceConnectBar(
        buttonLabel = if (romm.isConnected) "Test & Reconnect" else "Connect",
        status = romm.toConnectionStatus(),
        accent = serviceAccent,
        isFocused = fConnectRomm,
        confirmGlyph = glyphs.confirm,
        onConnect = {
            actions.onTouchInput()
            connectRommAction()
        },
        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
    )

    if (romm.isConnected) {
        val fOpenRomm = focusScope.item(
            "romm_open_page", 65,
            meta = FocusedSettingsItemMeta(
                key = "romm_open_page",
                title = "Open RomM Library Page",
                description = "Jumps directly to your connected RomM server catalog.",
                currentValue = "${romm.platforms.size} consoles",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Open"
            )
        ) { actions.onOpenRommPage() }
        ConsoleActionRow(
            title = "Open RomM Library Page",
            subtitle = "Browse and download games from ${romm.serverUrl}",
            valueBadge = "Connected",
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            isFocused = fOpenRomm,
            actionBadgeLabel = "${glyphs.confirm} Open",
            onClick = {
                actions.onTouchInput()
                actions.onOpenRommPage()
            }
        )
    }

    if (romm.isConnected || uiState.settings.rommServerUrl.isNotBlank()) {
        val confirmDisconnect = {
            onRequestConfirm(
                SettingsConfirmRequest(
                    title = "Sign Out of RomM",
                    message = "Sign out of ${romm.serverUrl.ifBlank { serverUrl.ifBlank { "your RomM library" } }} and clear your active login?",
                    confirmLabel = "Sign Out",
                    isDestructive = true,
                    onConfirm = actions.onDisconnectRomm
                )
            )
        }
        val fDisconnect = focusScope.item(
            "romm_disconnect", 70,
            meta = FocusedSettingsItemMeta(
                key = "romm_disconnect",
                title = "Sign Out of RomM",
                description = "Signs you out of your RomM home library.",
                currentValue = if (romm.isConnected) "Connected" else "Saved",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Sign Out"
            )
        ) { confirmDisconnect() }
        ConsoleActionRow(
            title = "Sign Out of RomM",
            subtitle = "Disconnect from your RomM library",
            icon = Icons.Rounded.Close,
            isFocused = fDisconnect,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Sign Out",
            onClick = {
                actions.onTouchInput()
                confirmDisconnect()
            }
        )
    }

    // ── 2. RetroAchievements ─────────────────────────────────────────────────
    var raUser by remember(uiState.settings.raUsername) { mutableStateOf(uiState.settings.raUsername) }
    var raKey by remember(uiState.settings.raWebApiKey) { mutableStateOf(uiState.settings.raWebApiKey) }
    val ra = uiState.raState
    val loginRaAction = { actions.onLoginRa(raUser, raKey) }

    ConsoleSettingsSectionHeader(
        title = "RetroAchievements Account",
        subtitle = if (ra.isLoggedIn) {
            "Signed in as ${ra.username} (${ra.profile?.totalPoints ?: 0} pts)"
        } else {
            "Sign in with your RetroAchievements username and Web API key"
        }
    )

    val fRaUser = focusScope.item(
        "ra_user_field", 110,
        meta = FocusedSettingsItemMeta(
            key = "ra_user_field",
            title = "RetroAchievements Username",
            description = "Your RetroAchievements.org account name.",
            currentValue = raUser.ifBlank { "Empty" },
            kind = SettingsControlKind.TEXT_FIELD,
            confirmLabel = "Keyboard",
            fieldId = "settings_ra_user"
        )
    ) { actions.onBeginTextEdit("settings_ra_user") }

    val fRaKey = focusScope.item(
        "ra_key_field", 120,
        meta = FocusedSettingsItemMeta(
            key = "ra_key_field",
            title = "Personal Sign-In Key",
            description = "Tap the eye icon or press ${glyphs.favorite} anytime to see your Web API key while typing.",
            currentValue = if (raKey.isNotEmpty()) "Entered" else "Empty",
            kind = SettingsControlKind.TEXT_FIELD,
            confirmLabel = "Keyboard",
            hint = "Found at RetroAchievements.org under Settings -> Keys",
            fieldId = "settings_ra_key"
        )
    ) { actions.onBeginTextEdit("settings_ra_key") }

    Row(
        modifier = Modifier
            .settingsFullWidthSpan(focusableSlots = 2)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ControllerTextFieldRow(
            fieldId = "settings_ra_user",
            label = "Username",
            value = raUser,
            onValueChange = { raUser = it },
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fRaUser,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            placeholder = "RA username",
            nextFieldId = "settings_ra_key",
            accent = serviceAccent,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier.weight(1f)
        )
        ControllerTextFieldRow(
            fieldId = "settings_ra_key",
            label = "Personal Sign-In Key",
            value = raKey,
            onValueChange = { raKey = it },
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fRaKey,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            isPassword = true,
            placeholder = "Paste Web API key",
            accent = serviceAccent,
            onDone = loginRaAction,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier.weight(1f)
        )
    }

    val fLoginRa = focusScope.item(
        "ra_login", 130,
        meta = FocusedSettingsItemMeta(
            key = "ra_login",
            title = if (ra.isLoggedIn) "Test & Refresh Account" else "Connect Account",
            description = "Saves your username and key right away and verifies your RetroAchievements login.",
            currentValue = if (ra.isLoggedIn) "${ra.profile?.totalPoints ?: 0} pts" else raUser.ifBlank { "Sign In" },
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (ra.isLoggedIn) "Test" else "Connect"
        )
    ) { loginRaAction() }
    InlineServiceConnectBar(
        buttonLabel = if (ra.isLoggedIn) "Test & Refresh" else "Connect",
        status = ra.toConnectionStatus(),
        accent = serviceAccent,
        isFocused = fLoginRa,
        confirmGlyph = glyphs.confirm,
        onConnect = {
            actions.onTouchInput()
            loginRaAction()
        },
        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
    )

    if (ra.isLoggedIn) {
        val fOpenRa = focusScope.item(
            "ra_open_page", 135,
            meta = FocusedSettingsItemMeta(
                key = "ra_open_page",
                title = "Open Achievements Page",
                description = "Jumps directly to your RetroAchievements trophy progress.",
                currentValue = "${ra.profile?.totalPoints ?: 0} pts",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Open"
            )
        ) { actions.onOpenRaPage() }
        ConsoleActionRow(
            title = "Open Achievements Page",
            subtitle = "View unlocked trophies, mastery progress, and Want to Play games",
            valueBadge = "${ra.profile?.totalPoints ?: 0} pts",
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            isFocused = fOpenRa,
            actionBadgeLabel = "${glyphs.confirm} Open",
            onClick = {
                actions.onTouchInput()
                actions.onOpenRaPage()
            }
        )
    }

    if (ra.isLoggedIn || uiState.settings.raUsername.isNotBlank()) {
        val confirmLogout = {
            onRequestConfirm(
                SettingsConfirmRequest(
                    title = "Sign Out of Achievements",
                    message = "Sign out of \"${ra.username.ifBlank { raUser }}\" and remove your saved sign-in key?",
                    confirmLabel = "Sign Out",
                    isDestructive = true,
                    onConfirm = actions.onLogoutRa
                )
            )
        }
        val fLogout = focusScope.item(
            "ra_logout", 140,
            meta = FocusedSettingsItemMeta(
                key = "ra_logout",
                title = "Sign Out of Achievements",
                description = "Disconnects your online achievements account.",
                currentValue = ra.username.ifBlank { raUser },
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Sign Out"
            )
        ) { confirmLogout() }
        ConsoleActionRow(
            title = "Sign Out of Achievements",
            subtitle = "Forget saved RetroAchievements login",
            icon = Icons.Rounded.Close,
            isFocused = fLogout,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Sign Out",
            onClick = {
                actions.onTouchInput()
                confirmLogout()
            }
        )
    }

    // ── 3. Artwork Scrapers (ScreenScraper & SteamGridDB) ────────────────────
    var sgdbKey by remember(uiState.settings.steamGridDbApiKey) { mutableStateOf(uiState.settings.steamGridDbApiKey) }
    var ssUser by remember(uiState.settings.screenScraperUser) { mutableStateOf(uiState.settings.screenScraperUser) }
    var ssPass by remember(uiState.settings.screenScraperPassword) { mutableStateOf(uiState.settings.screenScraperPassword) }

    val testSsAction = {
        actions.onTestAndSaveScreenScraper(sgdbKey, ssUser, ssPass)
    }
    val testSgdbAction = {
        actions.onTestAndSaveSteamGridDb(sgdbKey, ssUser, ssPass)
    }

    ConsoleSettingsSectionHeader(
        title = "Artwork Scrapers (ScreenScraper & SteamGridDB)",
        subtitle = "Priority order: Local Files → RomM → ScreenScraper → SteamGridDB → Libretro"
    )

    val fSsUser = focusScope.item(
        "scraper_ss_user_field", 210,
        meta = FocusedSettingsItemMeta(
            key = "scraper_ss_user_field",
            title = "ScreenScraper Username",
            description = "Your ScreenScraper.fr account username.",
            currentValue = ssUser.ifBlank { "Not set" },
            kind = SettingsControlKind.TEXT_FIELD,
            confirmLabel = "Keyboard",
            fieldId = "settings_ss_user"
        )
    ) { actions.onBeginTextEdit("settings_ss_user") }

    val fSsPass = focusScope.item(
        "scraper_ss_pass_field", 220,
        meta = FocusedSettingsItemMeta(
            key = "scraper_ss_pass_field",
            title = "ScreenScraper Password",
            description = "Tap the eye icon or press ${glyphs.favorite} anytime to see your password while typing.",
            currentValue = if (ssPass.isNotEmpty()) "Entered" else "Not set",
            kind = SettingsControlKind.TEXT_FIELD,
            confirmLabel = "Keyboard",
            fieldId = "settings_ss_pass"
        )
    ) { actions.onBeginTextEdit("settings_ss_pass") }

    Row(
        modifier = Modifier
            .settingsFullWidthSpan(focusableSlots = 2)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ControllerTextFieldRow(
            fieldId = "settings_ss_user",
            label = "ScreenScraper Username",
            value = ssUser,
            onValueChange = { ssUser = it },
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fSsUser,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            placeholder = "Username",
            nextFieldId = "settings_ss_pass",
            accent = serviceAccent,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier.weight(1f)
        )
        ControllerTextFieldRow(
            fieldId = "settings_ss_pass",
            label = "ScreenScraper Password",
            value = ssPass,
            onValueChange = { ssPass = it },
            activeTextEditId = coord.activeTextEditId,
            onBeginEdit = actions.onBeginTextEdit,
            onEndEdit = actions.onEndTextEdit,
            isFocused = fSsPass,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            isPassword = true,
            placeholder = "Password",
            accent = serviceAccent,
            onDone = testSsAction,
            onTouchInput = actions.onTouchInput,
            modifier = Modifier.weight(1f)
        )
    }

    val fTestSs = focusScope.item(
        "scraper_test_ss", 230,
        meta = FocusedSettingsItemMeta(
            key = "scraper_test_ss",
            title = "Connect ScreenScraper",
            description = "Saves your ScreenScraper login immediately and checks that your username and password work.",
            currentValue = uiState.screenScraperTestStatus.message.ifBlank { "Ready to test" },
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Connect"
        )
    ) { testSsAction() }
    InlineServiceConnectBar(
        buttonLabel = "Verify ScreenScraper",
        status = uiState.screenScraperTestStatus,
        accent = serviceAccent,
        isFocused = fTestSs,
        confirmGlyph = glyphs.confirm,
        onConnect = {
            actions.onTouchInput()
            testSsAction()
        },
        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
    )

    val fSgdb = focusScope.item(
        "scraper_sgdb_field", 240,
        meta = FocusedSettingsItemMeta(
            key = "scraper_sgdb_field",
            title = "SteamGridDB Key",
            description = "Tap the eye icon or press ${glyphs.favorite} anytime to check your key.",
            currentValue = if (sgdbKey.isNotEmpty()) "Entered" else "Not set",
            kind = SettingsControlKind.TEXT_FIELD,
            confirmLabel = "Keyboard",
            hint = "Find yours at SteamGridDB.com under Preferences -> API",
            fieldId = "settings_sgdb_key"
        )
    ) { actions.onBeginTextEdit("settings_sgdb_key") }
    ControllerTextFieldRow(
        fieldId = "settings_sgdb_key",
        label = "SteamGridDB API Key",
        value = sgdbKey,
        onValueChange = { sgdbKey = it },
        activeTextEditId = coord.activeTextEditId,
        onBeginEdit = actions.onBeginTextEdit,
        onEndEdit = actions.onEndTextEdit,
        isFocused = fSgdb,
        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
        isPassword = true,
        placeholder = "Paste SteamGridDB API key",
        accent = serviceAccent,
        onDone = testSgdbAction,
        onTouchInput = actions.onTouchInput
    )

    val fTestSgdb = focusScope.item(
        "scraper_test_sgdb", 250,
        meta = FocusedSettingsItemMeta(
            key = "scraper_test_sgdb",
            title = "Connect SteamGridDB",
            description = "Saves your SteamGridDB key immediately and verifies it online.",
            currentValue = uiState.steamGridDbTestStatus.message.ifBlank { "Ready to test" },
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Connect"
        )
    ) { testSgdbAction() }
    InlineServiceConnectBar(
        buttonLabel = "Verify SteamGridDB",
        status = uiState.steamGridDbTestStatus,
        accent = serviceAccent,
        isFocused = fTestSgdb,
        confirmGlyph = glyphs.confirm,
        onConnect = {
            actions.onTouchInput()
            testSgdbAction()
        },
        modifier = Modifier.settingsFullWidthSpan(focusableSlots = 1)
    )

    // ── 4. Search, Download Sync & Gameplay Throttling ───────────────────────
    ConsoleSettingsSectionHeader(
        title = "Global Search & Transfer Sync",
        subtitle = "Include connected RomM hits in global search and manage background downloads"
    )

    val includeRommSearch = uiState.settings.globalSearchIncludeRomm
    val fGlobalRomm = focusScope.item(
        "online_global_search_romm", 310,
        meta = FocusedSettingsItemMeta(
            key = "online_global_search_romm",
            title = "Include RomM in Global Search",
            description = "Shows matching games from your connected RomM server when searching from the main Console screen.",
            currentValue = if (includeRommSearch) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!includeRommSearch) "Reset" else null
        ),
        onSecondary = if (!includeRommSearch) ({ actions.onSetGlobalSearchIncludeRomm(true) }) else null
    ) { actions.onSetGlobalSearchIncludeRomm(!includeRommSearch) }
    ConsoleToggleRow(
        title = "Include RomM in Global Search",
        subtitle = "Show connected RomM catalog matches inside main library search",
        checked = includeRommSearch,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetGlobalSearchIncludeRomm(it)
        },
        isFocused = fGlobalRomm,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_global_search_romm_toggle")
    )

    val pauseDuringPlay = uiState.settings.pauseDownloadsDuringGameplay
    val fPauseDownloads = focusScope.item(
        "online_pause_downloads_gameplay", 320,
        meta = FocusedSettingsItemMeta(
            key = "online_pause_downloads_gameplay",
            title = "Pause Downloads During Gameplay",
            description = "Pauses active ROM downloads while an emulator is open (scraping and scanning always pause automatically).",
            currentValue = if (pauseDuringPlay) "Pause in Game" else "Keep Downloading",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (pauseDuringPlay) "Reset" else null
        ),
        onSecondary = if (pauseDuringPlay) ({ actions.onSetPauseDownloadsDuringGameplay(false) }) else null
    ) { actions.onSetPauseDownloadsDuringGameplay(!pauseDuringPlay) }
    ConsoleToggleRow(
        title = "Pause Downloads During Gameplay",
        subtitle = "Pause ROM transfers while playing (scraping & scanning always pause automatically)",
        checked = pauseDuringPlay,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetPauseDownloadsDuringGameplay(it)
        },
        isFocused = fPauseDownloads,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_pause_downloads_gameplay_toggle")
    )

    val autoScrapeDl = uiState.settings.rommAutoScrapeAfterDownload
    val fAutoScrape = focusScope.item(
        "romm_auto_scrape", 330,
        meta = FocusedSettingsItemMeta(
            key = "romm_auto_scrape",
            title = "Auto-Fetch Art After Downloading",
            description = "Automatically downloads box art and wide banners right after a RomM game finishes downloading.",
            currentValue = if (autoScrapeDl) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!autoScrapeDl) "Reset" else null
        ),
        onSecondary = if (!autoScrapeDl) ({ actions.onSetRommAutoScrapeAfterDownload(true) }) else null
    ) { actions.onSetRommAutoScrapeAfterDownload(!autoScrapeDl) }
    ConsoleToggleRow(
        title = "Auto-Fetch Art After Download",
        subtitle = "Automatically add box art and banners to newly downloaded RomM games",
        checked = autoScrapeDl,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetRommAutoScrapeAfterDownload(it)
        },
        isFocused = fAutoScrape,
        confirmGlyph = glyphs.confirm
    )

    val finishedDownloads = remember(uiState.downloads) {
        uiState.downloads.count {
            it.statusEnum == DownloadStatus.COMPLETED ||
                it.statusEnum == DownloadStatus.FAILED ||
                it.statusEnum == DownloadStatus.CANCELLED
        }
    }
    if (finishedDownloads > 0) {
        val confirmClearDownloads = {
            onRequestConfirm(
                SettingsConfirmRequest(
                    title = "Clear Finished Downloads",
                    message = "Remove $finishedDownloads completed or stopped items from your download history? Downloaded game files stay safe.",
                    confirmLabel = "Clear History",
                    isDestructive = false,
                    onConfirm = actions.onClearFinishedDownloads
                )
            )
        }
        val fClearFinished = focusScope.item(
            "acc_clear_finished_downloads", 340,
            meta = FocusedSettingsItemMeta(
                key = "acc_clear_finished_downloads",
                title = "Clear Finished Downloads",
                description = "Clears completed, cancelled, and failed items from your download list without deleting any downloaded games.",
                currentValue = "$finishedDownloads finished",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Clear"
            )
        ) { confirmClearDownloads() }
        ConsoleActionRow(
            title = "Clear Finished Downloads",
            subtitle = "Clean up $finishedDownloads completed or stopped items from the Downloads list",
            valueBadge = "$finishedDownloads Done",
            icon = Icons.Rounded.Delete,
            isFocused = fClearFinished,
            actionBadgeLabel = "${glyphs.confirm} Clear",
            onClick = {
                actions.onTouchInput()
                confirmClearDownloads()
            }
        )
    }
}
