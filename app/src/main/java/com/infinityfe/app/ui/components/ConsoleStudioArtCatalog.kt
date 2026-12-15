package com.infinityfe.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.R
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.CONSOLES_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID

/**
 * Maps every console platform to an accurate photorealistic dark-studio console photograph
 * bundled in `res/drawable/`, and maps virtual smart folders to fallback icons.
 */
object ConsoleStudioArtCatalog {

    private val perSystemDrawableMap: Map<String, Int> = mapOf(
        // Nintendo Home & Hybrid Consoles
        "nes" to R.drawable.img_console_nes,
        "famicom" to R.drawable.img_console_nes,
        "fc" to R.drawable.img_console_nes,
        "fds" to R.drawable.img_console_nes,

        "snes" to R.drawable.img_console_snes,
        "sfc" to R.drawable.img_console_snes,
        "superfamicom" to R.drawable.img_console_snes,
        "snesmsu1" to R.drawable.img_console_snes,
        "satellaview" to R.drawable.img_console_snes,
        "sufami" to R.drawable.img_console_snes,

        "n64" to R.drawable.img_console_n64,
        "nintendo64" to R.drawable.img_console_n64,
        "n64dd" to R.drawable.img_console_n64,

        "gc" to R.drawable.img_console_gc,
        "ngc" to R.drawable.img_console_gc,
        "gamecube" to R.drawable.img_console_gc,

        "wii" to R.drawable.img_console_wii,
        "nintendowii" to R.drawable.img_console_wii,

        "wiiu" to R.drawable.img_console_wiiu,
        "wii-u" to R.drawable.img_console_wiiu,

        "switch" to R.drawable.img_console_switch,
        "ns" to R.drawable.img_console_switch,
        "nsw" to R.drawable.img_console_switch,

        // Nintendo Handhelds
        "gb" to R.drawable.img_console_gb,
        "gameboy" to R.drawable.img_console_gb,

        "gbc" to R.drawable.img_console_gbc,
        "gameboycolor" to R.drawable.img_console_gbc,

        "gba" to R.drawable.img_console_gba,
        "gameboyadvance" to R.drawable.img_console_gba,

        "nds" to R.drawable.img_console_nds,
        "ds" to R.drawable.img_console_nds,
        "dsi" to R.drawable.img_console_nds,
        "nintendods" to R.drawable.img_console_nds,

        "n3ds" to R.drawable.img_console_n3ds,
        "3ds" to R.drawable.img_console_n3ds,
        "nintendo3ds" to R.drawable.img_console_n3ds,

        // Sony PlayStation Consoles & Handhelds
        "psx" to R.drawable.img_console_psx,
        "ps1" to R.drawable.img_console_psx,
        "playstation" to R.drawable.img_console_psx,
        "psone" to R.drawable.img_console_psx,

        "ps2" to R.drawable.img_console_ps2,
        "playstation2" to R.drawable.img_console_ps2,

        "ps3" to R.drawable.img_console_ps3,
        "playstation3" to R.drawable.img_console_ps3,
        "ps4" to R.drawable.img_console_ps3,
        "ps5" to R.drawable.img_console_ps3,

        "psp" to R.drawable.img_console_psp,
        "playstationportable" to R.drawable.img_console_psp,

        "psvita" to R.drawable.img_console_psvita,
        "vita" to R.drawable.img_console_psvita,

        // Sega Consoles & Handhelds
        "sg-1000" to R.drawable.img_console_mastersystem,
        "sg1000" to R.drawable.img_console_mastersystem,
        "mastersystem" to R.drawable.img_console_mastersystem,
        "sms" to R.drawable.img_console_mastersystem,
        "ms" to R.drawable.img_console_mastersystem,

        "gamegear" to R.drawable.img_console_gamegear,
        "gg" to R.drawable.img_console_gamegear,

        "megadrive" to R.drawable.img_console_genesis,
        "genesis" to R.drawable.img_console_genesis,
        "md" to R.drawable.img_console_genesis,
        "gen" to R.drawable.img_console_genesis,
        "segacd" to R.drawable.img_console_genesis,
        "megacd" to R.drawable.img_console_genesis,
        "scd" to R.drawable.img_console_genesis,
        "sega32x" to R.drawable.img_console_genesis,
        "32x" to R.drawable.img_console_genesis,

        "saturn" to R.drawable.img_console_saturn,
        "segasaturn" to R.drawable.img_console_saturn,

        "dreamcast" to R.drawable.img_console_dreamcast,
        "dc" to R.drawable.img_console_dreamcast,

        // Microsoft Xbox
        "xbox" to R.drawable.img_console_xbox,
        "xbox360" to R.drawable.img_console_xbox,

        // Atari Consoles
        "atari2600" to R.drawable.img_console_atari2600,
        "a2600" to R.drawable.img_console_atari2600,
        "atari5200" to R.drawable.img_console_atari2600,
        "a5200" to R.drawable.img_console_atari2600,
        "atari7800" to R.drawable.img_console_atari2600,
        "a7800" to R.drawable.img_console_atari2600,
        "atari800" to R.drawable.img_console_atari2600,
        "atari8bit" to R.drawable.img_console_atari2600,
        "atarixe" to R.drawable.img_console_atari2600,
        "atarijaguar" to R.drawable.img_console_atari2600,
        "jaguar" to R.drawable.img_console_atari2600,
        "atarijaguarcd" to R.drawable.img_console_atari2600,
        "jaguarcd" to R.drawable.img_console_atari2600,

        // NEC TurboGrafx / PC Engine
        "pcengine" to R.drawable.img_console_tg16,
        "tg16" to R.drawable.img_console_tg16,
        "turbografx" to R.drawable.img_console_tg16,
        "pce" to R.drawable.img_console_tg16,
        "tg-cd" to R.drawable.img_console_tg16,
        "pcenginecd" to R.drawable.img_console_tg16,
        "tg16cd" to R.drawable.img_console_tg16,
        "pcecd" to R.drawable.img_console_tg16,
        "supergrafx" to R.drawable.img_console_tg16,
        "sgx" to R.drawable.img_console_tg16,
        "pcfx" to R.drawable.img_console_tg16,

        // SNK Neo Geo Home Systems
        "neogeo" to R.drawable.img_console_neogeo,
        "neogeocd" to R.drawable.img_console_neogeo,
        "ngcd" to R.drawable.img_console_neogeo,

        // Arcade Cabinets
        "arcade" to R.drawable.img_studio_arcade_cabinet,
        "mame" to R.drawable.img_studio_arcade_cabinet,
        "fbneo" to R.drawable.img_studio_arcade_cabinet,
        "fba" to R.drawable.img_studio_arcade_cabinet,
        "cps" to R.drawable.img_studio_arcade_cabinet,
        "cps1" to R.drawable.img_studio_arcade_cabinet,
        "cps2" to R.drawable.img_studio_arcade_cabinet,
        "cps3" to R.drawable.img_studio_arcade_cabinet,
        "daphne" to R.drawable.img_studio_arcade_cabinet,
        "model2" to R.drawable.img_studio_arcade_cabinet,
        "model3" to R.drawable.img_studio_arcade_cabinet,
        "naomi" to R.drawable.img_studio_arcade_cabinet,
        "atomiswave" to R.drawable.img_studio_arcade_cabinet,
        "openbor" to R.drawable.img_studio_arcade_cabinet,

        // Retro Computers & Fantasy Consoles
        "dos" to R.drawable.img_console_retro_computer,
        "pc" to R.drawable.img_console_retro_computer,
        "scummvm" to R.drawable.img_console_retro_computer,
        "amiga" to R.drawable.img_console_retro_computer,
        "amiga1200" to R.drawable.img_console_retro_computer,
        "amigacd32" to R.drawable.img_console_retro_computer,
        "amstradcpc" to R.drawable.img_console_retro_computer,
        "cpc" to R.drawable.img_console_retro_computer,
        "apple2" to R.drawable.img_console_retro_computer,
        "c64" to R.drawable.img_console_retro_computer,
        "vic20" to R.drawable.img_console_retro_computer,
        "msx" to R.drawable.img_console_retro_computer,
        "msx1" to R.drawable.img_console_retro_computer,
        "msx2" to R.drawable.img_console_retro_computer,
        "zxspectrum" to R.drawable.img_console_retro_computer,
        "x68000" to R.drawable.img_console_retro_computer,
        "atarist" to R.drawable.img_console_retro_computer,
        "pico8" to R.drawable.img_console_retro_computer,
        "pico-8" to R.drawable.img_console_retro_computer,
        "tic80" to R.drawable.img_console_retro_computer,
        "ports" to R.drawable.img_console_retro_computer,

        // Secondary Handhelds & Niche Systems
        "atarilynx" to R.drawable.img_studio_retro_handheld,
        "lynx" to R.drawable.img_studio_retro_handheld,
        "wonderswan" to R.drawable.img_studio_retro_handheld,
        "wonderswancolor" to R.drawable.img_studio_retro_handheld,
        "ngp" to R.drawable.img_studio_retro_handheld,
        "ngpc" to R.drawable.img_studio_retro_handheld,
        "pokemini" to R.drawable.img_studio_retro_handheld,
        "virtualboy" to R.drawable.img_studio_retro_handheld,
        "watara" to R.drawable.img_studio_retro_handheld,
        "supervision" to R.drawable.img_studio_retro_handheld,
        "ngage" to R.drawable.img_studio_modern_handheld,

        "3do" to R.drawable.img_studio_optical_console,
        "cdi" to R.drawable.img_studio_optical_console,

        "channelf" to R.drawable.img_studio_cartridge_console,
        "colecovision" to R.drawable.img_studio_cartridge_console,
        "intellivision" to R.drawable.img_studio_cartridge_console,
        "odyssey2" to R.drawable.img_studio_cartridge_console,
        "vectrex" to R.drawable.img_studio_cartridge_console
    )

    @DrawableRes
    fun studioBackdropResForPlatform(platformId: String?, silhouetteId: String? = null): Int? {
        val raw = (platformId?.takeIf { it.isNotBlank() } ?: silhouetteId)?.trim()?.lowercase()
            ?: return null
        if (isSmartOrAndroidFolder(raw)) return null

        // 1. Exact per-system match first (platformId, then silhouetteId)
        perSystemDrawableMap[raw]?.let { return it }
        val sil = silhouetteId?.trim()?.lowercase()
        if (!sil.isNullOrBlank()) {
            perSystemDrawableMap[sil]?.let { return it }
        }

        // 2. Fuzzy substring match for custom RomM/ES-DE slugs
        return when {
            raw.contains("switch") -> R.drawable.img_console_switch
            raw.contains("3ds") -> R.drawable.img_console_n3ds
            raw.contains("nds") || raw.contains("nintendods") -> R.drawable.img_console_nds
            raw.contains("wiiu") || raw.contains("wii-u") -> R.drawable.img_console_wiiu
            raw.contains("wii") -> R.drawable.img_console_wii
            raw.contains("gamecube") || raw.contains("ngc") -> R.drawable.img_console_gc
            raw.contains("n64") -> R.drawable.img_console_n64
            raw.contains("snes") || raw.contains("superfamicom") -> R.drawable.img_console_snes
            raw.contains("nes") || raw.contains("famicom") -> R.drawable.img_console_nes
            raw.contains("gba") -> R.drawable.img_console_gba
            raw.contains("gbc") -> R.drawable.img_console_gbc
            raw.startsWith("gb") || raw.contains("gameboy") -> R.drawable.img_console_gb
            raw.contains("vita") -> R.drawable.img_console_psvita
            raw.contains("psp") -> R.drawable.img_console_psp
            raw.contains("ps3") || raw.contains("ps4") -> R.drawable.img_console_ps3
            raw.contains("ps2") -> R.drawable.img_console_ps2
            raw.contains("ps1") || raw.contains("psx") || raw.contains("playstation") -> R.drawable.img_console_psx
            raw.contains("dreamcast") -> R.drawable.img_console_dreamcast
            raw.contains("saturn") -> R.drawable.img_console_saturn
            raw.contains("gamegear") -> R.drawable.img_console_gamegear
            raw.contains("mastersystem") -> R.drawable.img_console_mastersystem
            raw.contains("genesis") || raw.contains("megadrive") || raw.contains("sega") -> R.drawable.img_console_genesis
            raw.contains("xbox") -> R.drawable.img_console_xbox
            raw.contains("atari") || raw.contains("jaguar") -> R.drawable.img_console_atari2600
            raw.contains("turbografx") || raw.contains("pcengine") || raw.contains("tg16") -> R.drawable.img_console_tg16
            raw.contains("neogeo") -> R.drawable.img_console_neogeo
            raw.contains("arcade") || raw.contains("mame") || raw.contains("fbneo") -> R.drawable.img_studio_arcade_cabinet
            raw.contains("lynx") || raw.contains("wonderswan") -> R.drawable.img_studio_retro_handheld
            raw.contains("dos") || raw.contains("amiga") || raw.contains("c64") || raw.contains("msx") -> R.drawable.img_console_retro_computer
            raw.contains("cd") -> R.drawable.img_studio_optical_console
            else -> R.drawable.img_studio_cartridge_console
        }
    }

    /**
     * Maps core smart folders (All Games, Favorites, Collections, Android Games) to matching
     * photorealistic dark-studio 3D object renders bundled in `res/drawable/`.
     * Android Games adapts automatically between AYN Thor (Dual-Screen) and AYN Odin 3 (Single-Screen).
     */
    @DrawableRes
    fun studioBackdropResForSmartFolder(
        folderId: String?,
        silhouetteId: String? = null,
        isDualScreenMode: Boolean = true
    ): Int? {
        val raw = folderId?.trim()?.lowercase().orEmpty()
        val sil = silhouetteId?.trim()?.lowercase().orEmpty()
        return when {
            raw == ALL_GAMES_FOLDER_ID || sil == ALL_GAMES_FOLDER_ID -> R.drawable.img_folder_all
            raw == FAVORITES_FOLDER_ID || sil == FAVORITES_FOLDER_ID -> R.drawable.img_folder_favorites
            raw == COLLECTIONS_FOLDER_ID || sil == COLLECTIONS_FOLDER_ID -> R.drawable.img_folder_collections
            raw == ANDROID_APPS_PLATFORM_ID || sil == ANDROID_APPS_PLATFORM_ID || sil == "android_odin3" -> {
                if (!isDualScreenMode || sil == "android_odin3") {
                    R.drawable.img_folder_android_odin3
                } else {
                    R.drawable.img_folder_android_thor
                }
            }
            else -> null
        }
    }

    /**
     * Unified studio artwork resolver for both smart folders and hardware console tiles.
     */
    @DrawableRes
    fun studioBackdropResForTile(
        platformId: String?,
        silhouetteId: String? = null,
        isDualScreenMode: Boolean = true
    ): Int? {
        studioBackdropResForSmartFolder(
            folderId = platformId,
            silhouetteId = silhouetteId,
            isDualScreenMode = isDualScreenMode
        )?.let { return it }
        return studioBackdropResForPlatform(platformId, silhouetteId)
    }

    fun isSmartOrAndroidFolder(id: String?): Boolean {
        val normalized = id?.trim()?.lowercase() ?: return false
        return normalized == ALL_GAMES_FOLDER_ID ||
            normalized == FAVORITES_FOLDER_ID ||
            normalized == RECENT_FOLDER_ID ||
            normalized == COLLECTIONS_FOLDER_ID ||
            normalized == CONSOLES_FOLDER_ID ||
            normalized == ANDROID_APPS_PLATFORM_ID ||
            normalized.startsWith("folder_") ||
            normalized.startsWith("custom_folder:")
    }

    fun monochromeIconForFolder(id: String?): ImageVector = when (id?.trim()?.lowercase()) {
        ALL_GAMES_FOLDER_ID -> Icons.Rounded.VideoLibrary
        FAVORITES_FOLDER_ID -> Icons.Rounded.FavoriteBorder
        COLLECTIONS_FOLDER_ID -> Icons.Rounded.CollectionsBookmark
        ANDROID_APPS_PLATFORM_ID -> Icons.Rounded.Apps
        CONSOLES_FOLDER_ID -> Icons.Rounded.SportsEsports
        else -> Icons.Rounded.Folder
    }

    /**
     * Returns authentic retail box art aspect ratio (width / height) per console platform:
     * - 1.40f landscape: SNES, N64, Virtual Boy, Jaguar, WonderSwan
     * - 1.00f square jewel/handheld box: PS1, Dreamcast, GB/GBC/GBA, PC Engine, Neo Geo Pocket, 3DO
     * - 0.62f slim tall case: Nintendo Switch, PSP
     * - 0.71f modern DVD/Blu-ray/DS case: PS2/PS3/PS4, GameCube, Wii/Wii U, Xbox, DS/3DS, Vita, Saturn, Sega CD
     * - 0.74f classic vertical cartridge/arcade poster: NES, Genesis/Mega Drive, Master System, Arcade, Neo Geo
     */
    fun boxAspectRatioForPlatform(platformId: String?): Float {
        val raw = platformId?.trim()?.lowercase() ?: return 0.74f
        return when (raw) {
            "snes", "sfc", "n64", "virtualboy", "jaguar", "wonderswan", "wonderswancolor" -> 1.40f
            "ps1", "psx", "dreamcast", "dc", "gb", "gbc", "gba", "gamegear", "gg",
            "pcengine", "tg16", "pcenginecd", "tg16cd", "ngp", "ngpc", "3do", "cdi", "neogeocd" -> 1.00f
            "switch", "nsw", "psp" -> 0.62f
            "ps2", "ps3", "ps4", "gc", "ngc", "gamecube", "wii", "wiiu", "xbox", "xbox360",
            "nds", "ds", "dsi", "n3ds", "3ds", "psvita", "vita", "saturn", "segacd", "megacd" -> 0.71f
            else -> 0.74f
        }
    }
}

@DrawableRes
fun resolveConsoleStudioArt(platformId: String?, silhouetteId: String? = null): Int? =
    ConsoleStudioArtCatalog.studioBackdropResForPlatform(platformId, silhouetteId)

fun retailCoverAspectRatioForPlatform(platformId: String?): Float =
    ConsoleStudioArtCatalog.boxAspectRatioForPlatform(platformId)
