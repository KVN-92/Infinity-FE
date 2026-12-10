package com.infinityfe.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.InfinityDatabase
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
internal fun ExpandedServicesAndSystemMenus(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    when (subcategory) {
        // ── Category 9: RomM Cloud Server ──────────────────────────────────────
        SettingsSubcategory.ROMM_SERVER_STATUS -> {
            val romm = uiState.rommState
            ConsoleSettingsSectionHeader(
                title = "RomM Server Status",
                subtitle = if (romm.isConnected) "Connected to ${romm.serverUrl}" else "Not connected"
            )
            val fEdit = focusScope.item(
                "romm_open_login", 10,
                meta = FocusedSettingsItemMeta(
                    key = "romm_open_login",
                    title = "Edit Server Sign-In",
                    description = "Open your RomM server web address and sign-in details.",
                    currentValue = if (romm.isConnected) "Connected" else "Offline",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Set Up"
                )
            ) { actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT) }
            ConsoleActionRow(
                title = if (romm.isConnected) "Manage RomM Connection" else "Connect RomM Server",
                subtitle = romm.serverUrl.ifBlank { "No RomM server added yet" },
                valueBadge = if (romm.isConnected) "Online" else "Offline",
                icon = Icons.Rounded.CloudDone,
                isFocused = fEdit,
                actionBadgeLabel = "${glyphs.confirm} Open",
                onClick = {
                    actions.onTouchInput()
                    actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
                }
            )
            ExpandedStatRow("Connection Status", if (romm.isConnected) "Connected" else "Not Connected", if (romm.isConnected) InfinityColors.Success else InfinityColors.TextMuted)
            ExpandedStatRow("Signed-In Account", romm.user?.username ?: "—", accent)
            ExpandedStatRow("Consoles on Server", "${romm.platforms.size} consoles", InfinityColors.RommAccent)
            ExpandedStatRow("Sign-In Method", uiState.settings.rommAuthMode.name, InfinityColors.DownloadsAccent)
        }

        SettingsSubcategory.ROMM_REMOTE_SYSTEMS -> {
            val platforms = uiState.rommState.platforms.sortedByDescending { it.romCount }
            ConsoleSettingsSectionHeader(
                title = "Consoles on Your RomM Server",
                subtitle = "${platforms.size} consoles found on your server"
            )
            if (platforms.isEmpty()) {
                val fLogin = focusScope.item(
                    "romm_remote_connect", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "romm_remote_connect",
                        title = "Sign In to RomM",
                        description = "Connect your RomM server first to see the consoles stored on it.",
                        currentValue = "0 consoles",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Sign In"
                    )
                ) { actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT) }
                ConsoleActionRow(
                    title = "Connect RomM to See Consoles",
                    subtitle = "No server consoles loaded while offline",
                    icon = Icons.Rounded.CloudDownload,
                    isFocused = fLogin,
                    actionBadgeLabel = "${glyphs.confirm} Sign In",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
                    }
                )
            } else {
                platforms.take(20).forEachIndexed { idx, p ->
                    val fRow = focusScope.item(
                        "romm_plat_${p.id}", 10 + idx,
                        meta = FocusedSettingsItemMeta(
                            key = "romm_plat_${p.id}",
                            title = p.name,
                            description = "Server folder: ${p.slug} (${p.romCount} games).",
                            currentValue = "${p.romCount} games",
                            kind = SettingsControlKind.INFO
                        )
                    ) {}
                    ExpandedStatRow(p.name, "${p.romCount} games", InfinityColors.RommAccent, isFocused = fRow)
                }
            }
        }

        SettingsSubcategory.ROMM_DISCONNECT -> {
            val romm = uiState.rommState
            ConsoleSettingsSectionHeader(
                title = "Sign Out of RomM",
                subtitle = if (romm.isConnected) "Signed in as ${romm.user?.username ?: romm.serverUrl}" else "Already signed out"
            )
            val confirmDisconnect = {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Disconnect RomM Server",
                        message = "Sign out of RomM (${romm.serverUrl.ifBlank { "current server" }}) and forget your saved sign-in?",
                        confirmLabel = "Sign Out",
                        isDestructive = true,
                        onConfirm = actions.onDisconnectRomm
                    )
                )
            }
            val fDisc = focusScope.item(
                "romm_disconnect", 10,
                meta = FocusedSettingsItemMeta(
                    key = "romm_disconnect",
                    title = "Disconnect RomM Server",
                    description = "Removes your saved RomM password and sign-in details from this device.",
                    currentValue = if (romm.isConnected) "Connected" else "Offline",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Sign Out"
                )
            ) { confirmDisconnect() }
            ConsoleActionRow(
                title = "Disconnect RomM Server",
                subtitle = "Forget your saved RomM login and password",
                icon = Icons.Rounded.Close,
                isFocused = fDisc,
                enabled = romm.isConnected || uiState.settings.rommServerUrl.isNotBlank(),
                isDestructive = true,
                actionBadgeLabel = "${glyphs.confirm} Sign Out",
                onClick = {
                    actions.onTouchInput()
                    confirmDisconnect()
                }
            )
        }

        // ── Category 10: RetroAchievements ─────────────────────────────────────
        SettingsSubcategory.RA_PROFILE_SUMMARY -> {
            val ra = uiState.raState
            ConsoleSettingsSectionHeader(
                title = "RetroAchievements Profile",
                subtitle = if (ra.isLoggedIn) "Signed in as ${ra.username}" else "Sign in to see your points and rank"
            )
            val fSync = focusScope.item(
                "ra_profile_sync", 10,
                meta = FocusedSettingsItemMeta(
                    key = "ra_profile_sync",
                    title = if (ra.isLoggedIn) "Refresh Profile" else "Sign In to RetroAchievements",
                    description = if (ra.isLoggedIn) "Updates your total points, rank, and finished games." else "Opens the RetroAchievements sign-in page.",
                    currentValue = if (ra.isLoggedIn) "${ra.profile?.totalPoints ?: 0} pts" else "Signed Out",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = if (ra.isLoggedIn) "Refresh" else "Sign In"
                )
            ) {
                if (ra.isLoggedIn) actions.onRefreshRa() else actions.onSelectSubcategory(SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT)
            }
            ConsoleActionRow(
                title = if (ra.isLoggedIn) "Refresh Profile Stats" else "Sign In to RetroAchievements",
                subtitle = if (ra.isLoggedIn) "Update your latest points, rank & completed games" else "Enter your RetroAchievements username and personal sign-in key",
                icon = Icons.Rounded.EmojiEvents,
                isFocused = fSync,
                actionBadgeLabel = "${glyphs.confirm} ${if (ra.isLoggedIn) "Refresh" else "Sign In"}",
                onClick = {
                    actions.onTouchInput()
                    if (ra.isLoggedIn) actions.onRefreshRa() else actions.onSelectSubcategory(SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT)
                }
            )
            ExpandedStatRow("Account", ra.username.ifBlank { "Signed Out" }, InfinityColors.RaAccent)
            ExpandedStatRow("Hardcore Points", "${ra.profile?.totalPoints ?: 0} pts", accent)
            ExpandedStatRow("Mastered Games", "${ra.masteredCount}", InfinityColors.RaAccent)
            ExpandedStatRow("Beaten Games", "${ra.beatenCount}", InfinityColors.Success)
        }

        SettingsSubcategory.RA_WANT_TO_PLAY -> {
            val ra = uiState.raState
            ConsoleSettingsSectionHeader(
                title = "Want-to-Play List",
                subtitle = "${ra.wantToPlayGames.size} games saved • ${ra.activePlannedCount} achievements planned"
            )
            if (ra.wantToPlayGames.isEmpty()) {
                ExpandedStatRow("Want-to-Play List", if (ra.isLoggedIn) "No games saved yet" else "Sign in first", accent)
            } else {
                ra.wantToPlayGames.take(18).forEachIndexed { idx, g ->
                    val fItem = focusScope.item(
                        "ra_wtp_${g.gameId}", 10 + idx,
                        meta = FocusedSettingsItemMeta(
                            key = "ra_wtp_${g.gameId}",
                            title = g.title,
                            description = "${g.consoleName} • ${g.achievementsPublished} achievements (${g.pointsTotal} pts)",
                            currentValue = "${g.achievementsPublished} goals",
                            kind = SettingsControlKind.INFO
                        )
                    ) {}
                    ExpandedStatRow(g.title, "${g.consoleName} • ${g.pointsTotal} pts", InfinityColors.RaAccent, isFocused = fItem)
                }
            }
        }

        SettingsSubcategory.RA_RECENT_UNLOCKS -> {
            val ra = uiState.raState
            val recentGames = remember(ra.completionGames) {
                ra.completionGames.filter { it.bestEarnedCount > 0 }.take(18)
            }
            ConsoleSettingsSectionHeader(
                title = "Recent Achievement Progress",
                subtitle = "${recentGames.size} games with unlocked achievements"
            )
            if (recentGames.isEmpty()) {
                ExpandedStatRow("Progress", if (ra.isLoggedIn) "No unlocked achievements yet" else "Sign in first", accent)
            } else {
                recentGames.forEachIndexed { idx, g ->
                    val fItem = focusScope.item(
                        "ra_prog_${g.gameId}", 10 + idx,
                        meta = FocusedSettingsItemMeta(
                            key = "ra_prog_${g.gameId}",
                            title = g.title,
                            description = "${g.consoleName} • ${g.bestEarnedCount}/${g.maxPossible} unlocked (${g.completionPercentInt}%)",
                            currentValue = "${g.completionPercentInt}%",
                            kind = SettingsControlKind.INFO
                        )
                    ) {}
                    ExpandedStatRow(g.title, "${g.bestEarnedCount}/${g.maxPossible} (${g.completionPercentInt}%)", InfinityColors.RaAccent, isFocused = fItem)
                }
            }
        }

        SettingsSubcategory.RA_RESYNC_PROGRESS -> {
            val ra = uiState.raState
            ConsoleSettingsSectionHeader(
                title = "Update RetroAchievements",
                subtitle = if (ra.isLoggedIn) "Account: ${ra.username}" else "Sign in first to update your progress"
            )
            val fSync = focusScope.item(
                "ra_resync_now", 10,
                meta = FocusedSettingsItemMeta(
                    key = "ra_resync_now",
                    title = "Update RetroAchievements Now",
                    description = "Downloads your latest profile, awards, game progress, and Want-to-Play list.",
                    currentValue = if (ra.isRefreshing) "Updating..." else "${ra.completionGames.size} games",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Update"
                )
            ) { actions.onRefreshRa() }
            ConsoleActionRow(
                title = if (ra.isRefreshing) "Updating RetroAchievements..." else "Update RetroAchievements Progress",
                subtitle = "${ra.completionGames.size} games tracked • ${ra.wantToPlayGames.size} Want-to-Play",
                icon = Icons.Rounded.Refresh,
                isFocused = fSync,
                enabled = ra.isLoggedIn && !ra.isRefreshing,
                actionBadgeLabel = "${glyphs.confirm} Update",
                onClick = {
                    actions.onTouchInput()
                    actions.onRefreshRa()
                }
            )
        }

        SettingsSubcategory.RA_SIGN_OUT -> {
            val ra = uiState.raState
            ConsoleSettingsSectionHeader(
                title = "Sign Out of RetroAchievements",
                subtitle = if (ra.isLoggedIn) "Signed in as ${ra.username}" else "Not signed in"
            )
            val confirmLogout = {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Sign Out of RetroAchievements",
                        message = "Sign out of \"${ra.username}\" and remove your saved RetroAchievements sign-in key?",
                        confirmLabel = "Sign Out",
                        isDestructive = true,
                        onConfirm = actions.onLogoutRa
                    )
                )
            }
            val fOut = focusScope.item(
                "ra_logout", 10,
                meta = FocusedSettingsItemMeta(
                    key = "ra_logout",
                    title = "Sign Out of RetroAchievements",
                    description = "Removes your saved RetroAchievements username and sign-in key.",
                    currentValue = if (ra.isLoggedIn) ra.username else "Signed Out",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Sign Out"
                )
            ) { confirmLogout() }
            ConsoleActionRow(
                title = "Sign Out of RetroAchievements",
                subtitle = "Forget your saved RetroAchievements username and sign-in key",
                icon = Icons.Rounded.Close,
                isFocused = fOut,
                enabled = ra.isLoggedIn || uiState.settings.raUsername.isNotBlank(),
                isDestructive = true,
                actionBadgeLabel = "${glyphs.confirm} Sign Out",
                onClick = {
                    actions.onTouchInput()
                    confirmLogout()
                }
            )
        }

        // ── Category 11: Artwork & Scrapers ────────────────────────────────────
        SettingsSubcategory.LIBRETRO_SCRAPER_STATUS -> {
            ConsoleSettingsSectionHeader(
                title = "Automatic Game Artwork",
                subtitle = "Downloads box art, screenshots, and title screens automatically with no sign-in needed"
            )
            val fScrape = focusScope.item(
                "lib_scrape_missing", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_scrape_missing",
                    title = "Find Missing Artwork",
                    description = "Searches free game art libraries (and any optional accounts you added) for missing covers.",
                    currentValue = "Ready",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Find Art"
                )
            ) { actions.onTriggerBatchScrape(true) }
            ConsoleActionRow(
                title = "Download Missing Covers Automatically",
                subtitle = "Works right away with no account or sign-in key needed",
                valueBadge = "Ready to Use",
                icon = Icons.Rounded.Image,
                isFocused = fScrape,
                enabled = !uiState.scrapeProgress.isScraping,
                actionBadgeLabel = "${glyphs.confirm} Find Art",
                onClick = {
                    actions.onTouchInput()
                    actions.onTriggerBatchScrape(true)
                }
            )
            ExpandedStatRow("SteamGridDB Key", if (uiState.settings.steamGridDbApiKey.isNotBlank()) "Added" else "Optional / Not Added", accent)
            ExpandedStatRow("ScreenScraper Account", if (uiState.settings.screenScraperUser.isNotBlank()) uiState.settings.screenScraperUser else "Optional / Not Added", accent)
        }

        SettingsSubcategory.ESDE_GAMELIST_IMPORTER -> {
            ConsoleSettingsSectionHeader(
                title = "Existing Game Info & Artwork",
                subtitle = "Read saved game summaries, release years, makers, and cover images already on your device"
            )
            val fImport = focusScope.item(
                "lib_auto_import", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_auto_import",
                    title = "Use Existing Local Game Info",
                    description = "Automatically loads saved game art and summaries from other launcher folders during scans.",
                    currentValue = if (uiState.settings.autoImportLocalMedia) "On" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia) }
            ConsoleToggleRow(
                title = "Auto-Import Saved Game Info & Art",
                subtitle = "Reuses game summaries and cover art already sitting in your folders",
                checked = uiState.settings.autoImportLocalMedia,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetAutoImportLocalMedia(it)
                },
                isFocused = fImport,
                confirmGlyph = glyphs.confirm
            )
        }

        SettingsSubcategory.MISSING_ARTWORK_AUDIT -> {
            val withArt = remember(uiState.allGames) {
                uiState.allGames.count { !it.coverArtPath.isNullOrBlank() || !it.heroArtPath.isNullOrBlank() }
            }
            val missing = (uiState.allGamesCount - withArt).coerceAtLeast(0)
            ConsoleSettingsSectionHeader(
                title = "Games Missing Artwork",
                subtitle = "$withArt have art • $missing missing out of ${uiState.allGamesCount} games"
            )
            val fRun = focusScope.item(
                "lib_scrape_missing", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_scrape_missing",
                    title = "Find $missing Missing Covers",
                    description = "Searches in the background only for games that do not have cover art yet.",
                    currentValue = "$missing missing",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Find Art"
                )
            ) { actions.onTriggerBatchScrape(true) }
            ConsoleActionRow(
                title = "Download Art for $missing Missing Games",
                subtitle = "Keeps your existing covers and only looks up games without art",
                valueBadge = "$missing Missing",
                icon = Icons.Rounded.PhotoLibrary,
                isFocused = fRun,
                enabled = !uiState.scrapeProgress.isScraping && missing > 0,
                actionBadgeLabel = "${glyphs.confirm} Find Art",
                onClick = {
                    actions.onTouchInput()
                    actions.onTriggerBatchScrape(true)
                }
            )
            ExpandedStatRow("Games With Artwork", "$withArt", InfinityColors.Success)
            ExpandedStatRow("Missing Artwork", "$missing", if (missing > 0) InfinityColors.Warning else InfinityColors.Success)
        }

        // ── Category 12: Home Launcher & Setup ─────────────────────────────────
        SettingsSubcategory.ANDROID_HOME_PICKER -> {
            ConsoleSettingsSectionHeader(
                title = "Default Home App",
                subtitle = if (uiState.isDefaultHomeLauncher) "Infinity-FE is currently your Default Home App" else "Tap below to make Infinity-FE your device home screen"
            )
            val fHome = focusScope.item(
                "sys_home_settings", 10,
                meta = FocusedSettingsItemMeta(
                    key = "sys_home_settings",
                    title = "Open Home App Picker",
                    description = "Opens your device Home App setting so pressing Home always brings you back to Infinity-FE.",
                    currentValue = if (uiState.isDefaultHomeLauncher) "Default" else "Not Default",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Open Picker"
                )
            ) { actions.onOpenSystemHomeSettings() }
            ConsoleActionRow(
                title = "Choose Default Home App",
                subtitle = "Opens your device Default Home App picker",
                valueBadge = if (uiState.isDefaultHomeLauncher) "Active" else "Set Default",
                icon = Icons.Rounded.Home,
                isFocused = fHome,
                actionBadgeLabel = "${glyphs.confirm} Open",
                onClick = {
                    actions.onTouchInput()
                    actions.onOpenSystemHomeSettings()
                }
            )
        }

        SettingsSubcategory.ONBOARDING_READINESS -> {
            val perms = uiState.systemPermissions
            val hasRomRoot = uiState.settings.romRootPath != null || uiState.settings.romRootTreeUri != null
            ConsoleSettingsSectionHeader(
                title = "Setup Checklist",
                subtitle = "Quick check of your folders, permissions, game players, and accounts"
            )
            val fWizard = focusScope.item(
                "readiness_wizard", 10,
                meta = FocusedSettingsItemMeta(
                    key = "disp_reset_wizard",
                    title = "Open Setup Guide",
                    description = "Opens the 7-step welcome setup guide from the beginning.",
                    currentValue = if (uiState.settings.onboardingComplete) "Complete" else "Not Finished",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Open"
                )
            ) {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Open Setup Guide",
                        message = "Open the 7-step setup guide from Step 1?",
                        confirmLabel = "Open Guide",
                        isDestructive = false,
                        onConfirm = actions.onResetAndRerunWizard
                    )
                )
            }
            ConsoleActionRow(
                title = "Open 7-Step Setup Guide",
                subtitle = "Walk through folders, game players, and accounts step-by-step",
                icon = Icons.Rounded.CheckCircle,
                isFocused = fWizard,
                actionBadgeLabel = "${glyphs.confirm} Open",
                onClick = {
                    actions.onTouchInput()
                    onRequestConfirm(
                        SettingsConfirmRequest(
                            title = "Open Setup Guide",
                            message = "Open the 7-step setup guide from Step 1?",
                            confirmLabel = "Open Guide",
                            isDestructive = false,
                            onConfirm = actions.onResetAndRerunWizard
                        )
                    )
                }
            )
            ExpandedStatRow("Main Games Folder", if (hasRomRoot) "Ready" else "Not Set", if (hasRomRoot) InfinityColors.Success else InfinityColors.Warning)
            ExpandedStatRow("Full Folder Access", if (perms.allFilesAccess) "Allowed" else "Needed", if (perms.allFilesAccess) InfinityColors.Success else InfinityColors.Danger)
            ExpandedStatRow("Game Players Found", "${uiState.emulatorScanResult.detectedCoreCount} built-in • ${uiState.emulatorScanResult.detectedStandaloneCount} apps", accent)
            ExpandedStatRow("Permissions Ready", "${perms.grantedCount} / ${perms.totalCount}", InfinityColors.DownloadsAccent)
        }

        SettingsSubcategory.LAUNCH_HANDOFF_GRACE,
        SettingsSubcategory.THOR_SHORTCUT_LEGEND -> {
            ConsoleSettingsSectionHeader(
                title = if (subcategory == SettingsSubcategory.LAUNCH_HANDOFF_GRACE) "Opening & Closing Games" else "AYN Thor Quick Shortcuts",
                subtitle = "How your two screens work together and handy controller shortcuts"
            )
            val fInfo = focusScope.item(
                "thor_info_row", 10,
                meta = FocusedSettingsItemMeta(
                    key = "thor_info_row",
                    title = subcategory.label,
                    description = subcategory.description,
                    currentValue = if (uiState.isDualScreenActive) "Dual Screen" else "Single Screen",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Hold [${glyphs.search}] 2 Seconds", "Swap Top & Bottom Screens", accent, isFocused = fInfo)
            ExpandedStatRow("Share Screen With Dual-Screen Games", if (uiState.settings.autoYieldDualScreenEmulators) "DS / 3DS / Wii U On" else "Off", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Bottom Screen Status", if (uiState.coordinator.secondaryActivityAlive) "Bottom Screen Live" else "Resting", InfinityColors.Success)
        }

        // ── Category 13: Permissions & Roles ───────────────────────────────────
        SettingsSubcategory.PERMISSION_ALL_FILES -> SinglePermissionSubmenu(
            key = "perm_all_files",
            title = "Full Folder Access",
            description = "Needed so the app can quickly find your games, save files, and cover art folders.",
            granted = uiState.systemPermissions.allFilesAccess,
            required = true,
            icon = Icons.Rounded.FolderOpen,
            onAction = actions.onRequestAllFilesAccess,
            actions = actions,
            focusScope = focusScope,
            glyphs = glyphs
        )

        SettingsSubcategory.PERMISSION_HOME_OVERLAY -> {
            ConsoleSettingsSectionHeader(
                title = "Home App & Floating Controls",
                subtitle = "Use Infinity-FE as your home screen and show quick controls over games"
            )
            val fHome = focusScope.item(
                "perm_home_launcher", 10,
                meta = FocusedSettingsItemMeta(
                    key = "perm_home_launcher",
                    title = "Default Home App",
                    description = "Makes Infinity-FE your main home screen across both displays.",
                    currentValue = if (uiState.systemPermissions.defaultHomeLauncher) "Allowed" else "Not Allowed",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Allow"
                )
            ) { actions.onRequestDefaultHomeRole() }
            ConsoleActionRow(
                title = "Default Home App",
                subtitle = if (uiState.systemPermissions.defaultHomeLauncher) "Allowed" else "Tap to make Infinity-FE your Home screen",
                valueBadge = if (uiState.systemPermissions.defaultHomeLauncher) "Allowed" else "Optional",
                icon = Icons.Rounded.Home,
                isFocused = fHome,
                actionBadgeLabel = "${glyphs.confirm} Change",
                onClick = {
                    actions.onTouchInput()
                    actions.onRequestDefaultHomeRole()
                }
            )
            val fOverlay = focusScope.item(
                "perm_overlay", 20,
                meta = FocusedSettingsItemMeta(
                    key = "perm_overlay",
                    title = "Show Over Other Apps",
                    description = "Lets quick-control menus appear on top of running games.",
                    currentValue = if (uiState.systemPermissions.displayOverOtherApps) "Allowed" else "Not Allowed",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Allow"
                )
            ) { actions.onRequestOverlayPermission() }
            ConsoleActionRow(
                title = "Show Over Other Apps",
                subtitle = if (uiState.systemPermissions.displayOverOtherApps) "Allowed" else "Optional floating menu permission",
                valueBadge = if (uiState.systemPermissions.displayOverOtherApps) "Allowed" else "Optional",
                icon = Icons.Rounded.Layers,
                isFocused = fOverlay,
                actionBadgeLabel = "${glyphs.confirm} Change",
                onClick = {
                    actions.onTouchInput()
                    actions.onRequestOverlayPermission()
                }
            )
        }

        SettingsSubcategory.PERMISSION_USAGE_STATS -> SinglePermissionSubmenu(
            key = "perm_usage_stats",
            title = "Playtime Tracking Access",
            description = "Lets the app see which game player is open so your playtime adds up accurately.",
            granted = uiState.systemPermissions.usageStatsAccess,
            required = false,
            icon = Icons.Rounded.QueryStats,
            onAction = actions.onRequestUsageStatsPermission,
            actions = actions,
            focusScope = focusScope,
            glyphs = glyphs
        )

        SettingsSubcategory.PERMISSION_NOTIFICATIONS -> SinglePermissionSubmenu(
            key = "perm_notifications",
            title = "Download & Artwork Alerts",
            description = "Shows helpful progress bars while games or cover art download in the background.",
            granted = uiState.systemPermissions.notifications,
            required = false,
            icon = Icons.Rounded.Notifications,
            onAction = actions.onRequestNotificationPermission,
            actions = actions,
            focusScope = focusScope,
            glyphs = glyphs
        )

        SettingsSubcategory.PERMISSION_BATTERY -> SinglePermissionSubmenu(
            key = "perm_battery",
            title = "Keep Downloads Running",
            description = "Stops battery-saving pauses from interrupting game downloads or your bottom screen.",
            granted = uiState.systemPermissions.unrestrictedBattery,
            required = false,
            icon = Icons.Rounded.BatteryChargingFull,
            onAction = actions.onRequestUnrestrictedBattery,
            actions = actions,
            focusScope = focusScope,
            glyphs = glyphs
        )

        // ── Category 14: Backups & Password Vault ──────────────────────────────
        SettingsSubcategory.EXPORT_CONFIG_JSON -> {
            ConsoleSettingsSectionHeader(
                title = "Save a Settings Backup File",
                subtitle = "Saves your preferences, collections, favorites, custom players & bottom shortcuts (passwords stay private)"
            )
            val fExport = focusScope.item(
                "sys_backup_export", 10,
                meta = FocusedSettingsItemMeta(
                    key = "sys_backup_export",
                    title = "Save Settings Backup",
                    description = "Save a portable settings backup file using your device file picker.",
                    currentValue = "${uiState.collections.size} collections",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Save"
                )
            ) { actions.onExportBackup() }
            ConsoleActionRow(
                title = "Save Settings Backup File",
                subtitle = "Your passwords and sign-in keys are never saved into backup files",
                icon = Icons.Rounded.Upload,
                isFocused = fExport,
                actionBadgeLabel = "${glyphs.confirm} Save",
                onClick = {
                    actions.onTouchInput()
                    actions.onExportBackup()
                }
            )
        }

        SettingsSubcategory.IMPORT_CONFIG_JSON -> {
            ConsoleSettingsSectionHeader(
                title = "Restore From a Backup File",
                subtitle = "Brings back your saved preferences, bottom shortcuts, collections & console settings"
            )
            val confirmImport = {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Restore Settings Backup",
                        message = "Pick a saved backup file to bring back your preferences, bottom shortcuts, and console settings?",
                        confirmLabel = "Choose File",
                        isDestructive = false,
                        onConfirm = actions.onImportBackup
                    )
                )
            }
            val fImport = focusScope.item(
                "sys_backup_import", 10,
                meta = FocusedSettingsItemMeta(
                    key = "sys_backup_import",
                    title = "Restore Settings Backup",
                    description = "Loads your saved settings and matches games cleanly to your folders.",
                    currentValue = "Backup File",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Restore"
                )
            ) { confirmImport() }
            ConsoleActionRow(
                title = "Restore From Backup File",
                subtitle = "Pick a backup file you saved earlier from Infinity-FE",
                icon = Icons.Rounded.Download,
                isFocused = fImport,
                actionBadgeLabel = "${glyphs.confirm} Restore",
                onClick = {
                    actions.onTouchInput()
                    confirmImport()
                }
            )
        }

        SettingsSubcategory.VAULT_CRYPTO_STATUS,
        SettingsSubcategory.ROOM_DATABASE_HEALTH,
        SettingsSubcategory.SECRET_REDACTION_POLICY -> {
            ConsoleSettingsSectionHeader(
                title = subcategory.label,
                subtitle = subcategory.description
            )
            val fInfo = focusScope.item(
                "vault_info_row", 10,
                meta = FocusedSettingsItemMeta(
                    key = "vault_info_row",
                    title = subcategory.label,
                    description = subcategory.description,
                    currentValue = "Protected",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Password Vault", "Locked On Device", InfinityColors.Success, isFocused = fInfo)
            ExpandedStatRow("Saved Library Format", "Version ${InfinityDatabase.CURRENT_SCHEMA_VERSION} (Up to Date)", InfinityColors.SettingsAccent)
            ExpandedStatRow("Privacy Protection", "Passwords & Keys Always Hidden", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Custom Players Added", "${uiState.customEmulators.size}", accent)
        }

        // ── Category 15: Downloads & Network ───────────────────────────────────
        SettingsSubcategory.DOWNLOADS_ACTIVE_QUEUE,
        SettingsSubcategory.DOWNLOADS_JOB_HISTORY -> {
            val isHistory = subcategory == SettingsSubcategory.DOWNLOADS_JOB_HISTORY
            val active = uiState.downloads.filter {
                it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
            }
            val finished = uiState.downloads.filter {
                it.statusEnum == DownloadStatus.COMPLETED || it.statusEnum == DownloadStatus.FAILED || it.statusEnum == DownloadStatus.CANCELLED
            }
            ConsoleSettingsSectionHeader(
                title = if (isHistory) "Finished Downloads" else "Active Downloads",
                subtitle = "${active.size} downloading • ${finished.size} finished • ${if (uiState.isBackgroundDownloadActive) "Running in Background" else "Idle"}"
            )
            if (isHistory && finished.isNotEmpty()) {
                val fClear = focusScope.item(
                    "dl_clear_finished", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "dl_clear_finished",
                        title = "Clear Finished Download List",
                        description = "Removes completed, failed, and cancelled items from your download list.",
                        currentValue = "${finished.size} items",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Clear"
                    )
                ) { actions.onClearFinishedDownloads() }
                ConsoleActionRow(
                    title = "Clear Finished Downloads",
                    subtitle = "Remove ${finished.size} finished or failed items from the list",
                    icon = Icons.Rounded.Delete,
                    isFocused = fClear,
                    actionBadgeLabel = "${glyphs.confirm} Clear",
                    onClick = {
                        actions.onTouchInput()
                        actions.onClearFinishedDownloads()
                    }
                )
            }
            val shown = if (isHistory) finished else active
            if (shown.isEmpty()) {
                ExpandedStatRow(if (isHistory) "Download History" else "Active Downloads", "None", InfinityColors.TextMuted)
            } else {
                shown.take(14).forEachIndexed { idx, entry ->
                    val canRetry = entry.statusEnum == DownloadStatus.FAILED || entry.statusEnum == DownloadStatus.CANCELLED
                    val pct = (entry.fraction * 100f).toInt()
                    val fJob = focusScope.item(
                        "dl_job_${entry.entity.id}", 20 + idx,
                        meta = FocusedSettingsItemMeta(
                            key = "dl_job_${entry.entity.id}",
                            title = entry.entity.title,
                            description = "Progress: ${entry.statusEnum.name.lowercase().replaceFirstChar { it.uppercase() }} ($pct%)",
                            currentValue = "${entry.statusEnum.name.lowercase().replaceFirstChar { it.uppercase() }} • $pct%",
                            kind = if (canRetry) SettingsControlKind.ACTION else SettingsControlKind.INFO,
                            confirmLabel = if (canRetry) "Retry" else null
                        )
                    ) { if (canRetry) actions.onRetryDownload(entry.entity.id) }
                    if (canRetry) {
                        ConsoleActionRow(
                            title = entry.entity.title,
                            subtitle = "${entry.statusEnum.name.lowercase().replaceFirstChar { it.uppercase() }} ($pct%)",
                            icon = Icons.Rounded.Refresh,
                            isFocused = fJob,
                            actionBadgeLabel = "${glyphs.confirm} Retry",
                            onClick = {
                                actions.onTouchInput()
                                actions.onRetryDownload(entry.entity.id)
                            }
                        )
                    } else {
                        ExpandedStatRow(entry.entity.title, "${entry.statusEnum.name.lowercase().replaceFirstChar { it.uppercase() }} • $pct%", accent, isFocused = fJob)
                    }
                }
            }
        }

        SettingsSubcategory.BACKGROUND_SCRAPE_WORKER -> {
            val sp = uiState.scrapeProgress
            ConsoleSettingsSectionHeader(
                title = "Background Artwork Search",
                subtitle = if (sp.isScraping) "Finding art: ${sp.completed}/${sp.total}" else "Idle • Ready to find cover art"
            )
            if (sp.isScraping) {
                InfinityCard(accent = accent, isHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { sp.completed.toFloat() / sp.total.coerceAtLeast(1).toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${sp.completed}/${sp.total}: ${sp.currentTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }
            }
            val fClearScrape = focusScope.item(
                "dl_clear_scrape_hist", 10,
                meta = FocusedSettingsItemMeta(
                    key = "dl_clear_scrape_hist",
                    title = "Clear Past Artwork Search History",
                    description = "Removes older artwork search messages from the Downloads screen.",
                    currentValue = if (sp.isScraping) "Working" else "Idle",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Clear History"
                )
            ) { actions.onClearScrapeHistory() }
            ConsoleActionRow(
                title = "Clear Artwork Search History",
                subtitle = "Removes past cover art search notes from Downloads",
                icon = Icons.Rounded.Delete,
                isFocused = fClearScrape,
                actionBadgeLabel = "${glyphs.confirm} Clear",
                onClick = {
                    actions.onTouchInput()
                    actions.onClearScrapeHistory()
                }
            )
        }

        SettingsSubcategory.WIFI_LINK_READINESS,
        SettingsSubcategory.WIFI_TELEMETRY_PROBE -> {
            val wifi = uiState.telemetry.isWifiConnected
            ConsoleSettingsSectionHeader(
                title = "Wi-Fi Connection",
                subtitle = if (wifi) "Wi-Fi is connected for RomM, RetroAchievements & game art" else "Offline — connect to Wi-Fi to download games and art"
            )
            val fWifi = focusScope.item(
                "net_wifi_status", 10,
                meta = FocusedSettingsItemMeta(
                    key = "net_wifi_status",
                    title = "Wi-Fi Status",
                    description = "Needed to download games from RomM, update RetroAchievements, and fetch box art.",
                    currentValue = if (wifi) "Connected" else "Offline",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Wi-Fi Status", if (wifi) "Connected" else "Offline", if (wifi) InfinityColors.Success else InfinityColors.Danger, isFocused = fWifi)
            ExpandedStatRow("RomM Server", if (uiState.rommState.isConnected) "Online" else "Offline", InfinityColors.RommAccent)
            ExpandedStatRow("RetroAchievements", if (uiState.raState.isLoggedIn) "Signed In" else "Signed Out", InfinityColors.RaAccent)
        }

        SettingsSubcategory.DOWNLOAD_AUTO_SCRAPE -> {
            ConsoleSettingsSectionHeader(
                title = "Automatic Art After Downloads",
                subtitle = "Look up cover art and game info right after a game finishes downloading"
            )
            val fAuto = focusScope.item(
                "acc_romm_autoscrape", 10,
                meta = FocusedSettingsItemMeta(
                    key = "acc_romm_autoscrape",
                    title = "Auto-Find Art After Download",
                    description = "Automatically searches for missing cover art and game details once a RomM download finishes.",
                    currentValue = if (uiState.settings.rommAutoScrapeAfterDownload) "On" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetRommAutoScrapeAfterDownload(!uiState.settings.rommAutoScrapeAfterDownload) }
            ConsoleToggleRow(
                title = "Find Cover Art After Downloading",
                subtitle = "Downloads missing box art automatically right after a game finishes saving",
                checked = uiState.settings.rommAutoScrapeAfterDownload,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetRommAutoScrapeAfterDownload(it)
                },
                isFocused = fAuto,
                confirmGlyph = glyphs.confirm
            )
        }

        SettingsSubcategory.DOWNLOAD_TARGET_FOLDERS -> {
            val romDest = formatReadableStoragePath(uiState.settings.romRootPath, uiState.settings.romRootTreeUri, "Not Set")
            val mediaDest = formatReadableStoragePath(uiState.settings.mediaRootPath, uiState.settings.mediaRootTreeUri, "App Storage")
            ConsoleSettingsSectionHeader(
                title = "Download Save Folders",
                subtitle = "Where downloaded games and cover artwork are saved on your device"
            )
            val fPick = focusScope.item(
                "lib_rom_root", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_rom_root",
                    title = "Change Games Save Folder",
                    description = "Downloaded games are automatically sorted into matching console folders inside your main games folder.",
                    currentValue = romDest,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Browse"
                )
            ) { actions.onPickRomRootTree() }
            ConsoleActionRow(
                title = "Main Games Folder",
                subtitle = romDest,
                icon = Icons.Rounded.FolderOpen,
                isFocused = fPick,
                actionBadgeLabel = "${glyphs.confirm} Browse",
                onClick = {
                    actions.onTouchInput()
                    actions.onPickRomRootTree()
                }
            )
            ExpandedStatRow("Artwork Save Folder", mediaDest, InfinityColors.DownloadsAccent)
        }

        // ── Category 16: Device Health ─────────────────────────────────────────
        SettingsSubcategory.THOR_PANEL_SPECS,
        SettingsSubcategory.THOR_CLAMSHELL_PROFILE -> {
            ConsoleSettingsSectionHeader(
                title = subcategory.label,
                subtitle = "${uiState.topology.allDisplays.size} active screen(s) found"
            )
            uiState.topology.allDisplays.forEachIndexed { idx, d ->
                val role = classifyThorDisplay(d)
                val fDisp = focusScope.item(
                    "tel_disp_${d.id}", 10 + idx,
                    meta = FocusedSettingsItemMeta(
                        key = "tel_disp_${d.id}",
                        title = "Screen ${d.id}: ${role.label}",
                        description = "${d.widthPx}×${d.heightPx} (${d.aspectLabel}) • ${d.refreshRateHz.toInt()}Hz smoothness • ${d.densityDpi} sharpness",
                        currentValue = "${d.refreshRateHz.toInt()}Hz",
                        kind = SettingsControlKind.INFO
                    )
                ) {}
                ExpandedStatRow("Screen ${d.id} (${role.name})", "${d.widthPx}×${d.heightPx} @ ${d.refreshRateHz.toInt()}Hz", accent, isFocused = fDisp)
            }
        }

        SettingsSubcategory.BATTERY_POWER_STATE -> {
            val t = uiState.telemetry
            ConsoleSettingsSectionHeader(
                title = "Battery & Heat",
                subtitle = "${t.batteryPercent}% ${if (t.isCharging) "Charging" else "On Battery"}"
            )
            val fBat = focusScope.item(
                "tel_bat_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "tel_bat_info",
                    title = "Battery & Temperature",
                    description = "Battery level: ${t.batteryPercent}% • Heat: ${t.batteryTempCelsius}°C",
                    currentValue = "${t.batteryPercent}%",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Battery Level", "${t.batteryPercent}%${if (t.isCharging) " • Charging" else ""}", InfinityColors.SettingsAccent, isFocused = fBat)
            ExpandedStatRow("Temperature", "${t.batteryTempCelsius}°C", if (t.batteryTempCelsius >= 45f) InfinityColors.Warning else accent)
            ExpandedStatRow("Background Downloads", if (uiState.systemPermissions.unrestrictedBattery) "Always Allowed" else "Standard Battery Mode", InfinityColors.DownloadsAccent)
        }

        SettingsSubcategory.CPU_ABI_ANDROID_OS -> {
            ConsoleSettingsSectionHeader(
                title = "Device Info & Memory",
                subtitle = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            )
            val fCpu = focusScope.item(
                "tel_cpu_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "tel_cpu_info",
                    title = "Device & System Version",
                    description = "Android ${Build.VERSION.RELEASE} • Main chip: ${Build.SUPPORTED_ABIS.firstOrNull() ?: "64-bit"}",
                    currentValue = Build.SUPPORTED_ABIS.firstOrNull() ?: "64-bit",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Main Chip", Build.SUPPORTED_ABIS.firstOrNull() ?: "64-bit", accent, isFocused = fCpu)
            ExpandedStatRow("Android Version", "Android ${Build.VERSION.RELEASE}", InfinityColors.SettingsAccent)
            ExpandedStatRow("Memory Used", "${uiState.telemetry.ramUsedMb} / ${uiState.telemetry.ramTotalMb} MB", InfinityColors.DownloadsAccent)
        }

        // ── Category 17: Help & Activity Notes ─────────────────────────────────
        SettingsSubcategory.LOG_BUFFER_ACTIONS -> {
            ConsoleSettingsSectionHeader(
                title = "Help Report & Activity Notes",
                subtitle = "${uiState.diagnosticLogs.size} / 250 recent notes saved (passwords & keys always removed)"
            )
            val fExport = focusScope.item(
                "diag_export", 10,
                meta = FocusedSettingsItemMeta(
                    key = "diag_export",
                    title = "Save Help Report",
                    description = "Saves a safe plain-text help file with your passwords removed.",
                    currentValue = "${uiState.diagnosticLogs.size} notes",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Save"
                )
            ) { actions.onExportDiagnosticsLog() }
            ConsoleActionRow(
                title = "Save Safe Help Report (.txt)",
                subtitle = "Saves recent activity notes with all passwords and sign-in keys removed",
                icon = Icons.Rounded.Description,
                isFocused = fExport,
                actionBadgeLabel = "${glyphs.confirm} Save",
                onClick = {
                    actions.onTouchInput()
                    actions.onExportDiagnosticsLog()
                }
            )
            val confirmClear = {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Clear Activity Notes",
                        message = "Erase all ${uiState.diagnosticLogs.size} saved error, launch, scan, and sync notes?",
                        confirmLabel = "Clear Notes",
                        isDestructive = true,
                        onConfirm = actions.onClearDiagnosticLogs
                    )
                )
            }
            val fClear = focusScope.item(
                "diag_clear", 20,
                meta = FocusedSettingsItemMeta(
                    key = "diag_clear",
                    title = "Clear Activity Notes",
                    description = "Erases all saved entries from your recent activity notes.",
                    currentValue = "${uiState.diagnosticLogs.size} notes",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Clear"
                )
            ) { confirmClear() }
            ConsoleActionRow(
                title = "Clear Activity Notes",
                subtitle = "Erase saved launch, scan, download, and sync notes",
                icon = Icons.Rounded.Delete,
                isFocused = fClear,
                enabled = uiState.diagnosticLogs.isNotEmpty(),
                isDestructive = true,
                actionBadgeLabel = "${glyphs.confirm} Clear",
                onClick = {
                    actions.onTouchInput()
                    confirmClear()
                }
            )
        }

        // ── Category 18: About Infinity-FE ─────────────────────────────────────
        SettingsSubcategory.ABOUT_DESIGN_TYPOGRAPHY,
        SettingsSubcategory.ABOUT_DUAL_SCREEN_ARCH -> {
            ConsoleSettingsSectionHeader(
                title = subcategory.label,
                subtitle = subcategory.description
            )
            val fAboutArch = focusScope.item(
                "about_arch_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "about_arch_info",
                    title = subcategory.label,
                    description = subcategory.description,
                    currentValue = if (uiState.isDualScreenActive) "Dual-Screen Active" else "Clean Dark Theme",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Top Screen (6.0\")", "Main Game Showcase • 3×2 Grids", accent, isFocused = fAboutArch)
            ExpandedStatRow("Bottom Screen (3.92\")", "Touch Guide & Quick Shortcuts", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Color Style", "Clean Dark Surfaces • 5 Page Colors", InfinityColors.SettingsAccent)
        }

        SettingsSubcategory.ABOUT_EXPORT_SUPPORT -> {
            ConsoleSettingsSectionHeader(
                title = "Save Support & Backup Files",
                subtitle = "Save a safe help report or a portable settings backup"
            )
            val fDiag = focusScope.item(
                "about_health_export_diag", 10,
                meta = FocusedSettingsItemMeta(
                    key = "about_health_export_diag",
                    title = "Save Safe Help Report (.txt)",
                    description = "Saves recent error, scan, and launch notes with passwords removed.",
                    currentValue = "${uiState.diagnosticLogs.size} notes",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Save"
                )
            ) { actions.onExportDiagnosticsLog() }
            ConsoleActionRow(
                title = "Save Safe Help Report (.txt)",
                subtitle = "${uiState.diagnosticLogs.size} notes • Passwords & keys always removed",
                icon = Icons.Rounded.Description,
                isFocused = fDiag,
                actionBadgeLabel = "${glyphs.confirm} Save",
                onClick = {
                    actions.onTouchInput()
                    actions.onExportDiagnosticsLog()
                }
            )
            val fConfig = focusScope.item(
                "about_health_export_backup", 20,
                meta = FocusedSettingsItemMeta(
                    key = "about_health_export_backup",
                    title = "Save Settings Backup",
                    description = "Saves your portable settings, collections, and console choices safely.",
                    currentValue = "${uiState.collections.size} collections",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Save"
                )
            ) { actions.onExportBackup() }
            ConsoleActionRow(
                title = "Save Settings Backup File",
                subtitle = "Saves preferences, folders & collections safely without passwords",
                icon = Icons.Rounded.Upload,
                isFocused = fConfig,
                actionBadgeLabel = "${glyphs.confirm} Save",
                onClick = {
                    actions.onTouchInput()
                    actions.onExportBackup()
                }
            )
        }

        else -> Unit
    }
}

@Composable
private fun SinglePermissionSubmenu(
    key: String,
    title: String,
    description: String,
    granted: Boolean,
    required: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onAction: () -> Unit,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = title,
        subtitle = if (required) "Needed for core features" else "Optional helpful permission"
    )
    val fPerm = focusScope.item(
        key = key,
        order = 10,
        meta = FocusedSettingsItemMeta(
            key = key,
            title = title,
            description = description,
            currentValue = if (granted) "Allowed" else "Not Allowed",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (granted) "Change" else "Allow"
        )
    ) { onAction() }
    ConsoleActionRow(
        title = title,
        subtitle = description,
        valueBadge = if (granted) "Allowed" else if (required) "Needed" else "Optional",
        icon = icon,
        isFocused = fPerm,
        actionBadgeLabel = "${glyphs.confirm} ${if (granted) "Change" else "Allow"}",
        onClick = {
            actions.onTouchInput()
            onAction()
        }
    )
}
