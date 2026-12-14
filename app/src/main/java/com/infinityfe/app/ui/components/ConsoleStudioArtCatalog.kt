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
 * Maps console platforms to one of the 5 moody low-key photorealistic dark-studio hardware renders
 * bundled in `res/drawable/`, and maps virtual smart folders to clean monochrome Material icons.
 */
object ConsoleStudioArtCatalog {

    private val opticalConsoleIds = setOf(
        "ps1", "psx", "ps2", "ps3", "ps4",
        "gc", "ngc", "gamecube", "wii", "wiiu",
        "dreamcast", "dc", "saturn", "segacd", "megacd",
        "pcenginecd", "tg16cd", "3do", "cdi", "jaguarcd", "neogeocd",
        "xbox", "xbox360"
    )

    private val retroHandheldIds = setOf(
        "gb", "gbc", "gba", "gamegear", "gg",
        "ngp", "ngpc", "wonderswan", "wonderswancolor",
        "atarilynx", "lynx", "pokemini", "watara", "supervision", "virtualboy"
    )

    private val modernHandheldIds = setOf(
        "nds", "ds", "dsi", "n3ds", "3ds",
        "psp", "psvita", "vita", "switch", "nsw", "ngage"
    )

    private val arcadeAndComputerIds = setOf(
        "arcade", "mame", "fbneo", "fba", "cps", "cps1", "cps2", "cps3",
        "neogeo", "naomi", "atomiswave", "daphne", "model2", "model3",
        "dos", "scummvm", "amiga", "c64", "atarist", "msx", "msx2",
        "zxspectrum", "x68000", "pico8", "tic80", "openbor", "ports"
    )

    @DrawableRes
    fun studioBackdropResForPlatform(platformId: String?, silhouetteId: String? = null): Int? {
        val raw = (platformId?.takeIf { it.isNotBlank() } ?: silhouetteId)?.trim()?.lowercase()
            ?: return null
        if (isSmartOrAndroidFolder(raw)) return null
        return when {
            raw in modernHandheldIds || raw.contains("3ds") || raw.contains("vita") || raw.contains("switch") || raw.contains("psp") ->
                R.drawable.img_studio_modern_handheld
            raw in retroHandheldIds || raw.startsWith("gb") || raw.contains("lynx") || raw.contains("wonderswan") ->
                R.drawable.img_studio_retro_handheld
            raw in opticalConsoleIds || raw.startsWith("ps") || raw.contains("cd") || raw.contains("dreamcast") || raw.contains("gamecube") || raw.contains("saturn") || raw.contains("wii") ->
                R.drawable.img_studio_optical_console
            raw in arcadeAndComputerIds || raw.contains("arcade") || raw.contains("mame") || raw.contains("neogeo") ->
                R.drawable.img_studio_arcade_cabinet
            else ->
                R.drawable.img_studio_cartridge_console
        }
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


