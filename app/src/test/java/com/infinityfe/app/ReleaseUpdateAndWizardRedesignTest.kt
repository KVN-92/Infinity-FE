package com.infinityfe.app

import com.infinityfe.app.data.backup.KidsStatsExcelExporter
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.EsdeFolderTarget
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.SetupWizardUiState
import com.infinityfe.app.scanner.RomFileParser
import com.infinityfe.app.scanner.ScannedFileEntry
import com.infinityfe.app.session.ChildActivityLedger
import com.infinityfe.app.session.ChildGameStatRecord
import com.infinityfe.app.session.ChildProfileActivityRecord
import com.infinityfe.app.session.ChildSessionEntry
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.screens.plainEnglishGuideFor
import com.infinityfe.app.ui.viewmodel.canonicalEsdeConsoleFolderNames
import com.infinityfe.app.ui.viewmodel.resolveEsdeFolderTargets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ReleaseUpdateAndWizardRedesignTest {

    @Test
    fun romFileParserSkipsUpdateDlcPatchAddonModFoldersAndLooseFilesAcrossAllConsoles() {
        // Subfolder detection
        assertTrue(RomFileParser.isIgnoredDirectory("Updates"))
        assertTrue(RomFileParser.isIgnoredDirectory("DLC"))
        assertTrue(RomFileParser.isIgnoredDirectory("patches"))
        assertTrue(RomFileParser.isIgnoredDirectory("Add-Ons"))
        assertTrue(RomFileParser.isIgnoredDirectory("Mods"))
        assertTrue(RomFileParser.isIgnoredDirectory("Title Updates"))
        assertFalse(RomFileParser.isIgnoredDirectory("switch"))
        assertFalse(RomFileParser.isIgnoredDirectory("Super Mario Odyssey"))

        // Switch & modern loose files (Update / DLC tags & Title IDs)
        assertTrue(RomFileParser.isCompanionAddonOrUpdateFile("Mario Kart 8 Deluxe [0100152000022800][v327680].nsp"))
        assertTrue(RomFileParser.isCompanionAddonOrUpdateFile("Mario Kart 8 Booster Course Pass [0100152000023001][v0].nsp"))
        assertTrue(RomFileParser.isCompanionAddonOrUpdateFile("Zelda BOTW [UPD][v1.6.0].nsp"))
        assertTrue(RomFileParser.isCompanionAddonOrUpdateFile("Super Smash Bros Ultimate (DLC Pack 2).nsp"))
        assertTrue(RomFileParser.isCompanionAddonOrUpdateFile("Monster Hunter [Update 1.4.2].xci"))
        assertTrue(RomFileParser.isCompanionAddonOrUpdateFile("Game Patch v2 [Patch].cia"))

        // Base games & bundled repacks MUST NOT be skipped
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("Mario Kart 8 Deluxe [0100152000022000][v0].nsp"))
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("Hades [Base+UPD][v1.0.38290].xci"))
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("Super Mario Bros 3 (USA).nes"))

        // False-positive real titles containing words like Mod / DLC / Patch MUST NOT be skipped
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("DLC Quest (USA).nsp"))
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("Garry's Mod (USA).iso"))
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("Pumpkin Patch (USA).gba"))
        assertFalse(RomFileParser.isCompanionAddonOrUpdateFile("ModNation Racers (USA).iso"))

        // filterPlayableEntries drops loose updates/DLC while keeping base games
        val filtered = RomFileParser.filterPlayableEntries(
            entries = listOf(
                ScannedFileEntry("Mario Kart 8 Deluxe [0100152000022000][v0].nsp", "/roms/switch/mk8.nsp", null, 100L, 1L),
                ScannedFileEntry("Mario Kart 8 Deluxe [0100152000022800][v327680].nsp", "/roms/switch/mk8_upd.nsp", null, 50L, 1L),
                ScannedFileEntry("Mario Kart 8 Deluxe [DLC].nsp", "/roms/switch/mk8_dlc.nsp", null, 20L, 1L)
            ),
            supportedExtensions = setOf("nsp", "xci")
        )
        assertEquals(1, filtered.size)
        assertEquals("Mario Kart 8 Deluxe [0100152000022000][v0].nsp", filtered.first().name)
    }

    @Test
    fun kidsStatsExcelExporterGeneratesValidFourSheetXlsxWorkbook() {
        val nowMs = 1_735_000_000_000L
        val profiles = listOf(
            ChildProfileConfig(index = 0, name = "Leo & Mia", playtimeLimitMinutes = 60, remainingSeconds = 1800),
            ChildProfileConfig(index = 1, name = "Sam", playtimeLimitMinutes = 45, remainingSeconds = 2700),
            ChildProfileConfig(index = 2, name = "Ava", playtimeLimitMinutes = 0, remainingSeconds = 0)
        )
        val ledger = ChildActivityLedger(
            profiles = mapOf(
                0 to ChildProfileActivityRecord(
                    profileIndex = 0,
                    totalPlaytimeSeconds = 1800L,
                    totalSessionCount = 1,
                    gameStats = mapOf(
                        1L to ChildGameStatRecord(
                            gameId = 1L,
                            title = "Mario Kart <Deluxe> & Co",
                            platformId = "switch",
                            platformName = "Nintendo Switch",
                            totalSeconds = 1800L,
                            launchCount = 1,
                            lastPlayedEpochMs = nowMs - 1_800_000L
                        )
                    ),
                    recentSessions = listOf(
                        ChildSessionEntry(
                            title = "Mario Kart <Deluxe> & Co",
                            subtitle = "Nintendo Switch",
                            startedAtEpochMs = nowMs - 1_800_000L,
                            durationSeconds = 1800L
                        )
                    )
                ),
                1 to ChildProfileActivityRecord(
                    profileIndex = 1,
                    totalPlaytimeSeconds = 900L,
                    totalSessionCount = 1,
                    gameStats = mapOf(
                        2L to ChildGameStatRecord(
                            gameId = 2L,
                            title = "Pokemon Emerald",
                            platformId = "gba",
                            platformName = "Game Boy Advance",
                            totalSeconds = 900L,
                            launchCount = 1,
                            lastPlayedEpochMs = nowMs - 900_000L
                        )
                    )
                )
            )
        )

        val out = ByteArrayOutputStream()
        val result = KidsStatsExcelExporter.exportToXlsx(
            outputStream = out,
            profiles = profiles,
            ledger = ledger,
            nowMs = nowMs
        )
        assertTrue(result.isSuccess)
        val summary = result.getOrThrow()
        assertEquals(4, summary.sheetCount) // Family Summary + 3 child tabs
        assertEquals(3, summary.profileCount)
        assertTrue(summary.totalRowCount > 20)

        // Inspect generated ZIP entries & XML escaping
        val entries = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet3.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet4.xml"))

        val workbookXml = entries["xl/workbook.xml"]!!
        assertTrue(workbookXml.contains("Family Summary"))
        assertTrue(workbookXml.contains("Leo &amp; Mia"))
        assertTrue(workbookXml.contains("Sam"))
        assertTrue(workbookXml.contains("Ava"))

        val child1Xml = entries["xl/worksheets/sheet2.xml"]!!
        assertTrue(child1Xml.contains("Mario Kart &lt;Deluxe&gt; &amp; Co"))
    }

    @Test
    fun settingsPlainEnglishGuideHasActionableHandheldTipsWithoutPressAPlaceholder() {
        val glyphs = buttonGlyphsFor(ButtonGlyphStyle.XBOX)
        for (sub in SettingsSubcategory.entries) {
            val guide = plainEnglishGuideFor(
                category = com.infinityfe.app.display.SettingsCategory.DISPLAY,
                subcategory = sub,
                focusedMeta = FocusedSettingsItemMeta(
                    key = "sample_${sub.name}",
                    title = "Sample Control",
                    description = "Sample detail",
                    kind = SettingsControlKind.ACTION,
                    hint = "Press A to enter"
                ),
                isDetailFocused = true,
                isEditingText = false,
                glyphs = glyphs
            )
            val tip = guide.tip.orEmpty()
            assertFalse(
                "Guide for $sub should filter generic 'Press A to' echo: $tip",
                tip.contains("Press A to", ignoreCase = true)
            )
            assertTrue("Guide for $sub should have a meaningful handheld tip", tip.length >= 20)
        }
    }

    @Test
    fun setupWizardEightStepDefaultsAndEsdeFolderResolverWorkCleanly() {
        val wiz = SetupWizardUiState()
        assertEquals(8, SetupWizardUiState.TOTAL_STEPS)
        assertFalse(wiz.createConsoleSubfolders)
        assertEquals(EsdeFolderTarget.PRIMARY, wiz.esdeFolderTarget)

        val coordinator = DualScreenCoordinator()
        coordinator.setWizardStep(7)
        assertEquals(7, coordinator.state.value.setupWizard.currentStep)
        coordinator.setWizardStep(8)
        assertEquals(8, coordinator.state.value.setupWizard.currentStep)
        coordinator.setWizardEsdeFolderTarget(EsdeFolderTarget.BOTH)
        assertEquals(EsdeFolderTarget.BOTH, coordinator.state.value.setupWizard.esdeFolderTarget)

        val esdeFolders = canonicalEsdeConsoleFolderNames()
        assertTrue(esdeFolders.containsAll(listOf("snes", "gba", "gc", "ps2", "switch", "psp", "nds", "n3ds", "n64", "psx")))

        val primaryOnly = resolveEsdeFolderTargets(
            target = EsdeFolderTarget.PRIMARY,
            primaryPath = "/storage/emulated/0/Infinity FE/Games",
            primaryTreeUri = null,
            secondaryPath = "/storage/SDCARD/ROMs",
            secondaryTreeUri = null
        )
        assertEquals(1, primaryOnly.size)
        assertEquals("/storage/emulated/0/Infinity FE/Games", primaryOnly[0].first)

        val secondaryOnly = resolveEsdeFolderTargets(
            target = EsdeFolderTarget.SECONDARY,
            primaryPath = "/storage/emulated/0/Infinity FE/Games",
            primaryTreeUri = null,
            secondaryPath = "/storage/SDCARD/ROMs",
            secondaryTreeUri = null
        )
        assertEquals(1, secondaryOnly.size)
        assertEquals("/storage/SDCARD/ROMs", secondaryOnly[0].first)

        val bothTargets = resolveEsdeFolderTargets(
            target = EsdeFolderTarget.BOTH,
            primaryPath = "/storage/emulated/0/Infinity FE/Games",
            primaryTreeUri = null,
            secondaryPath = "/storage/SDCARD/ROMs",
            secondaryTreeUri = null
        )
        assertEquals(2, bothTargets.size)
    }
}
