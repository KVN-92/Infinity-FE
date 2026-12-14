package com.infinityfe.app.retroachievements

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class RetroAchievementsClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private val apiBase = "https://retroachievements.org/API"

    suspend fun fetchUserSummary(username: String, apiKey: String): Result<RaUserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "$apiBase/API_GetUserSummary.php".toHttpUrl().newBuilder()
                    .addQueryParameter("u", username.trim())
                    .addQueryParameter("g", "10")
                    .addQueryParameter("a", "10")
                    .addQueryParameter("y", apiKey.trim())
                    .build()

                val body = executeGet(url.toString())
                if (body != null) {
                    parseUserSummaryJson(body, username.trim())
                } else {
                    // Fallback to lightweight API_GetUserProfile
                    val profileUrl = "$apiBase/API_GetUserProfile.php".toHttpUrl().newBuilder()
                        .addQueryParameter("u", username.trim())
                        .addQueryParameter("y", apiKey.trim())
                        .build()
                    val profBody = executeGet(profileUrl.toString())
                        ?: error("Unable to fetch RetroAchievements user profile")
                    parseUserSummaryJson(profBody, username.trim())
                }
            }
        }

    suspend fun fetchCompletionProgress(
        username: String,
        apiKey: String,
        count: Int = 250,
        offset: Int = 0
    ): Result<List<RaGameProgressSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$apiBase/API_GetUserCompletionProgress.php".toHttpUrl().newBuilder()
                .addQueryParameter("u", username.trim())
                .addQueryParameter("c", count.coerceIn(1, 500).toString())
                .addQueryParameter("o", offset.coerceAtLeast(0).toString())
                .addQueryParameter("y", apiKey.trim())
                .build()
            val body = executeGet(url.toString()) ?: error("Empty completion progress response")
            parseCompletionProgressJson(body)
        }
    }

    suspend fun fetchWantToPlayList(
        username: String,
        apiKey: String,
        count: Int = 100,
        offset: Int = 0
    ): Result<List<RaWantToPlayGame>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$apiBase/API_GetUserWantToPlayList.php".toHttpUrl().newBuilder()
                .addQueryParameter("u", username.trim())
                .addQueryParameter("c", count.coerceIn(1, 500).toString())
                .addQueryParameter("o", offset.coerceAtLeast(0).toString())
                .addQueryParameter("y", apiKey.trim())
                .build()
            val body = executeGet(url.toString()) ?: error("Empty Want to Play response")
            parseWantToPlayJson(body)
        }
    }

    suspend fun fetchGameInfoAndUserProgress(
        gameId: Int,
        username: String,
        apiKey: String
    ): Result<RaGameDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$apiBase/API_GetGameInfoAndUserProgress.php".toHttpUrl().newBuilder()
                .addQueryParameter("g", gameId.toString())
                .addQueryParameter("u", username.trim())
                .addQueryParameter("a", "1")
                .addQueryParameter("y", apiKey.trim())
                .build()
            val body = executeGet(url.toString()) ?: error("Empty game progress response")
            parseGameInfoAndUserProgressJson(body)
        }
    }

    private fun executeGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Infinity-Launcher/1.0 Android")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 401 || resp.code == 403) {
                error("Invalid RetroAchievements username or Web API key (HTTP ${resp.code})")
            }
            if (!resp.isSuccessful) {
                error("RetroAchievements API error HTTP ${resp.code}")
            }
            if (raw.isBlank() || raw.trim() == "[]") return null
            return raw
        }
    }

    fun parseUserSummaryJson(rawJson: String, fallbackUsername: String): RaUserProfile {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val msg = obj["Message"]?.asStringSafe()
        if (!msg.isNullOrBlank() && obj["User"] == null && obj["TotalPoints"] == null) {
            error(msg)
        }
        val user = obj["User"]?.asStringSafe()?.takeIf { it.isNotBlank() } ?: fallbackUsername
        return RaUserProfile(
            username = user,
            totalPoints = obj["TotalPoints"]?.asIntSafe() ?: 0,
            totalSoftcorePoints = obj["TotalSoftcorePoints"]?.asIntSafe() ?: 0,
            totalTruePoints = obj["TotalTruePoints"]?.asIntSafe() ?: 0,
            rank = obj["Rank"]?.asIntSafe(),
            totalRanked = obj["TotalRanked"]?.asIntSafe(),
            userPicUrl = raAssetUrl(obj["UserPic"]?.asStringSafe()),
            motto = obj["Motto"]?.asStringSafe().orEmpty(),
            richPresenceMsg = obj["RichPresenceMsg"]?.asStringSafe().orEmpty(),
            memberSince = obj["MemberSince"]?.asStringSafe().orEmpty()
        )
    }

    fun parseCompletionProgressJson(rawJson: String): List<RaGameProgressSummary> {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val results = obj["Results"] as? JsonArray ?: return emptyList()
        return results.mapNotNull { elem ->
            val item = elem as? JsonObject ?: return@mapNotNull null
            val gameId = item["GameID"]?.asIntSafe() ?: return@mapNotNull null
            RaGameProgressSummary(
                gameId = gameId,
                title = item["Title"]?.asStringSafe().orEmpty().ifBlank { "Game #$gameId" },
                consoleId = item["ConsoleID"]?.asIntSafe() ?: 0,
                consoleName = item["ConsoleName"]?.asStringSafe().orEmpty(),
                imageIconUrl = raAssetUrl(item["ImageIcon"]?.asStringSafe()),
                maxPossible = item["MaxPossible"]?.asIntSafe() ?: 0,
                numAwarded = item["NumAwarded"]?.asIntSafe() ?: 0,
                numAwardedHardcore = item["NumAwardedHardcore"]?.asIntSafe() ?: 0,
                mostRecentAwardedDate = item["MostRecentAwardedDate"]?.asStringSafe(),
                highestAwardKind = item["HighestAwardKind"]?.asStringSafe(),
                highestAwardDate = item["HighestAwardDate"]?.asStringSafe()
            )
        }
    }

    fun parseWantToPlayJson(rawJson: String): List<RaWantToPlayGame> {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val results = obj["Results"] as? JsonArray ?: return emptyList()
        return results.mapNotNull { elem ->
            val item = elem as? JsonObject ?: return@mapNotNull null
            val gameId = item["ID"]?.asIntSafe() ?: item["GameID"]?.asIntSafe() ?: return@mapNotNull null
            RaWantToPlayGame(
                gameId = gameId,
                title = item["Title"]?.asStringSafe().orEmpty().ifBlank { "Game #$gameId" },
                consoleId = item["ConsoleID"]?.asIntSafe() ?: 0,
                consoleName = item["ConsoleName"]?.asStringSafe().orEmpty(),
                imageIconUrl = raAssetUrl(item["ImageIcon"]?.asStringSafe()),
                pointsTotal = item["PointsTotal"]?.asIntSafe() ?: 0,
                achievementsPublished = item["AchievementsPublished"]?.asIntSafe() ?: 0
            )
        }
    }

    fun parseGameInfoAndUserProgressJson(rawJson: String): RaGameDetail {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val gameId = obj["ID"]?.asIntSafe() ?: error("Invalid game payload")
        val achievementsElem = obj["Achievements"]
        val parsedAchievements = when (achievementsElem) {
            is JsonObject -> achievementsElem.values.mapNotNull { parseAchievementObject(it as? JsonObject) }
            is JsonArray -> achievementsElem.mapNotNull { parseAchievementObject(it as? JsonObject) }
            else -> emptyList()
        }.sortedBy { it.displayOrder }

        return RaGameDetail(
            gameId = gameId,
            title = obj["Title"]?.asStringSafe().orEmpty().ifBlank { "Game #$gameId" },
            consoleId = obj["ConsoleID"]?.asIntSafe() ?: 0,
            consoleName = obj["ConsoleName"]?.asStringSafe().orEmpty(),
            numDistinctPlayers = obj["NumDistinctPlayers"]?.asIntSafe() ?: 0,
            numAchievements = obj["NumAchievements"]?.asIntSafe() ?: parsedAchievements.size,
            numAwardedToUser = obj["NumAwardedToUser"]?.asIntSafe() ?: 0,
            numAwardedToUserHardcore = obj["NumAwardedToUserHardcore"]?.asIntSafe() ?: 0,
            userCompletionText = obj["UserCompletion"]?.asStringSafe() ?: "0%",
            userCompletionHardcoreText = obj["UserCompletionHardcore"]?.asStringSafe() ?: "0%",
            imageIconUrl = raAssetUrl(obj["ImageIcon"]?.asStringSafe()),
            imageBoxArtUrl = raAssetUrl(obj["ImageBoxArt"]?.asStringSafe()),
            imageTitleUrl = raAssetUrl(obj["ImageTitle"]?.asStringSafe()),
            imageIngameUrl = raAssetUrl(obj["ImageIngame"]?.asStringSafe()),
            publisher = obj["Publisher"]?.asStringSafe(),
            developer = obj["Developer"]?.asStringSafe(),
            genre = obj["Genre"]?.asStringSafe(),
            released = obj["Released"]?.asStringSafe(),
            highestAwardKind = obj["HighestAwardKind"]?.asStringSafe(),
            achievements = parsedAchievements
        )
    }

    private fun parseAchievementObject(obj: JsonObject?): RaAchievement? {
        if (obj == null) return null
        val id = obj["ID"]?.asIntSafe() ?: return null
        return RaAchievement(
            id = id,
            title = obj["Title"]?.asStringSafe().orEmpty().ifBlank { "Achievement #$id" },
            description = obj["Description"]?.asStringSafe().orEmpty(),
            points = obj["Points"]?.asIntSafe() ?: 0,
            trueRatio = obj["TrueRatio"]?.asIntSafe() ?: 0,
            badgeName = obj["BadgeName"]?.asStringSafe().orEmpty(),
            type = obj["Type"]?.asStringSafe(),
            numAwarded = obj["NumAwarded"]?.asIntSafe() ?: 0,
            numAwardedHardcore = obj["NumAwardedHardcore"]?.asIntSafe() ?: 0,
            displayOrder = obj["DisplayOrder"]?.asIntSafe() ?: 0,
            author = obj["Author"]?.asStringSafe().orEmpty(),
            dateEarned = obj["DateEarned"]?.asStringSafe(),
            dateEarnedHardcore = obj["DateEarnedHardcore"]?.asStringSafe()
        )
    }

    private fun JsonElement.asStringSafe(): String? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.contentOrNull?.takeIf { it != "null" }
    }

    private fun JsonElement.asIntSafe(): Int? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.intOrNull ?: prim.contentOrNull?.toIntOrNull()
    }
}
