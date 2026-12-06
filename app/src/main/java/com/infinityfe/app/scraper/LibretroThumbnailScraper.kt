package com.infinityfe.app.scraper

import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class LibretroThumbnailScraper(private val client: OkHttpClient) {

    companion object {
        private const val BASE_URL = "https://thumbnails.libretro.com"
        private val forbiddenChars = charArrayOf('&', '*', '/', ':', '`', '<', '>', '?', '\\', '|', '"')

        fun sanitizeLibretroName(name: String): String {
            val sb = StringBuilder(name.length)
            for (ch in name) {
                if (ch in forbiddenChars) {
                    sb.append('_')
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString().trim()
        }

        fun encodePathSegment(segment: String): String {
            return URLEncoder.encode(segment, StandardCharsets.UTF_8.name())
                .replace("+", "%20")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("%2C", ",")
        }

        fun buildThumbnailUrl(
            libretroSystemName: String,
            folderType: String,
            gameName: String
        ): String {
            val sysSeg = encodePathSegment(libretroSystemName)
            val fileSeg = encodePathSegment("${sanitizeLibretroName(gameName)}.png")
            return "$BASE_URL/$sysSeg/$folderType/$fileSeg"
        }

        fun candidateNames(rawStem: String, cleanTitle: String): List<String> {
            val list = LinkedHashSet<String>()
            val stem = rawStem.trim()
            val clean = cleanTitle.trim()
            if (stem.isNotEmpty()) {
                list += stem
            }
            if (clean.isNotEmpty()) {
                if (!stem.contains('(')) {
                    list += "$clean (USA)"
                    list += "$clean (World)"
                    list += "$clean (Europe)"
                    list += "$clean (USA, Europe)"
                    list += "$clean (Japan)"
                } else {
                    list += "$clean (USA)"
                }
            }
            return list.toList()
        }
    }

    fun scrape(
        libretroSystemName: String,
        rawStem: String,
        cleanTitle: String
    ): ScrapeResult? {
        if (libretroSystemName.isBlank()) return null
        val names = candidateNames(rawStem, cleanTitle)
        var foundCover: String? = null
        var foundSnap: String? = null

        for (candidate in names) {
            if (foundCover == null) {
                val url = buildThumbnailUrl(libretroSystemName, "Named_Boxarts", candidate)
                if (urlExists(url)) {
                    foundCover = url
                }
            }
            if (foundSnap == null) {
                val url = buildThumbnailUrl(libretroSystemName, "Named_Snaps", candidate)
                if (urlExists(url)) {
                    foundSnap = url
                }
            }
            if (foundCover != null && foundSnap != null) break
        }

        if (foundCover == null && foundSnap == null) return null
        return ScrapeResult(
            coverUrl = foundCover,
            screenshotUrl = foundSnap,
            sourceLabel = "Libretro Thumbnails"
        )
    }

    private fun urlExists(url: String): Boolean {
        val request = Request.Builder()
            .url(url)
            .head()
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        }.getOrDefault(false)
    }
}
