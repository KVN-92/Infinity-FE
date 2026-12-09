package com.infinityfe.app.retroachievements

import com.infinityfe.app.data.db.PlannedAchievementEntity

const val RA_MEDIA_BASE = "https://media.retroachievements.org"

fun raAssetUrl(relativeOrUrl: String?): String? {
    val clean = relativeOrUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
        return clean
    }
    val path = if (clean.startsWith("/")) clean else "/$clean"
    return "$RA_MEDIA_BASE$path"
}

fun raBadgeUrl(badgeName: String, earned: Boolean): String? {
    val clean = badgeName.trim()
    if (clean.isEmpty()) return null
    val suffix = if (earned) "" else "_lock"
    return "$RA_MEDIA_BASE/Badge/$clean$suffix.png"
}

data class RaUserProfile(
    val username: String,
    val totalPoints: Int = 0,
    val totalSoftcorePoints: Int = 0,
    val totalTruePoints: Int = 0,
    val rank: Int? = null,
    val totalRanked: Int? = null,
    val userPicUrl: String? = null,
    val motto: String = "",
    val richPresenceMsg: String = "",
    val memberSince: String = ""
)

data class RaGameProgressSummary(
    val gameId: Int,
    val title: String,
    val consoleId: Int,
    val consoleName: String,
    val imageIconUrl: String? = null,
    val maxPossible: Int = 0,
    val numAwarded: Int = 0,
    val numAwardedHardcore: Int = 0,
    val mostRecentAwardedDate: String? = null,
    val highestAwardKind: String? = null,
    val highestAwardDate: String? = null
) {
    val bestEarnedCount: Int
        get() = maxOf(numAwarded, numAwardedHardcore)

    val completionFraction: Float
        get() = if (maxPossible > 0) (bestEarnedCount.toFloat() / maxPossible.toFloat()).coerceIn(0f, 1f) else 0f

    val completionPercentInt: Int
        get() = (completionFraction * 100f).toInt().coerceIn(0, 100)
}

data class RaWantToPlayGame(
    val gameId: Int,
    val title: String,
    val consoleId: Int,
    val consoleName: String,
    val imageIconUrl: String? = null,
    val pointsTotal: Int = 0,
    val achievementsPublished: Int = 0
)

data class RaAchievement(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val trueRatio: Int,
    val badgeName: String,
    val type: String? = null,
    val numAwarded: Int = 0,
    val numAwardedHardcore: Int = 0,
    val displayOrder: Int = 0,
    val author: String = "",
    val dateEarned: String? = null,
    val dateEarnedHardcore: String? = null
) {
    val isEarned: Boolean
        get() = !dateEarned.isNullOrBlank() || !dateEarnedHardcore.isNullOrBlank()

    val isEarnedHardcore: Boolean
        get() = !dateEarnedHardcore.isNullOrBlank()

    fun unlockRatePercent(distinctPlayers: Int): Float {
        if (distinctPlayers <= 0) return 0f
        return ((numAwarded.toFloat() / distinctPlayers.toFloat()) * 100f).coerceIn(0f, 100f)
    }

    val badgeUrl: String?
        get() = raBadgeUrl(badgeName, isEarned)
}

data class RaGameDetail(
    val gameId: Int,
    val title: String,
    val consoleId: Int,
    val consoleName: String,
    val numDistinctPlayers: Int = 0,
    val numAchievements: Int = 0,
    val numAwardedToUser: Int = 0,
    val numAwardedToUserHardcore: Int = 0,
    val userCompletionText: String = "0%",
    val userCompletionHardcoreText: String = "0%",
    val imageIconUrl: String? = null,
    val imageBoxArtUrl: String? = null,
    val imageTitleUrl: String? = null,
    val imageIngameUrl: String? = null,
    val publisher: String? = null,
    val developer: String? = null,
    val genre: String? = null,
    val released: String? = null,
    val highestAwardKind: String? = null,
    val achievements: List<RaAchievement> = emptyList()
) {
    val earnedCount: Int
        get() = achievements.count { it.isEarned }.coerceAtLeast(maxOf(numAwardedToUser, numAwardedToUserHardcore))

    val earnedPoints: Int
        get() = achievements.filter { it.isEarned }.sumOf { it.points }

    val totalPoints: Int
        get() = achievements.sumOf { it.points }
}

data class RaNextSuggestions(
    val missables: List<RaAchievement> = emptyList(),
    val progression: List<RaAchievement> = emptyList(),
    val easiest: List<RaAchievement> = emptyList(),
    val highValue: List<RaAchievement> = emptyList()
) {
    val isEmpty: Boolean
        get() = missables.isEmpty() && progression.isEmpty() && easiest.isEmpty() && highValue.isEmpty()
}

enum class RaSubTab(val label: String) {
    MY_GAMES("My Games"),
    PLANNER("Next Up Plan"),
    WANT_TO_PLAY("Want to Play")
}

enum class RaGameFilter(val label: String) {
    ALL("All"),
    IN_PROGRESS("In Progress"),
    MASTERED("Mastered"),
    BEATEN("Beaten")
}

enum class RaAchievementFilter(val label: String) {
    ALL("All"),
    LOCKED("Locked"),
    EARNED("Earned"),
    MISSABLE("Missable"),
    PROGRESSION("Progression"),
    PLANNED("Planned")
}

enum class RaAchievementSort(val label: String) {
    DEFAULT_ORDER("Set Order"),
    EASIEST_FIRST("Easiest First"),
    POINTS_DESC("Highest Points"),
    TYPE_PRIORITY("Missables First")
}

data class RaUiState(
    val isLoggedIn: Boolean = false,
    val isLoadingAuth: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingGameDetail: Boolean = false,
    val username: String = "",
    val errorMessage: String? = null,
    val profile: RaUserProfile? = null,
    val completionGames: List<RaGameProgressSummary> = emptyList(),
    val wantToPlayGames: List<RaWantToPlayGame> = emptyList(),
    val selectedGameId: Int? = null,
    val selectedGameDetail: RaGameDetail? = null,
    val plannedAchievements: List<PlannedAchievementEntity> = emptyList(),
    val activeSubTab: RaSubTab = RaSubTab.MY_GAMES,
    val gameFilter: RaGameFilter = RaGameFilter.ALL,
    val searchQuery: String = "",
    val achievementFilter: RaAchievementFilter = RaAchievementFilter.ALL,
    val achievementSort: RaAchievementSort = RaAchievementSort.DEFAULT_ORDER
) {
    val plannedIds: Set<Int>
        get() = plannedAchievements.filter { !it.isCompleted }.map { it.achievementId }.toSet()

    val activePlannedCount: Int
        get() = plannedAchievements.count { !it.isCompleted }

    val masteredCount: Int
        get() = completionGames.count {
            it.highestAwardKind == "mastered" || it.highestAwardKind == "completed"
        }

    val beatenCount: Int
        get() = completionGames.count {
            it.highestAwardKind == "beaten-hardcore" || it.highestAwardKind == "beaten-softcore"
        }

    val filteredGames: List<RaGameProgressSummary>
        get() = completionGames.filter { game ->
            val matchesFilter = when (gameFilter) {
                RaGameFilter.ALL -> true
                RaGameFilter.IN_PROGRESS -> game.bestEarnedCount in 1 until game.maxPossible &&
                    game.highestAwardKind != "mastered" && game.highestAwardKind != "completed"
                RaGameFilter.MASTERED -> game.highestAwardKind == "mastered" || game.highestAwardKind == "completed"
                RaGameFilter.BEATEN -> game.highestAwardKind == "beaten-hardcore" || game.highestAwardKind == "beaten-softcore"
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                game.title.contains(q, ignoreCase = true) ||
                game.consoleName.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }.distinctBy { it.gameId }

    val filteredWantToPlay: List<RaWantToPlayGame>
        get() {
            val q = searchQuery.trim()
            val list = if (q.isEmpty()) wantToPlayGames
            else wantToPlayGames.filter {
                it.title.contains(q, ignoreCase = true) || it.consoleName.contains(q, ignoreCase = true)
            }
            return list.distinctBy { it.gameId }
        }
}
