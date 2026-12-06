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
        // Nintendo (expanded)
        "fds" to "fds",
        "famicom-disk-system" to "fds",
        "snesmsu1" to "snesmsu1",
        "satellaview" to "satellaview",
        "sufami" to "sufami",
        "n64dd" to "n64dd",
        "virtualboy" to "virtualboy",
        "vb" to "virtualboy",
        "virtual-boy" to "virtualboy",
        "pokemini" to "pokemini",
        "pokemon-mini" to "pokemini",
        // Sony
        "ps" to "psx",
        "ps1" to "psx",
        "psx" to "psx",
        "playstation" to "psx",
        "ps2" to "ps2",
        "playstation-2" to "ps2",
        "ps3" to "ps3",
        "playstation-3" to "ps3",
        "psp" to "psp",
        "playstation-portable" to "psp",
        "psvita" to "psvita",
        "vita" to "psvita",
        "playstation-vita" to "psvita",
        // Sega
        "sg1000" to "sg-1000",
        "sg-1000" to "sg-1000",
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
        "naomi" to "naomi",
        "atomiswave" to "atomiswave",
        // Atari
        "atari2600" to "atari2600",
        "a2600" to "atari2600",
        "atari-2600" to "atari2600",
        "atari5200" to "atari5200",
        "atari-5200" to "atari5200",
        "atari7800" to "atari7800",
        "atari-7800" to "atari7800",
        "atari800" to "atari800",
        "atari8bit" to "atari800",
        "atari-8-bit" to "atari800",
        "atarilynx" to "atarilynx",
        "lynx" to "atarilynx",
        "atari-lynx" to "atarilynx",
        "atarijaguar" to "atarijaguar",
        "jaguar" to "atarijaguar",
        "atari-jaguar" to "atarijaguar",
        "atarijaguarcd" to "atarijaguarcd",
        "jaguarcd" to "atarijaguarcd",
        "atarist" to "atarist",
        "atari-st" to "atarist",
        // Arcade
        "arcade" to "arcade",
        "mame" to "mame",
        "fbneo" to "fbneo",
        "fba" to "fbneo",
        "cps" to "cps",
        "cps1" to "cps",
        "cps2" to "cps",
        "cps3" to "cps",
        "daphne" to "daphne",
        "model2" to "model2",
        "model3" to "model3",
        // SNK & Bandai
        "neogeo" to "neogeo",
        "neo-geo" to "neogeo",
        "neogeocd" to "neogeocd",
        "neo-geo-cd" to "neogeocd",
        "ngp" to "ngp",
        "neo-geo-pocket" to "ngp",
        "ngpc" to "ngpc",
        "neo-geo-pocket-color" to "ngpc",
        "wonderswan" to "wonderswan",
        "ws" to "wonderswan",
        "wonderswancolor" to "wonderswancolor",
        "wonderswan-color" to "wonderswancolor",
        "wsc" to "wonderswancolor",
        // NEC
        "tg16" to "pcengine",
        "turbografx16" to "pcengine",
        "turbografx16--1" to "pcengine",
        "turbografx-16" to "pcengine",
        "pcengine" to "pcengine",
        "pc-engine" to "pcengine",
        "tg-cd" to "tg-cd",
        "tgcd" to "tg-cd",
        "turbografx-cd" to "tg-cd",
        "pcenginecd" to "tg-cd",
        "pcecd" to "tg-cd",
        "supergrafx" to "supergrafx",
        "pcfx" to "pcfx",
        "pc-fx" to "pcfx",
        // Classic & Modern
        "3do" to "3do",
        "cdi" to "cdi",
        "philips-cd-i" to "cdi",
        "channelf" to "channelf",
        "colecovision" to "colecovision",
        "coleco" to "colecovision",
        "intellivision" to "intellivision",
        "odyssey2" to "odyssey2",
        "videopac" to "odyssey2",
        "vectrex" to "vectrex",
        "ngage" to "ngage",
        "n-gage" to "ngage",
        "xbox" to "xbox",
        "xbox360" to "xbox360",
        "xbox-360" to "xbox360",
        // Computers & Fantasy
        "dos" to "dos",
        "ms-dos" to "dos",
        "pc" to "dos",
        "scummvm" to "scummvm",
        "amiga" to "amiga",
        "amstradcpc" to "amstradcpc",
        "cpc" to "amstradcpc",
        "apple2" to "apple2",
        "apple-ii" to "apple2",
        "c64" to "c64",
        "commodore-64" to "c64",
        "vic20" to "vic20",
        "msx" to "msx",
        "msx2" to "msx2",
        "zxspectrum" to "zxspectrum",
        "zx-spectrum" to "zxspectrum",
        "x68000" to "x68000",
        "sharp-x68000" to "x68000",
        "pico8" to "pico8",
        "pico-8" to "pico8",
        "tic80" to "tic80",
        "tic-80" to "tic80",
        "openbor" to "openbor",
        "ports" to "ports",
        "windows" to "windows"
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
        val raw = matchedPlatform?.primaryEsdeFolder()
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
