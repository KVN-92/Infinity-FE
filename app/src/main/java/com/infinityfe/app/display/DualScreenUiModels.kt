package com.infinityfe.app.display

import com.infinityfe.app.emulator.LaunchFailureKind
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.emulator.RomVerificationReport
import com.infinityfe.app.session.PlaytimePolicy

enum class FrontendSection(val label: String, val shortLabel: String) {
    LOCAL_LIBRARY("Local Library", "Library"),
    ROMM_SERVER("RomM Server", "RomM"),
    RETRO_ACHIEVEMENTS("RetroAchievements", "Achievements"),
    DOWNLOADS("Downloads", "Downloads"),
    SETTINGS("Settings", "Settings")
}

enum class GameSortOrder(val label: String) {
    TITLE_ASC("Title A–Z"),
    TITLE_DESC("Title Z–A"),
    RECENTLY_PLAYED("Recently Played"),
    RECENTLY_ADDED("Recently Added"),
    MOST_PLAYED("Most Played"),
    RELEASE_DATE("Release Date");

    companion object {
        val L3_CYCLE: List<GameSortOrder> = listOf(
            TITLE_ASC,
            TITLE_DESC,
            RECENTLY_PLAYED,
            RECENTLY_ADDED,
            RELEASE_DATE
        )

        fun nextInL3Cycle(current: GameSortOrder): GameSortOrder {
            val idx = L3_CYCLE.indexOf(current)
            return if (idx < 0) TITLE_ASC else L3_CYCLE[(idx + 1) % L3_CYCLE.size]
        }
    }
}

enum class GameBrowseLayoutMode(val label: String) {
    COVERFLOW_3D("3D Stage"),
    POSTER_GRID("Grid"),
    COMPACT_LIST("List")
}

data class LaunchFallbackState(
    val gameId: Long,
    val gameTitle: String,
    val platformId: String,
    val platformName: String,
    val failureKind: LaunchFailureKind,
    val failureReason: String,
    val missingPackage: String? = null,
    val missingEmulatorName: String? = null,
    val fallbackCandidates: List<ResolvedEmulator> = emptyList(),
    val romVerification: RomVerificationReport? = null
)

data class SuspendedEmulatorSession(
    val gameId: Long,
    val gameTitle: String,
    val platformId: String,
    val platformName: String,
    val profileId: String,
    val emulatorName: String,
    val packageName: String,
    val isRetroArch: Boolean,
    val corePath: String? = null,
    val emulatorUsesDualScreen: Boolean = false,
    val launchedAtWallMs: Long = 0L,
    val launchedAtElapsedMs: Long = 0L
)

data class GameSwitchPromptState(
    val suspendedSession: SuspendedEmulatorSession,
    val nextGameId: Long,
    val nextGameTitle: String,
    val nextPlatformId: String,
    val nextPlatformName: String,
    val nextEmulatorName: String,
    val explicitProfileOverrideId: String? = null
)

data class ActiveGameSession(
    val gameId: Long,
    val title: String,
    val platformId: String,
    val platformName: String,
    val coverArtPath: String?,
    val heroArtPath: String?,
    val notes: String,
    val startedAtMs: Long,
    val emulatorName: String,
    val emulatorUsesDualScreen: Boolean,
    val startedElapsedMs: Long = startedAtMs,
    val accumulatedActiveSeconds: Long = 0L,
    val isPaused: Boolean = false,
    val lastResumedWallMs: Long = startedAtMs,
    val lastResumedElapsedMs: Long = startedAtMs,
    val childProfileIndex: Int = -1,
    val androidPackageName: String? = null
) {
    fun currentActiveSeconds(
        nowElapsedMs: Long,
        nowWallMs: Long = nowElapsedMs
    ): Long {
        return PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = accumulatedActiveSeconds,
            isPaused = isPaused,
            lastElapsedMs = lastResumedElapsedMs,
            nowElapsedMs = nowElapsedMs,
            lastWallMs = lastResumedWallMs,
            nowWallMs = nowWallMs
        ).totalSeconds
    }
}

data class CompletedSession(
    val gameId: Long,
    val title: String,
    val elapsedSeconds: Long,
    val platformId: String = "",
    val platformName: String = "",
    val startedAtMs: Long = 0L,
    val childProfileIndex: Int = -1,
    val androidPackageName: String? = null
)

enum class InputMode {
    CONTROLLER,
    TOUCH
}

enum class SettingsControlKind {
    ACTION,
    TOGGLE,
    STEPPER,
    TEXT_FIELD,
    INFO
}

data class FocusedSettingsItemMeta(
    val key: String,
    val title: String,
    val description: String = "",
    val currentValue: String = "",
    val kind: SettingsControlKind = SettingsControlKind.ACTION,
    val confirmLabel: String? = null,
    val secondaryLabel: String? = null,
    val optionsLabel: String? = null,
    val hint: String? = null,
    val fieldId: String? = null,
    val accentHex: String? = null,
    val deadzoneFraction: Float? = null,
    val opensSubpage: Boolean = false,
    val hasHorizontalLeftNeighbor: Boolean = false,
    val hasHorizontalRightNeighbor: Boolean = false
)

enum class PageOptionsMenuKind {
    LOCAL_LIBRARY,
    ROMM,
    RETRO_ACHIEVEMENTS,
    DOWNLOADS,
    ANDROID_FOLDER,
    SETTINGS
}

enum class ModalGamepadCommand {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    BACK,
    SECONDARY,
    OPTIONS,
    PREV_TAB,
    NEXT_TAB
}

enum class FavoriteHoldPhase {
    HOLDING,
    COMPLETED
}

data class FavoriteHoldOverlayState(
    val gameId: Long,
    val gameTitle: String,
    val isFavoriting: Boolean,
    val phase: FavoriteHoldPhase,
    val progress: Float,
    val completionNonce: Int = 0
)

sealed interface EmulatorPickerTarget {
    data class Platform(val platformId: String) : EmulatorPickerTarget
    data class Game(val gameId: Long) : EmulatorPickerTarget
}

enum class WizardTransitionPhase {
    NONE,
    INTRO,
    OUTRO
}

data class LaunchIgnitionOverlayState(
    val gameId: Long,
    val title: String,
    val platformName: String,
    val coverArtPath: String?,
    val accentHex: String
)

sealed interface PreLaunchPromptState {
    data class LowBatteryWarning(
        val gameId: Long,
        val gameTitle: String,
        val batteryPercent: Int,
        val explicitProfileOverrideId: String? = null
    ) : PreLaunchPromptState

    data class StandaloneZipExtract(
        val gameId: Long,
        val gameTitle: String,
        val fileName: String,
        val emulatorName: String,
        val explicitProfileOverrideId: String? = null
    ) : PreLaunchPromptState

    data class MultiDiscPicker(
        val primaryGameId: Long,
        val gameTitle: String,
        val discs: List<com.infinityfe.app.data.db.MultiDiscEntry>,
        val explicitProfileOverrideId: String? = null
    ) : PreLaunchPromptState
}

enum class ParentalPinPurpose {
    SETUP_PIN,
    CHANGE_PIN,
    ENTER_CHILD_HANDOFF,
    EXIT_CHILD_MODE,
    EXTEND_TIME_LOCK,
    UNLOCK_SETTINGS,
    UNLOCK_KID_LAUNCH_ERROR_FIX
}

data class ParentalPinModalRequest(
    val purpose: ParentalPinPurpose,
    val targetProfileIndex: Int = 0,
    val errorMessage: String? = null
)

enum class KidShelfTab(val label: String) {
    ALL_GAMES("All Games"),
    FAVORITES("Favorites"),
    APPS("Apps")
}

enum class KidBrowseMode(val label: String) {
    BIG_GRID_3X2("Big Cards"),
    GIANT_CAROUSEL("Carousel")
}

data class ChildPortalTransitionState(
    val enteringChildMode: Boolean,
    val profileName: String,
    val iconKey: String,
    val accentHex: String,
    val kidWorldKey: String,
    val nonce: Int = 0
)

enum class FocusTravelDirection {
    LEFT,
    RIGHT,
    UP,
    DOWN
}

enum class ConsoleAlertKind {
    PLAYTIME_RETURN,
    LOW_BATTERY,
    CHARGING_CONNECTED,
    THERMAL_WARM
}

data class ConsoleAlertBanner(
    val kind: ConsoleAlertKind,
    val title: String,
    val detail: String,
    val nonce: Int = 0
)

data class DualScreenUiState(
    val inputMode: InputMode = InputMode.CONTROLLER,
    val activeSection: FrontendSection = FrontendSection.LOCAL_LIBRARY,
    val localLibraryViewMode: LocalLibraryViewMode = LocalLibraryViewMode.CONSOLES,
    val inConsolesFolder: Boolean = false,
    val openedConsoleCategory: ConsoleCategory? = null,
    val openedConsoleId: String? = null,
    val highlightedConsoleId: String? = null,
    val rememberedConsoleIdByTier: Map<String, String> = emptyMap(),
    val consoleBrandFilterId: String? = null,
    val rommBrandFilterId: String? = null,
    val consoleBrowseLayoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    val gameBrowseLayoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    val selectedPlatformId: String? = null,
    val selectedGameId: Long? = null,
    val selectedCollectionId: Long? = null,
    val searchQuery: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
    val recentFolderSortOverridden: Boolean = false,
    val filterRegion: String? = null,
    val filterOnlyFavorites: Boolean = false,
    val filterCompletionStatus: com.infinityfe.app.data.prefs.GameCompletionStatus? = null,
    val rommSortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
    val rommFilterRegion: String? = null,
    val rommFilterOnlyLocal: Boolean = false,
    val selectedRommBatchIds: Set<Int> = emptySet(),
    val detailModalGameId: Long? = null,
    val detailModalFocusIndex: Int = 0,
    val androidAppTab: AndroidAppFilterTab = AndroidAppFilterTab.ALL,
    val androidAppSearchQuery: String = "",
    val androidAppSortDescending: Boolean = false,
    val selectedAndroidAppPackage: String? = null,
    val highlightedRaGameId: Int? = null,
    val raGridColumns: Int = 3,
    val selectedRaAchievementId: Int? = null,
    val selectedPlannedAchievementId: Int? = null,
    val selectedSettingsCategory: SettingsCategory? = null,
    val selectedSettingsSubcategory: SettingsSubcategory? = null,
    val focusedSettingsCategory: SettingsCategory = SettingsCategory.LIBRARY,
    val settingsCategoryGridColumns: Int = 3,
    val settingsDetailFocused: Boolean = false,
    val isSettingsSearchOpen: Boolean = false,
    val settingsSearchQuery: String = "",
    val settingsSearchFocusIndex: Int = 0,
    val focusedSettingsItemIndex: Int = 0,
    val settingsDetailItemCount: Int = 0,
    val settingsActivateNonce: Int = 0,
    val settingsStepNonce: Int = 0,
    val settingsStepDelta: Int = 0,
    val settingsSecondaryNonce: Int = 0,
    val settingsOptionsNonce: Int = 0,
    val settingsJumpNonce: Int = 0,
    val settingsJumpDelta: Int = 0,
    val focusedSettingsItemMeta: FocusedSettingsItemMeta? = null,
    val rememberedDetailIndexByCategory: Map<SettingsCategory, Int> = emptyMap(),
    val rememberedDetailIndexBySubcategory: Map<SettingsSubcategory, Int> = emptyMap(),
    val settingsGridPositions: Map<Int, Pair<Int, Int>>? = null,
    val settingsGridAllowCrossRowColumnJump: Boolean = false,
    val isAdjustingSettingsControl: Boolean = false,
    val activeTextEditId: String? = null,
    val textEditCloseNonce: Int = 0,
    val pageSearchBarFocused: Boolean = false,
    val pageSearchActivateNonce: Int = 0,
    val rommLoginFocusIndex: Int = 0,
    val rommLoginItemCount: Int = 5,
    val rommLoginActivateNonce: Int = 0,
    val rommLoginStepNonce: Int = 0,
    val rommLoginAuthModeOverride: com.infinityfe.app.data.prefs.RommAuthMode? = null,
    val raLoginFocusIndex: Int = 0,
    val raLoginActivateNonce: Int = 0,
    val activePageOptionsMenu: PageOptionsMenuKind? = null,
    val pageOptionsFocusIndex: Int = 0,
    val activeOverlayModalKey: String? = null,
    val emulatorPickerTarget: EmulatorPickerTarget? = null,
    val overlayModalActionNonce: Int = 0,
    val overlayModalLastAction: ModalGamepadCommand? = null,
    val selectedDownloadTab: DownloadsFilterTab = DownloadsFilterTab.ALL,
    val selectedDownloadId: Long? = null,
    val selectedScrapeGameId: Long? = null,
    val downloadsActionFocusIndex: Int? = null,
    val pendingCompletedDownloadDeleteId: Long? = null,
    val pendingCompletedDownloadDeleteFocusIndex: Int = 0,
    val activeSession: ActiveGameSession? = null,
    val suspendedSession: SuspendedEmulatorSession? = null,
    val launchFallback: LaunchFallbackState? = null,
    val launchFallbackFocusIndex: Int = 0,
    val kidErrorParentFixAuthorized: Boolean = false,
    val gameSwitchPrompt: GameSwitchPromptState? = null,
    val gameSwitchPromptFocusIndex: Int = 2,
    val screenModeTransitionTarget: com.infinityfe.app.data.prefs.ScreenMode? = null,
    val childModeLocked: Boolean = false,
    val kidShelfTab: KidShelfTab = KidShelfTab.ALL_GAMES,
    val kidBrowseMode: KidBrowseMode = KidBrowseMode.BIG_GRID_3X2,
    val kidSelectedAppIndex: Int = 0,
    val kidMysterySpinNonce: Int = 0,
    val selectedChildSettingsTabIndex: Int = 0,
    val isKidsStatsPageOpen: Boolean = false,
    val selectedKidsStatsTab: Int = 0,
    val childAllowlistInitialProfileIndex: Int = 0,
    val childPortalTransition: ChildPortalTransitionState? = null,
    val companionOverviewShowStats: Boolean = false,
    val inGameCompanionTabIndex: Int = 0,
    val launchIgnitionOverlay: LaunchIgnitionOverlayState? = null,
    val preLaunchPrompt: PreLaunchPromptState? = null,
    val preLaunchPromptFocusIndex: Int = 0,
    val standaloneZipExtractProgressPercent: Int? = null,
    val quickCollectionPickerGameId: Long? = null,
    val rommOptionsRomId: Int? = null,
    val rommOptionsFocusIndex: Int = 0,
    val isHiddenGamesModalOpen: Boolean = false,
    val downloadCompletionToastMessage: String? = null,
    val pinModalRequest: ParentalPinModalRequest? = null,
    val isAmoledBlackoutActive: Boolean = false,
    val secondaryActivityAlive: Boolean = false,
    val secondaryActivityResumed: Boolean = false,
    val secondarySuppressedForSession: Boolean = false,
    val userDismissedSecondary: Boolean = false,
    val secondaryExternalActivityOpen: Boolean = false,
    val secondaryHiddenForBackground: Boolean = false,
    val lastExternalLaunchElapsedMs: Long = 0L,
    val externalLaunchGraceUntilElapsedMs: Long = 0L,
    val reopenSecondaryNonce: Int = 0,
    val isPageDrawerOpen: Boolean = false,
    val pageDrawerFocusIndex: Int = 0,
    val isQuickControlsOpen: Boolean = false,
    val quickControlsFocusIndex: Int = 0,
    val quickNightDimEnabled: Boolean = false,
    val quickBrightnessOverride: Float? = null,
    val quickTopBrightnessOverride: Float? = null,
    val quickBottomBrightnessOverride: Float? = null,
    val quickSystemVolumePercent: Int = 60,
    val quickTopVolumePercent: Int = 60,
    val quickBottomVolumePercent: Int = 60,
    val isQuickBrightnessExpanded: Boolean = false,
    val isQuickVolumeExpanded: Boolean = false,
    val lastFocusMoveDirection: FocusTravelDirection? = null,
    val focusMoveNonce: Int = 0,
    val consoleAlertBanner: ConsoleAlertBanner? = null,
    val isColdBootSplashVisible: Boolean = false,
    val isAppDrawerOpen: Boolean = false,
    val appDrawerControllerFocused: Boolean = false,
    val appDrawerOnPrimaryTop: Boolean = false,
    val isBottomDockEditMode: Boolean = false,
    val appDrawerSearchQuery: String = "",
    val selectedAppDrawerPackage: String? = null,
    val appDrawerActionMenuPackage: String? = null,
    val appDrawerActionMenuSlotIndex: Int? = null,
    val appDrawerActionMenuFocusIndex: Int = 0,
    val appDrawerAssigningDockSlot: Int? = null,
    val unifiedAccentColorArgb: Long = com.infinityfe.app.ui.theme.InfinityColors.DefaultAccentArgb,
    val secondaryAccentColorArgb: Long = com.infinityfe.app.ui.theme.InfinityColors.DefaultSecondaryAccentArgb,
    val dynamicAccentColorArgb: Long = com.infinityfe.app.ui.theme.InfinityColors.DefaultAccentArgb,
    val favoriteHoldOverlay: FavoriteHoldOverlayState? = null,
    val isPortraitTestMode: Boolean = false,
    val focusedEmulatorPickerTitle: String? = null,
    val focusedEmulatorPickerSubtitle: String? = null,
    val setupWizard: SetupWizardUiState = SetupWizardUiState(),
    val statusMessage: String? = null
)

enum class EsdeFolderTarget(val label: String) {
    PRIMARY("Primary Only"),
    SECONDARY("2nd Folder (SD)"),
    BOTH("Both Folders")
}

data class SetupWizardUiState(
    val currentStep: Int = 1,
    val focusedIndex: Int = 0,
    val itemCount: Int = 1,
    val gridPositions: Map<Int, Pair<Int, Int>>? = null,
    val allowCrossRowColumnJump: Boolean = false,
    val isAdjustingSlider: Boolean = false,
    val activateNonce: Int = 0,
    val stepNonce: Int = 0,
    val stepDelta: Int = 0,
    val createConsoleSubfolders: Boolean = false,
    val esdeFolderTarget: EsdeFolderTarget = EsdeFolderTarget.PRIMARY,
    val scanAndScrapeOnLaunch: Boolean = true,
    val saveConfigBackupOnLaunch: Boolean = true,
    val editingPlatformId: String? = null,
    val editingOnlineService: String? = null,
    val lastBackupSavedMessage: String? = null,
    val editedSteps: Set<Int> = emptySet(),
    val step3BaselinePermMask: Int? = null,
    val returnToFinalStepAfterBack: Boolean = false,
    val outroStartElapsedMs: Long = 0L,
    val transitionPhase: WizardTransitionPhase = WizardTransitionPhase.NONE
) {
    companion object {
        const val TOTAL_STEPS = 8
    }
}
