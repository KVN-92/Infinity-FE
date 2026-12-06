package com.infinityfe.app.romm

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.security.NetworkPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RommRepository(
    private val client: RommClient,
    private val settingsRepository: SettingsRepository,
    private val diagnostics: DiagnosticsLogStore? = null
) {
    private val _state = MutableStateFlow(RommUiState())
    val state: StateFlow<RommUiState> = _state.asStateFlow()

    private var activeConfig: RommConnectionConfig? = null

    fun currentConnectionConfig(): RommConnectionConfig? = activeConfig

    suspend fun restoreSessionIfConfigured(settings: AppSettings) {
        if (settings.rommServerUrl.isBlank()) return
        val hasCreds = when (settings.rommAuthMode) {
            RommAuthMode.API_TOKEN -> settings.rommApiToken.isNotBlank()
            RommAuthMode.CREDENTIALS -> settings.rommUsername.isNotBlank() &&
                (settings.rommPassword.isNotBlank() || settings.rommAccessToken.isNotBlank() || settings.rommRefreshToken.isNotBlank())
        }
        if (!hasCreds) return
        if (_state.value.isConnected || _state.value.isConnecting) return

        val config = RommConnectionConfig(
            serverUrl = settings.rommServerUrl,
            authMode = settings.rommAuthMode,
            username = settings.rommUsername,
            password = settings.rommPassword,
            apiToken = settings.rommApiToken,
            accessToken = settings.rommAccessToken,
            refreshToken = settings.rommRefreshToken
        )
        authenticateAndLoad(config, persistConfig = false)
    }

    suspend fun login(
        serverUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String
    ): Boolean {
        val config = RommConnectionConfig(
            serverUrl = client.normalizeBaseUrl(serverUrl),
            authMode = authMode,
            username = username.trim(),
            password = password,
            apiToken = apiToken.trim()
        )
        return authenticateAndLoad(config, persistConfig = true)
    }

    private suspend fun authenticateAndLoad(
        config: RommConnectionConfig,
        persistConfig: Boolean
    ): Boolean {
        val normalizedUrl = client.normalizeBaseUrl(config.serverUrl)
        if (NetworkPolicy.isCleartextPublicUrl(normalizedUrl)) {
            diagnostics?.warn(
                category = LogCategory.SECURITY,
                tag = "RommCleartext",
                message = "RomM server uses HTTP on non-LAN host: ${NetworkPolicy.extractHost(normalizedUrl)}",
                details = "Consider using HTTPS or VPN/LAN (192.168.x.x / 10.x.x.x / *.local) so credentials aren't sent in cleartext over public networks."
            )
        }
        _state.update {
            it.copy(
                serverUrl = normalizedUrl,
                authMode = config.authMode,
                isConnecting = true,
                errorMessage = null
            )
        }

        val authRes = client.authenticate(config.copy(serverUrl = normalizedUrl))
        return authRes.fold(
            onSuccess = { auth ->
                val updatedConfig = config.copy(
                    serverUrl = normalizedUrl,
                    accessToken = auth.accessToken,
                    refreshToken = auth.refreshToken
                )
                activeConfig = updatedConfig
                if (persistConfig) {
                    settingsRepository.setRommConfig(
                        serverUrl = normalizedUrl,
                        authMode = config.authMode,
                        username = config.username,
                        password = config.password,
                        apiToken = config.apiToken,
                        accessToken = auth.accessToken,
                        refreshToken = auth.refreshToken
                    )
                } else if (auth.accessToken.isNotBlank() && auth.accessToken != config.accessToken) {
                    settingsRepository.setRommTokens(auth.accessToken, auth.refreshToken)
                }

                _state.update {
                    it.copy(
                        serverUrl = normalizedUrl,
                        isConnected = true,
                        isConnecting = false,
                        user = auth.user,
                        authHeader = auth.authHeader,
                        errorMessage = null
                    )
                }
                diagnostics?.info(
                    category = LogCategory.ROMM,
                    tag = "RommAuth",
                    message = "Connected to RomM at $normalizedUrl (${config.authMode.name})"
                )
                refreshPlatforms()
                true
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Failed to connect to RomM server"
                diagnostics?.error(
                    category = LogCategory.ROMM,
                    tag = "RommAuth",
                    message = "RomM connection failed for $normalizedUrl: $msg"
                )
                _state.update {
                    it.copy(
                        isConnected = false,
                        isConnecting = false,
                        authHeader = null,
                        errorMessage = msg
                    )
                }
                false
            }
        )
    }

    suspend fun disconnect() {
        activeConfig = null
        settingsRepository.clearRommCredentials()
        _state.value = RommUiState(serverUrl = _state.value.serverUrl)
    }

    suspend fun ensureAuthHeader(settings: AppSettings): String? {
        _state.value.authHeader?.takeIf { it.isNotBlank() }?.let { return it }
        restoreSessionIfConfigured(settings)
        return _state.value.authHeader
    }

    suspend fun refreshAuthHeader(): String? {
        val cfg = activeConfig ?: return null
        if (cfg.authMode != RommAuthMode.CREDENTIALS || cfg.refreshToken.isBlank()) return null
        val refreshed = client.refreshAccessToken(cfg.serverUrl, cfg.refreshToken) ?: return null
        val newHeader = "Bearer ${refreshed.first}"
        activeConfig = cfg.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
        settingsRepository.setRommTokens(refreshed.first, refreshed.second)
        _state.update { it.copy(authHeader = newHeader) }
        return newHeader
    }

    suspend fun refreshPlatforms() {
        val current = _state.value
        val authHeader = current.authHeader ?: return
        val baseUrl = current.serverUrl
        if (baseUrl.isBlank()) return

        _state.update { it.copy(isLoadingPlatforms = true, errorMessage = null) }
        val res = client.fetchPlatforms(baseUrl, authHeader)
        res.fold(
            onSuccess = { platforms ->
                _state.update { st ->
                    val highlighted = st.highlightedPlatformId?.takeIf { id -> platforms.any { it.id == id } }
                        ?: platforms.firstOrNull()?.id
                    st.copy(
                        platforms = platforms,
                        highlightedPlatformId = highlighted,
                        isLoadingPlatforms = false,
                        errorMessage = null
                    )
                }
            },
            onFailure = { err ->
                val retried = tryRefreshAndRetry { newHeader ->
                    client.fetchPlatforms(baseUrl, newHeader)
                }
                if (retried != null) {
                    retried.fold(
                        onSuccess = { platforms ->
                            _state.update { st ->
                                st.copy(
                                    platforms = platforms,
                                    highlightedPlatformId = st.highlightedPlatformId ?: platforms.firstOrNull()?.id,
                                    isLoadingPlatforms = false,
                                    errorMessage = null
                                )
                            }
                        },
                        onFailure = { retryErr ->
                            _state.update {
                                it.copy(
                                    isLoadingPlatforms = false,
                                    errorMessage = retryErr.localizedMessage ?: "Failed to load platforms"
                                )
                            }
                        }
                    )
                } else {
                    _state.update {
                        it.copy(
                            isLoadingPlatforms = false,
                            errorMessage = err.localizedMessage ?: "Failed to load platforms"
                        )
                    }
                }
            }
        )
    }

    fun highlightPlatform(platformId: Int?) {
        _state.update { it.copy(highlightedPlatformId = platformId) }
    }

    suspend fun openPlatform(platformId: Int) {
        _state.update {
            it.copy(
                openedPlatformId = platformId,
                highlightedPlatformId = platformId,
                roms = emptyList(),
                totalRoms = 0,
                selectedRomId = null,
                searchQuery = ""
            )
        }
        loadRoms(platformId = platformId, searchQuery = "", offset = 0, append = false)
    }

    fun closeOpenedPlatform() {
        _state.update {
            it.copy(
                openedPlatformId = null,
                roms = emptyList(),
                totalRoms = 0,
                selectedRomId = null,
                searchQuery = "",
                isLoadingRoms = false,
                isLoadingMore = false
            )
        }
    }

    suspend fun searchRoms(query: String) {
        _state.update { it.copy(searchQuery = query) }
        val st = _state.value
        if (st.openedPlatformId != null || query.isNotBlank()) {
            loadRoms(
                platformId = st.openedPlatformId,
                searchQuery = query,
                offset = 0,
                append = false
            )
        } else {
            _state.update { it.copy(roms = emptyList(), totalRoms = 0, selectedRomId = null) }
        }
    }

    suspend fun loadMoreRoms() {
        val st = _state.value
        if (!st.canLoadMore) return
        loadRoms(
            platformId = st.openedPlatformId,
            searchQuery = st.searchQuery,
            offset = st.roms.size,
            append = true
        )
    }

    fun selectRom(romId: Int?) {
        _state.update { it.copy(selectedRomId = romId) }
    }

    private suspend fun loadRoms(
        platformId: Int?,
        searchQuery: String,
        offset: Int,
        append: Boolean
    ) {
        val st = _state.value
        val authHeader = st.authHeader ?: return
        val baseUrl = st.serverUrl
        if (baseUrl.isBlank()) return

        _state.update {
            if (append) it.copy(isLoadingMore = true, errorMessage = null)
            else it.copy(isLoadingRoms = true, errorMessage = null)
        }

        val res = client.fetchRoms(
            baseUrl = baseUrl,
            authHeader = authHeader,
            platformId = platformId,
            searchTerm = searchQuery.takeIf { it.isNotBlank() },
            limit = 60,
            offset = offset
        )

        res.fold(
            onSuccess = { page ->
                applyRomsPage(page, append)
            },
            onFailure = { err ->
                val retried = tryRefreshAndRetry { newHeader ->
                    client.fetchRoms(
                        baseUrl = baseUrl,
                        authHeader = newHeader,
                        platformId = platformId,
                        searchTerm = searchQuery.takeIf { it.isNotBlank() },
                        limit = 60,
                        offset = offset
                    )
                }
                if (retried != null) {
                    retried.fold(
                        onSuccess = { page -> applyRomsPage(page, append) },
                        onFailure = { retryErr ->
                            _state.update {
                                it.copy(
                                    isLoadingRoms = false,
                                    isLoadingMore = false,
                                    errorMessage = retryErr.localizedMessage ?: "Failed to load ROMs"
                                )
                            }
                        }
                    )
                } else {
                    _state.update {
                        it.copy(
                            isLoadingRoms = false,
                            isLoadingMore = false,
                            errorMessage = err.localizedMessage ?: "Failed to load ROMs"
                        )
                    }
                }
            }
        )
    }

    private fun applyRomsPage(page: RommRomsPage, append: Boolean) {
        _state.update { st ->
            val merged = if (append) {
                (st.roms + page.items).distinctBy { it.id }
            } else {
                page.items
            }
            val selected = st.selectedRomId?.takeIf { id -> merged.any { it.id == id } }
                ?: merged.firstOrNull()?.id
            st.copy(
                roms = merged,
                totalRoms = page.total.coerceAtLeast(merged.size),
                selectedRomId = selected,
                isLoadingRoms = false,
                isLoadingMore = false,
                errorMessage = null
            )
        }
    }

    private suspend fun <T> tryRefreshAndRetry(block: suspend (String) -> Result<T>): Result<T>? {
        val cfg = activeConfig ?: return null
        if (cfg.authMode != RommAuthMode.CREDENTIALS || cfg.refreshToken.isBlank()) return null
        val refreshed = client.refreshAccessToken(cfg.serverUrl, cfg.refreshToken) ?: return null
        val newHeader = "Bearer ${refreshed.first}"
        activeConfig = cfg.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
        settingsRepository.setRommTokens(refreshed.first, refreshed.second)
        _state.update { it.copy(authHeader = newHeader) }
        return block(newHeader)
    }
}
