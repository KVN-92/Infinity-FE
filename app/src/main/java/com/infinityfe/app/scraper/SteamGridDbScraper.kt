package com.infinityfe.app.scraper

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class SteamGridDbScraper(
    private val client: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    fun verifyApiKey(apiKey: String): Result<String> {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Saved — paste your SteamGridDB personal key to test."))
        }
        return runCatching {
            val req = Request.Builder()
                .url("https://www.steamgriddb.com/api/v2/search/autocomplete/mario")
                .header("Authorization", "Bearer $cleanKey")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                when {
                    resp.code == 401 || resp.code == 403 ->
                        error("Invalid SteamGridDB key — copy your API key from SteamGridDB.com Preferences.")
                    resp.code == 429 ->
                        error("Too many requests — wait a moment and press Connect again.")
                    !resp.isSuccessful ->
                        error("SteamGridDB returned an error (HTTP ${resp.code}).")
                    else -> {
                        val ok = runCatching {
                            json.parseToJsonElement(raw).jsonObject["success"]?.jsonPrimitive?.booleanOrNull == true
                        }.getOrDefault(false)
                        if (ok) {
                            "Connected! SteamGridDB key verified and ready."
                        } else {
                            error("Invalid response from SteamGridDB — double-check your key.")
                        }
                    }
                }
            }
        }.recoverCatching { err ->
            val cause = err.cause ?: err
            val plain = when (cause) {
                is java.net.UnknownHostException, is java.net.ConnectException ->
                    "Could not reach SteamGridDB.com — check your Wi-Fi connection."
                is java.net.SocketTimeoutException ->
                    "SteamGridDB.com took too long to answer — try again in a moment."
                else -> cause.message?.takeIf { it.isNotBlank() }
                    ?: "Could not verify SteamGridDB key."
            }
            error(plain)
        }
    }

    fun scrape(queryTitle: String, apiKey: String): ScrapeResult? {
        if (apiKey.isBlank() || queryTitle.isBlank()) return null

        val encoded = URLEncoder.encode(queryTitle.trim(), StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        val searchBody = executeGet(
            "https://www.steamgriddb.com/api/v2/search/autocomplete/$encoded",
            apiKey
        ) ?: return null

        val gameId = runCatching {
            val root = json.parseToJsonElement(searchBody).jsonObject
            if (root["success"]?.jsonPrimitive?.booleanOrNull != true) return null
            val data = root["data"]?.jsonArray ?: return null
            data.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.intOrNull
        }.getOrNull() ?: return null

        val coverUrl = fetchFirstAssetUrl(
            "https://www.steamgriddb.com/api/v2/grids/game/$gameId?dimensions=600x900,342x482",
            apiKey
        ) ?: fetchFirstAssetUrl(
            "https://www.steamgriddb.com/api/v2/grids/game/$gameId",
            apiKey
        )
        val heroUrl = fetchFirstAssetUrl(
            "https://www.steamgriddb.com/api/v2/heroes/game/$gameId",
            apiKey
        )
        val logoUrl = fetchFirstAssetUrl(
            "https://www.steamgriddb.com/api/v2/logos/game/$gameId",
            apiKey
        )

        if (coverUrl == null && heroUrl == null && logoUrl == null) return null
        return ScrapeResult(
            coverUrl = coverUrl,
            heroUrl = heroUrl,
            logoUrl = logoUrl,
            sourceLabel = "SteamGridDB"
        )
    }

    private fun fetchFirstAssetUrl(url: String, apiKey: String): String? {
        val body = executeGet(url, apiKey) ?: return null
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            if (root["success"]?.jsonPrimitive?.booleanOrNull != true) return null
            val data = root["data"]?.jsonArray ?: return null
            data.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private fun executeGet(url: String, apiKey: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Accept", "application/json")
            .get()
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        }.getOrNull()
    }
}
