package com.infinityfe.app.romm

import com.infinityfe.app.data.db.PlatformEntity

object RommPlatformMapper {

    private val slugAliasToLocalId: Map<String, String> = mapOf(
        // Nintendo
        "nes" to "nes",
        "famicom" to "nes",
        "fds" to "nes",
        "nintendo-entertainment-system" to "nes",
        "snes" to "snes",
        "sfam" to "snes",
        "super-famicom" to "snes",
        "super-nintendo-entertainment-system" to "snes",
        "n64" to "n64",
        "nintendo-64" to "n64",
        "gc" to "gc",
        "ngc" to "gc",
        "gamecube" to "gc",
        "nintendo-gamecube" to "gc",
        "wii" to "wii",
        "nintendo-wii" to "wii",
        "wiiu" to "wiiu",
        "wii-u" to "wiiu",
        "nintendo-wii-u" to "wiiu",
        "switch" to "switch",
        "nsw" to "switch",
        "nintendo-switch" to "switch",
        "gb" to "gb",
        "game-boy" to "gb",
        "gameboy" to "gb",
        "gbc" to "gbc",
        "game-boy-color" to "gbc",
        "gameboycolor" to "gbc",
        "gba" to "gba",
        "game-boy-advance" to "gba",
        "gameboyadvance" to "gba",
        "nds" to "nds",
        "ds" to "nds",
        "nintendo-ds" to "nds",
        "nintendo-dsi" to "nds",
        "3ds" to "n3ds",
        "n3ds" to "n3ds",
        "nintendo-3ds" to "n3ds",
        "new-nintendo-3ds" to "n3ds",
        // Sony
        "ps" to "psx",
        "ps1" to "psx",
        "psx" to "psx",
        "playstation" to "psx",
        "ps2" to "ps2",
        "playstation-2" to "ps2",
        "psp" to "psp",
        "playstation-portable" to "psp",
        "psvita" to "psvita",
        "vita" to "psvita",
        "playstation-vita" to "psvita",
        // Sega
        "sms" to "mastersystem",
        "mastersystem" to "mastersystem",
        "sega-master-system" to "mastersystem",
        "gg" to "gamegear",
        "gamegear" to "gamegear",
        "sega-game-gear" to "gamegear",
        "genesis" to "megadrive",
        "megadrive" to "megadrive",
        "genesis-slash-megadrive" to "megadrive",
        "sega-mega-drive" to "megadrive",
        "sega-genesis" to "megadrive",
        "segacd" to "segacd",
        "sega-cd" to "segacd",
        "mega-cd" to "segacd",
        "sega32x" to "sega32x",
        "32x" to "sega32x",
        "sega-32x" to "sega32x",
        "saturn" to "saturn",
        "sega-saturn" to "saturn",
        "dreamcast" to "dreamcast",
        "dc" to "dreamcast",
        "sega-dreamcast" to "dreamcast",
        // Arcade & Other
        "arcade" to "arcade",
        "mame" to "arcade",
        "fbneo" to "arcade",
        "fba" to "arcade",
        "neogeo" to "arcade",
        "neo-geo" to "arcade",
        "tg16" to "pcengine",
        "turbografx16" to "pcengine",
        "turbografx16--1" to "pcengine",
        "turbografx-16" to "pcengine",
        "pcengine" to "pcengine",
        "pc-engine" to "pcengine",
        "ngp" to "ngp",
        "ngpc" to "ngp",
        "neo-geo-pocket-color" to "ngp",
        "neo-geo-pocket" to "ngp",
        "wonderswan" to "wonderswan",
        "wonderswan-color" to "wonderswan",
        "wsc" to "wonderswan"
    )

    fun resolveLocalPlatform(
        rommSlug: String,
        rommFsSlug: String,
        rommName: String,
        localPlatforms: List<PlatformEntity>
    ): PlatformEntity? {
        if (localPlatforms.isEmpty()) return null
        val candidates = listOf(rommSlug, rommFsSlug)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        // 1. Direct ID match
        for (c in candidates) {
            localPlatforms.firstOrNull { it.id.equals(c, ignoreCase = true) }?.let { return it }
        }

        // 2. Folder alias match
        for (c in candidates) {
            localPlatforms.firstOrNull { p -> c in p.folderAliases() }?.let { return it }
        }

        // 3. Normalized RomM slug table match
        for (c in candidates) {
            val mappedId = slugAliasToLocalId[c]
            if (mappedId != null) {
                localPlatforms.firstOrNull { it.id == mappedId }?.let { return it }
            }
        }

        // 4. Fallback display name / short name match
        val cleanName = rommName.trim().lowercase()
        if (cleanName.isNotEmpty()) {
            localPlatforms.firstOrNull { p ->
                p.displayName.equals(cleanName, ignoreCase = true) ||
                    p.shortName.equals(cleanName, ignoreCase = true) ||
                    cleanName.contains(p.displayName.lowercase())
            }?.let { return it }
        }

        return null
    }

    fun preferredFolderName(
        rommSlug: String,
        rommFsSlug: String,
        matchedPlatform: PlatformEntity?
    ): String {
        val raw = matchedPlatform?.folderAliases()?.firstOrNull()
            ?: matchedPlatform?.id
            ?: rommFsSlug.takeIf { it.isNotBlank() }
            ?: rommSlug.takeIf { it.isNotBlank() }
            ?: "roms"
        val sanitized = raw
            .replace("..", "")
            .replace('/', '_')
            .replace('\\', '_')
            .trim()
        return sanitized.ifBlank { "roms" }
    }
}
