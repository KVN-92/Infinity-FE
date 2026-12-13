package com.infinityfe.app.scraper

import com.infinityfe.app.data.prefs.normalizeAgeRatingCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class ScreenScraperClient(
    private val client: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    fun verifyCredentials(username: String, password: String): Result<String> {
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Saved — enter both your ScreenScraper username and password to test."))
        }
        return runCatching {
            val probeUrl = "https://api.screenscraper.fr/api2/jeuInfos.php".toHttpUrl().newBuilder()
                .addQueryParameter("softname", "InfinityFE")
                .addQueryParameter("output", "json")
                .addQueryParameter("ssid", cleanUser)
                .addQueryParameter("sspassword", password)
                .addQueryParameter("systemeid", "1")
                .addQueryParameter("romtype", "rom")
                .addQueryParameter("romnom", "Sonic The Hedgehog.zip")
                .build()
            val req = Request.Builder()
                .url(probeUrl)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val lower = raw.lowercase()
                when {
                    resp.code == 401 || resp.code == 403 ||
                        lower.contains("erreur de login") ||
                        lower.contains("identifiants utilisateur") ||
                        lower.contains("wrong") ->
                        error("Wrong ScreenScraper username or password.")
                    resp.code == 429 ||
                        lower.contains("maximum threads") ||
                        lower.contains("quota") ||
                        lower.contains("API closed".lowercase()) ->
                        error("ScreenScraper is busy or your daily limit was reached — try again later.")
                    !resp.isSuccessful && resp.code >= 500 ->
                        error("ScreenScraper.fr is temporarily down (HTTP ${resp.code}).")
                    lower.contains("identifiants développeur") || lower.contains("devid") ->
                        // Note: user credentials were not rejected with 403 login error, or server requires registered dev quota
                        "Saved login for $cleanUser • ScreenScraper reachable."
                    resp.isSuccessful -> {
                        val hasResponse = runCatching {
                            json.parseToJsonElement(raw).jsonObject["response"] != null
                        }.getOrDefault(false)
                        if (hasResponse) {
                            "Connected as $cleanUser! ScreenScraper login works."
                        } else {
                            "Connected! ScreenScraper accepted login for $cleanUser."
                        }
                    }
                    else -> error("ScreenScraper rejected the test (HTTP ${resp.code}) — check your username and password.")
                }
            }
        }.recoverCatching { err ->
            val cause = err.cause ?: err
            val plain = when (cause) {
                is java.net.UnknownHostException, is java.net.ConnectException ->
                    "Could not reach ScreenScraper.fr — check your Wi-Fi connection."
                is java.net.SocketTimeoutException ->
                    "ScreenScraper.fr took too long to answer — try again in a moment."
                else -> cause.message?.takeIf { it.isNotBlank() }
                    ?: "Could not verify ScreenScraper login — check your username and password."
            }
            error(plain)
        }
    }

    fun scrape(
        systemId: Int,
        romFileName: String,
        username: String,
        password: String
    ): ScrapeResult? {
        if (username.isBlank() || password.isBlank() || systemId <= 0) return null

        val url = "https://api.screenscraper.fr/api2/jeuInfos.php".toHttpUrl().newBuilder()
            .addQueryParameter("softname", "InfinityFE")
            .addQueryParameter("output", "json")
            .addQueryParameter("ssid", username.trim())
            .addQueryParameter("sspassword", password)
            .addQueryParameter("systemeid", systemId.toString())
            .addQueryParameter("romtype", "rom")
            .addQueryParameter("romnom", romFileName)
            .build()

        val req = Request.Builder().url(url).get().build()
        val body = runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        }.getOrNull() ?: return null

        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val response = root["response"]?.jsonObject ?: return null
            val jeu = response["jeu"]?.jsonObject ?: return null

            val synopsis = jeu["synopsis"]?.jsonArray
                ?.mapNotNull { it.jsonObject }
                ?.firstOrNull { it["langue"]?.jsonPrimitive?.contentOrNull == "en" }
                ?.get("text")?.jsonPrimitive?.contentOrNull
                ?: jeu["synopsis"]?.jsonArray?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull

            val developer = jeu["developpeur"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            val publisher = jeu["editeur"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            val releaseDate = jeu["dates"]?.jsonArray
                ?.mapNotNull { it.jsonObject }
                ?.firstOrNull { it["region"]?.jsonPrimitive?.contentOrNull == "us" }
                ?.get("text")?.jsonPrimitive?.contentOrNull
                ?: jeu["dates"]?.jsonArray?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull

            val genre = jeu["genres"]?.jsonArray
                ?.mapNotNull { g ->
                    g.jsonObject["noms"]?.jsonArray
                        ?.firstOrNull { it.jsonObject["langue"]?.jsonPrimitive?.contentOrNull == "en" }
                        ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                }
                ?.joinToString(" / ")
                ?.takeIf { it.isNotBlank() }

            val players = jeu["joueurs"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            val ratingRaw = jeu["note"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
            val rating = ratingRaw?.let { (it / 20f).coerceIn(0f, 1f) }
            val ageRating = extractCanonicalAgeRating(jeu)

            val medias = jeu["medias"]?.jsonArray?.mapNotNull { it.jsonObject }.orEmpty()
            val coverUrl = findMediaUrl(medias, "box-2D") ?: findMediaUrl(medias, "box-3D")
            val heroUrl = findMediaUrl(medias, "fanart")
            val logoUrl = findMediaUrl(medias, "wheel") ?: findMediaUrl(medias, "screenmarquee")
            val snapUrl = findMediaUrl(medias, "ss")

            ScrapeResult(
                coverUrl = coverUrl,
                heroUrl = heroUrl,
                logoUrl = logoUrl,
                screenshotUrl = snapUrl,
                synopsis = synopsis,
                developer = developer,
                publisher = publisher,
                releaseDate = releaseDate,
                genre = genre,
                players = players,
                rating = rating,
                ageRating = ageRating,
                sourceLabel = "ScreenScraper"
            )
        }.getOrNull()
    }

    private fun extractCanonicalAgeRating(jeu: JsonObject): String? {
        val entries = jeu["classifications"]?.jsonArray
            ?.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            .orEmpty()
        if (entries.isEmpty()) return null
        val preferredTypes = listOf("ESRB", "PEGI", "USK", "CERO")
        for (preferred in preferredTypes) {
            val match = entries.firstOrNull {
                it["type"]?.jsonPrimitive?.contentOrNull?.equals(preferred, ignoreCase = true) == true
            }
            val normalized = normalizeAgeRatingCode(match?.get("text")?.jsonPrimitive?.contentOrNull)
            if (normalized != null) return normalized
        }
        return entries.firstNotNullOfOrNull { entry ->
            normalizeAgeRatingCode(entry["text"]?.jsonPrimitive?.contentOrNull)
        }
    }

    private fun findMediaUrl(medias: List<JsonObject>, type: String): String? {
        val preferredRegions = listOf("us", "wor", "eu", "jp", "ss")
        val matching = medias.filter { it["type"]?.jsonPrimitive?.contentOrNull == type }
        for (region in preferredRegions) {
            val match = matching.firstOrNull { it["region"]?.jsonPrimitive?.contentOrNull == region }
            val url = match?.get("url")?.jsonPrimitive?.contentOrNull
            if (!url.isNullOrBlank()) return url
        }
        return matching.firstOrNull()?.get("url")?.jsonPrimitive?.contentOrNull
    }
}
