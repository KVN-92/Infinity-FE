package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.CustomEmulatorDialog
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

private enum class SettingsTab(val label: String) {
    STORAGE("Storage & ROMs"),
    DUAL_SCREEN("Dual-Screen"),
    SCRAPER("Artwork"),
    EMULATORS("Emulators"),
    CONTROLS("Controls & Home")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: InfinityUiState,
    onPickRomRootTree: () -> Unit,
    onSetManualRomRootPath: (String) -> Unit,
    onPickPlatformFolder: (platformId: String) -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onTriggerScan: () -> Unit,
    onLoadDemoLibrary: () -> Unit,
    onClearDemoLibrary: () -> Unit,
    onSetScreenMode: (ScreenMode) -> Unit,
    onSetDualScreenPreset: (DualScreenPreset) -> Unit,
    onToggleScreenSwap: () -> Unit,
    onSetPreferredSecondaryDisplayId: (Int?) -> Unit,
    onReopenSecondaryScreen: () -> Unit,
    onSetCompanionEnabled: (Boolean) -> Unit,
    onSetAutoYieldDualScreenEmulators: (Boolean) -> Unit,
    onSetCompanionDimOled: (Boolean) -> Unit,
    onSetAutoImportLocalMedia: (Boolean) -> Unit,
    onSaveScraperCredentials: (steamGridKey: String, ssUser: String, ssPass: String) -> Unit,
    onTriggerBatchScrape: (onlyMissing: Boolean) -> Unit,
    onCancelBatchScrape: () -> Unit,
    onSetPlatformDefaultEmulator: (platformId: String, emulatorId: String?) -> Unit,
    onSaveCustomEmulator: (CustomEmulatorEntity) -> Unit,
    onDeleteCustomEmulator: (String) -> Unit,
    onSetButtonGlyphStyle: (ButtonGlyphStyle) -> Unit,
    onSetDynamicAccentEnabled: (Boolean) -> Unit,
    onSetFixedAccentHex: (String) -> Unit,
    onSetShowHiddenGames: (Boolean) -> Unit,
    onSetHomeLauncherEnabled: (Boolean) -> Unit,
    onOpenSystemHomeSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    var activeTab by remember { mutableStateOf(SettingsTab.STORAGE) }
    var editingCustomEmu by remember { mutableStateOf<CustomEmulatorEntity?>(null) }
    var showCreateCustomEmu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                SettingsTab.STORAGE -> {
                    val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Environment.isExternalStorageManager()
                    } else {
                        true
                    }
                    var manualPath by remember(uiState.settings.romRootPath) {
                        mutableStateOf(uiState.settings.romRootPath ?: "/storage/emulated/0/ROMs")
                    }

                    SettingsCard("Storage Permissions & Root ROM Folder") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("All Files Access (Direct POSIX Paths)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (hasAllFiles) "Granted — best compatibility with RetroArch, Dolphin & NetherSX2" else "Recommended for fast scanning & ES-DE media discovery",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (hasAllFiles) InfinityColors.Success else InfinityColors.Warning
                                )
                            }
                            if (!hasAllFiles) {
                                Button(onClick = onRequestAllFilesAccess) {
                                    Text("Grant")
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Current ROM Root: ${uiState.settings.romRootPath ?: uiState.settings.romRootTreeUri ?: "Not configured"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )
                        Spacer(Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPickRomRootTree,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = InfinityColors.OledBlack
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Folder (SAF)", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onTriggerScan,
                                enabled = !uiState.scanProgress.isScanning,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (uiState.scanProgress.isScanning) "Scanning..." else "Rescan Library")
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = manualPath,
                                onValueChange = { manualPath = it },
                                label = { Text("Direct Folder Path") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = { onSetManualRomRootPath(manualPath) }) {
                                Text("Use & Scan")
                            }
                        }

                        if (uiState.scanProgress.isScanning || !uiState.scanProgress.lastMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            if (uiState.scanProgress.isScanning) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = "Scanning ${uiState.scanProgress.currentPlatform} (${uiState.scanProgress.scannedFiles} files)...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            } else {
                                Text(
                                    text = uiState.scanProgress.lastMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.Success
                                )
                            }
                        }
                    }

                    SettingsCard("Sample Preview Library") {
                        Text(
                            text = "Load curated sample entries to test the dual-screen showcase, collections, and companion layout before adding ROMs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onLoadDemoLibrary) { Text("Load Sample Library") }
                            OutlinedButton(onClick = onClearDemoLibrary) { Text("Clear Sample Entries") }
                        }
                    }

                    SettingsCard("Per-Platform Folder Overrides") {
                        uiState.platforms.forEach { pwc ->
                            val p = pwc.platform
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.displayName} (${pwc.gameCount})", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = p.customFolderPath ?: p.customTreeUri ?: "Auto-mapped subfolders: ${p.folderNamesCsv}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextMuted
                                    )
                                }
                                OutlinedButton(onClick = { onPickPlatformFolder(p.id) }) {
                                    Text("Set Folder")
                                }
                            }
                        }
                    }
                }

                SettingsTab.DUAL_SCREEN -> {
                    SettingsCard("Live Display Diagnostics (AYN Thor Max)") {
                        if (uiState.topology.allDisplays.isEmpty()) {
                            Text("Detecting displays...", color = InfinityColors.TextMuted)
                        } else {
                            uiState.topology.allDisplays.forEach { d ->
                                val isChosenSecondary = uiState.topology.secondaryDisplay?.id == d.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = InfinityColors.SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isChosenSecondary) accent else InfinityColors.BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable {
                                            if (!d.isDefault) {
                                                onSetPreferredSecondaryDisplayId(d.id)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Display ${d.id}: ${d.name}" +
                                                    (if (d.isDefault) " [PRIMARY]" else "") +
                                                    (if (isChosenSecondary) " [ACTIVE 2ND]" else ""),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isChosenSecondary) accent else InfinityColors.TextPrimary
                                            )
                                            Text(
                                                text = "${d.widthPx}×${d.heightPx} (${d.aspectLabel}) @ ${d.refreshRateHz.toInt()}Hz • ${d.densityDpi}dpi" +
                                                    if (d.isPresentation) " • FLAG_PRESENTATION" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfinityColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onSetPreferredSecondaryDisplayId(null) }) {
                                Text("Auto Select 2nd Display")
                            }
                            OutlinedButton(onClick = onReopenSecondaryScreen) {
                                Text("Reopen Bottom Screen")
                            }
                        }
                    }

                    SettingsCard("Screen Mode & Layout Presets") {
                        Text("Display Mode", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScreenMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.settings.screenMode == mode,
                                    onClick = { onSetScreenMode(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ScreenMode.AUTO_DUAL -> "Auto Dual-Screen"
                                                ScreenMode.FORCE_SINGLE -> "Force Single-Screen"
                                                ScreenMode.SPLIT_PREVIEW -> "Single-Screen Split Preview"
                                            }
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Dual-Screen Preset", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.settings.dualScreenPreset == DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM,
                                onClick = { onSetDualScreenPreset(DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM) },
                                label = { Text("Showcase Top + Control Deck Bottom") }
                            )
                            FilterChip(
                                selected = uiState.settings.dualScreenPreset == DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM,
                                onClick = { onSetDualScreenPreset(DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM) },
                                label = { Text("Library Top + Companion Details Bottom") }
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        SettingSwitchRow(
                            title = "Swap Top & Bottom Screens",
                            subtitle = "Flips which UI role renders on the 6\" Top vs 3.92\" Bottom screen",
                            checked = uiState.settings.isScreenSwapped,
                            onCheckedChange = { onToggleScreenSwap() }
                        )
                    }

                    SettingsCard("In-Game Bottom Companion") {
                        SettingSwitchRow(
                            title = "Enable In-Game Companion",
                            subtitle = "Shows cover, session timer, telemetry, and game notes on bottom while playing single-screen games",
                            checked = uiState.settings.companionEnabled,
                            onCheckedChange = onSetCompanionEnabled
                        )
                        SettingSwitchRow(
                            title = "Auto-yield for Dual-Screen Emulators",
                            subtitle = "Automatically minimizes bottom companion when launching MelonDS, Azahar, DraStic, or Cemu",
                            checked = uiState.settings.autoYieldDualScreenEmulators,
                            onCheckedChange = onSetAutoYieldDualScreenEmulators
                        )
                        SettingSwitchRow(
                            title = "Start Companion in OLED Blackout",
                            subtitle = "Launches bottom screen dimmed black (#000000) to save battery; double-tap wakes UI",
                            checked = uiState.settings.companionDimOled,
                            onCheckedChange = onSetCompanionDimOled
                        )
                    }
                }

                SettingsTab.SCRAPER -> {
                    var sgdbKey by remember(uiState.settings.steamGridDbApiKey) {
                        mutableStateOf(uiState.settings.steamGridDbApiKey)
                    }
                    var ssUser by remember(uiState.settings.screenScraperUser) {
                        mutableStateOf(uiState.settings.screenScraperUser)
                    }
                    var ssPass by remember(uiState.settings.screenScraperPassword) {
                        mutableStateOf(uiState.settings.screenScraperPassword)
                    }

                    SettingsCard("Local Media & Online Scrapers") {
                        SettingSwitchRow(
                            title = "Auto-import ES-DE / Daijisho Media & gamelist.xml",
                            subtitle = "Reads local downloaded_media and gamelist.xml automatically during library scans",
                            checked = uiState.settings.autoImportLocalMedia,
                            onCheckedChange = onSetAutoImportLocalMedia
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Libretro Thumbnails works automatically with zero account setup. Optionally add SteamGridDB or ScreenScraper credentials for 16:9 heroes, logos, and full synopsis metadata:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = sgdbKey,
                            onValueChange = { sgdbKey = it },
                            label = { Text("SteamGridDB API Key (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ssUser,
                                onValueChange = { ssUser = it },
                                label = { Text("ScreenScraper Username") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ssPass,
                                onValueChange = { ssPass = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { onSaveScraperCredentials(sgdbKey, ssUser, ssPass) }) {
                            Text("Save Credentials")
                        }
                    }

                    SettingsCard("Batch Artwork Scraping") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onTriggerBatchScrape(true) },
                                enabled = !uiState.scrapeProgress.isScraping,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = InfinityColors.OledBlack
                                )
                            ) {
                                Text("Scrape Missing Covers", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onTriggerBatchScrape(false) },
                                enabled = !uiState.scrapeProgress.isScraping
                            ) {
                                Text("Rescrape All")
                            }
                            if (uiState.scrapeProgress.isScraping) {
                                OutlinedButton(onClick = onCancelBatchScrape) {
                                    Text("Cancel")
                                }
                            }
                        }

                        if (uiState.scrapeProgress.isScraping || !uiState.scrapeProgress.lastMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            if (uiState.scrapeProgress.isScraping) {
                                val total = uiState.scrapeProgress.total.coerceAtLeast(1)
                                LinearProgressIndicator(
                                    progress = { uiState.scrapeProgress.completed.toFloat() / total.toFloat() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Scraping ${uiState.scrapeProgress.completed}/${uiState.scrapeProgress.total}: ${uiState.scrapeProgress.currentTitle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            } else {
                                Text(
                                    text = uiState.scrapeProgress.lastMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.Success
                                )
                            }
                        }
                    }
                }

                SettingsTab.EMULATORS -> {
                    SettingsCard("Platform Default Emulators") {
                        uiState.platforms.forEach { pwc ->
                            val p = pwc.platform
                            val compatible = EmulatorCatalog.profilesForPlatform(p.id, uiState.customEmulators)
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(
                                    text = "${p.displayName} (${p.shortName})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InfinityColors.TextPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    compatible.forEach { prof ->
                                        val installed = prof.allCandidatePackages().any { it in uiState.installedPackages }
                                        FilterChip(
                                            selected = p.defaultEmulatorId == prof.id,
                                            onClick = { onSetPlatformDefaultEmulator(p.id, prof.id) },
                                            label = {
                                                Text(if (installed) "${prof.name} ✓" else prof.name)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsCard("Custom Emulator Profiles") {
                        Button(onClick = { showCreateCustomEmu = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Custom Emulator")
                        }
                        Spacer(Modifier.height(8.dp))
                        if (uiState.customEmulators.isEmpty()) {
                            Text(
                                text = "No custom emulators defined yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InfinityColors.TextMuted
                            )
                        } else {
                            uiState.customEmulators.forEach { custom ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(custom.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${custom.packageName} • ${custom.uriMode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.TextSecondary
                                        )
                                    }
                                    IconButton(onClick = { editingCustomEmu = custom }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { onDeleteCustomEmulator(custom.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = InfinityColors.Danger)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsTab.CONTROLS -> {
                    SettingsCard("Gamepad Prompts & Theme") {
                        Text("Face Button Prompt Style", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX,
                                onClick = { onSetButtonGlyphStyle(ButtonGlyphStyle.XBOX) },
                                label = { Text("Xbox (A Confirm / B Back)") }
                            )
                            FilterChip(
                                selected = uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.NINTENDO,
                                onClick = { onSetButtonGlyphStyle(ButtonGlyphStyle.NINTENDO) },
                                label = { Text("Nintendo (B Confirm / A Back)") }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        SettingSwitchRow(
                            title = "Dynamic OLED Accent Colors",
                            subtitle = "Adapts highlights smoothly to selected game box art",
                            checked = uiState.settings.dynamicAccentEnabled,
                            onCheckedChange = onSetDynamicAccentEnabled
                        )

                        if (!uiState.settings.dynamicAccentEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Text("Fixed Accent Color", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf("#38BDF8", "#6366F1", "#EC4899", "#22C55E", "#F59E0B", "#EF4444").forEach { hex ->
                                    val c = DynamicPaletteExtractor.parseColorSafe(hex)
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .clickable { onSetFixedAccentHex(hex) }
                                    )
                                }
                            }
                        }

                        SettingSwitchRow(
                            title = "Show Hidden Games",
                            subtitle = "Reveal games hidden from the main library",
                            checked = uiState.settings.showHiddenGames,
                            onCheckedChange = onSetShowHiddenGames
                        )
                    }

                    SettingsCard("Android Home Launcher Mode") {
                        SettingSwitchRow(
                            title = "Enable Infinity-FE as Home Launcher Option",
                            subtitle = "Disabled by default so it won't hijack your launcher until enabled",
                            checked = uiState.settings.homeLauncherEnabled,
                            onCheckedChange = onSetHomeLauncherEnabled
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onOpenSystemHomeSettings) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Android Default Home Settings")
                        }
                    }
                }
            }
        }
    }

    if (showCreateCustomEmu) {
        CustomEmulatorDialog(
            onDismiss = { showCreateCustomEmu = false },
            onSave = {
                onSaveCustomEmulator(it)
                showCreateCustomEmu = false
            }
        )
    }

    editingCustomEmu?.let { target ->
        CustomEmulatorDialog(
            initial = target,
            onDismiss = { editingCustomEmu = null },
            onSave = {
                onSaveCustomEmulator(it)
                editingCustomEmu = null
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InfinityColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
