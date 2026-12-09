package com.infinityfe.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.infinityfe.app.data.backup.BackupSettingsSnapshot
import com.infinityfe.app.security.AesGcmSecretCipher
import com.infinityfe.app.security.AndroidKeystoreSecretCipher
import com.infinityfe.app.security.SecretCipher
import com.infinityfe.app.ui.theme.UiTokens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "infinity_settings")
private val Context.credentialsDataStore: DataStore<Preferences> by preferencesDataStore(name = "infinity_credentials")

const val BOTTOM_DOCK_SLOT_COUNT = UiTokens.DEFAULT_DOCK_SLOTS
const val MIN_BOTTOM_DOCK_SLOT_COUNT = UiTokens.MIN_DOCK_SLOTS
const val MAX_BOTTOM_DOCK_SLOT_COUNT = UiTokens.MAX_DOCK_SLOTS
const val DEFAULT_BOTTOM_DOCK_SLOT_COUNT = UiTokens.DEFAULT_DOCK_SLOTS

fun normalizeBottomDockSlotCount(count: Int): Int =
    count.coerceIn(MIN_BOTTOM_DOCK_SLOT_COUNT, MAX_BOTTOM_DOCK_SLOT_COUNT)

fun normalizeBottomDockSlots(
    slots: List<String>,
    slotCount: Int = BOTTOM_DOCK_SLOT_COUNT
): List<String> {
    val safeCount = slotCount.coerceIn(1, MAX_BOTTOM_DOCK_SLOT_COUNT)
    val seen = HashSet<String>()
    return List(safeCount) { idx ->
        val pkg = slots.getOrNull(idx)?.trim().orEmpty()
        if (pkg.isNotEmpty() && seen.add(pkg)) pkg else ""
    }
}

fun assignBottomDockSlot(
    slots: List<String>,
    slotIndex: Int,
    packageName: String?,
    slotCount: Int = BOTTOM_DOCK_SLOT_COUNT
): List<String> {
    val safeCount = slotCount.coerceIn(1, MAX_BOTTOM_DOCK_SLOT_COUNT)
    val normalized = normalizeBottomDockSlots(slots, safeCount).toMutableList()
    if (slotIndex !in 0 until safeCount) return normalized
    val targetPkg = packageName?.trim().orEmpty()
    if (targetPkg.isNotEmpty()) {
        for (i in 0 until safeCount) {
            if (i != slotIndex && normalized[i] == targetPkg) {
                normalized[i] = ""
            }
        }
    }
    normalized[slotIndex] = targetPkg
    return normalized
}

fun swapBottomDockSlots(
    slots: List<String>,
    fromIndex: Int,
    toIndex: Int,
    slotCount: Int = MAX_BOTTOM_DOCK_SLOT_COUNT
): List<String> {
    val safeCount = slotCount.coerceIn(1, MAX_BOTTOM_DOCK_SLOT_COUNT)
    val normalized = normalizeBottomDockSlots(slots, safeCount).toMutableList()
    if (fromIndex == toIndex || fromIndex !in 0 until safeCount || toIndex !in 0 until safeCount) {
        return normalized
    }
    val tmp = normalized[fromIndex]
    normalized[fromIndex] = normalized[toIndex]
    normalized[toIndex] = tmp
    return normalized
}

fun parseBottomDockSlots(
    encoded: String?,
    slotCount: Int = BOTTOM_DOCK_SLOT_COUNT
): List<String> {
    val safeCount = slotCount.coerceIn(1, MAX_BOTTOM_DOCK_SLOT_COUNT)
    if (encoded.isNullOrEmpty()) return List(safeCount) { "" }
    return normalizeBottomDockSlots(encoded.split('|'), safeCount)
}

fun encodeBottomDockSlots(
    slots: List<String>,
    slotCount: Int = BOTTOM_DOCK_SLOT_COUNT
): String {
    return normalizeBottomDockSlots(slots, slotCount).joinToString("|")
}

enum class ScreenMode {
    AUTO_DUAL,
    FORCE_SINGLE
}

enum class DualScreenPreset {
    SHOWCASE_TOP_DECK_BOTTOM,
    LIBRARY_TOP_DETAILS_BOTTOM
}

enum class ButtonGlyphStyle {
    XBOX,
    PLAYSTATION,
    NINTENDO,
    GENERIC
}

enum class RommAuthMode {
    CREDENTIALS,
    API_TOKEN
}

data class AppSettings(
    val romRootPath: String? = null,
    val romRootTreeUri: String? = null,
    val mediaRootPath: String? = null,
    val mediaRootTreeUri: String? = null,
    val useSortedConsolesFolder: Boolean = true,
    val screenMode: ScreenMode = ScreenMode.AUTO_DUAL,
    val dualScreenPreset: DualScreenPreset = DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM,
    val isScreenSwapped: Boolean = false,
    val preferredSecondaryDisplayId: Int? = null,
    val companionEnabled: Boolean = true,
    val autoYieldDualScreenEmulators: Boolean = true,
    val buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    val swapConfirmBackButtons: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val analogDeadzone: Float = 0.55f,
    val dynamicAccentEnabled: Boolean = true,
    val fixedAccentHex: String = "#38BDF8",
    val autoImportLocalMedia: Boolean = true,
    val steamGridDbApiKey: String = "",
    val screenScraperUser: String = "",
    val screenScraperPassword: String = "",
    val homeLauncherEnabled: Boolean = false,
    val deckCompactListMode: Boolean = false,
    val showHiddenGames: Boolean = false,
    val companionDimOled: Boolean = false,
    val rommServerUrl: String = "",
    val rommAuthMode: RommAuthMode = RommAuthMode.CREDENTIALS,
    val rommUsername: String = "",
    val rommPassword: String = "",
    val rommApiToken: String = "",
    val rommAccessToken: String = "",
    val rommRefreshToken: String = "",
    val rommAutoScrapeAfterDownload: Boolean = true,
    val raUsername: String = "",
    val raWebApiKey: String = "",
    val autoHideBottomDock: Boolean = false,
    val bottomDockSlotCount: Int = DEFAULT_BOTTOM_DOCK_SLOT_COUNT,
    val bottomDockPackages: List<String> = List(MAX_BOTTOM_DOCK_SLOT_COUNT) { "" }
)

class SettingsRepository(
    private val context: Context,
    private val secretCipher: SecretCipher = AndroidKeystoreSecretCipher()
) {

    private object Keys {
        val ROM_ROOT_PATH = stringPreferencesKey("rom_root_path")
        val ROM_ROOT_TREE_URI = stringPreferencesKey("rom_root_tree_uri")
        val MEDIA_ROOT_PATH = stringPreferencesKey("media_root_path")
        val MEDIA_ROOT_TREE_URI = stringPreferencesKey("media_root_tree_uri")
        val USE_SORTED_CONSOLES_FOLDER = booleanPreferencesKey("use_sorted_consoles_folder")
        val SCREEN_MODE = stringPreferencesKey("screen_mode")
        val DUAL_SCREEN_PRESET = stringPreferencesKey("dual_screen_preset")
        val IS_SCREEN_SWAPPED = booleanPreferencesKey("is_screen_swapped")
        val PREFERRED_SECONDARY_DISPLAY_ID = intPreferencesKey("preferred_secondary_display_id")
        val COMPANION_ENABLED = booleanPreferencesKey("companion_enabled")
        val AUTO_YIELD_DUAL_SCREEN_EMULATORS = booleanPreferencesKey("auto_yield_dual_screen_emulators")
        val BUTTON_GLYPH_STYLE = stringPreferencesKey("button_glyph_style")
        val SWAP_CONFIRM_BACK_BUTTONS = booleanPreferencesKey("swap_confirm_back_buttons")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val ANALOG_DEADZONE = floatPreferencesKey("analog_deadzone")
        val DYNAMIC_ACCENT_ENABLED = booleanPreferencesKey("dynamic_accent_enabled")
        val FIXED_ACCENT_HEX = stringPreferencesKey("fixed_accent_hex")
        val AUTO_IMPORT_LOCAL_MEDIA = booleanPreferencesKey("auto_import_local_media")
        val STEAM_GRID_DB_KEY = stringPreferencesKey("steam_grid_db_key")
        val SCREEN_SCRAPER_USER = stringPreferencesKey("screen_scraper_user")
        val SCREEN_SCRAPER_PASS = stringPreferencesKey("screen_scraper_pass")
        val HOME_LAUNCHER_ENABLED = booleanPreferencesKey("home_launcher_enabled")
        val DECK_COMPACT_LIST_MODE = booleanPreferencesKey("deck_compact_list_mode")
        val SHOW_HIDDEN_GAMES = booleanPreferencesKey("show_hidden_games")
        val COMPANION_DIM_OLED = booleanPreferencesKey("companion_dim_oled")
        val ROMM_SERVER_URL = stringPreferencesKey("romm_server_url")
        val ROMM_AUTH_MODE = stringPreferencesKey("romm_auth_mode")
        val ROMM_USERNAME = stringPreferencesKey("romm_username")
        val ROMM_PASSWORD = stringPreferencesKey("romm_password")
        val ROMM_API_TOKEN = stringPreferencesKey("romm_api_token")
        val ROMM_ACCESS_TOKEN = stringPreferencesKey("romm_access_token")
        val ROMM_REFRESH_TOKEN = stringPreferencesKey("romm_refresh_token")
        val ROMM_AUTO_SCRAPE_AFTER_DOWNLOAD = booleanPreferencesKey("romm_auto_scrape_after_download")
        val RA_USERNAME = stringPreferencesKey("ra_username")
        val RA_WEB_API_KEY = stringPreferencesKey("ra_web_api_key")
        val AUTO_HIDE_BOTTOM_DOCK = booleanPreferencesKey("auto_hide_bottom_dock")
        val BOTTOM_DOCK_SLOT_COUNT = intPreferencesKey("bottom_dock_slot_count")
        val BOTTOM_DOCK_PACKAGES = stringPreferencesKey("bottom_dock_packages")

        val SECRET_KEYS: List<Preferences.Key<String>> = listOf(
            STEAM_GRID_DB_KEY,
            SCREEN_SCRAPER_PASS,
            ROMM_PASSWORD,
            ROMM_API_TOKEN,
            ROMM_ACCESS_TOKEN,
            ROMM_REFRESH_TOKEN,
            RA_WEB_API_KEY
        )
    }

    private fun readSecret(
        creds: Preferences,
        legacyPrefs: Preferences,
        key: Preferences.Key<String>
    ): String {
        val stored = creds[key] ?: legacyPrefs[key] ?: return ""
        return secretCipher.decrypt(stored)
    }

    private fun MutablePreferences.putEncryptedSecret(
        key: Preferences.Key<String>,
        rawValue: String
    ) {
        if (rawValue.isEmpty()) {
            remove(key)
        } else {
            val encrypted = runCatching { secretCipher.encrypt(rawValue) }.getOrNull()
            if (!encrypted.isNullOrEmpty()) {
                this[key] = encrypted
            }
        }
    }

    val settingsFlow: Flow<AppSettings> = combine(
        context.dataStore.data,
        context.credentialsDataStore.data
    ) { prefs, creds ->
        AppSettings(
            romRootPath = prefs[Keys.ROM_ROOT_PATH],
            romRootTreeUri = prefs[Keys.ROM_ROOT_TREE_URI],
            mediaRootPath = prefs[Keys.MEDIA_ROOT_PATH],
            mediaRootTreeUri = prefs[Keys.MEDIA_ROOT_TREE_URI],
            useSortedConsolesFolder = prefs[Keys.USE_SORTED_CONSOLES_FOLDER] ?: true,
            screenMode = prefs[Keys.SCREEN_MODE]?.let {
                runCatching { ScreenMode.valueOf(it) }.getOrNull()
            } ?: ScreenMode.AUTO_DUAL,
            dualScreenPreset = prefs[Keys.DUAL_SCREEN_PRESET]?.let {
                runCatching { DualScreenPreset.valueOf(it) }.getOrNull()
            } ?: DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM,
            isScreenSwapped = prefs[Keys.IS_SCREEN_SWAPPED] ?: false,
            preferredSecondaryDisplayId = prefs[Keys.PREFERRED_SECONDARY_DISPLAY_ID]?.takeIf { it >= 0 },
            companionEnabled = prefs[Keys.COMPANION_ENABLED] ?: true,
            autoYieldDualScreenEmulators = prefs[Keys.AUTO_YIELD_DUAL_SCREEN_EMULATORS] ?: true,
            buttonGlyphStyle = prefs[Keys.BUTTON_GLYPH_STYLE]?.let {
                runCatching { ButtonGlyphStyle.valueOf(it) }.getOrNull()
            } ?: ButtonGlyphStyle.XBOX,
            swapConfirmBackButtons = prefs[Keys.SWAP_CONFIRM_BACK_BUTTONS] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            analogDeadzone = (prefs[Keys.ANALOG_DEADZONE] ?: 0.55f).coerceIn(0.20f, 0.85f),
            dynamicAccentEnabled = prefs[Keys.DYNAMIC_ACCENT_ENABLED] ?: true,
            fixedAccentHex = prefs[Keys.FIXED_ACCENT_HEX] ?: "#38BDF8",
            autoImportLocalMedia = prefs[Keys.AUTO_IMPORT_LOCAL_MEDIA] ?: true,
            steamGridDbApiKey = readSecret(creds, prefs, Keys.STEAM_GRID_DB_KEY),
            screenScraperUser = prefs[Keys.SCREEN_SCRAPER_USER] ?: "",
            screenScraperPassword = readSecret(creds, prefs, Keys.SCREEN_SCRAPER_PASS),
            homeLauncherEnabled = prefs[Keys.HOME_LAUNCHER_ENABLED] ?: false,
            deckCompactListMode = prefs[Keys.DECK_COMPACT_LIST_MODE] ?: false,
            showHiddenGames = prefs[Keys.SHOW_HIDDEN_GAMES] ?: false,
            companionDimOled = prefs[Keys.COMPANION_DIM_OLED] ?: false,
            rommServerUrl = prefs[Keys.ROMM_SERVER_URL] ?: "",
            rommAuthMode = prefs[Keys.ROMM_AUTH_MODE]?.let {
                runCatching { RommAuthMode.valueOf(it) }.getOrNull()
            } ?: RommAuthMode.CREDENTIALS,
            rommUsername = prefs[Keys.ROMM_USERNAME] ?: "",
            rommPassword = readSecret(creds, prefs, Keys.ROMM_PASSWORD),
            rommApiToken = readSecret(creds, prefs, Keys.ROMM_API_TOKEN),
            rommAccessToken = readSecret(creds, prefs, Keys.ROMM_ACCESS_TOKEN),
            rommRefreshToken = readSecret(creds, prefs, Keys.ROMM_REFRESH_TOKEN),
            rommAutoScrapeAfterDownload = prefs[Keys.ROMM_AUTO_SCRAPE_AFTER_DOWNLOAD] ?: true,
            raUsername = prefs[Keys.RA_USERNAME] ?: "",
            raWebApiKey = readSecret(creds, prefs, Keys.RA_WEB_API_KEY),
            autoHideBottomDock = prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] ?: false,
            bottomDockSlotCount = normalizeBottomDockSlotCount(
                prefs[Keys.BOTTOM_DOCK_SLOT_COUNT] ?: DEFAULT_BOTTOM_DOCK_SLOT_COUNT
            ),
            bottomDockPackages = parseBottomDockSlots(
                encoded = prefs[Keys.BOTTOM_DOCK_PACKAGES],
                slotCount = MAX_BOTTOM_DOCK_SLOT_COUNT
            )
        )
    }

    suspend fun setRomRoot(path: String?, treeUri: String?) {
        context.dataStore.edit { prefs ->
            if (path != null) prefs[Keys.ROM_ROOT_PATH] = path else prefs.remove(Keys.ROM_ROOT_PATH)
            if (treeUri != null) prefs[Keys.ROM_ROOT_TREE_URI] = treeUri else prefs.remove(Keys.ROM_ROOT_TREE_URI)
        }
    }

    suspend fun setMediaRoot(path: String?, treeUri: String?) {
        context.dataStore.edit { prefs ->
            if (!path.isNullOrBlank()) prefs[Keys.MEDIA_ROOT_PATH] = path else prefs.remove(Keys.MEDIA_ROOT_PATH)
            if (!treeUri.isNullOrBlank()) prefs[Keys.MEDIA_ROOT_TREE_URI] = treeUri else prefs.remove(Keys.MEDIA_ROOT_TREE_URI)
        }
    }

    suspend fun setUseSortedConsolesFolder(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_SORTED_CONSOLES_FOLDER] = enabled }
    }

    suspend fun setScreenMode(mode: ScreenMode) {
        context.dataStore.edit { it[Keys.SCREEN_MODE] = mode.name }
    }

    suspend fun setDualScreenPreset(preset: DualScreenPreset) {
        context.dataStore.edit { it[Keys.DUAL_SCREEN_PRESET] = preset.name }
    }

    suspend fun setScreenSwapped(swapped: Boolean) {
        context.dataStore.edit { it[Keys.IS_SCREEN_SWAPPED] = swapped }
    }

    suspend fun setPreferredSecondaryDisplayId(displayId: Int?) {
        context.dataStore.edit { prefs ->
            if (displayId == null) {
                prefs.remove(Keys.PREFERRED_SECONDARY_DISPLAY_ID)
            } else {
                prefs[Keys.PREFERRED_SECONDARY_DISPLAY_ID] = displayId
            }
        }
    }

    suspend fun setCompanionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPANION_ENABLED] = enabled }
    }

    suspend fun setAutoYieldDualScreenEmulators(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_YIELD_DUAL_SCREEN_EMULATORS] = enabled }
    }

    suspend fun setButtonGlyphStyle(style: ButtonGlyphStyle) {
        context.dataStore.edit { it[Keys.BUTTON_GLYPH_STYLE] = style.name }
    }

    suspend fun setSwapConfirmBackButtons(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SWAP_CONFIRM_BACK_BUTTONS] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setAnalogDeadzone(deadzone: Float) {
        val clamped = deadzone.coerceIn(0.20f, 0.85f)
        context.dataStore.edit { it[Keys.ANALOG_DEADZONE] = clamped }
    }

    suspend fun setDynamicAccentEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ACCENT_ENABLED] = enabled }
    }

    suspend fun setFixedAccentHex(hex: String) {
        context.dataStore.edit { it[Keys.FIXED_ACCENT_HEX] = hex }
    }

    suspend fun setAutoImportLocalMedia(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_IMPORT_LOCAL_MEDIA] = enabled }
    }

    suspend fun setScraperCredentials(
        steamGridDbKey: String,
        screenScraperUser: String,
        screenScraperPassword: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCREEN_SCRAPER_USER] = screenScraperUser.trim()
            prefs.remove(Keys.STEAM_GRID_DB_KEY)
            prefs.remove(Keys.SCREEN_SCRAPER_PASS)
        }
        context.credentialsDataStore.edit { creds ->
            creds.putEncryptedSecret(Keys.STEAM_GRID_DB_KEY, steamGridDbKey.trim())
            creds.putEncryptedSecret(Keys.SCREEN_SCRAPER_PASS, screenScraperPassword)
        }
    }

    suspend fun setHomeLauncherEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HOME_LAUNCHER_ENABLED] = enabled }
    }

    suspend fun setDeckCompactListMode(compact: Boolean) {
        context.dataStore.edit { it[Keys.DECK_COMPACT_LIST_MODE] = compact }
    }

    suspend fun setShowHiddenGames(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HIDDEN_GAMES] = show }
    }

    suspend fun setCompanionDimOled(dim: Boolean) {
        context.dataStore.edit { it[Keys.COMPANION_DIM_OLED] = dim }
    }

    suspend fun setRommConfig(
        serverUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String,
        accessToken: String = "",
        refreshToken: String = ""
    ) {
        runCatching {
            context.dataStore.edit { prefs ->
                prefs[Keys.ROMM_SERVER_URL] = serverUrl.trim()
                prefs[Keys.ROMM_AUTH_MODE] = authMode.name
                prefs[Keys.ROMM_USERNAME] = username.trim()
                prefs.remove(Keys.ROMM_PASSWORD)
                prefs.remove(Keys.ROMM_API_TOKEN)
                prefs.remove(Keys.ROMM_ACCESS_TOKEN)
                prefs.remove(Keys.ROMM_REFRESH_TOKEN)
            }
        }
        runCatching {
            context.credentialsDataStore.edit { creds ->
                creds.putEncryptedSecret(Keys.ROMM_PASSWORD, password)
                creds.putEncryptedSecret(Keys.ROMM_API_TOKEN, apiToken.trim())
                creds.putEncryptedSecret(Keys.ROMM_ACCESS_TOKEN, accessToken)
                creds.putEncryptedSecret(Keys.ROMM_REFRESH_TOKEN, refreshToken)
            }
        }
    }

    suspend fun setRommTokens(accessToken: String, refreshToken: String) {
        runCatching {
            context.dataStore.edit { prefs ->
                prefs.remove(Keys.ROMM_ACCESS_TOKEN)
                prefs.remove(Keys.ROMM_REFRESH_TOKEN)
            }
        }
        runCatching {
            context.credentialsDataStore.edit { creds ->
                creds.putEncryptedSecret(Keys.ROMM_ACCESS_TOKEN, accessToken)
                creds.putEncryptedSecret(Keys.ROMM_REFRESH_TOKEN, refreshToken)
            }
        }
    }

    suspend fun clearRommCredentials() {
        runCatching {
            context.dataStore.edit { prefs ->
                prefs.remove(Keys.ROMM_USERNAME)
                prefs.remove(Keys.ROMM_PASSWORD)
                prefs.remove(Keys.ROMM_API_TOKEN)
                prefs.remove(Keys.ROMM_ACCESS_TOKEN)
                prefs.remove(Keys.ROMM_REFRESH_TOKEN)
            }
        }
        runCatching {
            context.credentialsDataStore.edit { creds ->
                creds.remove(Keys.ROMM_PASSWORD)
                creds.remove(Keys.ROMM_API_TOKEN)
                creds.remove(Keys.ROMM_ACCESS_TOKEN)
                creds.remove(Keys.ROMM_REFRESH_TOKEN)
            }
        }
    }

    suspend fun setRommAutoScrapeAfterDownload(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ROMM_AUTO_SCRAPE_AFTER_DOWNLOAD] = enabled }
    }

    suspend fun setRetroAchievementsCredentials(username: String, webApiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RA_USERNAME] = username.trim()
            prefs.remove(Keys.RA_WEB_API_KEY)
        }
        context.credentialsDataStore.edit { creds ->
            creds.putEncryptedSecret(Keys.RA_WEB_API_KEY, webApiKey.trim())
        }
    }

    suspend fun clearRetroAchievementsCredentials() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.RA_USERNAME)
            prefs.remove(Keys.RA_WEB_API_KEY)
        }
        context.credentialsDataStore.edit { creds ->
            creds.remove(Keys.RA_WEB_API_KEY)
        }
    }

    suspend fun setAutoHideBottomDock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_HIDE_BOTTOM_DOCK] = enabled }
    }

    suspend fun setBottomDockSlotCount(count: Int) {
        context.dataStore.edit { it[Keys.BOTTOM_DOCK_SLOT_COUNT] = normalizeBottomDockSlotCount(count) }
    }

    suspend fun setBottomDockPackages(slots: List<String>) {
        val encoded = encodeBottomDockSlots(slots, MAX_BOTTOM_DOCK_SLOT_COUNT)
        context.dataStore.edit { it[Keys.BOTTOM_DOCK_PACKAGES] = encoded }
    }

    suspend fun setBottomDockSlot(slotIndex: Int, packageName: String?) {
        context.dataStore.edit { prefs ->
            val current = parseBottomDockSlots(prefs[Keys.BOTTOM_DOCK_PACKAGES], MAX_BOTTOM_DOCK_SLOT_COUNT)
            val updated = assignBottomDockSlot(current, slotIndex, packageName, MAX_BOTTOM_DOCK_SLOT_COUNT)
            prefs[Keys.BOTTOM_DOCK_PACKAGES] = encodeBottomDockSlots(updated, MAX_BOTTOM_DOCK_SLOT_COUNT)
        }
    }

    suspend fun swapBottomDockSlots(fromIndex: Int, toIndex: Int) {
        context.dataStore.edit { prefs ->
            val current = parseBottomDockSlots(prefs[Keys.BOTTOM_DOCK_PACKAGES], MAX_BOTTOM_DOCK_SLOT_COUNT)
            val updated = swapBottomDockSlots(current, fromIndex, toIndex, MAX_BOTTOM_DOCK_SLOT_COUNT)
            prefs[Keys.BOTTOM_DOCK_PACKAGES] = encodeBottomDockSlots(updated, MAX_BOTTOM_DOCK_SLOT_COUNT)
        }
    }

    suspend fun migrateLegacyPlaintextSecretsIfNeeded(): Int {
        val legacyPrefs = context.dataStore.data.first()
        val existingCreds = context.credentialsDataStore.data.first()
        val toMigrate = mutableMapOf<Preferences.Key<String>, String>()
        var legacyKeysToRemove = false

        for (key in Keys.SECRET_KEYS) {
            val legacyValue = legacyPrefs[key]
            if (!legacyValue.isNullOrEmpty()) {
                legacyKeysToRemove = true
                if (existingCreds[key].isNullOrEmpty()) {
                    toMigrate[key] = secretCipher.decrypt(legacyValue)
                }
            }
            val currentCred = existingCreds[key]
            if (!currentCred.isNullOrEmpty() && !AesGcmSecretCipher.isEncryptedValue(currentCred)) {
                toMigrate[key] = secretCipher.decrypt(currentCred)
            }
        }

        if (toMigrate.isNotEmpty()) {
            context.credentialsDataStore.edit { creds ->
                toMigrate.forEach { (key, plaintext) ->
                    creds.putEncryptedSecret(key, plaintext)
                }
            }
        }

        if (legacyKeysToRemove) {
            context.dataStore.edit { prefs ->
                Keys.SECRET_KEYS.forEach { prefs.remove(it) }
            }
        }

        return toMigrate.size
    }

    suspend fun applyNonSecretBackup(snapshot: BackupSettingsSnapshot) {
        context.dataStore.edit { prefs ->
            if (!snapshot.romRootPath.isNullOrBlank()) {
                prefs[Keys.ROM_ROOT_PATH] = snapshot.romRootPath
            }
            if (!snapshot.mediaRootPath.isNullOrBlank()) {
                prefs[Keys.MEDIA_ROOT_PATH] = snapshot.mediaRootPath
            }
            prefs[Keys.USE_SORTED_CONSOLES_FOLDER] = snapshot.useSortedConsolesFolder
            prefs[Keys.SCREEN_MODE] = runCatching { ScreenMode.valueOf(snapshot.screenMode).name }
                .getOrDefault(ScreenMode.AUTO_DUAL.name)
            prefs[Keys.DUAL_SCREEN_PRESET] = runCatching { DualScreenPreset.valueOf(snapshot.dualScreenPreset).name }
                .getOrDefault(DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM.name)
            prefs[Keys.IS_SCREEN_SWAPPED] = snapshot.isScreenSwapped
            val displayId = snapshot.preferredSecondaryDisplayId
            if (displayId != null && displayId >= 0) {
                prefs[Keys.PREFERRED_SECONDARY_DISPLAY_ID] = displayId
            } else {
                prefs.remove(Keys.PREFERRED_SECONDARY_DISPLAY_ID)
            }
            prefs[Keys.COMPANION_ENABLED] = snapshot.companionEnabled
            prefs[Keys.AUTO_YIELD_DUAL_SCREEN_EMULATORS] = snapshot.autoYieldDualScreenEmulators
            prefs[Keys.BUTTON_GLYPH_STYLE] = runCatching { ButtonGlyphStyle.valueOf(snapshot.buttonGlyphStyle).name }
                .getOrDefault(ButtonGlyphStyle.XBOX.name)
            prefs[Keys.SWAP_CONFIRM_BACK_BUTTONS] = snapshot.swapConfirmBackButtons
            prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = snapshot.hapticFeedbackEnabled
            prefs[Keys.ANALOG_DEADZONE] = snapshot.analogDeadzone.coerceIn(0.20f, 0.85f)
            prefs[Keys.DYNAMIC_ACCENT_ENABLED] = snapshot.dynamicAccentEnabled
            if (snapshot.fixedAccentHex.isNotBlank()) {
                prefs[Keys.FIXED_ACCENT_HEX] = snapshot.fixedAccentHex
            }
            prefs[Keys.AUTO_IMPORT_LOCAL_MEDIA] = snapshot.autoImportLocalMedia
            prefs[Keys.SCREEN_SCRAPER_USER] = snapshot.screenScraperUser
            prefs[Keys.HOME_LAUNCHER_ENABLED] = snapshot.homeLauncherEnabled
            prefs[Keys.DECK_COMPACT_LIST_MODE] = snapshot.deckCompactListMode
            prefs[Keys.SHOW_HIDDEN_GAMES] = snapshot.showHiddenGames
            prefs[Keys.COMPANION_DIM_OLED] = snapshot.companionDimOled
            prefs[Keys.ROMM_SERVER_URL] = snapshot.rommServerUrl
            prefs[Keys.ROMM_AUTH_MODE] = runCatching { RommAuthMode.valueOf(snapshot.rommAuthMode).name }
                .getOrDefault(RommAuthMode.CREDENTIALS.name)
            prefs[Keys.ROMM_USERNAME] = snapshot.rommUsername
            prefs[Keys.ROMM_AUTO_SCRAPE_AFTER_DOWNLOAD] = snapshot.rommAutoScrapeAfterDownload
            prefs[Keys.RA_USERNAME] = snapshot.raUsername
            prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] = snapshot.autoHideBottomDock
            prefs[Keys.BOTTOM_DOCK_SLOT_COUNT] = normalizeBottomDockSlotCount(snapshot.bottomDockSlotCount)
            prefs[Keys.BOTTOM_DOCK_PACKAGES] = encodeBottomDockSlots(snapshot.bottomDockPackages, MAX_BOTTOM_DOCK_SLOT_COUNT)
        }
    }

    /**
     * Resets display, layout, and visual preferences back to safe defaults without removing
     * ROM folder selections, credentials, or any Room library records.
     */
    suspend fun resetUiAndDisplayPreferences() {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCREEN_MODE] = ScreenMode.AUTO_DUAL.name
            prefs[Keys.DUAL_SCREEN_PRESET] = DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM.name
            prefs[Keys.IS_SCREEN_SWAPPED] = false
            prefs.remove(Keys.PREFERRED_SECONDARY_DISPLAY_ID)
            prefs[Keys.COMPANION_ENABLED] = true
            prefs[Keys.AUTO_YIELD_DUAL_SCREEN_EMULATORS] = true
            prefs[Keys.DYNAMIC_ACCENT_ENABLED] = true
            prefs[Keys.FIXED_ACCENT_HEX] = "#38BDF8"
            prefs[Keys.DECK_COMPACT_LIST_MODE] = false
            prefs[Keys.COMPANION_DIM_OLED] = false
            prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] = false
            prefs[Keys.BOTTOM_DOCK_SLOT_COUNT] = DEFAULT_BOTTOM_DOCK_SLOT_COUNT
        }
    }
}
