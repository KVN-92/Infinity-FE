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
    val romm = uiState.rommState
    val ra = uiState.raState

    // ── 1. Connected Accounts (Compact Status Cards) ─────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Connected Accounts",
        subtitle = "Sign in or manage your RomM server and RetroAchievements on their dedicated pages"
    )

    val rommHasSaved = romm.isConnected || uiState.settings.rommServerUrl.isNotBlank()
    val confirmDisconnectRomm = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Sign Out of RomM",
                message = "Sign out of ${romm.serverUrl.ifBlank { uiState.settings.rommServerUrl.ifBlank { "your RomM library" } }} and clear your active login?",
                confirmLabel = "Sign Out",
                isDestructive = true,
                onConfirm = actions.onDisconnectRomm
            )
        )
    }
    val fRommStatus = focusScope.item(
        "romm_account_status", 10,
        meta = FocusedSettingsItemMeta(
            key = "romm_account_status",
            title = "RomM Home Game Server",
            description = if (romm.isConnected) {
                "Connected to ${romm.serverUrl} as ${romm.user?.username ?: "User"}. Open the RomM page to browse or press ${glyphs.favorite} to sign out."
            } else {
                "Open the RomM page to sign in to your personal home game server."
            },
            currentValue = if (romm.isConnected) "${romm.platforms.size} consoles" else "Not Signed In",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (romm.isConnected) "Open RomM" else "Sign In",
            secondaryLabel = if (rommHasSaved) "Sign Out" else null
        ),
        onSecondary = if (rommHasSaved) confirmDisconnectRomm else null
    ) { actions.onOpenRommPage() }
    ConsoleActionRow(
        title = "RomM Home Game Server",
        subtitle = if (romm.isConnected) {
            "Connected as ${romm.user?.username ?: "User"} • ${romm.platforms.size} consoles synced"
        } else {
            "Sign in on the dedicated RomM page to browse and download your home library"
        },
        valueBadge = if (romm.isConnected) "Connected" else "Sign In",
        icon = Icons.AutoMirrored.Rounded.OpenInNew,
        isFocused = fRommStatus,
        accent = serviceAccent,
        actionBadgeLabel = "${glyphs.confirm} ${if (romm.isConnected) "Open" else "Sign In"}",
        secondaryBadgeLabel = if (rommHasSaved) "${glyphs.favorite} Sign Out" else null,
        onClick = {
            actions.onTouchInput()
            actions.onOpenRommPage()
        },
        modifier = Modifier.testTag("settings_online_romm_status_row")
    )

    val raHasSaved = ra.isLoggedIn || uiState.settings.raUsername.isNotBlank()
    val confirmLogoutRa = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Sign Out of Achievements",
                message = "Sign out of \"${ra.username.ifBlank { uiState.settings.raUsername }}\" and remove your saved sign-in key?",
                confirmLabel = "Sign Out",
                isDestructive = true,
                onConfirm = actions.onLogoutRa
            )
        )
    }
    val fRaStatus = focusScope.item(
        "ra_account_status", 20,
        meta = FocusedSettingsItemMeta(
            key = "ra_account_status",
            title = "RetroAchievements",
            description = if (ra.isLoggedIn) {
                "Signed in as ${ra.username} (${ra.profile?.totalPoints ?: 0} pts). Open the Achievements page or press ${glyphs.favorite} to sign out."
            } else {
                "Open the Achievements page to sign in with your RetroAchievements username and Web API key."
            },
            currentValue = if (ra.isLoggedIn) "${ra.profile?.totalPoints ?: 0} pts" else "Not Signed In",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (ra.isLoggedIn) "Open" else "Sign In",
            secondaryLabel = if (raHasSaved) "Sign Out" else null
        ),
        onSecondary = if (raHasSaved) confirmLogoutRa else null
    ) { actions.onOpenRaPage() }
    ConsoleActionRow(
        title = "RetroAchievements",
        subtitle = if (ra.isLoggedIn) {
            "Signed in as ${ra.username} • ${ra.profile?.totalPoints ?: 0} pts"
        } else {
            "Sign in on the dedicated Achievements page to track trophies and mastery"
        },
        valueBadge = if (ra.isLoggedIn) "Connected" else "Sign In",
        icon = Icons.AutoMirrored.Rounded.OpenInNew,
        isFocused = fRaStatus,
        accent = serviceAccent,
        actionBadgeLabel = "${glyphs.confirm} ${if (ra.isLoggedIn) "Open" else "Sign In"}",
        secondaryBadgeLabel = if (raHasSaved) "${glyphs.favorite} Sign Out" else null,
        onClick = {
            actions.onTouchInput()
            actions.onOpenRaPage()
        },
        modifier = Modifier.testTag("settings_online_ra_status_row")
    )

    if (rommHasSaved) {
        val fDisconnect = focusScope.item(
            "romm_disconnect", 25,
            meta = FocusedSettingsItemMeta(
                key = "romm_disconnect",
                title = "Sign Out of RomM",
                description = "Disconnects your saved RomM server login.",
                currentValue = if (romm.isConnected) "Connected" else "Saved",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Sign Out"
            )
        ) { confirmDisconnectRomm() }
        ConsoleActionRow(
            title = "Sign Out of RomM",
            subtitle = "Disconnect from ${romm.serverUrl.ifBlank { uiState.settings.rommServerUrl }}",
            icon = Icons.Rounded.Close,
            isFocused = fDisconnect,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Sign Out",
            onClick = {
                actions.onTouchInput()
                confirmDisconnectRomm()
            }
        )
    }

    if (raHasSaved) {
        val fLogout = focusScope.item(
            "ra_logout", 30,
            meta = FocusedSettingsItemMeta(
                key = "ra_logout",
                title = "Sign Out of Achievements",
                description = "Disconnects your saved RetroAchievements account.",
                currentValue = ra.username.ifBlank { uiState.settings.raUsername },
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Sign Out"
            )
        ) { confirmLogoutRa() }
        ConsoleActionRow(
            title = "Sign Out of Achievements",
            subtitle = "Forget saved RetroAchievements login",
            icon = Icons.Rounded.Close,
            isFocused = fLogout,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Sign Out",
            onClick = {
                actions.onTouchInput()
                confirmLogoutRa()
            }
        )
    }

    // ── 2. Artwork Scrapers (ScreenScraper & SteamGridDB) ────────────────────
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
        "scraper_ss_user_field", 110,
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
        "scraper_ss_pass_field", 120,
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
        "scraper_test_ss", 130,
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
        "scraper_sgdb_field", 140,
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
        "scraper_test_sgdb", 150,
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

    // ── 3. Search, Download Sync & Gameplay Throttling ───────────────────────
    ConsoleSettingsSectionHeader(
        title = "Global Search & Transfer Sync",
        subtitle = "Include connected RomM hits in global search and manage background downloads"
    )

    val includeRommSearch = uiState.settings.globalSearchIncludeRomm
    val fGlobalRomm = focusScope.item(
        "online_global_search_romm", 210,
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
        "online_pause_downloads_gameplay", 220,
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
        "romm_auto_scrape", 230,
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
}
