package com.infinityfe.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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
const val DEFAULT_UI_SOUND_VOLUME = 0.55f
const val DEFAULT_HAPTIC_VIBRATION_STRENGTH = 0.70f
const val DEFAULT_MUSIC_VOLUME = 0.45f
const val DEFAULT_HOME_MUSIC_ENABLED = true
const val DEFAULT_KID_MUSIC_ENABLED = true
const val DEFAULT_KID_MUSIC_VOLUME = 0.25f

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

enum class ButtonGlyphGeneration(
    val style: ButtonGlyphStyle,
    val displayName: String,
    val shortLabel: String,
    val eraTag: String,
    val paletteSummary: String
) {
    // Xbox eras
    XBOX_ORIGINAL(
        style = ButtonGlyphStyle.XBOX,
        displayName = "Original Xbox",
        shortLabel = "OG Xbox",
        eraTag = "Duke / S · 2001",
        paletteSummary = "Deep Emerald Jewels & BLK/WHT"
    ),
    XBOX_360(
        style = ButtonGlyphStyle.XBOX,
        displayName = "Xbox 360",
        shortLabel = "360",
        eraTag = "360 · 2005",
        paletteSummary = "Glossy Silver-Rim Jewels & LB/RB"
    ),
    XBOX_SERIES(
        style = ButtonGlyphStyle.XBOX,
        displayName = "Xbox One / Series",
        shortLabel = "Series X|S",
        eraTag = "Modern · 2013+",
        paletteSummary = "Matte Obsidian Keycaps & View/Menu"
    ),

    // PlayStation eras
    PLAYSTATION_PS1_PS2(
        style = ButtonGlyphStyle.PLAYSTATION,
        displayName = "PS1 / PS2 Classic",
        shortLabel = "PS1/PS2",
        eraTag = "DualShock · 1994",
        paletteSummary = "Matte Slate Caps & Select/Start"
    ),
    PLAYSTATION_PS3_PS4(
        style = ButtonGlyphStyle.PLAYSTATION,
        displayName = "PS3 / PS4 DualShock",
        shortLabel = "PS3/PS4",
        eraTag = "DualShock 3/4 · 2006",
        paletteSummary = "Glossy Obsidian Glass & Share/Opt"
    ),
    PLAYSTATION_PS5(
        style = ButtonGlyphStyle.PLAYSTATION,
        displayName = "PS5 DualSense",
        shortLabel = "PS5",
        eraTag = "DualSense · 2020",
        paletteSummary = "Frosted Crystal Ice & Create/Opt"
    ),

    // Nintendo eras
    NINTENDO_NES(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "NES",
        shortLabel = "NES",
        eraTag = "NES / Famicom · 1983",
        paletteSummary = "Beveled Pad & Crimson B/A"
    ),
    NINTENDO_SNES_JP(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "SNES (JP / EU 4-Color)",
        shortLabel = "SNES JP",
        eraTag = "Super Famicom · 1990",
        paletteSummary = "4-Color B/A/Y/X & Warm Grey L/R"
    ),
    NINTENDO_SNES_US(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "SNES (US Purple)",
        shortLabel = "SNES US",
        eraTag = "Super NES NA · 1991",
        paletteSummary = "Deep Violet B/A & Concave Lilac Y/X"
    ),
    NINTENDO_N64(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "Nintendo 64",
        shortLabel = "N64",
        eraTag = "N64 · 1996",
        paletteSummary = "Cobalt A · Green B · Gold C-Buttons"
    ),
    NINTENDO_GAMECUBE(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "GameCube",
        shortLabel = "GameCube",
        eraTag = "GCN · 2001",
        paletteSummary = "Emerald A · Ruby B · Kidney X/Y"
    ),
    NINTENDO_WII(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "Wii",
        shortLabel = "Wii",
        eraTag = "Wii Classic · 2006",
        paletteSummary = "Pearl White & Cyan Backlit Rim"
    ),
    NINTENDO_SWITCH(
        style = ButtonGlyphStyle.NINTENDO,
        displayName = "Nintendo Switch",
        shortLabel = "Switch",
        eraTag = "Switch · 2017",
        paletteSummary = "Crisp Monochrome White on Slate"
    ),

    // Generic neutral
    GENERIC_NEUTRAL(
        style = ButtonGlyphStyle.GENERIC,
        displayName = "Generic Neutral",
        shortLabel = "Neutral",
        eraTag = "Universal",
        paletteSummary = "Neutral OLED Slate Capsules"
    );

    companion object {
        fun generationsFor(style: ButtonGlyphStyle): List<ButtonGlyphGeneration> =
            entries.filter { it.style == style }

        fun defaultFor(style: ButtonGlyphStyle): ButtonGlyphGeneration = when (style) {
            ButtonGlyphStyle.XBOX -> XBOX_SERIES
            ButtonGlyphStyle.PLAYSTATION -> PLAYSTATION_PS5
            ButtonGlyphStyle.NINTENDO -> NINTENDO_SWITCH
            ButtonGlyphStyle.GENERIC -> GENERIC_NEUTRAL
        }

        fun resolveFor(
            style: ButtonGlyphStyle,
            generation: ButtonGlyphGeneration?
        ): ButtonGlyphGeneration {
            return if (generation != null && generation.style == style) {
                generation
            } else {
                defaultFor(style)
            }
        }
    }
}

enum class RommAuthMode {
    CREDENTIALS,
    API_TOKEN
}

enum class CompanionTelemetryMetric {
    TEMP,
    FAN,
    CPU,
    GPU,
    POWER,
    RAM
}

data class AppSettings(
    val romRootPath: String? = null,
    val romRootTreeUri: String? = null,
    val secondaryRomRootPath: String? = null,
    val secondaryRomRootTreeUri: String? = null,
    val rommDownloadTargetSlot: Int = 1,
    val mediaRootPath: String? = null,
    val mediaRootTreeUri: String? = null,
    val useSortedConsolesFolder: Boolean = true,
    val screenMode: ScreenMode = ScreenMode.AUTO_DUAL,
    val dualScreenPreset: DualScreenPreset = DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM,
    val isScreenSwapped: Boolean = false,
    val preferredSecondaryDisplayId: Int? = null,
    val companionEnabled: Boolean = true,
    val autoYieldDualScreenEmulators: Boolean = true,
    val confirmGameSwitch: Boolean = true,
    val buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    val buttonGlyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(buttonGlyphStyle),
    val swapConfirmBackButtons: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val hapticVibrationStrength: Float = DEFAULT_HAPTIC_VIBRATION_STRENGTH,
    val uiSoundVolume: Float = DEFAULT_UI_SOUND_VOLUME,
    val musicVolume: Float = DEFAULT_MUSIC_VOLUME,
    val homeMusicEnabled: Boolean = DEFAULT_HOME_MUSIC_ENABLED,
    val kidMusicEnabled: Boolean = DEFAULT_KID_MUSIC_ENABLED,
    val kidMusicVolume: Float = DEFAULT_KID_MUSIC_VOLUME,
    val analogDeadzone: Float = 0.55f,
    val dynamicAccentEnabled: Boolean = true,
    val fixedAccentHex: String = "AUTO",
    val autoImportLocalMedia: Boolean = true,
    val steamGridDbApiKey: String = "",
    val screenScraperUser: String = "",
    val screenScraperPassword: String = "",
    val homeLauncherEnabled: Boolean = false,
    val deckCompactListMode: Boolean = false,
    val showHiddenGames: Boolean = false,
    val companionDimOled: Boolean = false,
    val companionTelemetryBarEnabled: Boolean = true,
    val companionTelemetryShowTemp: Boolean = true,
    val companionTelemetryShowFan: Boolean = true,
    val companionTelemetryShowCpu: Boolean = true,
    val companionTelemetryShowGpu: Boolean = true,
    val companionTelemetryShowPower: Boolean = true,
    val companionTelemetryShowRam: Boolean = true,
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
    val bottomDockEnabled: Boolean = true,
    val autoHideBottomDock: Boolean = true,
    val bottomDockSlotCount: Int = DEFAULT_BOTTOM_DOCK_SLOT_COUNT,
    val bottomDockPackages: List<String> = List(MAX_BOTTOM_DOCK_SLOT_COUNT) { "" },
    val activeChildProfileIndex: Int = -1,
    val childProfiles: List<ChildProfileConfig> = defaultChildProfiles(),
    val childAutoMidnightResetEnabled: Boolean = true,
    val hasParentPin: Boolean = false,
    val pinFailedAttempts: Int = 0,
    val pinCooldownUntilEpochMs: Long = 0L,
    val guestModeLocked: Boolean = false,
    val consoleBrowseMemory: Map<String, ConsoleBrowseMemory> = emptyMap(),
    val launchZoomAnimationEnabled: Boolean = true,
    val homeMusicSource: HomeMusicSource = HomeMusicSource.BUILT_IN_SYNTH,
    val customMusicFolderPath: String? = null,
    val amoledSaverTimeoutMinutes: Int = 5,
    val nightModeDimEnabled: Boolean = false,
    val sessionBreakTimerMinutes: Int = 0,
    val saveVaultFoldersCsv: String = "",
    val lastFolderDeltaFingerprint: String = "",
    val onboardingComplete: Boolean = false
) {
    val resolvedGlyphGeneration: ButtonGlyphGeneration
        get() = ButtonGlyphGeneration.resolveFor(buttonGlyphStyle, buttonGlyphGeneration)

    val hasSecondaryRomRoot: Boolean
        get() = !secondaryRomRootPath.isNullOrBlank() || !secondaryRomRootTreeUri.isNullOrBlank()

    val effectiveRommDownloadSlot: Int
        get() = if (rommDownloadTargetSlot == 2 && hasSecondaryRomRoot) 2 else 1

    val isChildModeActive: Boolean
        get() = activeChildProfileIndex in 0 until MAX_CHILD_PROFILES

    val activeChildProfile: ChildProfileConfig?
        get() = if (isChildModeActive) childProfiles.getOrNull(activeChildProfileIndex) else null

    val effectiveNightModeDim: Boolean
        get() = nightModeDimEnabled || (activeChildProfile?.nightDimEnabled == true)

    val isDestructiveActionsLocked: Boolean
        get() = isChildModeActive || guestModeLocked
}

sealed interface PinVerifyOutcome {
    data object Success : PinVerifyOutcome
    data class InvalidPin(val remainingAttempts: Int) : PinVerifyOutcome
    data class CooldownLocked(val remainingSeconds: Int) : PinVerifyOutcome
    data object NoPinConfigured : PinVerifyOutcome
}

class SettingsRepository(
    private val context: Context,
    private val secretCipher: SecretCipher = AndroidKeystoreSecretCipher()
) {

    private object Keys {
        val ROM_ROOT_PATH = stringPreferencesKey("rom_root_path")
        val ROM_ROOT_TREE_URI = stringPreferencesKey("rom_root_tree_uri")
        val SECONDARY_ROM_ROOT_PATH = stringPreferencesKey("secondary_rom_root_path")
        val SECONDARY_ROM_ROOT_TREE_URI = stringPreferencesKey("secondary_rom_root_tree_uri")
        val ROMM_DOWNLOAD_TARGET_SLOT = intPreferencesKey("romm_download_target_slot")
        val MEDIA_ROOT_PATH = stringPreferencesKey("media_root_path")
        val MEDIA_ROOT_TREE_URI = stringPreferencesKey("media_root_tree_uri")
        val USE_SORTED_CONSOLES_FOLDER = booleanPreferencesKey("use_sorted_consoles_folder")
        val SCREEN_MODE = stringPreferencesKey("screen_mode")
        val DUAL_SCREEN_PRESET = stringPreferencesKey("dual_screen_preset")
        val IS_SCREEN_SWAPPED = booleanPreferencesKey("is_screen_swapped")
        val PREFERRED_SECONDARY_DISPLAY_ID = intPreferencesKey("preferred_secondary_display_id")
        val COMPANION_ENABLED = booleanPreferencesKey("companion_enabled")
        val AUTO_YIELD_DUAL_SCREEN_EMULATORS = booleanPreferencesKey("auto_yield_dual_screen_emulators")
        val CONFIRM_GAME_SWITCH = booleanPreferencesKey("confirm_game_switch")
        val BUTTON_GLYPH_STYLE = stringPreferencesKey("button_glyph_style")
        val BUTTON_GLYPH_GENERATION = stringPreferencesKey("button_glyph_generation")
        val SWAP_CONFIRM_BACK_BUTTONS = booleanPreferencesKey("swap_confirm_back_buttons")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val HAPTIC_VIBRATION_STRENGTH = floatPreferencesKey("haptic_vibration_strength")
        val UI_SOUND_VOLUME = floatPreferencesKey("ui_sound_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val HOME_MUSIC_ENABLED = booleanPreferencesKey("home_music_enabled")
        val KID_MUSIC_ENABLED = booleanPreferencesKey("kid_music_enabled")
        val KID_MUSIC_VOLUME = floatPreferencesKey("kid_music_volume")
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
        val COMPANION_TELEMETRY_BAR_ENABLED = booleanPreferencesKey("companion_telemetry_bar_enabled")
        val COMPANION_TELEMETRY_SHOW_TEMP = booleanPreferencesKey("companion_telemetry_show_temp")
        val COMPANION_TELEMETRY_SHOW_FAN = booleanPreferencesKey("companion_telemetry_show_fan")
        val COMPANION_TELEMETRY_SHOW_CPU = booleanPreferencesKey("companion_telemetry_show_cpu")
        val COMPANION_TELEMETRY_SHOW_GPU = booleanPreferencesKey("companion_telemetry_show_gpu")
        val COMPANION_TELEMETRY_SHOW_POWER = booleanPreferencesKey("companion_telemetry_show_power")
        val COMPANION_TELEMETRY_SHOW_RAM = booleanPreferencesKey("companion_telemetry_show_ram")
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
        val BOTTOM_DOCK_ENABLED = booleanPreferencesKey("bottom_dock_enabled")
        val AUTO_HIDE_BOTTOM_DOCK = booleanPreferencesKey("auto_hide_bottom_dock")
        val BOTTOM_DOCK_SLOT_COUNT = intPreferencesKey("bottom_dock_slot_count")
        val BOTTOM_DOCK_PACKAGES = stringPreferencesKey("bottom_dock_packages")
        val ACTIVE_CHILD_PROFILE_INDEX = intPreferencesKey("active_child_profile_index")
        val CHILD_PROFILES_JSON = stringPreferencesKey("child_profiles_json")
        val CHILD_AUTO_MIDNIGHT_RESET_ENABLED = booleanPreferencesKey("child_auto_midnight_reset_enabled")
        val PARENT_PIN_HASH = stringPreferencesKey("parent_pin_hash")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_COOLDOWN_UNTIL_MS = longPreferencesKey("pin_cooldown_until_ms")
        val GUEST_MODE_LOCKED = booleanPreferencesKey("guest_mode_locked")
        val CONSOLE_BROWSE_MEMORY = stringPreferencesKey("console_browse_memory")
        val LAUNCH_ZOOM_ANIMATION_ENABLED = booleanPreferencesKey("launch_zoom_animation_enabled")
        val HOME_MUSIC_SOURCE = stringPreferencesKey("home_music_source")
        val CUSTOM_MUSIC_FOLDER_PATH = stringPreferencesKey("custom_music_folder_path")
        val AMOLED_SAVER_TIMEOUT_MINUTES = intPreferencesKey("amoled_saver_timeout_minutes")
        val NIGHT_MODE_DIM_ENABLED = booleanPreferencesKey("night_mode_dim_enabled")
        val SESSION_BREAK_TIMER_MINUTES = intPreferencesKey("session_break_timer_minutes")
        val SAVE_VAULT_FOLDERS_CSV = stringPreferencesKey("save_vault_folders_csv")
        val LAST_FOLDER_DELTA_FINGERPRINT = stringPreferencesKey("last_folder_delta_fingerprint")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

        val SECRET_KEYS: List<Preferences.Key<String>> = listOf(
            STEAM_GRID_DB_KEY,
            SCREEN_SCRAPER_PASS,
            ROMM_PASSWORD,
            ROMM_API_TOKEN,
            ROMM_ACCESS_TOKEN,
            ROMM_REFRESH_TOKEN,
            RA_WEB_API_KEY,
            PARENT_PIN_HASH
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
            secondaryRomRootPath = prefs[Keys.SECONDARY_ROM_ROOT_PATH],
            secondaryRomRootTreeUri = prefs[Keys.SECONDARY_ROM_ROOT_TREE_URI],
            rommDownloadTargetSlot = (prefs[Keys.ROMM_DOWNLOAD_TARGET_SLOT] ?: 1).coerceIn(1, 2),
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
            confirmGameSwitch = prefs[Keys.CONFIRM_GAME_SWITCH] ?: true,
            buttonGlyphStyle = prefs[Keys.BUTTON_GLYPH_STYLE]?.let {
                runCatching { ButtonGlyphStyle.valueOf(it) }.getOrNull()
            } ?: ButtonGlyphStyle.XBOX,
            buttonGlyphGeneration = run {
                val style = prefs[Keys.BUTTON_GLYPH_STYLE]?.let {
                    runCatching { ButtonGlyphStyle.valueOf(it) }.getOrNull()
                } ?: ButtonGlyphStyle.XBOX
                val rawGen = prefs[Keys.BUTTON_GLYPH_GENERATION]?.let {
                    runCatching { ButtonGlyphGeneration.valueOf(it) }.getOrNull()
                }
                ButtonGlyphGeneration.resolveFor(style, rawGen)
            },
            swapConfirmBackButtons = prefs[Keys.SWAP_CONFIRM_BACK_BUTTONS] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            hapticVibrationStrength = (prefs[Keys.HAPTIC_VIBRATION_STRENGTH] ?: DEFAULT_HAPTIC_VIBRATION_STRENGTH).coerceIn(0f, 1f),
            uiSoundVolume = (prefs[Keys.UI_SOUND_VOLUME] ?: DEFAULT_UI_SOUND_VOLUME).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: DEFAULT_MUSIC_VOLUME).coerceIn(0f, 1f),
            homeMusicEnabled = prefs[Keys.HOME_MUSIC_ENABLED] ?: DEFAULT_HOME_MUSIC_ENABLED,
            kidMusicEnabled = prefs[Keys.KID_MUSIC_ENABLED] ?: DEFAULT_KID_MUSIC_ENABLED,
            kidMusicVolume = (prefs[Keys.KID_MUSIC_VOLUME] ?: DEFAULT_KID_MUSIC_VOLUME).coerceIn(0f, 1f),
            analogDeadzone = (prefs[Keys.ANALOG_DEADZONE] ?: 0.55f).coerceIn(0.20f, 0.85f),
            dynamicAccentEnabled = prefs[Keys.DYNAMIC_ACCENT_ENABLED] ?: true,
            fixedAccentHex = prefs[Keys.FIXED_ACCENT_HEX] ?: "AUTO",
            autoImportLocalMedia = prefs[Keys.AUTO_IMPORT_LOCAL_MEDIA] ?: true,
            steamGridDbApiKey = readSecret(creds, prefs, Keys.STEAM_GRID_DB_KEY),
            screenScraperUser = prefs[Keys.SCREEN_SCRAPER_USER] ?: "",
            screenScraperPassword = readSecret(creds, prefs, Keys.SCREEN_SCRAPER_PASS),
            homeLauncherEnabled = prefs[Keys.HOME_LAUNCHER_ENABLED] ?: false,
            deckCompactListMode = prefs[Keys.DECK_COMPACT_LIST_MODE] ?: false,
            showHiddenGames = prefs[Keys.SHOW_HIDDEN_GAMES] ?: false,
            companionDimOled = prefs[Keys.COMPANION_DIM_OLED] ?: false,
            companionTelemetryBarEnabled = prefs[Keys.COMPANION_TELEMETRY_BAR_ENABLED] ?: true,
            companionTelemetryShowTemp = prefs[Keys.COMPANION_TELEMETRY_SHOW_TEMP] ?: true,
            companionTelemetryShowFan = prefs[Keys.COMPANION_TELEMETRY_SHOW_FAN] ?: true,
            companionTelemetryShowCpu = prefs[Keys.COMPANION_TELEMETRY_SHOW_CPU] ?: true,
            companionTelemetryShowGpu = prefs[Keys.COMPANION_TELEMETRY_SHOW_GPU] ?: true,
            companionTelemetryShowPower = prefs[Keys.COMPANION_TELEMETRY_SHOW_POWER] ?: true,
            companionTelemetryShowRam = prefs[Keys.COMPANION_TELEMETRY_SHOW_RAM] ?: true,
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
            bottomDockEnabled = prefs[Keys.BOTTOM_DOCK_ENABLED] ?: true,
            autoHideBottomDock = prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] ?: true,
            bottomDockSlotCount = normalizeBottomDockSlotCount(
                prefs[Keys.BOTTOM_DOCK_SLOT_COUNT] ?: DEFAULT_BOTTOM_DOCK_SLOT_COUNT
            ),
            bottomDockPackages = parseBottomDockSlots(
                encoded = prefs[Keys.BOTTOM_DOCK_PACKAGES],
                slotCount = MAX_BOTTOM_DOCK_SLOT_COUNT
            ),
            activeChildProfileIndex = (prefs[Keys.ACTIVE_CHILD_PROFILE_INDEX] ?: -1)
                .let { if (it in 0 until MAX_CHILD_PROFILES) it else -1 },
            childProfiles = decodeChildProfiles(prefs[Keys.CHILD_PROFILES_JSON]),
            childAutoMidnightResetEnabled = prefs[Keys.CHILD_AUTO_MIDNIGHT_RESET_ENABLED] ?: true,
            hasParentPin = readSecret(creds, prefs, Keys.PARENT_PIN_HASH).isNotBlank(),
            pinFailedAttempts = (prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0).coerceAtLeast(0),
            pinCooldownUntilEpochMs = (prefs[Keys.PIN_COOLDOWN_UNTIL_MS] ?: 0L).coerceAtLeast(0L),
            guestModeLocked = prefs[Keys.GUEST_MODE_LOCKED] ?: false,
            consoleBrowseMemory = parseConsoleBrowseMemoryMap(prefs[Keys.CONSOLE_BROWSE_MEMORY]),
            launchZoomAnimationEnabled = prefs[Keys.LAUNCH_ZOOM_ANIMATION_ENABLED] ?: true,
            homeMusicSource = HomeMusicSource.fromRaw(prefs[Keys.HOME_MUSIC_SOURCE]),
            customMusicFolderPath = prefs[Keys.CUSTOM_MUSIC_FOLDER_PATH]?.takeIf { it.isNotBlank() },
            amoledSaverTimeoutMinutes = (prefs[Keys.AMOLED_SAVER_TIMEOUT_MINUTES] ?: 5)
                .let { if (it in setOf(0, 3, 5, 10)) it else 5 },
            nightModeDimEnabled = prefs[Keys.NIGHT_MODE_DIM_ENABLED] ?: false,
            sessionBreakTimerMinutes = (prefs[Keys.SESSION_BREAK_TIMER_MINUTES] ?: 0)
                .let { if (it in setOf(0, 30, 45, 60, 90)) it else 0 },
            saveVaultFoldersCsv = prefs[Keys.SAVE_VAULT_FOLDERS_CSV] ?: "",
            lastFolderDeltaFingerprint = prefs[Keys.LAST_FOLDER_DELTA_FINGERPRINT] ?: "",
            onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false
        )
    }

    suspend fun setRomRoot(path: String?, treeUri: String?) {
        context.dataStore.edit { prefs ->
            if (path != null) prefs[Keys.ROM_ROOT_PATH] = path else prefs.remove(Keys.ROM_ROOT_PATH)
            if (treeUri != null) prefs[Keys.ROM_ROOT_TREE_URI] = treeUri else prefs.remove(Keys.ROM_ROOT_TREE_URI)
        }
    }

    suspend fun setSecondaryRomRoot(path: String?, treeUri: String?) {
        context.dataStore.edit { prefs ->
            val hasPath = !path.isNullOrBlank()
            val hasUri = !treeUri.isNullOrBlank()
            if (hasPath) prefs[Keys.SECONDARY_ROM_ROOT_PATH] = path!! else prefs.remove(Keys.SECONDARY_ROM_ROOT_PATH)
            if (hasUri) prefs[Keys.SECONDARY_ROM_ROOT_TREE_URI] = treeUri!! else prefs.remove(Keys.SECONDARY_ROM_ROOT_TREE_URI)
            if (!hasPath && !hasUri) {
                prefs[Keys.ROMM_DOWNLOAD_TARGET_SLOT] = 1
            }
        }
    }

    suspend fun setRommDownloadTargetSlot(slot: Int) {
        context.dataStore.edit { it[Keys.ROMM_DOWNLOAD_TARGET_SLOT] = slot.coerceIn(1, 2) }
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

    suspend fun setConfirmGameSwitch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_GAME_SWITCH] = enabled }
    }

    suspend fun setButtonGlyphStyle(style: ButtonGlyphStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUTTON_GLYPH_STYLE] = style.name
            val currentGen = prefs[Keys.BUTTON_GLYPH_GENERATION]?.let {
                runCatching { ButtonGlyphGeneration.valueOf(it) }.getOrNull()
            }
            if (currentGen == null || currentGen.style != style) {
                prefs[Keys.BUTTON_GLYPH_GENERATION] = ButtonGlyphGeneration.defaultFor(style).name
            }
        }
    }

    suspend fun setButtonGlyphGeneration(generation: ButtonGlyphGeneration) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUTTON_GLYPH_STYLE] = generation.style.name
            prefs[Keys.BUTTON_GLYPH_GENERATION] = generation.name
        }
    }

    suspend fun setSwapConfirmBackButtons(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SWAP_CONFIRM_BACK_BUTTONS] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setHapticVibrationStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        context.dataStore.edit {
            it[Keys.HAPTIC_VIBRATION_STRENGTH] = clamped
            it[Keys.HAPTIC_FEEDBACK_ENABLED] = clamped > 0.005f
        }
    }

    suspend fun setUiSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        context.dataStore.edit { it[Keys.UI_SOUND_VOLUME] = clamped }
    }

    suspend fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        context.dataStore.edit { it[Keys.MUSIC_VOLUME] = clamped }
    }

    suspend fun setHomeMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HOME_MUSIC_ENABLED] = enabled }
    }

    suspend fun setKidMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KID_MUSIC_ENABLED] = enabled }
    }

    suspend fun setKidMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        context.dataStore.edit { it[Keys.KID_MUSIC_VOLUME] = clamped }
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

    suspend fun setCompanionTelemetryBarEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPANION_TELEMETRY_BAR_ENABLED] = enabled }
    }

    suspend fun setCompanionTelemetryMetricEnabled(metric: CompanionTelemetryMetric, enabled: Boolean) {
        val key = when (metric) {
            CompanionTelemetryMetric.TEMP -> Keys.COMPANION_TELEMETRY_SHOW_TEMP
            CompanionTelemetryMetric.FAN -> Keys.COMPANION_TELEMETRY_SHOW_FAN
            CompanionTelemetryMetric.CPU -> Keys.COMPANION_TELEMETRY_SHOW_CPU
            CompanionTelemetryMetric.GPU -> Keys.COMPANION_TELEMETRY_SHOW_GPU
            CompanionTelemetryMetric.POWER -> Keys.COMPANION_TELEMETRY_SHOW_POWER
            CompanionTelemetryMetric.RAM -> Keys.COMPANION_TELEMETRY_SHOW_RAM
        }
        context.dataStore.edit { it[key] = enabled }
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

    suspend fun setBottomDockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BOTTOM_DOCK_ENABLED] = enabled }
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

    suspend fun setParentPin(pin: String) {
        val hashed = ParentalPinHasher.hashPin(pin)
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PARENT_PIN_HASH)
            prefs.remove(Keys.PIN_FAILED_ATTEMPTS)
            prefs.remove(Keys.PIN_COOLDOWN_UNTIL_MS)
        }
        context.credentialsDataStore.edit { creds ->
            creds.putEncryptedSecret(Keys.PARENT_PIN_HASH, hashed)
        }
    }

    suspend fun clearParentPin() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PARENT_PIN_HASH)
            prefs.remove(Keys.PIN_FAILED_ATTEMPTS)
            prefs.remove(Keys.PIN_COOLDOWN_UNTIL_MS)
            prefs[Keys.ACTIVE_CHILD_PROFILE_INDEX] = -1
        }
        context.credentialsDataStore.edit { creds ->
            creds.remove(Keys.PARENT_PIN_HASH)
        }
    }

    suspend fun verifyParentPin(
        candidatePin: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PinVerifyOutcome {
        val prefsSnap = context.dataStore.data.first()
        val credsSnap = context.credentialsDataStore.data.first()
        val storedHash = readSecret(credsSnap, prefsSnap, Keys.PARENT_PIN_HASH)
        if (storedHash.isBlank()) return PinVerifyOutcome.NoPinConfigured

        val cooldownUntil = prefsSnap[Keys.PIN_COOLDOWN_UNTIL_MS] ?: 0L
        if (cooldownUntil > nowEpochMs) {
            val secs = ((cooldownUntil - nowEpochMs + 999L) / 1000L).toInt().coerceAtLeast(1)
            return PinVerifyOutcome.CooldownLocked(secs)
        }

        if (ParentalPinHasher.verifyPin(candidatePin, storedHash)) {
            context.dataStore.edit { prefs ->
                prefs.remove(Keys.PIN_FAILED_ATTEMPTS)
                prefs.remove(Keys.PIN_COOLDOWN_UNTIL_MS)
            }
            return PinVerifyOutcome.Success
        }

        val previousFailures = if (cooldownUntil in 1L..nowEpochMs) {
            0
        } else {
            (prefsSnap[Keys.PIN_FAILED_ATTEMPTS] ?: 0).coerceAtLeast(0)
        }
        val nextFailures = previousFailures + 1
        return if (nextFailures >= ParentalPinHasher.MAX_FAILED_ATTEMPTS) {
            val lockUntil = nowEpochMs + ParentalPinHasher.COOLDOWN_DURATION_MS
            context.dataStore.edit { prefs ->
                prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
                prefs[Keys.PIN_COOLDOWN_UNTIL_MS] = lockUntil
            }
            PinVerifyOutcome.CooldownLocked((ParentalPinHasher.COOLDOWN_DURATION_MS / 1000L).toInt())
        } else {
            context.dataStore.edit { prefs ->
                prefs[Keys.PIN_FAILED_ATTEMPTS] = nextFailures
            }
            PinVerifyOutcome.InvalidPin(ParentalPinHasher.MAX_FAILED_ATTEMPTS - nextFailures)
        }
    }

    suspend fun setActiveChildProfileIndex(profileIndex: Int) {
        val normalized = if (profileIndex in 0 until MAX_CHILD_PROFILES) profileIndex else -1
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CHILD_PROFILE_INDEX] = normalized
            if (normalized >= 0) {
                val autoMidnight = prefs[Keys.CHILD_AUTO_MIDNIGHT_RESET_ENABLED] ?: true
                val todayEpochDay = java.time.LocalDate.now().toEpochDay()
                val decoded = decodeChildProfiles(prefs[Keys.CHILD_PROFILES_JSON])
                val (afterMidnight, midnightChanged) = applyMidnightPlaytimeResetIfNeeded(
                    profiles = decoded,
                    autoMidnightResetEnabled = autoMidnight,
                    currentEpochDay = todayEpochDay
                )
                val profiles = afterMidnight.toMutableList()
                val target = profiles.getOrNull(normalized)
                if (target != null && target.hasPlaytimeLimit && target.lastResetEpochDay == 0L && target.remainingSeconds <= 0L) {
                    profiles[normalized] = target.copy(
                        remainingSeconds = target.playtimeLimitMinutes * 60L,
                        lastResetEpochDay = todayEpochDay
                    )
                    prefs[Keys.CHILD_PROFILES_JSON] = encodeChildProfiles(profiles)
                } else if (midnightChanged) {
                    prefs[Keys.CHILD_PROFILES_JSON] = encodeChildProfiles(profiles)
                }
            }
        }
    }

    suspend fun setChildAutoMidnightResetEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHILD_AUTO_MIDNIGHT_RESET_ENABLED] = enabled }
    }

    suspend fun updateChildProfile(
        profileIndex: Int,
        transform: (ChildProfileConfig) -> ChildProfileConfig
    ) {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
        context.dataStore.edit { prefs ->
            val current = decodeChildProfiles(prefs[Keys.CHILD_PROFILES_JSON]).toMutableList()
            val existing = current.getOrNull(profileIndex) ?: return@edit
            current[profileIndex] = transform(existing).copy(index = profileIndex)
            prefs[Keys.CHILD_PROFILES_JSON] = encodeChildProfiles(current)
        }
    }

    suspend fun setChildProfiles(profiles: List<ChildProfileConfig>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CHILD_PROFILES_JSON] = encodeChildProfiles(profiles)
        }
    }

    suspend fun setGuestModeLocked(locked: Boolean) {
        context.dataStore.edit { it[Keys.GUEST_MODE_LOCKED] = locked }
    }

    suspend fun updateConsoleBrowseMemory(
        consoleId: String,
        layoutModeName: String? = null,
        sortOrderName: String? = null
    ) {
        val cleanId = consoleId.trim()
        if (cleanId.isEmpty()) return
        context.dataStore.edit { prefs ->
            val map = parseConsoleBrowseMemoryMap(prefs[Keys.CONSOLE_BROWSE_MEMORY]).toMutableMap()
            val prev = map[cleanId] ?: ConsoleBrowseMemory()
            val updated = ConsoleBrowseMemory(
                layoutModeName = layoutModeName ?: prev.layoutModeName,
                sortOrderName = sortOrderName ?: prev.sortOrderName
            )
            map[cleanId] = updated
            prefs[Keys.CONSOLE_BROWSE_MEMORY] = encodeConsoleBrowseMemoryMap(map)
        }
    }

    suspend fun setLaunchZoomAnimationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LAUNCH_ZOOM_ANIMATION_ENABLED] = enabled }
    }

    suspend fun setHomeMusicSource(source: HomeMusicSource) {
        context.dataStore.edit { it[Keys.HOME_MUSIC_SOURCE] = source.name }
    }

    suspend fun setCustomMusicFolderPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (!path.isNullOrBlank()) {
                prefs[Keys.CUSTOM_MUSIC_FOLDER_PATH] = path.trim()
            } else {
                prefs.remove(Keys.CUSTOM_MUSIC_FOLDER_PATH)
            }
        }
    }

    suspend fun setAmoledSaverTimeoutMinutes(minutes: Int) {
        val safe = if (minutes in setOf(0, 3, 5, 10)) minutes else 5
        context.dataStore.edit { it[Keys.AMOLED_SAVER_TIMEOUT_MINUTES] = safe }
    }

    suspend fun setNightModeDimEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NIGHT_MODE_DIM_ENABLED] = enabled }
    }

    suspend fun setSessionBreakTimerMinutes(minutes: Int) {
        val safe = if (minutes in setOf(0, 30, 45, 60, 90)) minutes else 0
        context.dataStore.edit { it[Keys.SESSION_BREAK_TIMER_MINUTES] = safe }
    }

    suspend fun setSaveVaultFoldersCsv(pathsCsv: String) {
        context.dataStore.edit { it[Keys.SAVE_VAULT_FOLDERS_CSV] = pathsCsv.trim() }
    }

    suspend fun setLastFolderDeltaFingerprint(fingerprint: String) {
        context.dataStore.edit { it[Keys.LAST_FOLDER_DELTA_FINGERPRINT] = fingerprint }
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
            if (!snapshot.secondaryRomRootPath.isNullOrBlank()) {
                prefs[Keys.SECONDARY_ROM_ROOT_PATH] = snapshot.secondaryRomRootPath
            } else {
                prefs.remove(Keys.SECONDARY_ROM_ROOT_PATH)
                prefs.remove(Keys.SECONDARY_ROM_ROOT_TREE_URI)
            }
            prefs[Keys.ROMM_DOWNLOAD_TARGET_SLOT] =
                if (snapshot.rommDownloadTargetSlot == 2 && !snapshot.secondaryRomRootPath.isNullOrBlank()) 2 else 1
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
            prefs[Keys.CONFIRM_GAME_SWITCH] = snapshot.confirmGameSwitch
            val restoredStyle = runCatching { ButtonGlyphStyle.valueOf(snapshot.buttonGlyphStyle) }
                .getOrDefault(ButtonGlyphStyle.XBOX)
            val restoredGeneration = snapshot.buttonGlyphGeneration
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { ButtonGlyphGeneration.valueOf(it) }.getOrNull() }
                .let { ButtonGlyphGeneration.resolveFor(restoredStyle, it) }
            prefs[Keys.BUTTON_GLYPH_STYLE] = restoredStyle.name
            prefs[Keys.BUTTON_GLYPH_GENERATION] = restoredGeneration.name
            prefs[Keys.SWAP_CONFIRM_BACK_BUTTONS] = snapshot.swapConfirmBackButtons
            prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = snapshot.hapticFeedbackEnabled
            prefs[Keys.HAPTIC_VIBRATION_STRENGTH] = snapshot.hapticVibrationStrength.coerceIn(0f, 1f)
            prefs[Keys.UI_SOUND_VOLUME] = snapshot.uiSoundVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOLUME] = snapshot.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.HOME_MUSIC_ENABLED] = snapshot.homeMusicEnabled
            prefs[Keys.KID_MUSIC_ENABLED] = snapshot.kidMusicEnabled
            prefs[Keys.KID_MUSIC_VOLUME] = snapshot.kidMusicVolume.coerceIn(0f, 1f)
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
            prefs[Keys.COMPANION_TELEMETRY_BAR_ENABLED] = snapshot.companionTelemetryBarEnabled
            prefs[Keys.COMPANION_TELEMETRY_SHOW_TEMP] = snapshot.companionTelemetryShowTemp
            prefs[Keys.COMPANION_TELEMETRY_SHOW_FAN] = snapshot.companionTelemetryShowFan
            prefs[Keys.COMPANION_TELEMETRY_SHOW_CPU] = snapshot.companionTelemetryShowCpu
            prefs[Keys.COMPANION_TELEMETRY_SHOW_GPU] = snapshot.companionTelemetryShowGpu
            prefs[Keys.COMPANION_TELEMETRY_SHOW_POWER] = snapshot.companionTelemetryShowPower
            prefs[Keys.COMPANION_TELEMETRY_SHOW_RAM] = snapshot.companionTelemetryShowRam
            prefs[Keys.ROMM_SERVER_URL] = snapshot.rommServerUrl
            prefs[Keys.ROMM_AUTH_MODE] = runCatching { RommAuthMode.valueOf(snapshot.rommAuthMode).name }
                .getOrDefault(RommAuthMode.CREDENTIALS.name)
            prefs[Keys.ROMM_USERNAME] = snapshot.rommUsername
            prefs[Keys.ROMM_AUTO_SCRAPE_AFTER_DOWNLOAD] = snapshot.rommAutoScrapeAfterDownload
            prefs[Keys.RA_USERNAME] = snapshot.raUsername
            prefs[Keys.BOTTOM_DOCK_ENABLED] = snapshot.bottomDockEnabled
            prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] = snapshot.autoHideBottomDock
            prefs[Keys.BOTTOM_DOCK_SLOT_COUNT] = normalizeBottomDockSlotCount(snapshot.bottomDockSlotCount)
            prefs[Keys.BOTTOM_DOCK_PACKAGES] = encodeBottomDockSlots(snapshot.bottomDockPackages, MAX_BOTTOM_DOCK_SLOT_COUNT)
            if (snapshot.childProfiles.isNotEmpty()) {
                prefs[Keys.CHILD_PROFILES_JSON] = encodeChildProfiles(snapshot.childProfiles)
            }
            prefs[Keys.CHILD_AUTO_MIDNIGHT_RESET_ENABLED] = snapshot.childAutoMidnightResetEnabled
            if (snapshot.consoleBrowseMemoryEncoded.isNotBlank()) {
                prefs[Keys.CONSOLE_BROWSE_MEMORY] = snapshot.consoleBrowseMemoryEncoded
            }
            prefs[Keys.LAUNCH_ZOOM_ANIMATION_ENABLED] = snapshot.launchZoomAnimationEnabled
            prefs[Keys.HOME_MUSIC_SOURCE] = HomeMusicSource.fromRaw(snapshot.homeMusicSource).name
            if (!snapshot.customMusicFolderPath.isNullOrBlank()) {
                prefs[Keys.CUSTOM_MUSIC_FOLDER_PATH] = snapshot.customMusicFolderPath
            } else {
                prefs.remove(Keys.CUSTOM_MUSIC_FOLDER_PATH)
            }
            prefs[Keys.AMOLED_SAVER_TIMEOUT_MINUTES] =
                if (snapshot.amoledSaverTimeoutMinutes in setOf(0, 3, 5, 10)) snapshot.amoledSaverTimeoutMinutes else 5
            prefs[Keys.NIGHT_MODE_DIM_ENABLED] = snapshot.nightModeDimEnabled
            prefs[Keys.SESSION_BREAK_TIMER_MINUTES] =
                if (snapshot.sessionBreakTimerMinutes in setOf(0, 30, 45, 60, 90)) snapshot.sessionBreakTimerMinutes else 0
            prefs[Keys.SAVE_VAULT_FOLDERS_CSV] = snapshot.saveVaultFoldersCsv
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
            prefs[Keys.FIXED_ACCENT_HEX] = "AUTO"
            prefs[Keys.DECK_COMPACT_LIST_MODE] = false
            prefs[Keys.COMPANION_DIM_OLED] = false
            prefs[Keys.COMPANION_TELEMETRY_BAR_ENABLED] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_TEMP] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_FAN] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_CPU] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_GPU] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_POWER] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_RAM] = true
            prefs[Keys.BOTTOM_DOCK_ENABLED] = true
            prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] = true
            prefs[Keys.BOTTOM_DOCK_SLOT_COUNT] = DEFAULT_BOTTOM_DOCK_SLOT_COUNT
        }
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    suspend fun resetWizardFactoryDefaults() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ROM_ROOT_PATH] = "/storage/emulated/0/Infinity FE/ROMs"
            prefs.remove(Keys.ROM_ROOT_TREE_URI)
            prefs.remove(Keys.SECONDARY_ROM_ROOT_PATH)
            prefs.remove(Keys.SECONDARY_ROM_ROOT_TREE_URI)
            prefs[Keys.ROMM_DOWNLOAD_TARGET_SLOT] = 1
            prefs[Keys.MEDIA_ROOT_PATH] = "/storage/emulated/0/Infinity FE/Media"
            prefs.remove(Keys.MEDIA_ROOT_TREE_URI)
            prefs[Keys.SCREEN_MODE] = ScreenMode.AUTO_DUAL.name
            prefs[Keys.IS_SCREEN_SWAPPED] = false
            prefs[Keys.COMPANION_TELEMETRY_BAR_ENABLED] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_TEMP] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_FAN] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_CPU] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_GPU] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_POWER] = true
            prefs[Keys.COMPANION_TELEMETRY_SHOW_RAM] = true
            prefs[Keys.BOTTOM_DOCK_ENABLED] = true
            prefs[Keys.AUTO_HIDE_BOTTOM_DOCK] = true
            prefs[Keys.ONBOARDING_COMPLETE] = false
        }
    }
}
