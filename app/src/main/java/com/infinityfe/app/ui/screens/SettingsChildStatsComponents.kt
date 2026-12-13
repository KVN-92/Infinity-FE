package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ChildProfileIcon
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.session.ChildActivityLedger
import com.infinityfe.app.session.ChildActivityStatsStore
import com.infinityfe.app.session.ChildProfileStatsSummary
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont

internal fun childProfileIconVector(icon: ChildProfileIcon): ImageVector = when (icon) {
    ChildProfileIcon.STAR -> Icons.Rounded.Star
    ChildProfileIcon.ROCKET -> Icons.Rounded.RocketLaunch
    ChildProfileIcon.GAMEPAD -> Icons.Rounded.SportsEsports
    ChildProfileIcon.CROWN -> Icons.Rounded.WorkspacePremium
    ChildProfileIcon.ROBOT -> Icons.Rounded.SmartToy
    ChildProfileIcon.SHIELD -> Icons.Rounded.Shield
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FamilyKidsOverviewCard(
    profiles: List<ChildProfileConfig>,
    ledger: ChildActivityLedger,
    modifier: Modifier = Modifier
) {
    val summaries = remember(profiles, ledger) {
        profiles.mapIndexed { index, profile ->
            ChildActivityStatsStore.buildProfileStatsSummary(
                ledger = ledger,
                profileIndex = index,
                dailyLimitMinutes = profile.playtimeLimitMinutes
            )
        }
    }
    val familyTodaySeconds = summaries.sumOf { it.todayPlayedSeconds }
    val familyWeekSeconds = summaries.sumOf { it.weekTotalSeconds }
    val familyAllTimeSessions = summaries.sumOf { it.allTimeSessions }

    InfinityCard(
        accent = Color(0xFF38BDF8),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
            .testTag("family_kids_overview_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfinityIconBadge(
                        icon = Icons.Rounded.FamilyRestroom,
                        accent = Color(0xFF38BDF8),
                        size = 28.dp,
                        iconSize = 16.dp,
                        cornerRadius = 8.dp
                    )
                    Column {
                        Text(
                            text = "Family Kids Overview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = "Isolated from Parent playtime & backlog",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfinityPillBadge(
                        text = "Today ${ChildActivityStatsStore.formatChildDuration(familyTodaySeconds)}",
                        accent = Color(0xFF38BDF8),
                        compact = true
                    )
                    InfinityPillBadge(
                        text = "7d ${ChildActivityStatsStore.formatChildDuration(familyWeekSeconds)}",
                        accent = Color(0xFFA855F7),
                        compact = true
                    )
                    InfinityPillBadge(
                        text = "$familyAllTimeSessions plays",
                        accent = Color(0xFFFBBF24),
                        compact = true
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                profiles.forEachIndexed { idx, child ->
                    val childAccent = DynamicPaletteExtractor.parseColorSafe(
                        child.accentHex,
                        InfinityColors.LocalLibraryAccent
                    )
                    val sum = summaries.getOrNull(idx)
                    val todayStr = ChildActivityStatsStore.formatChildDuration(sum?.todayPlayedSeconds ?: 0L)
                    val limitStr = if (child.hasPlaytimeLimit) "${child.playtimeLimitMinutes}m limit" else "No limit"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(childAccent.copy(alpha = 0.14f))
                            .border(1.dp, childAccent.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = childProfileIconVector(child.resolvedIcon),
                            contentDescription = null,
                            tint = childAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${child.name}: $todayStr ($limitStr)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChildProfileStatsDashboard(
    profileIndex: Int,
    profile: ChildProfileConfig,
    summary: ChildProfileStatsSummary,
    accent: Color,
    glyphs: ButtonGlyphLabels,
    focusScope: DetailFocusScope,
    baseOrder: Int,
    onTouchInput: () -> Unit,
    onRequestResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ConsoleSettingsSectionHeader(
            title = "${profile.name}'s Kids Stats & Activity",
            subtitle = "Screen-time meter, 7-day chart, top games/consoles/apps & recent play sessions"
        )

        // 1. Today's Usage vs. Limit Meter + 7-Day Bar Chart + All-Time Totals
        InfinityCard(
            accent = accent,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .testTag("child_stats_chart_card_$profileIndex")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val limitSecs = summary.todayLimitSeconds
                val usedFraction = if (limitSecs > 0L) {
                    (summary.todayPlayedSeconds.toFloat() / limitSecs.toFloat()).coerceIn(0f, 1f)
                } else {
                    (summary.todayPlayedSeconds.toFloat() / 3600f).coerceIn(0f, 1f)
                }
                val meterColor = when {
                    limitSecs > 0L && usedFraction >= 0.95f -> Color(0xFFFB7185)
                    limitSecs > 0L && usedFraction >= 0.80f -> Color(0xFFFBBF24)
                    else -> accent
                }
                val remLabel = if (profile.hasPlaytimeLimit) {
                    "Left today: ${ChildActivityStatsStore.formatChildDuration(profile.remainingSeconds)}"
                } else {
                    "Unlimited Daily Time"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Today's Playtime",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                        Text(
                            text = if (limitSecs > 0L) {
                                "${ChildActivityStatsStore.formatChildDuration(summary.todayPlayedSeconds)} played • ${profile.playtimeLimitMinutes}m daily allowance"
                            } else {
                                "${ChildActivityStatsStore.formatChildDuration(summary.todayPlayedSeconds)} played today"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                    InfinityPillBadge(
                        text = remLabel,
                        accent = meterColor,
                        compact = true
                    )
                }

                // Smooth progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(InfinityColors.SurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(usedFraction.coerceAtLeast(if (summary.todayPlayedSeconds > 0L) 0.04f else 0f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(meterColor.copy(alpha = 0.85f), meterColor)
                                )
                            )
                    )
                }

                // 7-Day (Mon-Sun) Bar Chart
                val maxDaySeconds = remember(summary.weekBuckets) {
                    (summary.weekBuckets.maxOfOrNull { it.playtimeSeconds } ?: 0L).coerceAtLeast(900L)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "This Week (Mon–Sun)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InfinityPillBadge(
                            text = "Week ${ChildActivityStatsStore.formatChildDuration(summary.weekTotalSeconds)}",
                            accent = accent,
                            compact = true
                        )
                        InfinityPillBadge(
                            text = "All-Time ${ChildActivityStatsStore.formatChildDuration(summary.allTimeSeconds)}",
                            accent = Color(0xFF10B981),
                            compact = true
                        )
                        InfinityPillBadge(
                            text = "${summary.allTimeSessions} Sessions",
                            accent = Color(0xFFFBBF24),
                            compact = true
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    summary.weekBuckets.forEach { bucket ->
                        val frac = (bucket.playtimeSeconds.toFloat() / maxDaySeconds.toFloat()).coerceIn(0f, 1f)
                        val barColor = if (bucket.isToday) accent else accent.copy(alpha = 0.46f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (bucket.playtimeSeconds >= 60L) "${bucket.playtimeSeconds / 60L}m" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = if (bucket.isToday) accent else InfinityColors.TextMuted,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(InfinityColors.SurfaceElevated.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (bucket.playtimeSeconds > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(frac.coerceAtLeast(0.10f))
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(barColor)
                                    )
                                }
                            }
                            Text(
                                text = bucket.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (bucket.isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (bucket.isToday) accent else InfinityColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. Top Games, Top Consoles & Android App Time Breakdown
        InfinityCard(
            accent = accent,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .testTag("child_stats_breakdown_card_$profileIndex")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Top Played Games, Consoles & Apps",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                    InfinityPillBadge(
                        text = "Android Apps ${ChildActivityStatsStore.formatChildDuration(summary.totalAndroidAppSeconds)}",
                        accent = Color(0xFF10B981),
                        compact = true
                    )
                }

                if (!summary.hasAnyActivity) {
                    Text(
                        text = "No Child Mode play sessions recorded for ${profile.name} yet. Launch any approved game or app in Child Mode to see favorite games, top consoles, and session logs here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )
                } else {
                    if (summary.topGames.isNotEmpty()) {
                        Text(
                            text = "MOST PLAYED GAMES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        summary.topGames.forEachIndexed { rank, game ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InfinityPillBadge(
                                        text = "#${rank + 1}",
                                        accent = accent,
                                        compact = true
                                    )
                                    Text(
                                        text = game.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    InfinityPillBadge(
                                        text = game.platformName,
                                        accent = InfinityColors.TextSecondary,
                                        compact = true
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${ChildActivityStatsStore.formatChildDuration(game.totalSeconds)} • ${game.launchCount}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = InfinityMonoFont,
                                    color = accent
                                )
                            }
                        }
                    }

                    if (summary.topConsoles.isNotEmpty()) {
                        Text(
                            text = "TOP CONSOLES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        summary.topConsoles.forEach { consoleStat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = consoleStat.platformName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "${ChildActivityStatsStore.formatChildDuration(consoleStat.totalSeconds)} (${consoleStat.launchCount} plays)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                        }
                    }

                    if (summary.topAndroidApps.isNotEmpty()) {
                        Text(
                            text = "APPROVED ANDROID APPS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        summary.topAndroidApps.forEach { appStat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = appStat.appLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                                Text(
                                    text = "${ChildActivityStatsStore.formatChildDuration(appStat.totalSeconds)} • ${appStat.launchCount}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Recent Play Sessions Log
        if (summary.recentSessions.isNotEmpty()) {
            InfinityCard(
                accent = accent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { canFocus = false }
                    .testTag("child_stats_recent_sessions_card_$profileIndex")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Recent Play Sessions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                    summary.recentSessions.take(8).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.subtitle} • ${ChildActivityStatsStore.formatSessionTimestamp(entry.startedAtEpochMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            InfinityPillBadge(
                                text = ChildActivityStatsStore.formatChildDuration(entry.durationSeconds),
                                accent = if (entry.isAndroidApp) Color(0xFF10B981) else accent,
                                compact = true
                            )
                        }
                    }
                }
            }
        }

        // 4. Per-Child Stats Reset Action Row
        val resetKey = "child_profile_reset_stats_$profileIndex"
        val fResetStats = focusScope.item(
            key = resetKey,
            order = baseOrder,
            meta = FocusedSettingsItemMeta(
                key = resetKey,
                title = "Reset ${profile.name}'s Kids Stats",
                description = "Clears ${profile.name}'s recorded Kids Stats, 7-day chart, and recent session history without affecting Parent playtime.",
                currentValue = "${ChildActivityStatsStore.formatChildDuration(summary.allTimeSeconds)} • ${summary.allTimeSessions} sessions",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Reset Stats"
            )
        ) { onRequestResetStats() }
        ConsoleActionRow(
            title = "Reset ${profile.name}'s Kids Stats",
            subtitle = "Clear recorded playtime chart, top games, and recent sessions for ${profile.name}",
            valueBadge = "${summary.allTimeSessions} Plays",
            icon = Icons.Rounded.DeleteSweep,
            isFocused = fResetStats,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Reset",
            onClick = {
                onTouchInput()
                onRequestResetStats()
            },
            modifier = Modifier.testTag("settings_reset_child_stats_btn_$profileIndex")
        )
    }
}
