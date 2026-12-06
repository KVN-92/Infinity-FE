package com.infinityfe.app.retroachievements

object AchievementPlanner {

    fun suggestNextUnlocks(detail: RaGameDetail, limitPerBucket: Int = 5): RaNextSuggestions {
        val locked = detail.achievements.filter { !it.isEarned }
        if (locked.isEmpty()) return RaNextSuggestions()

        val missables = locked
            .filter { it.type.equals("missable", ignoreCase = true) }
            .sortedBy { it.displayOrder }
            .take(limitPerBucket)

        val progression = locked
            .filter {
                it.type.equals("progression", ignoreCase = true) ||
                    it.type.equals("win_condition", ignoreCase = true)
            }
            .sortedBy { it.displayOrder }
            .take(limitPerBucket)

        val takenIds = (missables + progression).map { it.id }.toSet()

        val easiest = locked
            .filter { it.id !in takenIds }
            .sortedWith(
                compareByDescending<RaAchievement> { it.unlockRatePercent(detail.numDistinctPlayers) }
                    .thenByDescending { it.numAwarded }
                    .thenBy { it.displayOrder }
            )
            .take(limitPerBucket)

        val highValue = locked
            .sortedWith(
                compareByDescending<RaAchievement> { it.points }
                    .thenByDescending { it.trueRatio }
                    .thenBy { it.displayOrder }
            )
            .take(limitPerBucket)

        return RaNextSuggestions(
            missables = missables,
            progression = progression,
            easiest = easiest,
            highValue = highValue
        )
    }

    fun filterAndSortAchievements(
        achievements: List<RaAchievement>,
        distinctPlayers: Int,
        filter: RaAchievementFilter,
        sort: RaAchievementSort,
        plannedIds: Set<Int>
    ): List<RaAchievement> {
        val filtered = achievements.filter { ach ->
            when (filter) {
                RaAchievementFilter.ALL -> true
                RaAchievementFilter.LOCKED -> !ach.isEarned
                RaAchievementFilter.EARNED -> ach.isEarned
                RaAchievementFilter.MISSABLE -> ach.type.equals("missable", ignoreCase = true)
                RaAchievementFilter.PROGRESSION -> ach.type.equals("progression", ignoreCase = true) ||
                    ach.type.equals("win_condition", ignoreCase = true)
                RaAchievementFilter.PLANNED -> ach.id in plannedIds
            }
        }

        return when (sort) {
            RaAchievementSort.DEFAULT_ORDER -> filtered.sortedBy { it.displayOrder }
            RaAchievementSort.EASIEST_FIRST -> filtered.sortedWith(
                compareBy<RaAchievement> { it.isEarned }
                    .thenByDescending { it.unlockRatePercent(distinctPlayers) }
                    .thenByDescending { it.numAwarded }
                    .thenBy { it.displayOrder }
            )
            RaAchievementSort.POINTS_DESC -> filtered.sortedWith(
                compareBy<RaAchievement> { it.isEarned }
                    .thenByDescending { it.points }
                    .thenByDescending { it.trueRatio }
                    .thenBy { it.displayOrder }
            )
            RaAchievementSort.TYPE_PRIORITY -> filtered.sortedWith(
                compareBy<RaAchievement> { it.isEarned }
                    .thenBy { typeRank(it.type) }
                    .thenBy { it.displayOrder }
            )
        }
    }

    private fun typeRank(type: String?): Int = when (type?.lowercase()) {
        "missable" -> 0
        "progression" -> 1
        "win_condition" -> 2
        else -> 3
    }
}
