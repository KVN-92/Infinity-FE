# Infinity-FE

**Infinity-FE** is a native Android (Kotlin + Jetpack Compose) gaming ROM frontend designed specifically for the **AYN Thor Max** dual-AMOLED clamshell handheld (`6" 1920×1080 120Hz` top display + `3.92" 1240×1080` bottom touchscreen), while remaining 100% functional in **Single-Screen Mode** on phones, tablets, docked external monitors, or when the second screen is off.

---

## Features

### 5 Fundamental Pages
1. **Local Library**: Two-level browser organized first by **Consoles** (including an **Android Apps & Games** tile) and then the **Games** belonging to that console, with quick views for Favorites, Recent, and Collections.
2. **RomM Server**: Connect to a self-hosted RomM instance via username/password or Client API Token, browse remote platforms and ROMs with search and pagination, and download games directly into your device's library.
3. **RetroAchievements**: Sign in with your RetroAchievements username and Web API key to track profile stats, inspect per-game achievement progress and badges, highlight Missable/Progression/Easiest targets, and manage a persistent **Next Up Unlock Plan**.
4. **Downloads**: Unified transfer and enrichment hub showing live ROM download progress (speed, ETA, cancel/retry/launch) alongside real-time media scraping status.
5. **Settings**: Hierarchical **Categories → Subcategories** configuration covering Library & Storage, Display & Dual-Screen, Accounts & Services (RomM, RetroAchievements, Scrapers), Emulators & Android, and Controls & Appearance.

### Dual-Screen Modes & Single-Screen Fallback
- **Preset 1 — Showcase Top + Interactive Deck Bottom**
  - **Top 6" Screen**: Full-bleed AMOLED `#000000` Hero Showcase featuring box art, fanart/hero banners, transparent logos, synopsis, playtime, region/release metadata, and quick launch actions.
  - **Bottom 3.92" Screen**: Touch + gamepad interactive deck with section switcher, search, sort/region/favorite filters, horizontal platform rail, 3-column cover grid (or compact list mode), and quick launch bar.
- **Preset 2 — Library Top + Companion Details Bottom**
  - **Top 6" Screen**: High-density 5-column widescreen cover browser.
  - **Bottom 3.92" Screen**: Detailed inspector with screenshot/box art, metadata, inline emulator override picker, and editable quick notes.
- **Screen Swap & Display Diagnostics**
  - Swap top/bottom roles instantly (`Select` button or Settings), inspect live connected Android `Display` IDs, and pick a preferred secondary display when docked via USB-C/DisplayPort.
- **Seamless Single-Screen Fallback + Split Preview**
  - Automatically switches to a unified single-screen interface when only one display is active or when **Force Single-Screen** is chosen.
  - Includes an optional **Single-Screen Split Preview** mode to test dual-screen layouts on a single screen.

### In-Game Bottom-Screen Companion
- When launching a single-screen system (SNES, GBA, PS1, PS2, GameCube, PSP, Switch, etc.) on the top screen, the bottom screen switches to an **In-Game Companion**:
  - Live session timer & emulator indicator
  - Live hardware telemetry (battery %, charging status, battery temp °C, RAM used/total)
  - Editable per-game walkthrough / boss notes saved directly to Room DB
  - **OLED Blackout Curtain** (`#000000` true black) with double-tap wake to conserve battery
- **Auto-Yield for Dual-Screen Emulators**: Automatically minimizes the companion when launching dual-screen emulators (**MelonDS**, **WatermelonDS**, **DraStic**, **Azahar**, **Citra**, **Cemu**) so Infinity-FE never fights the emulator for the bottom panel.

### ROM Scanning, Organization & Media
- Supports **All Files Access** (`MANAGE_EXTERNAL_STORAGE`) for direct POSIX paths and **Storage Access Framework** (`ACTION_OPEN_DOCUMENT_TREE`) with automatic POSIX mapping for `/storage/emulated/0/...` and SD cards.
- ES-DE / standard folder auto-mapping across 27 pre-configured retro/handheld platforms plus custom per-platform folder overrides.
- Smart `.m3u`, `.cue`, and `.gdi` parsing to collapse multi-disc and multi-track `.bin`/`.raw` files into a single clean library entry.
- Automatic local import of EmulationStation `gamelist.xml` and `downloaded_media` / Daijisho local covers, fanart, marquees, and screenshots.
- Online scraping via zero-auth **Libretro Thumbnails** (`thumbnails.libretro.com`), optional **SteamGridDB** API key, and optional **ScreenScraper** credentials, plus manual local image picking.
- Favorites, Recently Played, Custom Collections (create/rename/delete), search, sort, region filtering, and automatic playtime tracking.

### Emulator Launching & Android Apps
- Pre-configured Intent profiles for **RetroArch 64/32 cores** and standalone emulators (**MelonDS**, **WatermelonDS**, **DraStic**, **Azahar**, **Citra MMJ**, **Dolphin**, **Dolphin MMJR2**, **NetherSX2/AetherSX2**, **ARMSX2**, **DuckStation**, **PPSSPP/Gold**, **Cemu**, **Eden**, **Sudachi**, **Yuzu**, **M64Plus FZ**, **Flycast**, **Redream**, **Vita3K**) plus a **Custom Emulator Profile Editor**.
- Built-in **Android Apps & Games** tab with Top/Bottom display targeting and opt-in **Android Home Launcher Mode** (disabled by default until enabled in *Settings → Controls & Home*).

---

## Controls (Gamepad-First)

| Input | Action |
|---|---|
| `D-Pad` / `Left Stick` | Navigate library grid / list |
| `A` *(or `B` in Nintendo glyph mode)* | Launch selected game |
| `B` *(or `A` in Nintendo glyph mode)* | Back / clear search / close modal |
| `X` *(or `Y` in Nintendo glyph mode)* | Toggle Favorite |
| `Y` *(or `X` in Nintendo glyph mode)* | Open Game Details & Notes |
| `L1` / `R1` | Previous / Next Platform |
| `L2` / `R2` | Previous / Next Section |
| `Start` | Open Settings |
| `Select` | Swap Top/Bottom screens (or cycle layout) |

---

## Building from Source

Requirements:
- JDK 17+
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`)

```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Run Android Lint
./gradlew lintDebug
```

The debug APK will be written to `app/build/outputs/apk/debug/app-debug.apk`.
