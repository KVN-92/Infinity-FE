package com.infinityfe.app.romm

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.security.NetworkPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

fun formatNetworkErrorMessage(throwable: Throwable): String {
    val cause = throwable.cause ?: throwable
    val msg = cause.message.orEmpty()
    return when {
        cause is java.net.UnknownHostException ->
            "Could not find that server address — check the web address or your Wi-Fi."
        cause is java.net.ConnectException ->
            "Could not reach server — make sure RomM is running and the port number is right."
        cause is java.net.SocketTimeoutException ->
            "Server took too long to answer — check that RomM is online on your network."
        cause is javax.net.ssl.SSLException || cause is javax.net.ssl.SSLHandshakeException ->
            "Secure HTTPS connection failed — try http:// if connecting to a home network IP."
        msg.contains("CLEARTEXT", ignoreCase = true) ->
            "Unencrypted http:// is blocked for public websites — use https:// or a local IP."
        msg.contains("401", ignoreCase = true) || msg.contains("Unauthorized", ignoreCase = true) ->
            "Wrong username, password, or access code."
        msg.contains("403", ignoreCase = true) || msg.contains("Forbidden", ignoreCase = true) ->
            "Sign-in blocked — this account or access code does not have permission."
        msg.contains("404", ignoreCase = true) || msg.contains("Not Found", ignoreCase = true) ->
            "RomM was not found at this address — check the URL and port."
        cause is IllegalArgumentException ->
            cause.localizedMessage?.takeIf { it.isNotBlank() } ?: "Invalid server address — enter an address like http://192.168.1.50:8080."
        cause.localizedMessage.isNullOrBlank() ->
            "Could not connect to RomM server — check your address and Wi-Fi."
        else ->
            cause.localizedMessage ?: "Could not connect to RomM server."
    }
}

class RommRepository(
    private val client: RommClient,
    private val settingsRepository: SettingsRepository,
    private val diagnostics: DiagnosticsLogStore? = null
) {
    private val _state = MutableStateFlow(RommUiState())
    val state: StateFlow<RommUiState> = _state.asStateFlow()

    private var activeConfig: RommConnectionConfig? = null
    private val romsRequestSeq = AtomicLong(0L)

    fun currentConnectionConfig(): RommConnectionConfig? = activeConfig

    suspend fun restoreSessionIfConfigured(settings: AppSettings) = withContext(Dispatchers.IO) {
        runCatching {
            if (settings.rommServerUrl.isBlank()) return@runCatching
            val hasCreds = when (settings.rommAuthMode) {
                RommAuthMode.API_TOKEN -> settings.rommApiToken.isNotBlank()
                RommAuthMode.CREDENTIALS -> settings.rommUsername.isNotBlank() &&
                    (settings.rommPassword.isNotBlank() || settings.rommAccessToken.isNotBlank() || settings.rommRefreshToken.isNotBlank())
            }
            if (!hasCreds) return@runCatching
            if (_state.value.isConnected || _state.value.isConnecting) return@runCatching

            val normalized = client.normalizeBaseUrl(settings.rommServerUrl)
            if (normalized.isBlank()) return@runCatching

            val config = RommConnectionConfig(
                serverUrl = normalized,
                authMode = settings.rommAuthMode,
                username = settings.rommUsername,
                password = settings.rommPassword,
                apiToken = settings.rommApiToken,
                accessToken = settings.rommAccessToken,
                refreshToken = settings.rommRefreshToken
            )
            authenticateAndLoad(config, persistConfig = false)
        }.onFailure { err ->
            diagnostics?.warn(
                category = LogCategory.ROMM,
                tag = "RommRestore",
                message = "Failed to restore RomM session: ${formatNetworkErrorMessage(err)}"
            )
        }
    }

    suspend fun login(
        serverUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = client.normalizeBaseUrl(serverUrl)
            val savedUrl = normalized.ifBlank { serverUrl.trim() }
            runCatching {
                settingsRepository.setRommConfig(
                    serverUrl = savedUrl,
                    authMode = authMode,
                    username = username.trim(),
                    password = password,
                    apiToken = apiToken.trim(),
                    accessToken = "",
                    refreshToken = ""
                )
            }
            if (normalized.isBlank()) {
                val err = "Saved, but enter a valid server address (like http://192.168.1.50:8080)."
                _state.update {
                    it.copy(
                        isConnected = false,
                        isConnecting = false,
                        authHeader = null,
                        errorMessage = err
                    )
                }
                return@withContext false
            }
            if (authMode == RommAuthMode.CREDENTIALS && (username.isBlank() || password.isBlank())) {
                val err = "Saved — enter both your username and password to connect."
                _state.update {
                    it.copy(
                        serverUrl = normalized,
                        authMode = authMode,
                        isConnected = false,
                        isConnecting = false,
                        authHeader = null,
                        errorMessage = err
                    )
                }
                return@withContext false
            }
            if (authMode == RommAuthMode.API_TOKEN && apiToken.isBlank()) {
                val err = "Saved — paste your RomM access code to connect."
                _state.update {
                    it.copy(
                        serverUrl = normalized,
                        authMode = authMode,
                        isConnected = false,
                        isConnecting = false,
                        authHeader = null,
                        errorMessage = err
                    )
                }
                return@withContext false
            }
            val config = RommConnectionConfig(
                serverUrl = normalized,
                authMode = authMode,
                username = username.trim(),
                password = password,
                apiToken = apiToken.trim()
            )
            authenticateAndLoad(config, persistConfig = true)
        }.getOrElse { err ->
            val msg = formatNetworkErrorMessage(err)
            diagnostics?.error(
                category = LogCategory.ROMM,
                tag = "RommAuth",
                message = "RomM login failed: $msg"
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
    }

    private suspend fun authenticateAndLoad(
        config: RommConnectionConfig,
        persistConfig: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = client.normalizeBaseUrl(config.serverUrl)
            if (normalizedUrl.isBlank()) {
                val msg = "Please enter a valid server IP or URL (e.g., 192.168.1.100:8080)"
                _state.update {
                    it.copy(
                        isConnected = false,
                        isConnecting = false,
                        authHeader = null,
                        errorMessage = msg
                    )
                }
                return@runCatching false
            }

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
            authRes.fold(
                onSuccess = { auth ->
                    val updatedConfig = config.copy(
                        serverUrl = normalizedUrl,
                        accessToken = auth.accessToken,
                        refreshToken = auth.refreshToken
                    )
                    activeConfig = updatedConfig
                    if (persistConfig) {
                        runCatching {
                            settingsRepository.setRommConfig(
                                serverUrl = normalizedUrl,
                                authMode = config.authMode,
                                username = config.username,
                                password = config.password,
                                apiToken = config.apiToken,
                                accessToken = auth.accessToken,
                                refreshToken = auth.refreshToken
                            )
                        }.onFailure { pErr ->
                            diagnostics?.warn(
                                category = LogCategory.ROMM,
                                tag = "RommPersist",
                                message = "Could not persist RomM credentials: ${pErr.localizedMessage}"
                            )
                        }
                    } else if (auth.accessToken.isNotBlank() && auth.accessToken != config.accessToken) {
                        runCatching {
                            settingsRepository.setRommTokens(auth.accessToken, auth.refreshToken)
                        }.onFailure { pErr ->
                            diagnostics?.warn(
                                category = LogCategory.ROMM,
                                tag = "RommPersist",
                                message = "Could not persist RomM tokens: ${pErr.localizedMessage}"
                            )
                        }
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
                    runCatching { refreshPlatforms() }
                    true
                },
                onFailure = { err ->
                    val msg = formatNetworkErrorMessage(err)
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
        }.getOrElse { err ->
            val msg = formatNetworkErrorMessage(err)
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
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        runCatching {
            romsRequestSeq.incrementAndGet()
            activeConfig = null
            settingsRepository.clearRommCredentials()
            _state.value = RommUiState(serverUrl = _state.value.serverUrl)
        }
    }

    suspend fun ensureAuthHeader(settings: AppSettings): String? {
        _state.value.authHeader?.takeIf { it.isNotBlank() }?.let { return it }
        restoreSessionIfConfigured(settings)
        return _state.value.authHeader
    }

    suspend fun refreshAuthHeader(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = activeConfig ?: return@runCatching null
            if (cfg.authMode != RommAuthMode.CREDENTIALS || cfg.refreshToken.isBlank()) return@runCatching null
            val refreshed = client.refreshAccessToken(cfg.serverUrl, cfg.refreshToken) ?: return@runCatching null
            val newHeader = "Bearer ${refreshed.first}"
            activeConfig = cfg.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
            runCatching {
                settingsRepository.setRommTokens(refreshed.first, refreshed.second)
            }
            _state.update { it.copy(authHeader = newHeader) }
            newHeader
        }.getOrNull()
    }

    suspend fun refreshPlatforms() = withContext(Dispatchers.IO) {
        runCatching {
            val current = _state.value
            val authHeader = current.authHeader ?: return@runCatching
            val baseUrl = current.serverUrl
            if (baseUrl.isBlank()) return@runCatching

            _state.update { it.copy(isLoadingPlatforms = true, errorMessage = null) }
            val res = client.fetchPlatforms(baseUrl, authHeader)
            val collections = runCatching {
                client.fetchCollections(baseUrl, authHeader).getOrDefault(emptyList())
            }.getOrDefault(emptyList())
            res.fold(
                onSuccess = { platforms ->
                    _state.update { st ->
                        val highlighted = st.highlightedPlatformId?.takeIf { id ->
                            isRommQuickViewId(id) || platforms.any { it.id == id }
                        } ?: ROMM_ALL_PLATFORMS_ID
                        val selectedCol = st.selectedCollectionId?.takeIf { id ->
                            collections.any { it.id == id }
                        } ?: collections.firstOrNull()?.id
                        st.copy(
                            platforms = platforms,
                            collections = collections,
                            selectedCollectionId = selectedCol,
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
                        val retriedCollections = _state.value.authHeader?.let { hdr ->
                            runCatching { client.fetchCollections(baseUrl, hdr).getOrDefault(emptyList()) }
                                .getOrDefault(emptyList())
                        }.orEmpty()
                        retried.fold(
                            onSuccess = { platforms ->
                                _state.update { st ->
                                    val selectedCol = st.selectedCollectionId?.takeIf { id ->
                                        retriedCollections.any { it.id == id }
                                    } ?: retriedCollections.firstOrNull()?.id
                                    st.copy(
                                        platforms = platforms,
                                        collections = retriedCollections,
                                        selectedCollectionId = selectedCol,
                                        highlightedPlatformId = st.highlightedPlatformId ?: ROMM_ALL_PLATFORMS_ID,
                                        isLoadingPlatforms = false,
                                        errorMessage = null
                                    )
                                }
                            },
                            onFailure = { retryErr ->
                                _state.update {
                                    it.copy(
                                        isLoadingPlatforms = false,
                                        errorMessage = formatNetworkErrorMessage(retryErr)
                                    )
                                }
                            }
                        )
                    } else {
                        _state.update {
                            it.copy(
                                isLoadingPlatforms = false,
                                errorMessage = formatNetworkErrorMessage(err)
                            )
                        }
                    }
                }
            )
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isLoadingPlatforms = false,
                    errorMessage = formatNetworkErrorMessage(err)
                )
            }
        }
    }

    fun highlightPlatform(platformId: Int?, tierId: String? = null) {
        _state.update { current ->
            val updatedMemory = if (platformId != null && !tierId.isNullOrBlank()) {
                current.rememberedPlatformIdByTier + (tierId to platformId)
            } else {
                current.rememberedPlatformIdByTier
            }
            current.copy(
                highlightedPlatformId = platformId,
                rememberedPlatformIdByTier = updatedMemory
            )
        }
    }

    suspend fun openPlatform(platformId: Int, tierId: String? = null) {
        val current = _state.value
        val activeCollectionId = if (platformId == ROMM_COLLECTIONS_ID) {
            current.selectedCollectionId ?: current.collections.firstOrNull()?.id
        } else {
            current.selectedCollectionId
        }
        _state.update { st ->
            val updatedMemory = if (!tierId.isNullOrBlank()) {
                st.rememberedPlatformIdByTier + (tierId to platformId)
            } else {
                st.rememberedPlatformIdByTier
            }
            st.copy(
                openedPlatformId = platformId,
                highlightedPlatformId = platformId,
                rememberedPlatformIdByTier = updatedMemory,
                selectedCollectionId = activeCollectionId,
                roms = emptyList(),
                totalRoms = 0,
                selectedRomId = null,
                searchQuery = ""
            )
        }
        if (platformId == ROMM_COLLECTIONS_ID && activeCollectionId == null) {
            _state.update { it.copy(isLoadingRoms = false, isLoadingMore = false, roms = emptyList(), totalRoms = 0) }
            return
        }
        loadRomsForOpenedScope(
            openedPlatformId = platformId,
            collectionId = activeCollectionId,
            searchQuery = "",
            offset = 0,
            append = false
        )
    }

    suspend fun selectCollection(collectionId: Int) {
        _state.update {
            it.copy(
                selectedCollectionId = collectionId,
                roms = emptyList(),
                totalRoms = 0,
                selectedRomId = null
            )
        }
        if (_state.value.openedPlatformId == ROMM_COLLECTIONS_ID) {
            loadRomsForOpenedScope(
                openedPlatformId = ROMM_COLLECTIONS_ID,
                collectionId = collectionId,
                searchQuery = _state.value.searchQuery,
                offset = 0,
                append = false
            )
        }
    }

    fun closeOpenedPlatform() {
        romsRequestSeq.incrementAndGet()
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
            loadRomsForOpenedScope(
                openedPlatformId = st.openedPlatformId,
                collectionId = st.selectedCollectionId,
                searchQuery = query,
                offset = 0,
                append = false
            )
        } else {
            romsRequestSeq.incrementAndGet()
            _state.update { it.copy(roms = emptyList(), totalRoms = 0, selectedRomId = null, isLoadingRoms = false, isLoadingMore = false) }
        }
    }

    suspend fun loadMoreRoms() {
        val st = _state.value
        if (!st.canLoadMore) return
        loadRomsForOpenedScope(
            openedPlatformId = st.openedPlatformId,
            collectionId = st.selectedCollectionId,
            searchQuery = st.searchQuery,
            offset = st.roms.size,
            append = true
        )
    }

    fun selectRom(romId: Int?) {
        _state.update { it.copy(selectedRomId = romId) }
    }

    private suspend fun loadRomsForOpenedScope(
        openedPlatformId: Int?,
        collectionId: Int?,
        searchQuery: String,
        offset: Int,
        append: Boolean
    ) {
        val apiPlatformId = openedPlatformId?.takeIf { it > 0 }
        val isFavoriteOnly = openedPlatformId == ROMM_FAVORITES_ID
        val apiCollectionId = if (openedPlatformId == ROMM_COLLECTIONS_ID) collectionId else null
        loadRoms(
            platformId = apiPlatformId,
            isFavoriteOnly = isFavoriteOnly,
            collectionId = apiCollectionId,
            searchQuery = searchQuery,
            offset = offset,
            append = append
        )
    }

    private suspend fun loadRoms(
        platformId: Int?,
        isFavoriteOnly: Boolean = false,
        collectionId: Int? = null,
        searchQuery: String,
        offset: Int,
        append: Boolean
    ) = withContext(Dispatchers.IO) {
        val requestId = romsRequestSeq.incrementAndGet()
        runCatching {
            val st = _state.value
            val authHeader = st.authHeader ?: return@runCatching
            val baseUrl = st.serverUrl
            if (baseUrl.isBlank()) return@runCatching

            _state.update {
                if (append) it.copy(isLoadingMore = true, errorMessage = null)
                else it.copy(isLoadingRoms = true, errorMessage = null)
            }

            val res = client.fetchRoms(
                baseUrl = baseUrl,
                authHeader = authHeader,
                platformId = platformId,
                searchTerm = searchQuery.takeIf { it.isNotBlank() },
                isFavoriteOnly = isFavoriteOnly,
                collectionId = collectionId,
                limit = 60,
                offset = offset
            )

            if (romsRequestSeq.get() != requestId) return@runCatching

            res.fold(
                onSuccess = { page ->
                    applyRomsPage(page, append, requestId)
                },
                onFailure = { err ->
                    val retried = tryRefreshAndRetry { newHeader ->
                        client.fetchRoms(
                            baseUrl = baseUrl,
                            authHeader = newHeader,
                            platformId = platformId,
                            searchTerm = searchQuery.takeIf { it.isNotBlank() },
                            isFavoriteOnly = isFavoriteOnly,
                            collectionId = collectionId,
                            limit = 60,
                            offset = offset
                        )
                    }
                    if (romsRequestSeq.get() != requestId) return@runCatching
                    if (retried != null) {
                        retried.fold(
                            onSuccess = { page -> applyRomsPage(page, append, requestId) },
                            onFailure = { retryErr ->
                                _state.update {
                                    it.copy(
                                        isLoadingRoms = false,
                                        isLoadingMore = false,
                                        errorMessage = formatNetworkErrorMessage(retryErr)
                                    )
                                }
                            }
                        )
                    } else {
                        _state.update {
                            it.copy(
                                isLoadingRoms = false,
                                isLoadingMore = false,
                                errorMessage = formatNetworkErrorMessage(err)
                            )
                        }
                    }
                }
            )
        }.onFailure { err ->
            if (romsRequestSeq.get() != requestId) return@onFailure
            _state.update {
                it.copy(
                    isLoadingRoms = false,
                    isLoadingMore = false,
                    errorMessage = formatNetworkErrorMessage(err)
                )
            }
        }
    }

    private fun applyRomsPage(page: RommRomsPage, append: Boolean, requestId: Long) {
        if (romsRequestSeq.get() != requestId) return
        _state.update { st ->
            if (romsRequestSeq.get() != requestId) return@update st
            val merged = if (append) {
                (st.roms + page.items).distinctBy { it.id }
            } else {
                page.items.distinctBy { it.id }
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

    private suspend fun <T> tryRefreshAndRetry(block: suspend (String) -> Result<T>): Result<T>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = activeConfig ?: return@runCatching null
                if (cfg.authMode != RommAuthMode.CREDENTIALS || cfg.refreshToken.isBlank()) return@runCatching null
                val refreshed = client.refreshAccessToken(cfg.serverUrl, cfg.refreshToken) ?: return@runCatching null
                val newHeader = "Bearer ${refreshed.first}"
                activeConfig = cfg.copy(accessToken = refreshed.first, refreshToken = refreshed.second)
                runCatching {
                    settingsRepository.setRommTokens(refreshed.first, refreshed.second)
                }
                _state.update { it.copy(authHeader = newHeader) }
                block(newHeader)
            }.getOrNull()
        }
}
