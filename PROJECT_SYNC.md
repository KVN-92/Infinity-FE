# PROJECT_SYNC.md — Infinity-FE Cross-Tool State Ledger

Shared source of truth between **Google Antigravity** and **Google AI Studio** via GitHub.

---

## Project Summary
- **Purpose:** Native Android gaming ROM & emulator frontend (`com.infinityfe.app`) built around 5 fundamental pages: **Local Library**, **RomM Server**, **RetroAchievements**, **Downloads**, and **Settings**.
- **Tech Stack:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`, Material 3, `material-icons-extended`), Gradle KTS (`AGP 8.7.2`, KSP `2.0.21-1.0.27`), Room `2.6.1` (DB v3 + `MIGRATION_1_2` + `MIGRATION_2_3`), DataStore Preferences `1.1.1`, Coroutines `1.9.0`, OkHttp `4.12.0`, `kotlinx.serialization` `1.7.3`, Coil `2.7.0`, Palette KTX, DocumentFile, JUnit 4 (`compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`, JVM 17).
- **Target Hardware:** Dual-AMOLED clamshell Android handhelds such as the **AYN Thor Max** (`6" 1920×1080 120Hz` top display + `3.92" 1240×1080` bottom touchscreen), with automatic **Single-Screen** fallback and **Single-Screen Split Preview**.
- **Architecture Overview:**
  - Two-activity multi-display host (`MainActivity` + `SecondaryDisplayActivity`) sharing a process-scoped manual-DI `AppContainer` instantiated in `InfinityApplication`.
  - Reactive `StateFlow` UI coordination via `DualScreenCoordinator` and `InfinityViewModel`, backed by Room (`InfinityDatabase` v3) and DataStore (`SettingsRepository`).
  - Dedicated service/storage engines: `RommClient` / `RommRepository`, `RomDownloadManager`, `RetroAchievementsClient` / `RetroAchievementsRepository` / `AchievementPlanner`, `RomScanner` / `LocalMediaImporter`, `MetadataScraperManager`, and `EmulatorLauncher`.

---

## File Map

### Root, Gradle & CI
- `build.gradle.kts` — Top-level Gradle plugin declarations (`AGP`, Kotlin, Compose, Serialization, KSP).
- `settings.gradle.kts` — Plugin/dependency repositories and `:app` module include.
- `gradle.properties` — Gradle JVM/worker memory settings (`-Xmx2048m`, max 2 workers) and AndroidX/Kotlin flags.
- `gradle/libs.versions.toml` — Version catalog for AndroidX, Compose BOM, Room, DataStore, OkHttp, Coil, Serialization, and JUnit.
- `app/build.gradle.kts` — `:app` build config (`compileSdk 35`, `minSdk 29`), `debugConfig` signing (`${rootDir}/debug.keystore`), and dependencies.
- `app/proguard-rules.pro` — Release R8/ProGuard rules.
- `app/src/main/AndroidManifest.xml` — Permissions (`INTERNET`, storage), emulator `<queries>`, `usesCleartextTraffic="true"`, `sensorLandscape`-locked activities, opt-in `HomeLauncherAlias`, and `FileProvider`.
- `.github/workflows/android-debug-apk.yml` — GitHub Actions CI workflow (`push`/`pull_request` on `main`, `workflow_dispatch`) that generates `debug.keystore` via `keytool`, builds `./gradlew assembleDebug`, and uploads `app/build/outputs/apk/debug/app-debug.apk`.
- `.gitignore` — Excludes Gradle/build caches, IDE files, and binary keystores (`debug.keystore`, `*.keystore`, `*.jks`).
- `README.md` — Project overview, 5-page summary, gamepad controls table, and build commands.
- `PROJECT_SYNC.md` — Shared cross-tool state ledger between Antigravity and AI Studio.
- `GEMINI.md` — Root agent instructions (plain Markdown) enforcing the cross-tool sync workflow.
- `.agents/rules/sync.md` — Standing Antigravity sync rules (`trigger: always_on` YAML frontmatter) mirroring `GEMINI.md`.

### App Entry & DI (`app/src/main/java/com/infinityfe/app/`)
- `InfinityApplication.kt` — `Application` subclass holding the singleton `AppContainer`.
- `AppContainer.kt` — Manual DI container wiring Room (injecting `AppFolderDao` into `AndroidAppsRepository`), repositories, display managers, RomM/RA clients, downloader, scraper, and startup session restore.
- `MainActivity.kt` — Primary display Compose host with immersive sticky landscape bars (`applyImmersiveLandscapeSystemBars`), `ProvideThorDisplayMetrics`, `dispatchKeyEvent` controller interception (key-up/repeat/trigger dedup & focus/IME clear), root-safe `OnBackPressedCallback`, SAF/permission launchers (`pickMediaRootLauncher`), touch/controller auto-switch input handling, and secondary display lifecycle management.
- `SecondaryDisplayActivity.kt` — Secondary display Compose host with immersive sticky landscape bars, `ProvideThorDisplayMetrics`, `dispatchKeyEvent` controller interception, Back/B gamepad routing via `OnBackPressedCallback`, SAF launchers (`pickMediaRootLauncher`), touch/controller input switching, and top/bottom companion roles or `InGameCompanionScreen` rendering.

### Data Layer (`app/src/main/java/com/infinityfe/app/data/`)
- `catalog/DefaultPlatforms.kt` — Seed definitions for 85 ES-DE retro/handheld/arcade/computer systems (including Nintendo Family Computer Disk System `fds`, ScreenScraper ID `106`) with full US display names, canonical ES-DE US folder slugs + legacy aliases, Libretro system names, ScreenScraper IDs, extensions, and accent colors.
- `db/Entities.kt` — Room entities (`PlatformEntity` w/ `primaryEsdeFolder()`, `GameEntity`, `CollectionEntity`, `GameCollectionCrossRef`, `CustomEmulatorEntity`, `AppPreferenceEntity`, `AppFolderEntity`, `AppFolderCrossRef`, `DownloadItemEntity`, `PlannedAchievementEntity`).
- `db/Daos.kt` — Room DAOs including `PlatformDao.syncCatalogPlatforms`, `AppFolderDao`, `DownloadDao`, and `PlannedAchievementDao`.
- `db/InfinityDatabase.kt` — Room DB v3 database definition with `MIGRATION_1_2` and `MIGRATION_2_3`.
- `prefs/SettingsRepository.kt` — DataStore-backed `AppSettings` (screen modes, ROM & Scraped Media roots via `mediaRootPath`/`mediaRootTreeUri`, sorted Consoles layout toggle, scraper keys, RomM auth/tokens, RA credentials, UI/theme prefs).
- `repository/LibraryRepository.kt` — Local platform/game/collection/custom-emulator CRUD, non-destructive catalog seeding (`syncCatalogPlatforms`), and legacy demo-entry startup cleanup.
- `repository/AndroidAppsRepository.kt` — Auto-scans Android games, builds Android Games & multi-folder custom app lists, and persists folder/favorite/hidden/pinned/display-target state.

### Display & Navigation (`app/src/main/java/com/infinityfe/app/display/`)
- `DualScreenCoordinator.kt` — Process-wide `StateFlow` coordinating `InputMode` (`CONTROLLER` / `TOUCH`), 5 `FrontendSection` pages, multi-tier Consoles folder (`Consoles -> Handheld/Home Console/Hybrid/Arcade/Computers & Ports -> Platform -> Games`), Android Games & custom folders, RA/3-level Settings focus (`selectSettingsSubcategory` menu focus & 1-step `navigateSettingsBack`), filters, and screen-swap/reopen flags.
- `SettingsStructure.kt` — Constants (`CONSOLES_FOLDER_ID`, `CUSTOM_FOLDER_PREFIX`, `EMPTY_GAMES_MESSAGE`, `ANDROID_APPS_PLATFORM_ID`), `ConsoleCategory` (including `COMPUTERS_PORTS`), `LocalLibraryViewMode`, `AndroidAppFilterTab`, `DownloadsFilterTab`, `SettingsCategory` (5), and `SettingsSubcategory` (15).
- `ThorDisplayProfile.kt` — `AynThorDisplays` hardware specs (`1920×1080` 16:9 Top `120Hz` + `1240×1080` 31:27 Bottom `60Hz`), `ThorScreenClass`, `ThorHardwareRole`, `computeThorDisplayMetrics`, `classifyThorDisplay`, and `applyImmersiveLandscapeSystemBars`.
- `DisplayTopologyManager.kt` — Live Android `DisplayManager` listener, landscape dimension normalization (`landscapeWidthPx`, `landscapeHeightPx`, `"31:27 (1.15:1)"`), and preferred secondary display resolver.
- `DeviceTelemetryMonitor.kt` — Live battery level, charging state, battery temperature, and RAM telemetry monitor.
- `HomeLauncherManager.kt` — Toggles the opt-in `HomeLauncherAlias` component and opens system Home settings.

### RomM Server & Downloads (`app/src/main/java/com/infinityfe/app/romm/`, `downloads/`)
- `romm/RommModels.kt` — Models for RomM connection config, user, platforms, ROMs, pagination, auth results, and `RommUiState`.
- `romm/RommPlatformMapper.kt` — Maps expanded ES-DE RomM platform slugs/names (including `fds` / `famicom-disk-system`) to local `PlatformEntity` profiles and canonical ES-DE folder names.
- `romm/RommClient.kt` — OkHttp + JSON client supporting OAuth2/Basic/API-token auth, `/api/users/me`, `/api/platforms`, `/api/roms`, and RFC 3986 download URLs.
- `romm/RommRepository.kt` — RomM session restoration, login/disconnect, platform/ROM pagination, search, and token refresh.
- `downloads/RomDownloadManager.kt` — Concurrent (`Semaphore(2)`) ROM downloader supporting POSIX `.part`+rename, SAF `DocumentFile`, speed/ETA metrics, cover save into the configured Scraped Media root via `MetadataScraperManager`, local DB indexing, and optional auto-scrape.

### RetroAchievements (`app/src/main/java/com/infinityfe/app/retroachievements/`)
- `RetroAchievementsModels.kt` — Models for RA user profile, game completion, Want to Play, achievements, next-unlock suggestions, badge URLs, and `RaUiState`.
- `RetroAchievementsClient.kt` — OkHttp + JSON client for `API_GetUserSummary`, `API_GetUserProfile`, `API_GetUserCompletionProgress`, `API_GetUserWantToPlayList`, and `API_GetGameInfoAndUserProgress`.
- `AchievementPlanner.kt` — Computes Missables/Progression/Easiest/High Value suggestions plus achievement filtering and sorting.
- `RetroAchievementsRepository.kt` — Combines RA API state with Room `PlannedAchievementDao`, auto-marking earned planned items completed.

### Emulators, Scanner & Scrapers (`app/src/main/java/com/infinityfe/app/emulator/`, `scanner/`, `scraper/`)
- `emulator/EmulatorModels.kt` — Launch URI modes, Intent specs, and emulator profile data classes.
- `emulator/EmulatorCatalog.kt` — Pre-configured profiles for RetroArch cores (including `fds` on FCEUmm/Mesen and expanded ES-DE systems) and 20+ standalone Android emulators.
- `emulator/EmulatorLauncher.kt` — Resolves platform/game overrides, checks installed packages, and launches Android Intents.
- `scanner/RomScanner.kt` — Scans POSIX directories and SAF document trees by platform folder aliases, resolves POSIX/SAF Scraped Media roots (`mediaRootPath` / `mediaRootTreeUri`), and indexes games into Room.
- `scanner/RomFileParser.kt` — Parses `.m3u`, `.cue`, and `.gdi` descriptors to collapse multi-disc/multi-track files.
- `scanner/RomNameParser.kt` — Extracts clean titles, regions, and revisions from ROM filenames.
- `scanner/LocalMediaImporter.kt` — Imports ES-DE/Daijisho `gamelist.xml` metadata and discovers local artwork inside configured Scraped Media roots (`mediaRootDir`) and ROM-adjacent folders.
- `scraper/ScraperModels.kt` — Models for scrape results, `ScrapeJobItem` statuses, and `ScrapeProgress`.
- `scraper/MetadataScraperManager.kt` — Orchestrates single/batch metadata scraping while tracking live per-game queue items for Downloads, and saves scraped & RomM artwork (`downloadAndSaveArtwork`) into the configured Scraped Media root (POSIX or SAF `DocumentFile`) under canonical ES-DE folders.
- `scraper/LibretroThumbnailScraper.kt` — Zero-auth cover/snap/title scraper against `thumbnails.libretro.com`.
- `scraper/SteamGridDbScraper.kt` — Optional API-key hero/logo/grid artwork scraper via SteamGridDB.
- `scraper/ScreenScraperClient.kt` — Optional credentialed metadata & media scraper via ScreenScraper.

### UI Layer (`app/src/main/java/com/infinityfe/app/ui/`)
- `viewmodel/InfinityViewModel.kt` — Combines repository and coordinator flows into `InfinityUiState`, builds `ConsoleTileInfo` tiles, extracts dynamic palettes, routes Back/B at page roots without exiting or jumping to Local Library, and exposes all actions (including `setMediaRoot` / `clearMediaRoot`).
- `InfinityHostComposables.kt` — Shared top/bottom/single/split-preview Compose hosts, side-by-side landscape `SplitPreviewHost` (using `SPLIT_PREVIEW_TOP_WEIGHT` / `SPLIT_PREVIEW_BOTTOM_WEIGHT`), two-pane `SingleScreenRootHost` detail wiring, and `ActivityCallbacks` (`onPickMediaRootTree`).
- `input/GamepadNavigation.kt` — Hardware gamepad key mapping (`allowsKeyRepeat`), Xbox/Nintendo glyphs, `AnalogStickRepeater` (`evaluateAxes` w/ analog `LT`/`RT` hysteresis & digital `L2`/`R2` 250ms deduplication), and pure-Kotlin `handleSettingsGamepadAction`.
- `theme/InfinityTheme.kt` — Pure AMOLED `#000000` color palette and Compose theme provider.
- `theme/DynamicPaletteExtractor.kt` — Extracts box-art accent colors via AndroidX Palette.
- `theme/ThorDisplayLocals.kt` — `LocalThorDisplayMetrics` and `ProvideThorDisplayMetrics` (`BoxWithConstraints` landscape metrics provider).
- `preview/ThorPreviews.kt` — `@ThorTopPreview`, `@ThorBottomPreview`, and `@ThorDualPreviews` Compose multi-previews for AYN Thor screens (`1920×1080` & `1240×1080`, `420dpi`).
- `components/CommonComponents.kt` — Non-focusable touch-only `StatusHudBar` (`LazyRow` auto-scroll + `LT`/`RT` badges in Controller mode), `LT/RT Pages` context-aware `ButtonPromptBar` (omitting Back prompts at page roots), `ConsoleCard` (with `compact` & `maxPreviewCoverHeight`), `CompactLandscapeSearchBar`, `GameCoverCard`, `PlatformRail`, and formatters.
- `components/GameDetailSheet.kt` — Landscape-aware modal dialog (two-column when `maxWidth >= 560.dp`, compact single-column fallback) for game metadata, manual media picking, notes, collections, and emulator override.
- `components/CollectionDialogs.kt` — Collection strip and create/rename/delete dialogs.
- `components/CustomEmulatorDialog.kt` — Dialog for adding/editing custom Android Intent emulator profiles.
- `screens/LocalLibraryComponents.kt` — Compact pill `LocalLibraryModeStrip`, `ConsolesCarouselView` (height+width-adaptive centered horizontal pager carousel), `GameListView` / `GameListRow`, `ConsoleHierarchyBar`, `ConsoleDetailHeaderBar`, and `ConsoleShowcaseTopContent`.
- `screens/RommServerScreen.kt` — RomM login card, platform/ROM browser, search/pagination, and top showcase/download pane.
- `screens/RetroAchievementsScreen.kt` — RA login, profile stats, My Games / Next Up Plan / Want to Play tabs, achievement badges, and planner controls.
- `screens/DownloadsScreen.kt` — Unified ROM download queue and live media scraping navigator + top inspector pane.
- `screens/SettingsScreen.kt` — Hierarchical Categories → Subcategories → Menu Detail controller navigator backed by `SettingsDetailFocusRegistry` + `rememberSettingsDetailItem` across all 15 subcategories (including focusable `OutlinedTextField`s, `BringIntoViewRequester`, `.focusProperties { canFocus = false }`, `ACTIVE` badge, ES-DE aliases, and `DISPLAY_DIAGNOSTICS`).
- `screens/ShowcaseTopScreen.kt` — Preset 1 top showcase UI switching across all 5 pages (`isCompactHeight`-scaled typography & spacing for 6.0" `1920×1080` Top).
- `screens/ControlDeckBottomScreen.kt` — Preset 1 bottom interactive control deck tuned for 3.92" `1240×1080` (`CompactLandscapeSearchBar`, compact filter pills, tight docks).
- `screens/LibraryTopScreen.kt` — Preset 2 high-density widescreen top browser (`ConsolesCarouselView` + `GameListView`).
- `screens/CompanionDetailsBottomScreen.kt` — Preset 2 bottom details/inspector pane.
- `screens/SingleScreenHomeScreen.kt` — Unified single-screen experience with two-pane landscape splits across Local Library Games, RomM, RA, Downloads, and Settings (`useTwoPaneLandscape`).
- `screens/InGameCompanionScreen.kt` — In-game bottom companion (`isCompactHeight` sizing for 3.92" bottom screen: session timer, telemetry, editable game notes, OLED blackout curtain).
- `screens/AndroidAppsScreen.kt` — Installed Android apps & pinned games browser with display targeting.

### Unit Tests (`app/src/test/java/com/infinityfe/app/`)
- `display/DualScreenCoordinatorTest.kt` (17 tests) — Display resolution, `ThorDisplayProfile` top/bottom dimension classification & split-weight checks, portrait-native AYN Thor panel landscape normalization, companion auto-yield/blackout, 5-page cycling, multi-tier `Consoles` folder & custom folder navigation, `ConsoleCategory` grouping (`Computers & Ports` + ES-DE consoles), `DefaultPlatforms` 85-system US display names & `primaryEsdeFolder()` checks, `InputMode` default/switching, Android Apps state, RA & 3-level Settings focus/prompts/back stack.
- `ui/input/GamepadNavigationTest.kt` (3 tests) — `handleSettingsGamepadAction` 3-level traversal & Settings root `BACK` guard, `AnalogStickRepeater.evaluateAxes` LT/RT hysteresis & digital trigger deduplication, and `SettingsDetailFocusRegistry` deterministic ordering/updates.
- `romm/RommClientTest.kt` (5 tests) — URL normalization, asset resolution, RFC 3986 download URLs, platform/ROM JSON parsing (`>2GiB` sizes, object genres), ES-DE platform mapping & `preferredFolderName`.
- `retroachievements/RetroAchievementsClientTest.kt` (2 tests) — Summary/completion/Want-to-Play/game JSON parsing, badge URLs, `AchievementPlanner` suggestions & sorting.
- `emulator/EmulatorLauncherTest.kt` (4 tests), `scanner/LocalMediaImporterTest.kt` (2 tests, incl. configured media root artwork discovery), `scanner/RomFileParserTest.kt` (3 tests), `scanner/RomNameParserTest.kt` (4 tests), `scraper/LibretroThumbnailScraperTest.kt` (3 tests).

---

## Completed Features
1. **Local Library (Page 1):** Populated-only console & game display (empty consoles and `All Systems` toggle removed; exact `"No Games Detected. Add games in settings by selecting a Rom directory."` empty message). Pre-game folder tiers (`Root` → `Consoles` → `Handheld / Home Console / Hybrid / Arcade / Computers & Ports`, or Flat Consoles) render via a centered, enlarged, popped-out horizontal **`ConsolesCarouselView`** across both dual-screen browse panes, `ShowcaseTopScreen`, and `SingleScreenHomeScreen` (swipe/D-pad centers card, tap side to center, tap center to open). Once games are reached (Console Games, Favorites, Recent, Collections), games display in **`GameListView`** vertical rows with cover thumbnails and metadata.
2. **Controller-First Dual-Touch Auto-Switching & LT/RT Page Navigation:** Launches in `InputMode.CONTROLLER` on AYN Thor (`A/B/X/Y`, `D-pad`/Left Stick, `L1/R1`, analog/digital `LT/RT`, `Start`, `Select`); automatically switches to `InputMode.TOUCH` on any screen or modal tap and back to `InputMode.CONTROLLER` on controller input. Restricts top `StatusHudBar` page switching to **touch tap or `LT`/`RT`** only (`focusProperties { canFocus = false }` on tabs, `LazyRow` auto-scroll, `LT`/`RT` badges, analog trigger hysteresis + 250ms `L2/R2` dedup, and `LT/RT Pages` prompt bar), intercepts controller keys in `Activity.dispatchKeyEvent` so Compose focus never jumps to the top bar, and keeps Back/`B` root-safe across every page so pressing `B` at a page root never jumps back to Local Library or closes the app.
3. **RomM Server (Page 2):** Login via username/password (OAuth2 + token refresh + Basic fallback) or Client API token, cleartext LAN server support (`usesCleartextTraffic="true"`), platform & ROM browsing, search, pagination, authenticated Coil cover artwork, and one-tap download queueing into ES-DE system folders.
4. **RetroAchievements (Page 3):** Username + Web API key login, profile points/rank summary, My Games completion progress, Want to Play list, per-game achievement badges & filters/sorting, automatic **Missables / Progression / Easiest / High Value** unlock suggestions, and persistent Room-backed **Next Up Plan** with priorities & notes.
5. **Downloads (Page 4):** Unified transfer and enrichment hub combining queued/active/completed ROM downloads (`RomDownloadManager` supporting SAF `DocumentFile` & POSIX `.part`+rename, live speed/ETA, cancel/retry/launch, cover save into configured Scraped Media root `<esdeFolder>/covers` via `MetadataScraperManager`, local DB indexing, optional auto-scrape) and real-time `MetadataScraperManager` batch/single-game scraping queues.
6. **Settings (Page 5):** Full 3-level controller & touch hierarchy (**5 Categories → 15 Subcategories → Menus / Detail Items**) backed by `SettingsDetailFocusRegistry` + `BringIntoViewRequester` across all switches, chips, buttons, swatches, folder/app rows, and keyboard-focusable `OutlinedTextField`s (`ACTIVE` header badge), with single-press Back/`B` stepping `Menus → Subcategories → Categories` cleanly and stopping at Categories without switching pages or exiting. Includes ROM & **Scraped Media** folder pickers (`MainActivity` & `SecondaryDisplayActivity` `OpenDocumentTree` pickers via `mediaRootPath`/`mediaRootTreeUri` and `setMediaRoot`/`clearMediaRoot` + POSIX path), Sorted vs. Flat Consoles layout toggle, **Android Games & Folders** (`AppFolderDao` in Room DB v3), Display & Dual-Screen, Accounts & Services, Emulators & Home Launcher, and Controls & Appearance.
7. **Dual-Screen, Single-Screen & Companion:** Context-aware top/bottom panes for both dual-screen presets (`SHOWCASE_TOP_DECK_BOTTOM`, `LIBRARY_TOP_DETAILS_BOTTOM`), screen swap, preferred external/secondary display selection, Single-Screen fallback, Split Preview, In-Game Companion with live telemetry/notes/OLED blackout, and auto-yield for dual-screen emulators.
8. **ES-DE Scanning, Scraping, Emulators & Database:** Expanded 85-system ES-DE catalog (full US display names + canonical ES-DE US folder slugs `genesis`, `tg16`, `tg-cd`, `n3ds`, `psx`, etc., preserving legacy aliases, including **FDS** / Nintendo Family Computer Disk System `fds` with `.fds/.nes/.qd/.zip/.7z`, ScreenScraper ID `106`, RetroArch FCEUmm/Mesen cores, and RomM `fds`/`famicom-disk-system` mapping), ES-DE/Daijisho `gamelist.xml` + dual-mode POSIX/SAF Scraped Media root discovery & writing (`RomScanner`, `LocalMediaImporter`, `MetadataScraperManager`, `RomDownloadManager`), `.m3u`/`.cue`/`.gdi` multi-disc handling, Libretro/SteamGridDB/ScreenScraper scrapers, 20+ emulator profiles + expanded RetroArch cores + custom Intent editor, opt-in `HomeLauncherAlias`, Room DB v3 (`MIGRATION_1_2`, `MIGRATION_2_3`), `debugConfig` signing setup, GitHub Actions Debug APK workflow, and 43 passing JVM unit tests.
9. **Landscape-First & AYN Thor Display Tuning:** Locked `sensorLandscape` orientation on `MainActivity` & `SecondaryDisplayActivity` with sticky immersive landscape system bars (`applyImmersiveLandscapeSystemBars`), `ThorDisplayProfile` (`AynThorDisplays` for Top `6.0" 1920×1080` 16:9 `120Hz` & Bottom `3.92" 1240×1080` 31:27 `60Hz`), `ProvideThorDisplayMetrics` / `LocalThorDisplayMetrics`, portrait-native panel landscape normalization in `DisplayTopologyManager`, side-by-side landscape `SplitPreviewHost`, two-pane landscape `SingleScreenHomeScreen` & `GameDetailDialog`, compact landscape chrome across `StatusHudBar`, `LocalLibraryComponents`, `ShowcaseTopScreen`, `ControlDeckBottomScreen`, and `InGameCompanionScreen`, plus `@ThorDualPreviews`.

---

## Recent Session Log
- `2026-12-06` `[Antigravity]` — Fixed top pages bar focus, Settings 3-level controller navigation, and Back/`B` root behavior: restricted `StatusHudBar` page switching to touch or `LT`/`RT` (`focusProperties { canFocus = false }`, `LazyRow` auto-scroll, `LT`/`RT` badges, `GamepadNavigation.kt` analog `LT`/`RT` hysteresis + 250ms digital `L2/R2` dedup, `LT/RT Pages` prompts in `CommonComponents.kt`), moved key interception to `dispatchKeyEvent` w/ Back guards in `MainActivity.kt` & `SecondaryDisplayActivity.kt` (`OnBackPressedCallback`) and `InfinityViewModel.kt`, fixed 3-level `Categories → Subcategories → Menus` controller focus & `B` unwinding across `DualScreenCoordinator.kt` and `SettingsScreen.kt` (`SettingsDetailFocusRegistry`, `BringIntoViewRequester`, focusable text fields, `ACTIVE` badge), and added tests in `GamepadNavigationTest.kt` & `DualScreenCoordinatorTest.kt` (43 tests passing, 0 lint errors).
- `2026-12-06` `[Antigravity]` (`46ee360`) — Focused app on landscape view and AYN Thor screen dimensions (`6.0" 1920×1080` 16:9 `120Hz` Top & `3.92" 1240×1080` 31:27 `60Hz` Bottom): locked `sensorLandscape` + immersive bars (`AndroidManifest.xml`, `MainActivity.kt`, `SecondaryDisplayActivity.kt`), added `ThorDisplayProfile.kt`, `ThorDisplayLocals.kt`, `ThorPreviews.kt`, normalized panel metrics in `DisplayTopologyManager.kt`, added side-by-side landscape `SplitPreviewHost` (`InfinityHostComposables.kt`), two-pane landscape `SingleScreenHomeScreen.kt` & `GameDetailSheet.kt`, compact landscape tuning across `CommonComponents.kt`, `LocalLibraryComponents.kt`, `ShowcaseTopScreen.kt`, `ControlDeckBottomScreen.kt`, `InGameCompanionScreen.kt`, and `SettingsScreen.kt` diagnostics, and added 2 tests in `DualScreenCoordinatorTest.kt` (38 tests passing, 0 lint errors).
- `2026-12-06` `[AI Studio]` (`d429d3f`) — Added **Media Root configuration** (`mediaRootPath` / `mediaRootTreeUri` in `SettingsRepository`, `pickMediaRootLauncher` in `MainActivity` & `SecondaryDisplayActivity`, `ActivityCallbacks.onPickMediaRootTree` in `InfinityHostComposables`, `setMediaRoot`/`clearMediaRoot` in `InfinityViewModel`, POSIX/SAF discovery in `RomScanner` & `LocalMediaImporter`, and Scraped Media artwork saving in `MetadataScraperManager` & `RomDownloadManager`), added **FDS** (`fds` / Nintendo Family Computer Disk System) platform support across `DefaultPlatforms`, `EmulatorCatalog` (FCEUmm/Mesen), and `RommPlatformMapper`, upgraded Room DB to v3 (`AppFolderEntity`, `AppFolderCrossRef`, `AppFolderDao`, `MIGRATION_2_3`) with `AppFolderDao` injected into `AndroidAppsRepository` via `AppContainer`, and added configured media root discovery test in `LocalMediaImporterTest`.
- `2026-12-06` `[AI Studio]` — Expanded console catalog to 85 ES-DE systems using full US display names and canonical ES-DE US folder slugs (`genesis`, `tg16`, `tg-cd`, `n3ds`, `psx`, etc.) across `DefaultPlatforms`, `PlatformEntity.primaryEsdeFolder()`, `RomScanner`, `MetadataScraperManager`, `RomDownloadManager`, `RommPlatformMapper`, `EmulatorCatalog`, `SettingsStructure` (`Computers & Ports` category), and `SettingsScreen`. Replaced Local Library console grids with centered, popped-out `ConsolesCarouselView` across every pre-game folder level on all browse screens and Single Screen (tap side to center, tap center to open; D-pad horizontal navigation), and replaced game cover grids with `GameListView` vertical rows with cover thumbnails and metadata once games are reached. Updated unit tests (36 total passing).
- `2026-12-06` `[AI Studio]` — Implemented populated-only Local Library (`"No Games Detected. Add games in settings by selecting a Rom directory."` empty message, `All Systems` removed); added dual-mode **Scraped Media** folder picker (`OpenDocumentTree` + POSIX path) in Settings used by both `RomScanner`/`LocalMediaImporter` and `MetadataScraperManager`/`RomDownloadManager`; auto-scanned Android games into **Android Games** with Settings app picker + Room DB v3 (`app_folders`, `app_folder_cross_ref`) multi-app custom console folders; added default **Sorted Consoles Folder** (`Consoles` → `Handheld` / `Home Console` / `Hybrid` / `Arcade`, empty folders hidden) with a Settings toggle to switch back to flat consoles; updated unit tests (35 total passing).
- `2026-12-06` `[AI Studio]` — Tailored Infinity-FE for AYN Thor dual touchscreens and standard gamepad (`A/B/X/Y`, `D-pad`/Stick, `L1/R1`, `L2/R2`, `Start`, `Select`); implemented auto-switching `InputMode` (`CONTROLLER` default / `TOUCH`), full controller navigation + auto-scroll across Android Apps, RomM, RetroAchievements, Downloads, 3-level Settings, `GameDetailDialog`, and `InGameCompanionScreen`; hid touch action buttons/docks in Controller mode and controller `ButtonPromptBar` prompts in Touch mode; removed Sample Demo Library & seed buttons; expanded `DualScreenCoordinatorTest` to 10 tests (32 total passing).
- `2026-12-06` `[Antigravity]` — Added `trigger: always_on` YAML frontmatter to `.agents/rules/sync.md`, verified plain-Markdown `GEMINI.md` and `.gitignore` keystore exclusions, and synced `PROJECT_SYNC.md` with remote CI workflow updates.
- `2026-12-06` `[GitHub]` (`ad7d91d`, `29ea23d`) — Updated `.github/workflows/android-debug-apk.yml` to run on `pull_request` to `main` and upload `app/build/outputs/apk/debug/app-debug.apk`.
- `2026-12-06` `[Antigravity]` (`c08691d`) — Added `PROJECT_SYNC.md`, `GEMINI.md`, and `.agents/rules/sync.md` for Antigravity ↔ AI Studio GitHub sync; ensured `debug.keystore` and `*.keystore` are listed in `.gitignore`; added `keytool` `debug.keystore` generation step to `.github/workflows/android-debug-apk.yml`.
- `2026-12-06` `[AI Studio]` (`cb01009`) — Added `debugConfig` signing block in `app/build.gradle.kts` pointing to `${rootDir}/debug.keystore` for consistent debug APK signing.
- `2026-12-06` `[Antigravity]` (`e0a855c`) — Implemented 5-fundamental-page architecture (`LocalLibraryComponents.kt`, `RommServerScreen.kt`, `RetroAchievementsScreen.kt`, `DownloadsScreen.kt`, `SettingsScreen.kt`, `SettingsStructure.kt`, `romm/*`, `retroachievements/*`, `downloads/RomDownloadManager.kt`), Room DB v2 (`InfinityDatabase.kt`, `Entities.kt`, `Daos.kt`), dual/single-screen wiring, and 29 passing unit tests.
- `2026-12-06` `[Initial]` (`a6f4d0e`, `c5d52a8`) — Initial dual-screen Android ROM frontend implementation for AYN Thor Max and GitHub Actions Debug APK workflow.

---

## Active Bugs & Next Queue
- **Signing / Build Note:** `app/build.gradle.kts` (`debugConfig`) expects `${rootDir}/debug.keystore` (`alias=androiddebugkey`, `pass=android`). Binary keystores are gitignored; CI auto-generates it in `.github/workflows/android-debug-apk.yml`, and fresh local clones should run:
  `keytool -genkey -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"`
- **Known Minor Warnings (0 Lint Errors):** 10 pre-existing Compose `ModifierParameter` ordering notices (`CommonComponents.kt`, `LocalLibraryComponents.kt`, `InGameCompanionScreen.kt`, `SingleScreenHomeScreen.kt`), 2 `DiscouragedApi` notices for intentional `sensorLandscape` lock (`AndroidManifest.xml`), `SdCardPath` in `EmulatorCatalog.kt`, `QueryPermissionsNeeded` in `EmulatorLauncher.kt`, and catalog version hints in `gradle/libs.versions.toml`.
- **Next Queue:**
  - On-device QA on AYN Thor Max (dual-screen switching, RomM LAN HTTP + SAF downloads, RetroAchievements live sync, In-Game Companion auto-yield).
  - Optional: Run `./gradlew testDebugUnitTest lintDebug` in `.github/workflows/android-debug-apk.yml`.
  - Optional: Resolve Compose `ModifierParameter` warnings and add instrumented Room `MIGRATION_1_2` migration tests.
