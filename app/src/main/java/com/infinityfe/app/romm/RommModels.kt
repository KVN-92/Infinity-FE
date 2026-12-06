package com.infinityfe.app.romm

import com.infinityfe.app.data.prefs.RommAuthMode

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
    val openedPlatformId: Int? = null,
    val highlightedPlatformId: Int? = null,
    val roms: List<RommRom> = emptyList(),
    val totalRoms: Int = 0,
    val selectedRomId: Int? = null,
    val searchQuery: String = "",
    val isLoadingPlatforms: Boolean = false,
    val isLoadingRoms: Boolean = false,
    val isLoadingMore: Boolean = false
) {
    val openedPlatform: RommPlatform?
        get() = openedPlatformId?.let { id -> platforms.firstOrNull { it.id == id } }

    val highlightedPlatform: RommPlatform?
        get() = highlightedPlatformId?.let { id -> platforms.firstOrNull { it.id == id } }
            ?: openedPlatform
            ?: platforms.firstOrNull()

    val selectedRom: RommRom?
        get() = selectedRomId?.let { id -> roms.firstOrNull { it.id == id } }
            ?: roms.firstOrNull()

    val canLoadMore: Boolean
        get() = roms.size < totalRoms && !isLoadingMore && !isLoadingRoms
}
