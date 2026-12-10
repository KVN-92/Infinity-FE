# Infinity-FE Architectural Rules & Sync Protocol

## Cross-Tool Sync Rules (Antigravity ↔ AI Studio)
- **Session Start:** Read `PROJECT_SYNC.md` at repo root before planning, debugging, or editing. Treat newest entries in `Recent Session Log` as source of truth.
- **No Duplicate Work:** Never re-implement features listed under `Completed Features` or `CHANGELOG_ARCHIVE.md` unless fixing a bug.
- **Session End:** Before finishing any task that changes code, prepend a concise bullet to `Recent Session Log` in `PROJECT_SYNC.md` tagged `[Antigravity]` or `[AI Studio]` and keep it under 80 lines.
- **Log Hygiene & Secrets:** Keep `Recent Session Log` capped at 15 entries (newest top). Never commit `*.keystore` or `*.jks` binaries.

## AYN Thor Dual-Screen Architecture (6" Top + 3.92" Bottom)
- **Top Screen (Display 0, 6" 1920×1080 120Hz):** Clean cinematic showcase. Slim translucent corner HUD (clock, Wi-Fi, battery, LT/RT page tabs), console carousel/grid, dynamic ambient backdrop. Hosts primary controller navigation for all 5 pages.
- **Bottom Screen (Presentation / Display 1, 3.92" 1240×1080 60Hz):** Strictly touch-only companion deck synced with Top. Never steals or intercepts hardware controller focus. Secondary Bottom Deck (configurable 2–6 shortcut slots + Apps) auto-hides with 4s idle timer. Hold `[Y]` for 2s swaps screens.
- **Single-Screen Fallback:** Auto-adapts to landscape split-pane or portrait test mode (`VerticalTestHost` with virtual 420dpi scaling).

## Hardware Controller Focus Engine
- Every interactive element must use explicit `FocusRequester` and `onFocusChanged` states with `ConsoleFocusItem`.
- Focused items scale up (1.06f via spring animation), show a 2dp luminous accent border, and auto-center via `smartCenterScrollToItem`.
- Lock D-pad focus inside active pane (`[B]` steps back one level). Always render contextual bottom controller prompts.

## Jetpack Compose & UI Conventions
- **Zero Mobile Chrome:** No Material 3 `TopAppBar`, `NavigationBar`, `NavigationDrawer`, FABs, or drop-shadow cards. Use deep OLED surfaces (`#07080C` to `#10131C`) with subtle radial ambient glow.
- **Hover-then-A Text Input:** Text fields use `ControllerTextFieldEditEffect` with bounded IME arming to prevent stolen focus.
- **UI Tokens:** Use `UiTokens` for settings item padding/height, dock bounds, and bottom glyph ordering.
- **Standardized Local Library Visual System:** Every new and existing screen on Display 0 (Top) and Display 1 (Bottom) MUST use the shared `InfinityCard`, `InfinityPillBadge`, `InfinityIconBadge`, `InfinitySectionHeader`, and `InfinityScreenScaffold` visual system (`ConsoleFocusEngine.kt`).
- **Unified Glassmorphism & Focus Glow:** All cards and rows across Local Library, RomM, RetroAchievements, Downloads, and Settings must render translucent dark glass fills (`GlassSurfaceTop`–`GlassSurfaceBottom`), gradient rim borders, and double luminous focus borders with outer halo glow (`ConsoleFocusItem` / `ConsoleFocusRowShell`).
- **Uniform Top HUD & Controller Legend:** All 5 top-level pages must preserve the shared `ConsoleCornerHud` top bar (`∞ INFINITY FE` logo left, centered `L2/R2` 5-icon page switcher pill, telemetry + `[Y]` search right) and `ButtonPromptBar` bottom controller legend (`[L1/R1]`, `[L2/R2]`, `[Select]` left; `[Start]`, `[Y]`, `[X]`, `[B]`, `[A]` right).

## Room & Persistence Conventions
- Export Room schemas to `app/schemas/`. Increment `CURRENT_SCHEMA_VERSION` and add explicit contiguous migrations for schema alterations.
- Store secrets in encrypted DataStore (`infinity_credentials`) via AES-256-GCM `CredentialVault`. Never write plaintext secrets to disk or logs.

## Package Structure
- `com.infinityfe.app`: Root application, container, host activities (`MainActivity`, `SecondaryDisplayActivity`).
- `com.infinityfe.app.data`: Entities, DAOs, Room database, preferences, backup manager, repositories.
- `com.infinityfe.app.display`: Dual-screen coordination, display topology, Thor profiles, telemetry.
- `com.infinityfe.app.emulator` / `scanner` / `scraper`: Core detection, ROM scanning, media scraping, launcher.
- `com.infinityfe.app.romm` / `retroachievements` / `downloads`: Remote integrations, clients, download manager.
- `com.infinityfe.app.ui`: ViewModel, screens, components, theme (`UiTokens`, `InfinityTheme`), input handling.

## Silent Execution
Apply file edits directly. Do not write summaries, walkthroughs, or explanations after editing unless a build error occurs or clarification is needed. Never run ./gradlew assembleDebug unless explicitly asked; use ./gradlew compileDebugKotlin --quiet only for multi-file refactors.
