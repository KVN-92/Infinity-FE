package com.infinityfe.app.romm

import com.infinityfe.app.data.prefs.RommAuthMode

const val ROMM_ALL_PLATFORMS_ID: Int = -1
const val ROMM_FAVORITES_ID: Int = -2
const val ROMM_COLLECTIONS_ID: Int = -3

fun isRommQuickViewId(platformId: Int?): Boolean =
    platformId == ROMM_ALL_PLATFORMS_ID ||
        platformId == ROMM_FAVORITES_ID ||
        platformId == ROMM_COLLECTIONS_ID

data class RommConnectionConfig(
    val serverUrl: String,
    val authMode: RommAuthMode = RommAuthMode.CREDENTIALS,
    val username: String = "",
    val password: String = "",
    val apiToken: String = "",
    val accessToken: String = "",
    val refreshToken: String = ""
)

data class RommUser(
    val id: Int,
    val username: String,
    val role: String = "",
    val email: String? = null
)

data class RommPlatform(
    val id: Int,
    val slug: String,
    val fsSlug: String,
    val name: String,
    val romCount: Int,
    val sizeBytes: Long,
    val logoUrl: String? = null
)

data class RommCollection(
    val id: Int,
    val name: String,
    val romCount: Int = 0,
    val isVirtual: Boolean = false
)

data class RommRom(
    val id: Int,
    val platformId: Int,
    val platformSlug: String,
    val platformName: String,
    val name: String,
    val fileName: String,
    val sizeBytes: Long,
    val coverUrl: String? = null,
    val summary: String? = null,
    val regions: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val revision: String? = null,
    val genres: List<String> = emptyList(),
    val companies: List<String> = emptyList(),
    val releaseYear: Int? = null,
    val raGameId: Int? = null,
    val ageRating: String? = null,
    val isMultiFile: Boolean = false
)

data class RommRomsPage(
    val items: List<RommRom>,
    val total: Int,
    val offset: Int,
    val limit: Int
)

data class RommAuthResult(
    val user: RommUser,
    val accessToken: String,
    val refreshToken: String,
    val authHeader: String
)

data class RommUiState(
    val serverUrl: String = "",
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val authMode: RommAuthMode = RommAuthMode.CREDENTIALS,
    val user: RommUser? = null,
    val authHeader: String? = null,
    val errorMessage: String? = null,
    val platforms: List<RommPlatform> = emptyList(),
    val collections: List<RommCollection> = emptyList(),
    val selectedCollectionId: Int? = null,
    val openedPlatformId: Int? = null,
    val highlightedPlatformId: Int? = null,
    val rememberedPlatformIdByTier: Map<String, Int> = emptyMap(),
    val roms: List<RommRom> = emptyList(),
    val totalRoms: Int = 0,
    val selectedRomId: Int? = null,
    val searchQuery: String = "",
    val isLoadingPlatforms: Boolean = false,
    val isLoadingRoms: Boolean = false,
    val isLoadingMore: Boolean = false
) {
    fun resolveQuickViewPlatform(id: Int?): RommPlatform? = when (id) {
        ROMM_ALL_PLATFORMS_ID -> RommPlatform(
            id = ROMM_ALL_PLATFORMS_ID,
            slug = "all-platforms",
            fsSlug = "all",
            name = "All Platforms",
            romCount = platforms.sumOf { it.romCount },
            sizeBytes = platforms.sumOf { it.sizeBytes }
        )
        ROMM_FAVORITES_ID -> RommPlatform(
            id = ROMM_FAVORITES_ID,
            slug = "favorites",
            fsSlug = "favorites",
            name = "Favorites",
            romCount = if (openedPlatformId == ROMM_FAVORITES_ID) totalRoms else 0,
            sizeBytes = 0L
        )
        ROMM_COLLECTIONS_ID -> RommPlatform(
            id = ROMM_COLLECTIONS_ID,
            slug = "collections",
            fsSlug = "collections",
            name = "Collections",
            romCount = collections.sumOf { it.romCount },
            sizeBytes = 0L
        )
        else -> null
    }

    val openedPlatform: RommPlatform?
        get() = openedPlatformId?.let { id ->
            resolveQuickViewPlatform(id) ?: platforms.firstOrNull { it.id == id }
        }

    val highlightedPlatform: RommPlatform?
        get() = highlightedPlatformId?.let { id ->
            resolveQuickViewPlatform(id) ?: platforms.firstOrNull { it.id == id }
        } ?: openedPlatform
            ?: resolveQuickViewPlatform(ROMM_ALL_PLATFORMS_ID).takeIf { isConnected }
            ?: platforms.firstOrNull()

    val selectedRom: RommRom?
        get() = selectedRomId?.let { id -> roms.firstOrNull { it.id == id } }
            ?: roms.firstOrNull()

    val canLoadMore: Boolean
        get() = roms.size < totalRoms && !isLoadingMore && !isLoadingRoms
}
