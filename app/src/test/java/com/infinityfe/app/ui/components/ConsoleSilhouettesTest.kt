package com.infinityfe.app.ui.components

import androidx.compose.ui.graphics.Color
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ConsoleSilhouettesTest {

    @Test
    fun allDefaultPlatforms_resolveToDedicatedHardwareKeys() {
        val allPlatforms = DefaultPlatforms.all
        for (platform in allPlatforms) {
            val key = resolveSilhouetteKey(platform.id, ConsoleTileKind.ROM_PLATFORM)
            assertNotEquals(
                "Platform '${platform.id}' (${platform.displayName}) should map to dedicated hardware, not folder fallback",
                "consoles_folder",
                key
            )
        }
    }

    @Test
    fun iconicEditionsAndSmartFolders_resolveDistinctKeys() {
        assertEquals("gba", resolveSilhouetteKey("gba", ConsoleTileKind.ROM_PLATFORM))
        assertEquals("snes", resolveSilhouetteKey("snes", ConsoleTileKind.ROM_PLATFORM))
        assertEquals("psx", resolveSilhouetteKey("psx", ConsoleTileKind.ROM_PLATFORM))
        assertEquals("ps2", resolveSilhouetteKey("ps2", ConsoleTileKind.ROM_PLATFORM))
        assertEquals("ps3", resolveSilhouetteKey("ps3", ConsoleTileKind.ROM_PLATFORM))
        assertEquals("ps4", resolveSilhouetteKey("ps4", ConsoleTileKind.ROM_PLATFORM))
        assertEquals("ps5", resolveSilhouetteKey("ps5", ConsoleTileKind.ROM_PLATFORM))

        // Android maps to open matte-black AYN Thor clamshell
        assertEquals("android", resolveSilhouetteKey(ANDROID_APPS_PLATFORM_ID, ConsoleTileKind.ANDROID_GAMES))
        assertEquals("android", resolveSilhouetteKey("android", ConsoleTileKind.ROM_PLATFORM))

        // Smart Folders map to glowing glass emblems
        assertEquals("consoles_folder", resolveSilhouetteKey(ALL_GAMES_FOLDER_ID, ConsoleTileKind.ALL_GAMES_FOLDER))
        assertEquals("favorites", resolveSilhouetteKey(FAVORITES_FOLDER_ID, ConsoleTileKind.FAVORITES_FOLDER))
        assertEquals("recent", resolveSilhouetteKey(RECENT_FOLDER_ID, ConsoleTileKind.RECENT_FOLDER))
        assertEquals("collections", resolveSilhouetteKey(COLLECTIONS_FOLDER_ID, ConsoleTileKind.COLLECTIONS_FOLDER))
        assertEquals("custom_folder", resolveSilhouetteKey("custom_1", ConsoleTileKind.CUSTOM_FOLDER))
    }

    @Test
    fun factoryHardwarePalettes_matchAuthenticConsoleFinishesAndEraScreens() {
        val fallback = Color(0xFF22D3EE)

        // Original Horizontal Indigo GBA (AGB-001)
        val gba = resolveFactoryHardwareColors("gba", fallback)
        assertEquals(Color(0xFF5447B8), gba.shellTop)
        assertEquals(Color(0xFFCFD4DF), gba.trimLight)
        assertEquals(Color(0xFF34D399), gba.ledColor)

        // North American Boxy Grey & Purple SNES
        val snes = resolveFactoryHardwareColors("snes", fallback)
        assertEquals(Color(0xFFD2D5DC), snes.shellTop)
        assertEquals(Color(0xFF6D4AFF), snes.primaryAccent)
        assertEquals(Color(0xFFB59CFF), snes.secondaryAccent)

        // DMG-01 Game Boy Pea-Green Dot-Matrix LCD
        val gb = resolveFactoryHardwareColors("gb", fallback)
        assertEquals(Color(0xFF9BBC0F), gb.screenTop)

        // PlayStation 1, 2, and 3 Launch Fat Models have distinct authentic finishes
        val ps1 = resolveFactoryHardwareColors("psx", fallback)
        val ps2 = resolveFactoryHardwareColors("ps2", fallback)
        val ps3 = resolveFactoryHardwareColors("ps3", fallback)
        assertNotEquals(ps1.shellTop, ps2.shellTop)
        assertNotEquals(ps2.trimLight, ps3.trimLight)

        // Open Matte-Black Clamshell AYN Thor for Android (Dual-Screen) vs AYN Odin 3 (Single-Screen)
        val thor = resolveFactoryHardwareColors("android", fallback)
        assertNotEquals(fallback, thor.shellTop)

        assertEquals("android_odin3", resolveSilhouetteKey("android_odin3", ConsoleTileKind.ANDROID_GAMES))
        assertEquals("android_odin3", resolveSilhouetteKey("android_odin3", ConsoleTileKind.ROM_PLATFORM))
        val odin3 = resolveFactoryHardwareColors("android_odin3", fallback)
        assertNotEquals(fallback, odin3.shellTop)
        assertEquals(Color(0xFF22D3EE), odin3.ledColor)
    }
}
