package com.infinityfe.app.scraper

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
                sourceLabel = "ScreenScraper"
            )
        }.getOrNull()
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
