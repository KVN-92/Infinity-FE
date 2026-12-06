package com.infinityfe.app.emulator

import com.infinityfe.app.data.db.CustomEmulatorEntity

object EmulatorCatalog {

    private fun raCore(
        id: String,
        displayName: String,
        coreSoName: String,
        platforms: Set<String>,
        usesDualScreen: Boolean = false
    ): EmulatorProfile {
        return EmulatorProfile(
            id = id,
            name = displayName,
            packageName = "com.retroarch.aarch64",
            packageAliases = listOf("com.retroarch", "com.retroarch.ra32"),
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            action = "android.intent.action.MAIN",
            uriMode = LaunchUriMode.RETROARCH_CORE,
            corePath = "/data/user/0/com.retroarch.aarch64/cores/${coreSoName}_libretro_android.so",
            supportedPlatformIds = platforms,
            usesDualScreen = usesDualScreen
        )
    }

    val builtInProfiles: List<EmulatorProfile> = listOf(
        // RetroArch Cores
        raCore("ra64_fceumm", "RetroArch (FCEUmm)", "fceumm", setOf("nes")),
        raCore("ra64_mesen", "RetroArch (Mesen)", "mesen", setOf("nes")),
        raCore("ra64_snes9x", "RetroArch (Snes9x)", "snes9x", setOf("snes")),
        raCore("ra64_bsnes", "RetroArch (bsnes)", "bsnes", setOf("snes")),
        raCore("ra64_mupen64plus_next", "RetroArch (Mupen64Plus-Next)", "mupen64plus_next_gles3", setOf("n64")),
        raCore("ra64_gambatte", "RetroArch (Gambatte)", "gambatte", setOf("gb", "gbc")),
        raCore("ra64_sameboy", "RetroArch (SameBoy)", "sameboy", setOf("gb", "gbc")),
        raCore("ra64_mgba", "RetroArch (mGBA)", "mgba", setOf("gba", "gb", "gbc")),
        raCore("ra64_melondsds", "RetroArch (melonDS DS)", "melondsds", setOf("nds"), usesDualScreen = false),
        raCore("ra64_swanstation", "RetroArch (SwanStation)", "swanstation", setOf("psx")),
        raCore("ra64_pcsx_rearmed", "RetroArch (PCSX ReARMed)", "pcsx_rearmed", setOf("psx")),
        raCore("ra64_ppsspp", "RetroArch (PPSSPP)", "ppsspp", setOf("psp")),
        raCore("ra64_genesis_plus_gx", "RetroArch (Genesis Plus GX)", "genesis_plus_gx", setOf("mastersystem", "gamegear", "megadrive", "segacd")),
        raCore("ra64_picodrive", "RetroArch (PicoDrive)", "picodrive", setOf("sega32x", "megadrive", "segacd", "mastersystem")),
        raCore("ra64_yabasanshiro", "RetroArch (YabaSanshiro)", "yabasanshiro", setOf("saturn")),
        raCore("ra64_beetle_saturn", "RetroArch (Beetle Saturn)", "mednafen_saturn", setOf("saturn")),
        raCore("ra64_flycast", "RetroArch (Flycast)", "flycast", setOf("dreamcast", "arcade")),
        raCore("ra64_fbneo", "RetroArch (FBNeo)", "fbneo", setOf("arcade")),
        raCore("ra64_mame2003_plus", "RetroArch (MAME 2003-Plus)", "mame2003_plus", setOf("arcade")),
        raCore("ra64_mednafen_pce_fast", "RetroArch (Beetle PCE Fast)", "mednafen_pce_fast", setOf("pcengine")),
        raCore("ra64_mednafen_ngp", "RetroArch (Beetle NeoPop)", "mednafen_ngp", setOf("ngp")),
        raCore("ra64_mednafen_wswan", "RetroArch (Beetle Cygne)", "mednafen_wswan", setOf("wonderswan")),

        // Standalone Emulators (Dual-Screen & Single-Screen)
        EmulatorProfile(
            id = "melonds",
            name = "melonDS (Standalone)",
            packageName = "me.magnum.melonds",
            activityName = "me.magnum.melonds.ui.emulator.EmulatorActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("nds"),
            usesDualScreen = true
        ),
        EmulatorProfile(
            id = "watermelonds",
            name = "WatermelonDS (Dual-Screen)",
            packageName = "me.magnum.melondualds",
            packageAliases = listOf("me.magnum.melondualds.nightly"),
            activityName = "me.magnum.melonds.ui.emulator.EmulatorActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("nds"),
            usesDualScreen = true
        ),
        EmulatorProfile(
            id = "drastic",
            name = "DraStic DS",
            packageName = "com.dsemu.drastic",
            activityName = "com.dsemu.drastic.DraSticActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "GAMEPATH",
            supportedPlatformIds = setOf("nds"),
            usesDualScreen = true
        ),
        EmulatorProfile(
            id = "azahar",
            name = "Azahar (3DS)",
            packageName = "io.github.lime3ds.android",
            activityName = "org.citra.citra_emu.activities.EmulationActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("n3ds"),
            usesDualScreen = true
        ),
        EmulatorProfile(
            id = "citra_mmj",
            name = "Citra MMJ",
            packageName = "org.citra.emu",
            packageAliases = listOf("org.citra.citra_emu"),
            activityName = "org.citra.emu.ui.EmulationActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "GamePath",
            supportedPlatformIds = setOf("n3ds"),
            usesDualScreen = true
        ),
        EmulatorProfile(
            id = "dolphin",
            name = "Dolphin (Standalone)",
            packageName = "org.dolphinemu.dolphinemu",
            activityName = "org.dolphinemu.dolphinemu.ui.main.MainActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "AutoStartFile",
            supportedPlatformIds = setOf("gc", "wii"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "dolphin_mmjr",
            name = "Dolphin MMJR2",
            packageName = "org.dolphinemu.mmjr",
            activityName = "org.dolphinemu.dolphinemu.ui.main.MainActivity",
            action = "android.intent.action.MAIN",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "AutoStartFile",
            supportedPlatformIds = setOf("gc", "wii"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "nethersx2",
            name = "NetherSX2 / AetherSX2",
            packageName = "xyz.aethersx2.android",
            packageAliases = listOf("xyz.aethersx2.tturnip"),
            activityName = "xyz.aethersx2.android.EmulationActivity",
            action = "android.intent.action.MAIN",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "bootPath",
            supportedPlatformIds = setOf("ps2"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "armsx2",
            name = "ARMSX2",
            packageName = "com.armsx2",
            packageAliases = listOf("com.nanodata.armsx2"),
            activityName = "com.armsx2.MainActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("ps2"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "duckstation",
            name = "DuckStation (Standalone)",
            packageName = "com.github.stenzek.duckstation",
            activityName = "com.github.stenzek.duckstation.EmulationActivity",
            action = "android.intent.action.MAIN",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "bootPath",
            supportedPlatformIds = setOf("psx"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "ppsspp",
            name = "PPSSPP",
            packageName = "org.ppsspp.ppsspp",
            activityName = "org.ppsspp.ppsspp.PpssppActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("psp"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "ppsspp_gold",
            name = "PPSSPP Gold",
            packageName = "org.ppsspp.ppssppgold",
            activityName = "org.ppsspp.ppsspp.PpssppActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("psp"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "cemu",
            name = "Cemu (Wii U)",
            packageName = "info.cemu.cemu",
            packageAliases = listOf("info.cemu.Cemu"),
            activityName = "info.cemu.cemu.MainActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("wiiu"),
            usesDualScreen = true
        ),
        EmulatorProfile(
            id = "eden",
            name = "Eden (Switch)",
            packageName = "dev.eden.eden_emulator",
            packageAliases = listOf("dev.eden.eden_emulator.nightly"),
            activityName = "org.yuzu.yuzu_emu.activities.EmulationActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("switch"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "sudachi",
            name = "Sudachi (Switch)",
            packageName = "org.sudachi.sudachi_emu",
            activityName = "org.sudachi.sudachi_emu.activities.EmulationActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("switch"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "yuzu",
            name = "Yuzu (Switch)",
            packageName = "org.yuzu.yuzu_emu",
            activityName = "org.yuzu.yuzu_emu.activities.EmulationActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("switch"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "m64plus",
            name = "M64Plus FZ",
            packageName = "org.mupen64plusae.v3.fzurita",
            packageAliases = listOf("org.mupen64plusae.v3.fzurita.pro"),
            activityName = "paulscode.android.mupen64plusae.SplashActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("n64"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "flycast",
            name = "Flycast (Standalone)",
            packageName = "com.flycast.emulator",
            activityName = "com.flycast.emulator.MainActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("dreamcast", "arcade"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "redream",
            name = "Redream",
            packageName = "io.recompiled.redream",
            activityName = "io.recompiled.redream.MainActivity",
            action = "android.intent.action.VIEW",
            uriMode = LaunchUriMode.CONTENT_URI_DATA,
            supportedPlatformIds = setOf("dreamcast"),
            usesDualScreen = false
        ),
        EmulatorProfile(
            id = "vita3k",
            name = "Vita3K",
            packageName = "org.vita3k.emulator",
            activityName = "org.vita3k.emulator.Emulator",
            action = "android.intent.action.MAIN",
            uriMode = LaunchUriMode.POSIX_PATH_EXTRA,
            pathExtraKey = "AppStartParameters",
            supportedPlatformIds = setOf("psvita"),
            usesDualScreen = false
        )
    )

    fun customEntityToProfile(entity: CustomEmulatorEntity): EmulatorProfile {
        val mode = runCatching { LaunchUriMode.valueOf(entity.uriMode) }
            .getOrDefault(LaunchUriMode.CONTENT_URI_DATA)
        val platforms = entity.supportedPlatformIdsCsv
            .split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        return EmulatorProfile(
            id = entity.id,
            name = entity.name,
            packageName = entity.packageName,
            activityName = entity.activityName,
            action = entity.action.ifBlank { "android.intent.action.VIEW" },
            uriMode = mode,
            pathExtraKey = entity.pathExtraKey?.takeIf { it.isNotBlank() },
            corePath = entity.corePath?.takeIf { it.isNotBlank() },
            supportedPlatformIds = platforms,
            usesDualScreen = entity.usesDualScreen,
            isCustom = true
        )
    }

    fun allProfiles(customEmulators: List<CustomEmulatorEntity>): List<EmulatorProfile> {
        return builtInProfiles + customEmulators.map(::customEntityToProfile)
    }

    fun profilesForPlatform(
        platformId: String,
        customEmulators: List<CustomEmulatorEntity>
    ): List<EmulatorProfile> {
        val all = allProfiles(customEmulators)
        return all.filter {
            it.supportedPlatformIds.isEmpty() || platformId in it.supportedPlatformIds
        }
    }

    fun findById(
        id: String?,
        customEmulators: List<CustomEmulatorEntity>
    ): EmulatorProfile? {
        if (id.isNullOrBlank()) return null
        return allProfiles(customEmulators).firstOrNull { it.id == id }
    }
}
