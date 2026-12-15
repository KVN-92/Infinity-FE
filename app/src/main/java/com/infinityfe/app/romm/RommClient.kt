package com.infinityfe.app.romm

import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.normalizeAgeRatingCode
import com.infinityfe.app.data.prefs.normalizeIgdbAgeRatingEnum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val EXTERNAL_PUBLIC_ARTWORK_HOSTS = setOf(
    "images.igdb.com",
    "cdn2.steamgriddb.com",
    "cdn.steamgriddb.com",
    "thumbnails.libretro.com",
    "media.retroachievements.org",
    "screenscraper.fr",
    "www.screenscraper.fr",
    "cdn.thegamesdb.net"
)

/**
 * Returns `true` only when [assetUrl] belongs to the user's configured RomM server host/port
 * (or, when [rommServerBaseUrl] is omitted, is not a public third-party artwork CDN).
 * Prevents sending RomM `Authorization` headers to external hosts like IGDB or SteamGridDB
 * which often reject unexpected `Authorization` headers with HTTP 400/403.
 */
fun shouldAttachRommAuthHeader(
    assetUrl: String,
    rommServerBaseUrl: String?
): Boolean {
    val trimmedUrl = assetUrl.trim()
    if (trimmedUrl.isEmpty()) return false
    val normalizedAsset = if (trimmedUrl.startsWith("//")) "https:$trimmedUrl" else trimmedUrl
    val parsedAsset = normalizedAsset.toHttpUrlOrNull() ?: return false
    val assetHost = parsedAsset.host.lowercase()

    val rawBase = rommServerBaseUrl?.trim().orEmpty()
    if (rawBase.isNotEmpty()) {
        val baseCandidate = if (
            rawBase.startsWith("http://", ignoreCase = true) ||
            rawBase.startsWith("https://", ignoreCase = true)
        ) {
            rawBase
        } else {
            "http://$rawBase"
        }
        val parsedBase = baseCandidate.toHttpUrlOrNull() ?: return false
        return assetHost == parsedBase.host.lowercase() &&
            parsedAsset.port == parsedBase.port &&
            parsedAsset.scheme.equals(parsedBase.scheme, ignoreCase = true)
    }

    return EXTERNAL_PUBLIC_ARTWORK_HOSTS.none { cdn ->
        assetHost == cdn || assetHost.endsWith(".$cdn")
    }
}

class RommClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json { ignoreUnknownKeys = true }
) {

    fun normalizeBaseUrl(rawUrl: String): String {
        var trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""

        while (trimmed.endsWith("/")) {
            trimmed = trimmed.dropLast(1).trim()
        }
        if (trimmed.isEmpty()) return ""

        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed = "http://$trimmed"
        }

        while (trimmed.endsWith("/")) {
            trimmed = trimmed.dropLast(1).trim()
        }

        if (trimmed.endsWith("/api", ignoreCase = true)) {
            trimmed = trimmed.dropLast(4)
            while (trimmed.endsWith("/")) {
                trimmed = trimmed.dropLast(1).trim()
            }
        }

        val parsed = trimmed.toHttpUrlOrNull() ?: return ""

        val cleanBuilder = parsed.newBuilder()
            .query(null)
            .fragment(null)
            .username("")
            .password("")

        val segments = parsed.pathSegments.toMutableList()
        while (segments.isNotEmpty() && segments.last().isEmpty()) {
            segments.removeAt(segments.lastIndex)
        }
        if (segments.isNotEmpty() && segments.last().equals("api", ignoreCase = true)) {
            segments.removeAt(segments.lastIndex)
        }

        cleanBuilder.encodedPath("/")
        for (seg in segments) {
            if (seg.isNotEmpty()) {
                cleanBuilder.addPathSegment(seg)
            }
        }
        return cleanBuilder.build().toString().trimEnd('/')
    }

    fun resolveAssetUrl(baseUrl: String, rawPathOrUrl: String?): String? {
        val raw = rawPathOrUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (raw.startsWith("//")) {
            return "https:$raw"
        }
        if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            return raw
        }
        val base = normalizeBaseUrl(baseUrl)
        if (base.isEmpty()) return null
        val path = if (raw.startsWith("/")) raw else "/$raw"
        return "$base$path"
    }

    fun buildDownloadUrl(baseUrl: String, rom: RommRom): String {
        val base = normalizeBaseUrl(baseUrl)
        val parsed = base.toHttpUrlOrNull()
        return if (parsed != null) {
            parsed.newBuilder()
                .addPathSegments("api/roms/${rom.id}/content")
                .addPathSegment(rom.fileName.ifBlank { "${rom.name}.rom" })
                .build()
                .toString()
        } else {
            "$base/api/roms/${rom.id}/content/${rom.fileName}"
        }
    }

    fun buildBasicAuthHeader(username: String, password: String): String {
        return Credentials.basic(username, password)
    }

    suspend fun authenticate(config: RommConnectionConfig): Result<RommAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeBaseUrl(config.serverUrl)
            require(baseUrl.isNotBlank()) { "Server URL is required. Please enter a valid host or IP (e.g., 192.168.1.100:8080)" }
            val baseParsed = baseUrl.toHttpUrlOrNull()
            requireNotNull(baseParsed) { "Invalid server URL. Please check the address and port." }

            when (config.authMode) {
                RommAuthMode.API_TOKEN -> {
                    val token = config.apiToken.trim()
                    require(token.isNotBlank()) { "Client API Token is required" }
                    val authHeader = "Bearer $token"
                    val user = verifyConnectionAndGetUser(baseUrl, authHeader, fallbackUsername = "API Token")
                    RommAuthResult(
                        user = user,
                        accessToken = "",
                        refreshToken = "",
                        authHeader = authHeader
                    )
                }

                RommAuthMode.CREDENTIALS -> {
                    val userName = config.username.trim()
                    require(userName.isNotBlank()) { "Username is required" }

                    // 1. Try existing access token if available
                    if (config.accessToken.isNotBlank()) {
                        val existingHeader = "Bearer ${config.accessToken}"
                        val existingUser = runCatching {
                            verifyConnectionAndGetUser(baseUrl, existingHeader, userName)
                        }.getOrNull()
                        if (existingUser != null) {
                            return@runCatching RommAuthResult(
                                user = existingUser,
                                accessToken = config.accessToken,
                                refreshToken = config.refreshToken,
                                authHeader = existingHeader
                            )
                        }
                    }

                    // 2. Try refresh token if available
                    if (config.refreshToken.isNotBlank()) {
                        val refreshed = refreshAccessToken(baseUrl, config.refreshToken)
                        if (refreshed != null) {
                            val header = "Bearer ${refreshed.first}"
                            val user = verifyConnectionAndGetUser(baseUrl, header, userName)
                            return@runCatching RommAuthResult(
                                user = user,
                                accessToken = refreshed.first,
                                refreshToken = refreshed.second,
                                authHeader = header
                            )
                        }
                    }

                    // 3. Try OAuth2 password grant
                    val tokenPair = requestOAuthToken(baseUrl, userName, config.password)
                    if (tokenPair != null) {
                        val header = "Bearer ${tokenPair.first}"
                        val user = verifyConnectionAndGetUser(baseUrl, header, userName)
                        RommAuthResult(
                            user = user,
                            accessToken = tokenPair.first,
                            refreshToken = tokenPair.second,
                            authHeader = header
                        )
                    } else {
                        // 4. Fallback to HTTP Basic Authentication
                        val basicHeader = buildBasicAuthHeader(userName, config.password)
                        val user = verifyConnectionAndGetUser(baseUrl, basicHeader, userName)
                        RommAuthResult(
                            user = user,
                            accessToken = "",
                            refreshToken = "",
                            authHeader = basicHeader
                        )
                    }
                }
            }
        }
    }

    suspend fun refreshAccessToken(baseUrl: String, refreshToken: String): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanBase = normalizeBaseUrl(baseUrl)
                if (cleanBase.isBlank() || refreshToken.isBlank()) return@runCatching null
                val baseParsed = cleanBase.toHttpUrlOrNull() ?: return@runCatching null
                val tokenUrl = baseParsed.newBuilder()
                    .addPathSegments("api/token")
                    .build()
                val body = FormBody.Builder()
                    .add("grant_type", "refresh_token")
                    .add("refresh_token", refreshToken)
                    .build()
                val request = Request.Builder()
                    .url(tokenUrl)
                    .post(body)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull ?: refreshToken
                    if (access.isNotBlank()) access to refresh else null
                }
            }.getOrNull()
        }

    suspend fun fetchPlatforms(baseUrl: String, authHeader: String): Result<List<RommPlatform>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanBase = normalizeBaseUrl(baseUrl)
                val baseParsed = cleanBase.toHttpUrlOrNull()
                    ?: error("Invalid server URL: $baseUrl")
                val platUrl = baseParsed.newBuilder()
                    .addPathSegments("api/platforms")
                    .build()
                val req = Request.Builder()
                    .url(platUrl)
                    .header("Authorization", authHeader)
                    .header("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errorDetail = runCatching {
                            val body = resp.body?.string().orEmpty()
                            if (body.startsWith("{")) {
                                val jsonElem = json.parseToJsonElement(body).jsonObject
                                jsonElem["message"]?.jsonPrimitive?.contentOrNull
                                    ?: jsonElem["detail"]?.jsonPrimitive?.contentOrNull
                            } else null
                        }.getOrNull()
                        val msg = errorDetail?.takeIf { it.isNotBlank() } ?: resp.message.ifBlank { "HTTP ${resp.code}" }
                        error("HTTP ${resp.code}: $msg")
                    }
                    val raw = resp.body?.string().orEmpty()
                    parsePlatformsJson(raw, cleanBase)
                }
            }
        }

    suspend fun fetchCollections(baseUrl: String, authHeader: String): Result<List<RommCollection>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanBase = normalizeBaseUrl(baseUrl)
                val baseParsed = cleanBase.toHttpUrlOrNull()
                    ?: error("Invalid server URL: $baseUrl")
                val url = baseParsed.newBuilder()
                    .addPathSegments("api/collections")
                    .build()
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", authHeader)
                    .header("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.code == 404 || resp.code == 405 || resp.code == 501) {
                        return@use emptyList()
                    }
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}: ${resp.message}")
                    }
                    val raw = resp.body?.string().orEmpty()
                    parseCollectionsJson(raw)
                }
            }
        }

    suspend fun fetchRoms(
        baseUrl: String,
        authHeader: String,
        platformId: Int? = null,
        searchTerm: String? = null,
        isFavoriteOnly: Boolean = false,
        collectionId: Int? = null,
        limit: Int = 60,
        offset: Int = 0
    ): Result<RommRomsPage> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            val firstResp = executeFetchRomsCall(
                cleanBase = cleanBase,
                authHeader = authHeader,
                platformParamName = "platform_ids",
                platformId = platformId,
                searchTerm = searchTerm,
                isFavoriteOnly = isFavoriteOnly,
                collectionId = collectionId,
                limit = limit,
                offset = offset
            )
            val bodyString = if ((firstResp.first == 400 || firstResp.first == 422) && platformId != null) {
                // Retry with legacy RomM 3.x parameter name `platform_id`
                val retryResp = executeFetchRomsCall(
                    cleanBase = cleanBase,
                    authHeader = authHeader,
                    platformParamName = "platform_id",
                    platformId = platformId,
                    searchTerm = searchTerm,
                    isFavoriteOnly = isFavoriteOnly,
                    collectionId = collectionId,
                    limit = limit,
                    offset = offset
                )
                if (retryResp.first !in 200..299) {
                    error("HTTP ${retryResp.first}: ${retryResp.second}")
                }
                retryResp.second
            } else if ((firstResp.first == 400 || firstResp.first == 422) && (isFavoriteOnly || collectionId != null)) {
                // Older RomM server without is_favorite / collection_id filter support: degrade cleanly
                return@runCatching RommRomsPage(emptyList(), 0, offset, limit)
            } else if (firstResp.first !in 200..299) {
                error("HTTP ${firstResp.first}: ${firstResp.second}")
            } else {
                firstResp.second
            }
            parseRomsPageJson(bodyString, cleanBase, offset, limit)
        }
    }

    private fun executeFetchRomsCall(
        cleanBase: String,
        authHeader: String,
        platformParamName: String,
        platformId: Int?,
        searchTerm: String?,
        isFavoriteOnly: Boolean,
        collectionId: Int?,
        limit: Int,
        offset: Int
    ): Pair<Int, String> {
        val baseParsed = cleanBase.toHttpUrlOrNull()
            ?: error("Invalid server URL: $cleanBase")
        val builder = baseParsed.newBuilder()
            .addPathSegments("api/roms")
            .addQueryParameter("limit", limit.toString())
            .addQueryParameter("offset", offset.toString())
        if (platformId != null && platformId > 0) {
            builder.addQueryParameter(platformParamName, platformId.toString())
        }
        if (collectionId != null && collectionId > 0) {
            builder.addQueryParameter("collection_id", collectionId.toString())
        }
        if (isFavoriteOnly) {
            builder.addQueryParameter("is_favorite", "true")
        }
        val cleanSearch = searchTerm?.trim().orEmpty()
        if (cleanSearch.isNotEmpty()) {
            builder.addQueryParameter("search_term", cleanSearch)
        } else {
            builder.addQueryParameter("order_by", "name")
            builder.addQueryParameter("order_dir", "asc")
        }

        val req = Request.Builder()
            .url(builder.build())
            .header("Authorization", authHeader)
            .header("Accept", "application/json")
            .get()
            .build()

        return client.newCall(req).execute().use { resp ->
            resp.code to (resp.body?.string().orEmpty())
        }
    }

    private fun requestOAuthToken(
        baseUrl: String,
        username: String,
        password: String
    ): Pair<String, String>? {
        return runCatching {
            val baseParsed = baseUrl.toHttpUrlOrNull() ?: return@runCatching null
            val tokenUrl = baseParsed.newBuilder()
                .addPathSegments("api/token")
                .build()
            val body = FormBody.Builder()
                .add("grant_type", "password")
                .add("username", username)
                .add("password", password)
                .add("scope", "me.read platforms.read roms.read")
                .build()
            val req = Request.Builder()
                .url(tokenUrl)
                .post(body)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (access.isNotBlank()) access to refresh else null
            }
        }.getOrNull()
    }

    private fun verifyConnectionAndGetUser(
        baseUrl: String,
        authHeader: String,
        fallbackUsername: String
    ): RommUser {
        val baseParsed = baseUrl.toHttpUrlOrNull()
            ?: error("Invalid server URL: $baseUrl")
        val meUrl = baseParsed.newBuilder()
            .addPathSegments("api/users/me")
            .build()
        val meReq = Request.Builder()
            .url(meUrl)
            .header("Authorization", authHeader)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(meReq).execute().use { resp ->
            when {
                resp.isSuccessful -> {
                    val raw = resp.body?.string().orEmpty()
                    return parseUserJson(raw, fallbackUsername)
                }
                resp.code == 403 -> {
                    // Token might lack me.read scope; check platforms.read directly
                    val platUrl = baseParsed.newBuilder()
                        .addPathSegments("api/platforms")
                        .build()
                    val platReq = Request.Builder()
                        .url(platUrl)
                        .header("Authorization", authHeader)
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    client.newCall(platReq).execute().use { platResp ->
                        if (platResp.isSuccessful) {
                            return RommUser(id = 0, username = fallbackUsername, role = "USER")
                        }
                        error("HTTP ${platResp.code}: Access denied (${platResp.message.ifBlank { "Forbidden" }})")
                    }
                }
                resp.code == 401 -> {
                    error("Authentication failed: invalid username, password, or token (401)")
                }
                else -> {
                    val errorDetail = runCatching {
                        val body = resp.body?.string().orEmpty()
                        if (body.startsWith("{")) {
                            val jsonElem = json.parseToJsonElement(body).jsonObject
                            jsonElem["message"]?.jsonPrimitive?.contentOrNull
                                ?: jsonElem["detail"]?.jsonPrimitive?.contentOrNull
                        } else null
                    }.getOrNull()
                    val msg = errorDetail?.takeIf { it.isNotBlank() } ?: resp.message.ifBlank { "Server returned HTTP ${resp.code}" }
                    error("HTTP ${resp.code}: $msg")
                }
            }
        }
    }

    fun parseUserJson(rawJson: String, fallbackUsername: String = "User"): RommUser {
        return runCatching {
            val obj = json.parseToJsonElement(rawJson).jsonObject
            RommUser(
                id = obj["id"]?.asIntSafe() ?: 0,
                username = obj["username"]?.asStringSafe()?.takeIf { it.isNotBlank() } ?: fallbackUsername,
                role = obj["role"]?.asStringSafe().orEmpty(),
                email = obj["email"]?.asStringSafe()
            )
        }.getOrElse {
            RommUser(id = 0, username = fallbackUsername, role = "USER")
        }
    }

    fun parsePlatformsJson(rawJson: String, baseUrl: String): List<RommPlatform> {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return emptyList()
        val array = when (root) {
            is JsonArray -> root
            is JsonObject -> root["items"]?.jsonArray ?: root["platforms"]?.jsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return array.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val id = obj["id"]?.asIntSafe() ?: return@mapNotNull null
            val slug = obj["slug"]?.asStringSafe().orEmpty()
            val fsSlug = obj["fs_slug"]?.asStringSafe().orEmpty().ifBlank { slug }
            val name = obj["display_name"]?.asStringSafe()
                ?: obj["name"]?.asStringSafe()
                ?: slug.ifBlank { "Platform $id" }
            val romCount = obj["rom_count"]?.asIntSafe() ?: 0
            val sizeBytes = obj["fs_size_bytes"]?.asLongSafe() ?: 0L
            val rawLogo = obj["url_logo"]?.asStringSafe()
            RommPlatform(
                id = id,
                slug = slug,
                fsSlug = fsSlug,
                name = name,
                romCount = romCount,
                sizeBytes = sizeBytes,
                logoUrl = resolveAssetUrl(baseUrl, rawLogo)
            )
        }.sortedBy { it.name.lowercase() }
    }

    fun parseCollectionsJson(rawJson: String): List<RommCollection> {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: return emptyList()
        val array = when (root) {
            is JsonArray -> root
            is JsonObject -> root["items"]?.jsonArray ?: root["collections"]?.jsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return array.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val id = obj["id"]?.asIntSafe() ?: return@mapNotNull null
            val name = obj["name"]?.asStringSafe()?.takeIf { it.isNotBlank() } ?: "Collection #$id"
            val romCount = obj["rom_count"]?.asIntSafe()
                ?: (obj["rom_ids"] as? JsonArray)?.size
                ?: 0
            val isVirtual = obj["is_virtual"]?.asBooleanSafe() ?: false
            RommCollection(
                id = id,
                name = name,
                romCount = romCount,
                isVirtual = isVirtual
            )
        }.sortedBy { it.name.lowercase() }
    }

    fun parseRomsPageJson(
        rawJson: String,
        baseUrl: String,
        defaultOffset: Int = 0,
        defaultLimit: Int = 60
    ): RommRomsPage {
        val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull()
            ?: return RommRomsPage(emptyList(), 0, defaultOffset, defaultLimit)
        val array: JsonArray
        val total: Int
        val offset: Int
        val limit: Int

        when (root) {
            is JsonArray -> {
                array = root
                total = root.size
                offset = defaultOffset
                limit = defaultLimit
            }
            is JsonObject -> {
                array = root["items"]?.jsonArray ?: JsonArray(emptyList())
                total = root["total"]?.asIntSafe() ?: array.size
                offset = root["offset"]?.asIntSafe() ?: defaultOffset
                limit = root["limit"]?.asIntSafe() ?: defaultLimit
            }
            else -> {
                array = JsonArray(emptyList())
                total = 0
                offset = defaultOffset
                limit = defaultLimit
            }
        }

        val items = array.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val id = obj["id"]?.asIntSafe() ?: return@mapNotNull null
            val platformId = obj["platform_id"]?.asIntSafe() ?: 0
            val platformSlug = obj["platform_slug"]?.asStringSafe().orEmpty()
            val platformName = obj["platform_display_name"]?.asStringSafe()
                ?: obj["platform_name"]?.asStringSafe()
                ?: platformSlug.uppercase()
            val fsName = obj["fs_name"]?.asStringSafe().orEmpty()
            val name = obj["name"]?.asStringSafe()?.takeIf { it.isNotBlank() }
                ?: fsName.substringBeforeLast('.').ifBlank { "ROM #$id" }
            val fileName = fsName.ifBlank { "$name.rom" }
            val sizeBytes = obj["fs_size_bytes"]?.asLongSafe() ?: 0L

            val rawCover = obj["url_cover"]?.asStringSafe()
                ?: obj["path_cover_large"]?.asStringSafe()
                ?: obj["path_cover_small"]?.asStringSafe()
            val coverUrl = resolveAssetUrl(baseUrl, rawCover)

            val metaObj = obj["metadatum"] as? JsonObject
            val summary = obj["summary"]?.asStringSafe()
                ?: metaObj?.get("summary")?.asStringSafe()
            val regions = obj["regions"]?.asStringListSafe().orEmpty()
            val languages = obj["languages"]?.asStringListSafe().orEmpty()
            val revision = obj["revision"]?.asStringSafe()
            val genres = extractNameList(obj["genres"])
                .ifEmpty { extractNameList(metaObj?.get("genres")) }
            val companies = extractNameList(obj["companies"])
                .ifEmpty { extractNameList(metaObj?.get("companies")) }
            val releaseYear = obj["first_release_date"]?.asYearSafe()
                ?: metaObj?.get("first_release_date")?.asYearSafe()
            val raGameId = obj["ra_id"]?.asIntSafe()
                ?: metaObj?.get("ra_id")?.asIntSafe()
            val ageRating = extractCanonicalAgeRating(obj["age_ratings"])
                ?: extractCanonicalAgeRating(metaObj?.get("age_ratings"))
                ?: normalizeAgeRatingCode(obj["age_rating"]?.asStringSafe())
                ?: normalizeAgeRatingCode(metaObj?.get("age_rating")?.asStringSafe())
            val isMultiFile = obj["multi"]?.asBooleanSafe() ?: false

            RommRom(
                id = id,
                platformId = platformId,
                platformSlug = platformSlug,
                platformName = platformName,
                name = name,
                fileName = fileName,
                sizeBytes = sizeBytes,
                coverUrl = coverUrl,
                summary = summary,
                regions = regions,
                languages = languages,
                revision = revision,
                genres = genres,
                companies = companies,
                releaseYear = releaseYear,
                raGameId = raGameId,
                ageRating = ageRating,
                isMultiFile = isMultiFile
            )
        }

        return RommRomsPage(
            items = items,
            total = total,
            offset = offset,
            limit = limit
        )
    }

    private fun extractCanonicalAgeRating(element: JsonElement?): String? {
        if (element == null) return null
        val candidates = when (element) {
            is JsonArray -> element.toList()
            else -> listOf(element)
        }
        var firstFallback: String? = null
        for (item in candidates) {
            when (item) {
                is JsonPrimitive -> {
                    val asInt = item.intOrNull
                    val parsed = if (asInt != null) {
                        normalizeIgdbAgeRatingEnum(asInt) ?: normalizeAgeRatingCode(item.contentOrNull)
                    } else {
                        normalizeAgeRatingCode(item.contentOrNull)
                    }
                    if (parsed != null) {
                        if (asInt != null && asInt in 7..12) return parsed // ESRB preferred
                        if (firstFallback == null) firstFallback = parsed
                    }
                }
                is JsonObject -> {
                    val categoryInt = item["category"]?.asIntSafe()
                    val ratingInt = item["rating"]?.asIntSafe()
                    val ratingText = item["rating"]?.asStringSafe()
                        ?: item["rating_cover_url"]?.asStringSafe()
                        ?: item["name"]?.asStringSafe()
                        ?: item["label"]?.asStringSafe()
                    val parsed = ratingInt?.let(::normalizeIgdbAgeRatingEnum)
                        ?: normalizeAgeRatingCode(ratingText)
                    if (parsed != null) {
                        if (categoryInt == 1 || item["category"]?.asStringSafe()?.equals("ESRB", ignoreCase = true) == true) {
                            return parsed
                        }
                        if (firstFallback == null) firstFallback = parsed
                    }
                }
                else -> Unit
            }
        }
        return firstFallback
    }

    private fun extractNameList(element: JsonElement?): List<String> {
        val arr = element as? JsonArray ?: return emptyList()
        return arr.mapNotNull { item ->
            when (item) {
                is JsonPrimitive -> item.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                is JsonObject -> item["name"]?.asStringSafe()?.trim()?.takeIf { it.isNotEmpty() }
                else -> null
            }
        }
    }

    private fun JsonElement.asStringSafe(): String? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.contentOrNull?.takeIf { it != "null" }
    }

    private fun JsonElement.asIntSafe(): Int? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.intOrNull ?: prim.contentOrNull?.toIntOrNull()
    }

    private fun JsonElement.asLongSafe(): Long? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.longOrNull ?: prim.contentOrNull?.toLongOrNull()
    }

    private fun JsonElement.asBooleanSafe(): Boolean? {
        val prim = this as? JsonPrimitive ?: return null
        return prim.booleanOrNull ?: prim.contentOrNull?.toBooleanStrictOrNull()
    }

    private fun JsonElement.asStringListSafe(): List<String> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.mapNotNull { it.asStringSafe()?.trim()?.takeIf { s -> s.isNotEmpty() } }
    }

    private fun JsonElement.asYearSafe(): Int? {
        val raw = asLongSafe()
        if (raw != null) {
            if (raw in 1970..2100) return raw.toInt()
            if (raw > 1_000_000_000L) {
                val ms = if (raw < 10_000_000_000L) raw * 1000L else raw
                val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                cal.timeInMillis = ms
                return cal.get(java.util.Calendar.YEAR)
            }
        }
        val str = asStringSafe() ?: return null
        return str.take(4).toIntOrNull()
    }
}
