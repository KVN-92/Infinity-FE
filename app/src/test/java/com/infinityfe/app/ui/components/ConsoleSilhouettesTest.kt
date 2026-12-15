package com.infinityfe.app.ui.components

import com.infinityfe.app.R
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.CONSOLES_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleSilhouettesTest {

    @Test
    fun allDefaultPlatforms_resolveToPhotorealisticStudioHardwareRenders() {
        val validStudioRenders = setOf(
            R.drawable.img_console_nes,
            R.drawable.img_console_snes,
            R.drawable.img_console_n64,
            R.drawable.img_console_gc,
            R.drawable.img_console_wii,
            R.drawable.img_console_wiiu,
            R.drawable.img_console_switch,
            R.drawable.img_console_gb,
            R.drawable.img_console_gbc,
            R.drawable.img_console_gba,
            R.drawable.img_console_nds,
            R.drawable.img_console_n3ds,
            R.drawable.img_console_psx,
            R.drawable.img_console_ps2,
            R.drawable.img_console_ps3,
            R.drawable.img_console_psp,
            R.drawable.img_console_psvita,
            R.drawable.img_console_mastersystem,
            R.drawable.img_console_genesis,
            R.drawable.img_console_saturn,
            R.drawable.img_console_dreamcast,
            R.drawable.img_console_gamegear,
            R.drawable.img_console_xbox,
            R.drawable.img_console_atari2600,
            R.drawable.img_console_tg16,
            R.drawable.img_console_neogeo,
            R.drawable.img_console_retro_computer,
            R.drawable.img_studio_arcade_cabinet,
            R.drawable.img_studio_cartridge_console,
            R.drawable.img_studio_optical_console,
            R.drawable.img_studio_retro_handheld,
            R.drawable.img_studio_modern_handheld
        )
        for (platform in DefaultPlatforms.all) {
            if (ConsoleStudioArtCatalog.isSmartOrAndroidFolder(platform.id)) continue
            val resId = ConsoleStudioArtCatalog.studioBackdropResForPlatform(platform.id)
            assertNotNull(
                "Platform '${platform.id}' (${platform.displayName}) must map to a dark-studio hardware render",
                resId
            )
            assertTrue(
                "Platform '${platform.id}' mapped to unexpected resource $resId",
                resId in validStudioRenders
            )
        }
    }

    @Test
    fun consoleFamiliesAndSmartFolders_resolveExpectedStudioRendersAndMonochromeIcons() {
        assertEquals(R.drawable.img_console_nes, ConsoleStudioArtCatalog.studioBackdropResForPlatform("nes"))
        assertEquals(R.drawable.img_console_snes, ConsoleStudioArtCatalog.studioBackdropResForPlatform("snes"))
        assertEquals(R.drawable.img_console_n64, ConsoleStudioArtCatalog.studioBackdropResForPlatform("n64"))
        assertEquals(R.drawable.img_console_psx, ConsoleStudioArtCatalog.studioBackdropResForPlatform("psx"))
        assertEquals(R.drawable.img_console_ps2, ConsoleStudioArtCatalog.studioBackdropResForPlatform("ps2"))
        assertEquals(R.drawable.img_console_gc, ConsoleStudioArtCatalog.studioBackdropResForPlatform("gc"))
        assertEquals(R.drawable.img_console_gba, ConsoleStudioArtCatalog.studioBackdropResForPlatform("gba"))
        assertEquals(R.drawable.img_console_switch, ConsoleStudioArtCatalog.studioBackdropResForPlatform("switch"))
        assertEquals(R.drawable.img_console_n3ds, ConsoleStudioArtCatalog.studioBackdropResForPlatform("n3ds"))
        assertEquals(R.drawable.img_console_nds, ConsoleStudioArtCatalog.studioBackdropResForPlatform("nds"))
        assertEquals(R.drawable.img_console_dreamcast, ConsoleStudioArtCatalog.studioBackdropResForPlatform("dreamcast"))
        assertEquals(R.drawable.img_console_psp, ConsoleStudioArtCatalog.studioBackdropResForPlatform("psp"))
        assertEquals(R.drawable.img_console_psvita, ConsoleStudioArtCatalog.studioBackdropResForPlatform("psvita"))
        assertEquals(R.drawable.img_studio_arcade_cabinet, ConsoleStudioArtCatalog.studioBackdropResForPlatform("arcade"))

        // Smart & Android folders use custom 2D vector emblems without console hardware photos
        assertTrue(ConsoleStudioArtCatalog.isSmartOrAndroidFolder(ALL_GAMES_FOLDER_ID))
        assertTrue(ConsoleStudioArtCatalog.isSmartOrAndroidFolder(FAVORITES_FOLDER_ID))
        assertTrue(ConsoleStudioArtCatalog.isSmartOrAndroidFolder(RECENT_FOLDER_ID))
        assertTrue(ConsoleStudioArtCatalog.isSmartOrAndroidFolder(COLLECTIONS_FOLDER_ID))
        assertTrue(ConsoleStudioArtCatalog.isSmartOrAndroidFolder(CONSOLES_FOLDER_ID))
        assertTrue(ConsoleStudioArtCatalog.isSmartOrAndroidFolder(ANDROID_APPS_PLATFORM_ID))
        assertFalse(ConsoleStudioArtCatalog.isSmartOrAndroidFolder("snes"))

        assertNull(ConsoleStudioArtCatalog.studioBackdropResForPlatform(ALL_GAMES_FOLDER_ID))
        assertNull(ConsoleStudioArtCatalog.studioBackdropResForPlatform(FAVORITES_FOLDER_ID))
        assertNull(ConsoleStudioArtCatalog.studioBackdropResForPlatform(ANDROID_APPS_PLATFORM_ID))
        assertNotNull(ConsoleStudioArtCatalog.monochromeIconForFolder(ALL_GAMES_FOLDER_ID))
        assertNotNull(ConsoleStudioArtCatalog.monochromeIconForFolder(FAVORITES_FOLDER_ID))
    }

    @Test
    fun authenticRetailBoxAspectRatios_matchConsolePackagingFormats() {
        // Landscape cartridge boxes (SNES, N64)
        assertEquals(1.40f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("snes"), 0.001f)
        assertEquals(1.40f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("n64"), 0.001f)
        // Square jewel cases & handheld boxes (PS1, Dreamcast, GBA, GB)
        assertEquals(1.00f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("psx"), 0.001f)
        assertEquals(1.00f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("dreamcast"), 0.001f)
        assertEquals(1.00f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("gba"), 0.001f)
        // Tall slim cases (Switch, PSP)
        assertEquals(0.62f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("switch"), 0.001f)
        assertEquals(0.62f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("psp"), 0.001f)
        // Modern DVD/keep cases (PS2, GameCube, 3DS)
        assertEquals(0.71f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("ps2"), 0.001f)
        assertEquals(0.71f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("gc"), 0.001f)
        assertEquals(0.71f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("n3ds"), 0.001f)
        // Classic vertical cartridge / arcade flyer (NES, Genesis, Arcade)
        assertEquals(0.74f, ConsoleStudioArtCatalog.boxAspectRatioForPlatform("nes"), 0.001f)
    }
}
