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
            primaryPath = "/storage/emulated/0/Infinity Launcher/Games",
            primaryTreeUri = null,
            secondaryPath = "/storage/SDCARD/ROMs",
            secondaryTreeUri = null
        )
        assertEquals(1, primaryOnly.size)
        assertEquals("/storage/emulated/0/Infinity Launcher/Games", primaryOnly[0].first)

        val secondaryOnly = resolveEsdeFolderTargets(
            target = EsdeFolderTarget.SECONDARY,
            primaryPath = "/storage/emulated/0/Infinity Launcher/Games",
            primaryTreeUri = null,
            secondaryPath = "/storage/SDCARD/ROMs",
            secondaryTreeUri = null
        )
        assertEquals(1, secondaryOnly.size)
        assertEquals("/storage/SDCARD/ROMs", secondaryOnly[0].first)

        val bothTargets = resolveEsdeFolderTargets(
            target = EsdeFolderTarget.BOTH,
            primaryPath = "/storage/emulated/0/Infinity Launcher/Games",
            primaryTreeUri = null,
            secondaryPath = "/storage/SDCARD/ROMs",
            secondaryTreeUri = null
        )
        assertEquals(2, bothTargets.size)
    }

    @Test
    fun setupWizardStep7ColumnAwareNavigationAndSliderAdjustLockWorkPredictably() {
        val coordinator = DualScreenCoordinator()
        coordinator.setWizardStep(7)
        // Step 7 layout:
        // Left col (col = 0): 0=(0,0) Music toggle, 1=(1,0) Music vol, 2=(2,0) UI vol, 3=(3,0) Vibration
        // Right 2x2 glyphs:   4=(0,1) Xbox, 5=(0,2) PS, 6=(3,1) Nintendo, 7=(3,2) Generic
        // Footer:             8=(5,0) Continue
        val step7Grid = mapOf(
            0 to (0 to 0),
            1 to (1 to 0),
            2 to (2 to 0),
            3 to (3 to 0),
            4 to (0 to 1),
            5 to (0 to 2),
            6 to (3 to 1),
            7 to (3 to 2),
            8 to (5 to 0)
        )
        coordinator.setWizardLayout(
            itemCount = 9,
            gridPositions = step7Grid,
            allowCrossRowColumnJump = true
        )

        // Straight down left column: 0 -> 1 -> 2 -> 3 -> 8
        assertEquals(0, coordinator.state.value.setupWizard.focusedIndex)
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals(1, coordinator.state.value.setupWizard.focusedIndex)
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals(2, coordinator.state.value.setupWizard.focusedIndex)
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals(3, coordinator.state.value.setupWizard.focusedIndex)
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals(8, coordinator.state.value.setupWizard.focusedIndex)

        // Right from Continue (row 4, col 0) stays on Continue (dead-end, does not jump up to row 2 glyphs)
        coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = 1)
        assertEquals(8, coordinator.state.value.setupWizard.focusedIndex)

        // Right from Music Volume (1, 0) jumps cleanly across to Xbox (0, 1)
        coordinator.setWizardFocusedIndex(1)
        coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = 1)
        assertEquals(4, coordinator.state.value.setupWizard.focusedIndex)

        // Down from Xbox (0, 1) goes straight down col 1 to Nintendo (2, 1), NOT into sliders
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals(6, coordinator.state.value.setupWizard.focusedIndex)

        // Down from Nintendo (2, 1) reaches footer Continue (4, 0)
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals(8, coordinator.state.value.setupWizard.focusedIndex)

        // Right from Vibration (3, 0) jumps cleanly across to Nintendo (2, 1)
        coordinator.setWizardFocusedIndex(3)
        coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = 1)
        assertEquals(6, coordinator.state.value.setupWizard.focusedIndex)

        // Right from Nintendo (2, 1) -> Generic (2, 2) -> Up -> PlayStation (0, 2) -> Left -> Xbox (0, 1)
        coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = 1)
        assertEquals(7, coordinator.state.value.setupWizard.focusedIndex)
        coordinator.moveWizardGridFocus(deltaRow = -1, deltaCol = 0)
        assertEquals(5, coordinator.state.value.setupWizard.focusedIndex)
        coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = -1)
        assertEquals(4, coordinator.state.value.setupWizard.focusedIndex)

        // Slider adjust lock clears automatically on navigation, focus jump, or step change
        coordinator.setWizardFocusedIndex(1)
        coordinator.setWizardAdjustingSlider(true)
        assertTrue(coordinator.state.value.setupWizard.isAdjustingSlider)
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertFalse(coordinator.state.value.setupWizard.isAdjustingSlider)
        assertEquals(2, coordinator.state.value.setupWizard.focusedIndex)

        coordinator.setWizardAdjustingSlider(true)
        coordinator.setWizardStep(8)
        assertFalse(coordinator.state.value.setupWizard.isAdjustingSlider)
    }

    @Test
    fun settingsTwoColumnQuickStepAndAsymmetricVerticalIsolationWork() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SOUND_AND_CONTROLS_TAB)
        coordinator.setSettingsDetailItemCount(6)
        coordinator.setSettingsGridPositions(
            mapOf(
                0 to (0 to 0),
                1 to (0 to 1),
                2 to (1 to 0),
                3 to (1 to 1),
                4 to (2 to 0),
                5 to (2 to 1)
            )
        )
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "ctrl_haptic_strength",
                title = "Haptic Vibration Level",
                description = "Adjust rumble",
                kind = SettingsControlKind.STEPPER
            )
        )

        // In 2-column Settings browse mode, LB/RB quick-steps a focused STEPPER directly
        val beforeNonce = coordinator.state.value.settingsStepNonce
        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.NEXT_PLATFORM
            )
        )
        assertEquals(beforeNonce + 1, coordinator.state.value.settingsStepNonce)
        assertEquals(1, coordinator.state.value.settingsStepDelta)

        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.PREV_PLATFORM
            )
        )
        assertEquals(beforeNonce + 2, coordinator.state.value.settingsStepNonce)
        assertEquals(-1, coordinator.state.value.settingsStepDelta)

        // Pressing [A] locks adjust mode; LEFT/RIGHT and LB/RB both step while locked
        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.CONFIRM
            )
        )
        assertTrue(coordinator.state.value.isAdjustingSettingsControl)
        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.RIGHT
            )
        )
        assertEquals(beforeNonce + 3, coordinator.state.value.settingsStepNonce)
        assertEquals(1, coordinator.state.value.settingsStepDelta)
        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.PREV_PLATFORM
            )
        )
        assertEquals(beforeNonce + 4, coordinator.state.value.settingsStepNonce)
        assertEquals(-1, coordinator.state.value.settingsStepDelta)

        // Pressing DOWN unlocks adjust mode and moves straight down col 0 (0 -> 2)
        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.DOWN
            )
        )
        assertFalse(coordinator.state.value.isAdjustingSettingsControl)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)

        // Child Mode: LB/RB keeps switching Child 1..3 tabs when not locked in adjust mode,
        // and asymmetric 2-pane scrolling down the shorter Left pane stays at the Left pane bottom
        coordinator.selectSettingsSubcategory(SettingsSubcategory.CHILD_AND_GUEST_MODE)
        coordinator.setSettingsDetailItemCount(6)
        coordinator.setSettingsGridPositions(
            positions = mapOf(
                0 to (0 to 0),
                1 to (0 to 1),
                2 to (1 to 0), // Left pane top
                3 to (1 to 1), // Right pane row 1
                4 to (2 to 1), // Right pane row 2
                5 to (3 to 1)  // Right pane row 3
            ),
            allowCrossRowColumnJump = true
        )
        coordinator.focusSettingsDetailItem(2)
        coordinator.moveSettingsGridFocus(deltaRow = 1, deltaCol = 0, columns = 2)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)

        val initialChildTab = coordinator.state.value.selectedChildSettingsTabIndex
        assertTrue(
            com.infinityfe.app.ui.input.handleSettingsGamepadAction(
                coordinator,
                com.infinityfe.app.ui.input.GamepadAction.NEXT_PLATFORM
            )
        )
        assertEquals(initialChildTab + 1, coordinator.state.value.selectedChildSettingsTabIndex)
    }

    @Test
    fun setupWizardScreenModeDockDefaultsAndSmartContinueStatesWorkCleanly() {
        val defaultSettings = com.infinityfe.app.data.prefs.AppSettings()
        assertTrue(defaultSettings.bottomDockEnabled)
        assertTrue(defaultSettings.autoHideBottomDock)

        assertEquals("Screen Mode", com.infinityfe.app.ui.screens.wizardStepMetaFor(2).title)

        // Skippable & unfocused -> "Start to Continue"
        assertEquals(
            "Start to Continue",
            com.infinityfe.app.ui.screens.wizardContinueButtonLabel(
                isSkippable = true,
                isFocused = false,
                confirmGlyph = "A"
            )
        )
        // Skippable & focused -> "Press <confirmGlyph> to Continue"
        assertEquals(
            "Press A to Continue",
            com.infinityfe.app.ui.screens.wizardContinueButtonLabel(
                isSkippable = true,
                isFocused = true,
                confirmGlyph = "A"
            )
        )
        assertEquals(
            "Press B to Continue",
            com.infinityfe.app.ui.screens.wizardContinueButtonLabel(
                isSkippable = true,
                isFocused = true,
                confirmGlyph = "B"
            )
        )
        // Unskippable (Step 3 without Full Folder Access) -> monochrome border & locked label
        assertEquals(
            "Start to Continue",
            com.infinityfe.app.ui.screens.wizardContinueButtonLabel(
                isSkippable = false,
                isFocused = true,
                confirmGlyph = "A"
            )
        )
        assertEquals(
            com.infinityfe.app.ui.screens.WizardMonochromeBorder,
            com.infinityfe.app.ui.screens.wizardSmartContinueAccent(
                isEdited = false,
                stepAccent = com.infinityfe.app.ui.theme.InfinityColors.Success,
                enabled = false,
                isFocused = true
            )
        )
    }

    @Test
    fun setupWizardBottomTapJumpRespectsStorageLockAndClearsSubEditors() {
        val coordinator = DualScreenCoordinator()
        coordinator.setWizardStep(1)

        // Steps 1–3 are unlocked before storage permission; Steps 4–8 are locked
        assertTrue(coordinator.isWizardStepUnlocked(1, hasAllFilesAccess = false))
        assertTrue(coordinator.isWizardStepUnlocked(2, hasAllFilesAccess = false))
        assertTrue(coordinator.isWizardStepUnlocked(3, hasAllFilesAccess = false))
        assertFalse(coordinator.isWizardStepUnlocked(4, hasAllFilesAccess = false))
        assertFalse(coordinator.isWizardStepUnlocked(8, hasAllFilesAccess = false))

        // Jumping to Step 2 succeeds without storage permission
        assertTrue(coordinator.jumpToWizardStep(2, hasAllFilesAccess = false))
        assertEquals(2, coordinator.state.value.setupWizard.currentStep)

        // Jumping to Step 5 without storage permission is blocked and posts a clear hint
        assertFalse(coordinator.jumpToWizardStep(5, hasAllFilesAccess = false))
        assertEquals(2, coordinator.state.value.setupWizard.currentStep)
        assertTrue(
            coordinator.state.value.statusMessage.orEmpty()
                .contains("Full Folder Access", ignoreCase = true)
        )

        // Once Full Folder Access is granted, Steps 4–8 unlock and jumping clears active sub-editors & slider lock
        assertTrue(coordinator.isWizardStepUnlocked(4, hasAllFilesAccess = true))
        assertTrue(coordinator.isWizardStepUnlocked(8, hasAllFilesAccess = true))

        coordinator.setWizardStep(6)
        coordinator.openWizardOnlineEditor("romm")
        coordinator.setWizardAdjustingSlider(true)
        assertEquals("romm", coordinator.state.value.setupWizard.editingOnlineService)
        assertTrue(coordinator.state.value.setupWizard.isAdjustingSlider)

        assertTrue(coordinator.jumpToWizardStep(4, hasAllFilesAccess = true))
        assertEquals(4, coordinator.state.value.setupWizard.currentStep)
        assertEquals(null, coordinator.state.value.setupWizard.editingOnlineService)
        assertFalse(coordinator.state.value.setupWizard.isAdjustingSlider)
    }
}

