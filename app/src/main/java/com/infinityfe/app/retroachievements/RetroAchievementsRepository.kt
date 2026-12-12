package com.infinityfe.app.retroachievements

import com.infinityfe.app.data.db.PlannedAchievementDao
import com.infinityfe.app.data.db.PlannedAchievementEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class RetroAchievementsRepository(
    private val client: RetroAchievementsClient,
    private val plannedAchievementDao: PlannedAchievementDao,
    private val settingsRepository: SettingsRepository,
    private val diagnostics: DiagnosticsLogStore? = null
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val networkState = MutableStateFlow(RaUiState())

    private var activeUsername: String = ""
    private var activeApiKey: String = ""

    val state: StateFlow<RaUiState> = combine(
        networkState,
        plannedAchievementDao.observeAll()
    ) { net, planned ->
        net.copy(plannedAchievements = planned)
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = RaUiState()
    )

    suspend fun restoreSessionIfConfigured(settings: AppSettings) {
        if (settings.raUsername.isBlank() || settings.raWebApiKey.isBlank()) return
        if (networkState.value.isLoggedIn || networkState.value.isLoadingAuth) return
        authenticateAndLoad(settings.raUsername, settings.raWebApiKey, persist = false)
    }

    suspend fun login(username: String, webApiKey: String): Boolean {
        val cleanUser = username.trim()
        val cleanKey = webApiKey.trim()
        runCatching {
            settingsRepository.setRetroAchievementsCredentials(cleanUser, cleanKey)
        }
        return authenticateAndLoad(cleanUser, cleanKey, persist = true)
    }

    private fun formatRaErrorMessage(throwable: Throwable): String {
        val cause = throwable.cause ?: throwable
        val msg = cause.message.orEmpty()
        return when {
            cause is java.net.UnknownHostException || cause is java.net.ConnectException ->
                "Could not reach RetroAchievements.org — check your Wi-Fi connection."
            cause is java.net.SocketTimeoutException ->
                "RetroAchievements took too long to respond — try again in a moment."
            msg.contains("401", ignoreCase = true) ||
                msg.contains("403", ignoreCase = true) ||
                msg.contains("Invalid", ignoreCase = true) ||
                msg.contains("credentials", ignoreCase = true) ||
                msg.contains("Unauthenticated", ignoreCase = true) ->
                "Wrong RetroAchievements username or personal sign-in key."
            msg.contains("404", ignoreCase = true) || msg.contains("not found", ignoreCase = true) ->
                "Account not found — check the spelling of your RetroAchievements username."
            msg.contains("429", ignoreCase = true) ->
                "Too many sign-in attempts — wait a moment and try again."
            msg.isNotBlank() -> msg
            else -> "Could not sign in to RetroAchievements — check your username and key."
        }
    }

    private suspend fun authenticateAndLoad(
        username: String,
        webApiKey: String,
        persist: Boolean
    ): Boolean {
        if (username.isBlank() || webApiKey.isBlank()) {
            networkState.update {
                it.copy(
                    isLoggedIn = false,
                    isLoadingAuth = false,
                    errorMessage = "Saved — enter both your username and personal sign-in key to connect."
                )
            }
            return false
        }

        networkState.update {
            it.copy(
                username = username,
                isLoadingAuth = true,
                errorMessage = null
            )
        }

        val summaryRes = client.fetchUserSummary(username, webApiKey)
        return summaryRes.fold(
            onSuccess = { profile ->
                activeUsername = profile.username.ifBlank { username }
                activeApiKey = webApiKey
                if (persist) {
                    runCatching {
                        settingsRepository.setRetroAchievementsCredentials(activeUsername, activeApiKey)
                    }
                }
                networkState.update {
                    it.copy(
                        isLoggedIn = true,
                        isLoadingAuth = false,
                        username = activeUsername,
                        profile = profile,
                        errorMessage = null
                    )
                }
                diagnostics?.info(
                    category = LogCategory.RETROACHIEVEMENTS,
                    tag = "RaAuth",
                    message = "Authenticated RetroAchievements user '$activeUsername'"
                )
                refreshAll()
                true
            },
            onFailure = { err ->
                val msg = formatRaErrorMessage(err)
                diagnostics?.error(
                    category = LogCategory.RETROACHIEVEMENTS,
                    tag = "RaAuth",
                    message = "RetroAchievements auth failed for '$username': $msg"
                )
                networkState.update {
                    it.copy(
                        isLoggedIn = false,
                        isLoadingAuth = false,
                        errorMessage = msg
                    )
                }
                false
            }
        )
    }

    suspend fun logout() {
        activeUsername = ""
        activeApiKey = ""
        settingsRepository.clearRetroAchievementsCredentials()
        networkState.value = RaUiState()
    }

    suspend fun refreshAll() {
        if (activeUsername.isBlank() || activeApiKey.isBlank()) return
        networkState.update { it.copy(isRefreshing = true, errorMessage = null) }

        coroutineScope {
            val summaryDeferred = async { client.fetchUserSummary(activeUsername, activeApiKey) }
            val completionDeferred = async { client.fetchCompletionProgress(activeUsername, activeApiKey) }
            val wantToPlayDeferred = async { client.fetchWantToPlayList(activeUsername, activeApiKey) }

            val summaryRes = summaryDeferred.await()
            val completionRes = completionDeferred.await()
            val wantToPlayRes = wantToPlayDeferred.await()

            networkState.update { st ->
                val profile = summaryRes.getOrNull() ?: st.profile
                val games = completionRes.getOrNull() ?: st.completionGames
                val wtp = wantToPlayRes.getOrNull() ?: st.wantToPlayGames
                val err = summaryRes.exceptionOrNull()?.localizedMessage
                    ?: completionRes.exceptionOrNull()?.localizedMessage

                val selectedId = st.selectedGameId?.takeIf { id ->
                    games.any { it.gameId == id } || wtp.any { it.gameId == id }
                }

                st.copy(
                    isRefreshing = false,
                    profile = profile,
                    completionGames = games,
                    wantToPlayGames = wtp,
                    selectedGameId = selectedId,
                    errorMessage = err
                )
            }
        }

        networkState.value.selectedGameId?.let { id ->
            loadGameDetail(id)
        }
    }

    fun selectSubTab(tab: RaSubTab) {
        networkState.update { it.copy(activeSubTab = tab) }
    }

    fun setGameFilter(filter: RaGameFilter) {
        networkState.update { it.copy(gameFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        networkState.update { it.copy(searchQuery = query) }
    }

    fun setAchievementFilter(filter: RaAchievementFilter) {
        networkState.update { it.copy(achievementFilter = filter) }
    }

    fun setAchievementSort(sort: RaAchievementSort) {
        networkState.update { it.copy(achievementSort = sort) }
    }

    suspend fun selectGame(gameId: Int) {
        networkState.update { it.copy(selectedGameId = gameId) }
        loadGameDetail(gameId)
    }

    fun closeSelectedGame() {
        networkState.update { it.copy(selectedGameId = null, selectedGameDetail = null) }
    }

    suspend fun fetchGameDetailOrNull(gameId: Int): RaGameDetail? {
        if (activeUsername.isBlank() || activeApiKey.isBlank()) return null
        return client.fetchGameInfoAndUserProgress(gameId, activeUsername, activeApiKey).getOrNull()
    }

    private suspend fun loadGameDetail(gameId: Int) {
        if (activeUsername.isBlank() || activeApiKey.isBlank()) return
        networkState.update { it.copy(isLoadingGameDetail = true, errorMessage = null) }

        val res = client.fetchGameInfoAndUserProgress(gameId, activeUsername, activeApiKey)
        res.fold(
            onSuccess = { detail ->
                networkState.update {
                    it.copy(
                        selectedGameDetail = detail,
                        isLoadingGameDetail = false,
                        errorMessage = null
                    )
                }
                // Automatically mark any planned achievements for this game that were earned
                detail.achievements.forEach { ach ->
                    if (ach.isEarned) {
                        val existing = plannedAchievementDao.getById(ach.id)
                        if (existing != null && !existing.isCompleted) {
                            plannedAchievementDao.markCompleted(ach.id, true)
                        }
                    }
                }
            },
            onFailure = { err ->
                networkState.update {
                    it.copy(
                        isLoadingGameDetail = false,
                        errorMessage = err.localizedMessage ?: "Failed to load game achievements"
                    )
                }
            }
        )
    }

    suspend fun togglePlanAchievement(gameDetail: RaGameDetail, achievement: RaAchievement): Boolean {
        val existing = plannedAchievementDao.getById(achievement.id)
        return if (existing != null) {
            plannedAchievementDao.deleteById(achievement.id)
            false
        } else {
            val priority = when (achievement.type?.lowercase()) {
                "missable" -> 2
                "progression", "win_condition" -> 1
                else -> 1
            }
            plannedAchievementDao.upsert(
                PlannedAchievementEntity(
                    achievementId = achievement.id,
                    gameId = gameDetail.gameId,
                    gameTitle = gameDetail.title,
                    consoleName = gameDetail.consoleName,
                    title = achievement.title,
                    description = achievement.description,
                    points = achievement.points,
                    trueRatio = achievement.trueRatio,
                    achievementType = achievement.type,
                    badgeName = achievement.badgeName,
                    unlockRatePercent = achievement.unlockRatePercent(gameDetail.numDistinctPlayers),
                    priority = priority,
                    note = "",
                    isCompleted = achievement.isEarned
                )
            )
            true
        }
    }

    suspend fun updatePlannedPriority(achievementId: Int, priority: Int) {
        plannedAchievementDao.updatePriority(achievementId, priority.coerceIn(0, 2))
    }

    suspend fun updatePlannedNote(achievementId: Int, note: String) {
        plannedAchievementDao.updateNote(achievementId, note)
    }

    suspend fun removePlannedAchievement(achievementId: Int) {
        plannedAchievementDao.deleteById(achievementId)
    }
}
