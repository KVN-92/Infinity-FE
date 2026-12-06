package com.infinityfe.app.retroachievements

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetroAchievementsClientTest {

    private val client = RetroAchievementsClient()

    @Test
    fun parsesUserSummaryAndCompletionProgressAndWantToPlay() {
        val summaryJson = """
            {
              "User": "Scott",
              "TotalPoints": 14250,
              "TotalSoftcorePoints": 320,
              "TotalTruePoints": 48120,
              "Rank": 1205,
              "TotalRanked": 95000,
              "UserPic": "/UserPic/Scott.png",
              "Motto": "Chasing 100% retro sets"
            }
        """.trimIndent()
        val profile = client.parseUserSummaryJson(summaryJson, "Scott")
        assertEquals("Scott", profile.username)
        assertEquals(14250, profile.totalPoints)
        assertEquals(48120, profile.totalTruePoints)
        assertEquals(1205, profile.rank)
        assertEquals("https://media.retroachievements.org/UserPic/Scott.png", profile.userPicUrl)

        val progressJson = """
            {
              "Count": 1,
              "Total": 1,
              "Results": [
                {
                  "GameID": 14402,
                  "Title": "Chrono Trigger",
                  "ImageIcon": "/Images/049543.png",
                  "ConsoleID": 3,
                  "ConsoleName": "SNES/Super Famicom",
                  "MaxPossible": 60,
                  "NumAwarded": 45,
                  "NumAwardedHardcore": 45,
                  "MostRecentAwardedDate": "2026-11-20T18:22:00+00:00",
                  "HighestAwardKind": "beaten-hardcore"
                }
              ]
            }
        """.trimIndent()
        val progress = client.parseCompletionProgressJson(progressJson)
        assertEquals(1, progress.size)
        assertEquals(14402, progress[0].gameId)
        assertEquals(75, progress[0].completionPercentInt)
        assertEquals("beaten-hardcore", progress[0].highestAwardKind)

        val wtpJson = """
            {
              "Count": 1,
              "Total": 1,
              "Results": [
                {
                  "ID": 20246,
                  "Title": "Super Metroid",
                  "ImageIcon": "/Images/074560.png",
                  "ConsoleID": 3,
                  "ConsoleName": "SNES/Super Famicom",
                  "PointsTotal": 800,
                  "AchievementsPublished": 50
                }
              ]
            }
        """.trimIndent()
        val wtp = client.parseWantToPlayJson(wtpJson)
        assertEquals(1, wtp.size)
        assertEquals(20246, wtp[0].gameId)
        assertEquals(800, wtp[0].pointsTotal)
    }

    @Test
    fun parsesGameInfoAndComputesPlannerSuggestionsAndFilters() {
        val gameJson = """
            {
              "ID": 14402,
              "Title": "Chrono Trigger",
              "ConsoleID": 3,
              "ConsoleName": "SNES/Super Famicom",
              "NumDistinctPlayers": 1000,
              "NumAchievements": 4,
              "NumAwardedToUser": 1,
              "NumAwardedToUserHardcore": 1,
              "UserCompletion": "25.00%",
              "UserCompletionHardcore": "25.00%",
              "ImageIcon": "/Images/049543.png",
              "ImageBoxArt": "/Images/049544.png",
              "Developer": "Square",
              "Achievements": {
                "101": {
                  "ID": 101,
                  "Title": "Millennial Fair",
                  "Description": "Visit Leene Square.",
                  "Points": 5,
                  "TrueRatio": 6,
                  "BadgeName": "11101",
                  "Type": "progression",
                  "NumAwarded": 920,
                  "DisplayOrder": 1,
                  "DateEarned": "2026-10-01 12:00:00",
                  "DateEarnedHardcore": "2026-10-01 12:00:00"
                },
                "102": {
                  "ID": 102,
                  "Title": "Fair Play",
                  "Description": "Win the trial unanimously.",
                  "Points": 10,
                  "TrueRatio": 25,
                  "BadgeName": "11102",
                  "Type": "missable",
                  "NumAwarded": 600,
                  "DisplayOrder": 2
                },
                "103": {
                  "ID": 103,
                  "Title": "End of Time",
                  "Description": "Reach Spekkio.",
                  "Points": 10,
                  "TrueRatio": 14,
                  "BadgeName": "11103",
                  "Type": "progression",
                  "NumAwarded": 810,
                  "DisplayOrder": 3
                },
                "104": {
                  "ID": 104,
                  "Title": "True Ending",
                  "Description": "Defeat Lavos.",
                  "Points": 50,
                  "TrueRatio": 180,
                  "BadgeName": "11104",
                  "Type": "win_condition",
                  "NumAwarded": 450,
                  "DisplayOrder": 4
                }
              }
            }
        """.trimIndent()

        val detail = client.parseGameInfoAndUserProgressJson(gameJson)
        assertEquals(4, detail.achievements.size)
        assertTrue(detail.achievements[0].isEarned)
        assertFalse(detail.achievements[1].isEarned)
        assertEquals("https://media.retroachievements.org/Badge/11101.png", detail.achievements[0].badgeUrl)
        assertEquals("https://media.retroachievements.org/Badge/11102_lock.png", detail.achievements[1].badgeUrl)

        val suggestions = AchievementPlanner.suggestNextUnlocks(detail)
        assertEquals(listOf(102), suggestions.missables.map { it.id })
        assertEquals(listOf(103, 104), suggestions.progression.map { it.id })
        assertEquals(104, suggestions.highValue.first().id)

        val lockedOnly = AchievementPlanner.filterAndSortAchievements(
            achievements = detail.achievements,
            distinctPlayers = detail.numDistinctPlayers,
            filter = RaAchievementFilter.LOCKED,
            sort = RaAchievementSort.EASIEST_FIRST,
            plannedIds = setOf(102)
        )
        assertEquals(listOf(103, 102, 104), lockedOnly.map { it.id })

        // Verify empty {} Achievements deserializes cleanly
        val emptyAchJson = """
            {
              "ID": 999,
              "Title": "Test Empty Set",
              "ConsoleID": 1,
              "ConsoleName": "Genesis",
              "NumAchievements": 0,
              "Achievements": {}
            }
        """.trimIndent()
        val emptyDetail = client.parseGameInfoAndUserProgressJson(emptyAchJson)
        assertEquals(0, emptyDetail.achievements.size)
    }
}
