package com.infinityfe.app.data.backup

import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.session.ChildActivityLedger
import com.infinityfe.app.session.ChildActivityStatsStore
import com.infinityfe.app.session.ChildProfileStatsSummary
import com.infinityfe.app.ui.viewmodel.ChildAllowlistCountsSummary
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class KidsStatsExportSummary(
    val sheetCount: Int,
    val totalRowCount: Int,
    val profileCount: Int
)

/**
 * Pure-Kotlin native OOXML Excel (`.xlsx`) workbook generator for Kids Stats.
 * Produces a valid multi-sheet spreadsheet with a `Family Summary` sheet plus
 * dedicated per-child worksheets (`Child 1`, `Child 2`, `Child 3`) containing
 * daily limits, 7-day breakdowns, top played games, consoles, apps, and recent sessions.
 */
object KidsStatsExcelExporter {

    private sealed interface ExcelCell {
        val styleIndex: Int

        data class Text(val value: String, override val styleIndex: Int = STYLE_BODY) : ExcelCell
        data class Number(val value: Double, override val styleIndex: Int = STYLE_BODY) : ExcelCell
    }

    private data class ExcelSheet(
        val name: String,
        val colWidths: List<Double>,
        val rows: List<List<ExcelCell>>
    )

    private const val STYLE_BODY = 0
    private const val STYLE_HEADER = 1
    private const val STYLE_SECTION = 2
    private const val STYLE_TITLE = 3

    private val GENERATED_FMT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    fun exportToXlsx(
        outputStream: OutputStream,
        profiles: List<ChildProfileConfig>,
        ledger: ChildActivityLedger,
        allowlistSummaries: List<ChildAllowlistCountsSummary> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): Result<KidsStatsExportSummary> = runCatching {
        val summaries = profiles.mapIndexed { idx, profile ->
            ChildActivityStatsStore.buildProfileStatsSummary(
                ledger = ledger,
                profileIndex = idx,
                dailyLimitMinutes = profile.playtimeLimitMinutes,
                nowMs = nowMs
            )
        }

        val generatedStamp = Instant.ofEpochMilli(nowMs)
            .atZone(ZoneId.systemDefault())
            .format(GENERATED_FMT)

        val usedSheetNames = mutableSetOf<String>()
        val sheets = mutableListOf<ExcelSheet>()

        val summarySheetName = makeUniqueSheetName("Family Summary", usedSheetNames)
        sheets += buildFamilySummarySheet(
            sheetName = summarySheetName,
            generatedStamp = generatedStamp,
            profiles = profiles,
            summaries = summaries,
            allowlistSummaries = allowlistSummaries
        )

        profiles.forEachIndexed { idx, profile ->
            val rawName = profile.name.ifBlank { "Child ${idx + 1}" }
            val uniqueName = makeUniqueSheetName(rawName, usedSheetNames)
            val summary = summaries[idx]
            val allowlist = allowlistSummaries.getOrNull(idx)
            sheets += buildChildProfileSheet(
                sheetName = uniqueName,
                generatedStamp = generatedStamp,
                profile = profile,
                summary = summary,
                allowlist = allowlist
            )
        }

        writeWorkbookZip(outputStream, sheets)
        KidsStatsExportSummary(
            sheetCount = sheets.size,
            totalRowCount = sheets.sumOf { it.rows.size },
            profileCount = profiles.size
        )
    }

    internal fun sanitizeSheetName(raw: String, fallback: String = "Sheet"): String {
        val cleaned = raw
            .replace(Regex("""[:\\/?*\[\]]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('\'')
        val base = cleaned.ifEmpty { fallback }
        return base.take(31).trimEnd().ifEmpty { fallback }
    }

    private fun makeUniqueSheetName(raw: String, usedLower: MutableSet<String>): String {
        val base = sanitizeSheetName(raw)
        if (usedLower.add(base.lowercase(Locale.US))) return base
        var suffix = 2
        while (suffix < 99) {
            val tag = " ($suffix)"
            val candidate = (base.take(31 - tag.length).trimEnd() + tag)
            if (usedLower.add(candidate.lowercase(Locale.US))) return candidate
            suffix++
        }
        val fallback = "Sheet${usedLower.size + 1}"
        usedLower.add(fallback.lowercase(Locale.US))
        return fallback
    }

    private fun buildFamilySummarySheet(
        sheetName: String,
        generatedStamp: String,
        profiles: List<ChildProfileConfig>,
        summaries: List<ChildProfileStatsSummary>,
        allowlistSummaries: List<ChildAllowlistCountsSummary>
    ): ExcelSheet {
        val rows = mutableListOf<List<ExcelCell>>()
        rows += listOf(ExcelCell.Text("Infinity Launcher Family Kids Stats Report", STYLE_TITLE))
        rows += listOf(
            ExcelCell.Text("Generated", STYLE_SECTION),
            ExcelCell.Text(generatedStamp, STYLE_BODY)
        )
        rows.add(emptyList())

        val familyTodaySecs = summaries.sumOf { it.todayPlayedSeconds }
        val familyWeekSecs = summaries.sumOf { it.weekTotalSeconds }
        val familyAllTimeSecs = summaries.sumOf { it.allTimeSeconds }
        val familySessions = summaries.sumOf { it.allTimeSessions }

        rows += listOf(ExcelCell.Text("FAMILY TOTALS", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Metric", STYLE_HEADER),
            ExcelCell.Text("Formatted", STYLE_HEADER),
            ExcelCell.Text("Minutes / Count", STYLE_HEADER)
        )
        rows += listOf(
            ExcelCell.Text("Today's Family Playtime"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(familyTodaySecs)),
            ExcelCell.Number(roundMinutes(familyTodaySecs))
        )
        rows += listOf(
            ExcelCell.Text("7-Day Family Playtime"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(familyWeekSecs)),
            ExcelCell.Number(roundMinutes(familyWeekSecs))
        )
        rows += listOf(
            ExcelCell.Text("All-Time Family Playtime"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(familyAllTimeSecs)),
            ExcelCell.Number(roundMinutes(familyAllTimeSecs))
        )
        rows += listOf(
            ExcelCell.Text("All-Time Play Sessions"),
            ExcelCell.Text("$familySessions sessions"),
            ExcelCell.Number(familySessions.toDouble())
        )
        rows.add(emptyList())

        rows += listOf(ExcelCell.Text("PER-CHILD OVERVIEW", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Child Profile", STYLE_HEADER),
            ExcelCell.Text("Daily Limit", STYLE_HEADER),
            ExcelCell.Text("Remaining Today", STYLE_HEADER),
            ExcelCell.Text("Played Today", STYLE_HEADER),
            ExcelCell.Text("7-Day Total", STYLE_HEADER),
            ExcelCell.Text("All-Time Total", STYLE_HEADER),
            ExcelCell.Text("Sessions", STYLE_HEADER),
            ExcelCell.Text("Approved Games", STYLE_HEADER),
            ExcelCell.Text("Approved Apps", STYLE_HEADER),
            ExcelCell.Text("Favorite Game", STYLE_HEADER)
        )
        profiles.forEachIndexed { idx, profile ->
            val sum = summaries[idx]
            val counts = allowlistSummaries.getOrNull(idx)
            val limitStr = if (profile.hasPlaytimeLimit) "${profile.playtimeLimitMinutes}m" else "Unlimited"
            val remStr = if (profile.hasPlaytimeLimit) {
                ChildActivityStatsStore.formatChildDuration(profile.remainingSeconds)
            } else {
                "Unlimited"
            }
            val topGame = sum.topGames.firstOrNull()?.let { "${it.title} (${it.platformName})" } ?: "None yet"
            rows += listOf(
                ExcelCell.Text(profile.name),
                ExcelCell.Text(limitStr),
                ExcelCell.Text(remStr),
                ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(sum.todayPlayedSeconds)),
                ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(sum.weekTotalSeconds)),
                ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(sum.allTimeSeconds)),
                ExcelCell.Number(sum.allTimeSessions.toDouble()),
                ExcelCell.Number((counts?.totalPlayableGamesCount ?: 0).toDouble()),
                ExcelCell.Number((counts?.androidAppsCount ?: 0).toDouble()),
                ExcelCell.Text(topGame)
            )
        }
        rows.add(emptyList())

        // Combined family top games across all children
        data class CombinedGame(
            val title: String,
            val platformName: String,
            var totalSeconds: Long,
            var launches: Int
        )
        val combined = LinkedHashMap<String, CombinedGame>()
        summaries.forEach { sum ->
            sum.topGames.forEach { g ->
                val key = "${g.platformId}::${g.title.lowercase(Locale.US)}"
                val existing = combined[key]
                if (existing == null) {
                    combined[key] = CombinedGame(g.title, g.platformName, g.totalSeconds, g.launchCount)
                } else {
                    existing.totalSeconds += g.totalSeconds
                    existing.launches += g.launchCount
                }
            }
        }
        val rankedFamilyGames = combined.values
            .sortedWith(compareByDescending<CombinedGame> { it.totalSeconds }.thenByDescending { it.launches })
            .take(15)

        rows += listOf(ExcelCell.Text("FAMILY TOP PLAYED GAMES", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Rank", STYLE_HEADER),
            ExcelCell.Text("Game Title", STYLE_HEADER),
            ExcelCell.Text("Console", STYLE_HEADER),
            ExcelCell.Text("Playtime", STYLE_HEADER),
            ExcelCell.Text("Minutes", STYLE_HEADER),
            ExcelCell.Text("Launches", STYLE_HEADER)
        )
        if (rankedFamilyGames.isEmpty()) {
            rows += listOf(ExcelCell.Text("No Child Mode sessions recorded yet."))
        } else {
            rankedFamilyGames.forEachIndexed { rank, g ->
                rows += listOf(
                    ExcelCell.Number((rank + 1).toDouble()),
                    ExcelCell.Text(g.title),
                    ExcelCell.Text(g.platformName),
                    ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(g.totalSeconds)),
                    ExcelCell.Number(roundMinutes(g.totalSeconds)),
                    ExcelCell.Number(g.launches.toDouble())
                )
            }
        }

        return ExcelSheet(
            name = sheetName,
            colWidths = listOf(26.0, 26.0, 18.0, 16.0, 16.0, 16.0, 12.0, 16.0, 15.0, 30.0),
            rows = rows
        )
    }

    private fun buildChildProfileSheet(
        sheetName: String,
        generatedStamp: String,
        profile: ChildProfileConfig,
        summary: ChildProfileStatsSummary,
        allowlist: ChildAllowlistCountsSummary?
    ): ExcelSheet {
        val rows = mutableListOf<List<ExcelCell>>()
        rows += listOf(ExcelCell.Text("${profile.name} — Kids Stats & Play Activity", STYLE_TITLE))
        rows += listOf(
            ExcelCell.Text("Generated", STYLE_SECTION),
            ExcelCell.Text(generatedStamp)
        )
        rows.add(emptyList())

        rows += listOf(ExcelCell.Text("PROFILE SUMMARY", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Setting / Metric", STYLE_HEADER),
            ExcelCell.Text("Value", STYLE_HEADER),
            ExcelCell.Text("Numeric (Min / Count)", STYLE_HEADER)
        )
        rows += listOf(
            ExcelCell.Text("Daily Screen-Time Limit"),
            ExcelCell.Text(if (profile.hasPlaytimeLimit) "${profile.playtimeLimitMinutes} minutes" else "Unlimited"),
            ExcelCell.Number(profile.playtimeLimitMinutes.toDouble())
        )
        rows += listOf(
            ExcelCell.Text("Remaining Today"),
            ExcelCell.Text(
                if (profile.hasPlaytimeLimit) ChildActivityStatsStore.formatChildDuration(profile.remainingSeconds)
                else "Unlimited"
            ),
            ExcelCell.Number(roundMinutes(profile.remainingSeconds))
        )
        rows += listOf(
            ExcelCell.Text("Played Today"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(summary.todayPlayedSeconds)),
            ExcelCell.Number(roundMinutes(summary.todayPlayedSeconds))
        )
        rows += listOf(
            ExcelCell.Text("This Week (Mon–Sun)"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(summary.weekTotalSeconds)),
            ExcelCell.Number(roundMinutes(summary.weekTotalSeconds))
        )
        rows += listOf(
            ExcelCell.Text("All-Time Playtime"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(summary.allTimeSeconds)),
            ExcelCell.Number(roundMinutes(summary.allTimeSeconds))
        )
        rows += listOf(
            ExcelCell.Text("Total Play Sessions"),
            ExcelCell.Text("${summary.allTimeSessions} sessions"),
            ExcelCell.Number(summary.allTimeSessions.toDouble())
        )
        rows += listOf(
            ExcelCell.Text("Approved Games"),
            ExcelCell.Text("${allowlist?.totalPlayableGamesCount ?: 0} games"),
            ExcelCell.Number((allowlist?.totalPlayableGamesCount ?: 0).toDouble())
        )
        rows += listOf(
            ExcelCell.Text("Approved Android Apps"),
            ExcelCell.Text("${allowlist?.androidAppsCount ?: 0} apps"),
            ExcelCell.Number((allowlist?.androidAppsCount ?: 0).toDouble())
        )
        rows += listOf(
            ExcelCell.Text("Android App Playtime"),
            ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(summary.totalAndroidAppSeconds)),
            ExcelCell.Number(roundMinutes(summary.totalAndroidAppSeconds))
        )
        rows.add(emptyList())

        rows += listOf(ExcelCell.Text("7-DAY PLAYTIME BREAKDOWN (MON–SUN)", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Day", STYLE_HEADER),
            ExcelCell.Text("Date", STYLE_HEADER),
            ExcelCell.Text("Playtime", STYLE_HEADER),
            ExcelCell.Text("Minutes", STYLE_HEADER)
        )
        summary.weekBuckets.forEach { bucket ->
            rows += listOf(
                ExcelCell.Text(if (bucket.isToday) "${bucket.shortLabel} (Today)" else bucket.shortLabel),
                ExcelCell.Text(bucket.dateIso),
                ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(bucket.playtimeSeconds)),
                ExcelCell.Number(roundMinutes(bucket.playtimeSeconds))
            )
        }
        rows.add(emptyList())

        rows += listOf(ExcelCell.Text("TOP PLAYED GAMES", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Rank", STYLE_HEADER),
            ExcelCell.Text("Game Title", STYLE_HEADER),
            ExcelCell.Text("Console", STYLE_HEADER),
            ExcelCell.Text("Playtime", STYLE_HEADER),
            ExcelCell.Text("Minutes", STYLE_HEADER),
            ExcelCell.Text("Launches", STYLE_HEADER)
        )
        if (summary.topGames.isEmpty()) {
            rows += listOf(ExcelCell.Text("No games played yet."))
        } else {
            summary.topGames.forEachIndexed { idx, g ->
                rows += listOf(
                    ExcelCell.Number((idx + 1).toDouble()),
                    ExcelCell.Text(g.title),
                    ExcelCell.Text(g.platformName),
                    ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(g.totalSeconds)),
                    ExcelCell.Number(roundMinutes(g.totalSeconds)),
                    ExcelCell.Number(g.launchCount.toDouble())
                )
            }
        }
        rows.add(emptyList())

        rows += listOf(ExcelCell.Text("TOP CONSOLES", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Console", STYLE_HEADER),
            ExcelCell.Text("Playtime", STYLE_HEADER),
            ExcelCell.Text("Minutes", STYLE_HEADER),
            ExcelCell.Text("Launches", STYLE_HEADER)
        )
        if (summary.topConsoles.isEmpty()) {
            rows += listOf(ExcelCell.Text("No console activity yet."))
        } else {
            summary.topConsoles.forEach { c ->
                rows += listOf(
                    ExcelCell.Text(c.platformName),
                    ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(c.totalSeconds)),
                    ExcelCell.Number(roundMinutes(c.totalSeconds)),
                    ExcelCell.Number(c.launchCount.toDouble())
                )
            }
        }
        rows.add(emptyList())

        if (summary.topAndroidApps.isNotEmpty()) {
            rows += listOf(ExcelCell.Text("APPROVED ANDROID APPS", STYLE_SECTION))
            rows += listOf(
                ExcelCell.Text("App Name", STYLE_HEADER),
                ExcelCell.Text("Playtime", STYLE_HEADER),
                ExcelCell.Text("Minutes", STYLE_HEADER),
                ExcelCell.Text("Launches", STYLE_HEADER)
            )
            summary.topAndroidApps.forEach { app ->
                rows += listOf(
                    ExcelCell.Text(app.appLabel),
                    ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(app.totalSeconds)),
                    ExcelCell.Number(roundMinutes(app.totalSeconds)),
                    ExcelCell.Number(app.launchCount.toDouble())
                )
            }
            rows.add(emptyList())
        }

        rows += listOf(ExcelCell.Text("RECENT PLAY SESSIONS", STYLE_SECTION))
        rows += listOf(
            ExcelCell.Text("Title", STYLE_HEADER),
            ExcelCell.Text("Console / App", STYLE_HEADER),
            ExcelCell.Text("Started", STYLE_HEADER),
            ExcelCell.Text("Duration", STYLE_HEADER),
            ExcelCell.Text("Minutes", STYLE_HEADER)
        )
        if (summary.recentSessions.isEmpty()) {
            rows += listOf(ExcelCell.Text("No recent sessions recorded yet."))
        } else {
            summary.recentSessions.forEach { session ->
                rows += listOf(
                    ExcelCell.Text(session.title),
                    ExcelCell.Text(session.subtitle),
                    ExcelCell.Text(ChildActivityStatsStore.formatSessionTimestamp(session.startedAtEpochMs)),
                    ExcelCell.Text(ChildActivityStatsStore.formatChildDuration(session.durationSeconds)),
                    ExcelCell.Number(roundMinutes(session.durationSeconds))
                )
            }
        }

        return ExcelSheet(
            name = sheetName,
            colWidths = listOf(28.0, 26.0, 22.0, 16.0, 14.0, 12.0),
            rows = rows
        )
    }

    private fun roundMinutes(seconds: Long): Double {
        val mins = seconds.coerceAtLeast(0L) / 60.0
        return kotlin.math.round(mins * 10.0) / 10.0
    }

    private fun writeWorkbookZip(outputStream: OutputStream, sheets: List<ExcelSheet>) {
        ZipOutputStream(outputStream).use { zip ->
            writeZipText(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeZipText(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipText(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
            writeZipText(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeZipText(zip, "xl/styles.xml", STYLES_XML)
            sheets.forEachIndexed { idx, sheet ->
                writeZipText(zip, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(sheet))
            }
        }
    }

    private fun writeZipText(zip: ZipOutputStream, entryName: String, content: String) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""</Types>""")
    }

    private fun buildWorkbookXml(sheets: List<ExcelSheet>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        sheets.forEachIndexed { idx, sheet ->
            val id = idx + 1
            append("""<sheet name="${escapeXml(sheet.name)}" sheetId="$id" r:id="rId$id"/>""")
        }
        append("""</sheets></workbook>""")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        val styleRelId = sheetCount + 1
        append("""<Relationship Id="rId$styleRelId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun buildWorksheetXml(sheet: ExcelSheet): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        if (sheet.colWidths.isNotEmpty()) {
            append("""<cols>""")
            sheet.colWidths.forEachIndexed { idx, w ->
                val colNum = idx + 1
                append("""<col min="$colNum" max="$colNum" width="$w" customWidth="1"/>""")
            }
            append("""</cols>""")
        }
        append("""<sheetData>""")
        sheet.rows.forEachIndexed { rowIdx, cells ->
            val r = rowIdx + 1
            if (cells.isEmpty()) {
                append("""<row r="$r"/>""")
            } else {
                append("""<row r="$r">""")
                cells.forEachIndexed { colIdx, cell ->
                    val ref = "${columnRef(colIdx)}$r"
                    when (cell) {
                        is ExcelCell.Text -> {
                            append("""<c r="$ref" t="inlineStr" s="${cell.styleIndex}"><is><t xml:space="preserve">${escapeXml(cell.value)}</t></is></c>""")
                        }
                        is ExcelCell.Number -> {
                            val numStr = if (cell.value % 1.0 == 0.0) {
                                cell.value.toLong().toString()
                            } else {
                                String.format(Locale.US, "%.1f", cell.value)
                            }
                            append("""<c r="$ref" t="n" s="${cell.styleIndex}"><v>$numStr</v></c>""")
                        }
                    }
                }
                append("""</row>""")
            }
        }
        append("""</sheetData></worksheet>""")
    }

    internal fun columnRef(zeroBasedIndex: Int): String {
        var n = zeroBasedIndex
        val sb = StringBuilder()
        while (true) {
            sb.append(('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
            if (n < 0) break
        }
        return sb.reverse().toString()
    }

    internal fun escapeXml(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> {
                    // Filter XML 1.0 illegal control characters
                    val code = ch.code
                    if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                        append(ch)
                    }
                }
            }
        }
    }

    private const val ROOT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private const val STYLES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<fonts count="4">""" +
            """<font><sz val="11"/><color rgb="FF111827"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="11"/><color rgb="FF0F4C81"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="14"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""" +
            """</fonts>""" +
            """<fills count="4">""" +
            """<fill><patternFill patternType="none"/></fill>""" +
            """<fill><patternFill patternType="gray125"/></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FF1E293B"/><bgColor indexed="64"/></patternFill></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FFE0F2FE"/><bgColor indexed="64"/></patternFill></fill>""" +
            """</fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="4">""" +
            """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
            """<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""" +
            """<xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""" +
            """<xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/>""" +
            """</cellXfs>""" +
            """</styleSheet>"""
}
