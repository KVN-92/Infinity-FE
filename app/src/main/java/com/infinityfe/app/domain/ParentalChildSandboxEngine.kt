package com.infinityfe.app.domain

import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.GameCollectionCrossRef
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES
import com.infinityfe.app.data.prefs.hasChildProfile
import com.infinityfe.app.data.repository.AndroidAppInfo
import kotlin.math.roundToInt

enum class ChildPlaytimePhase {
    UNLIMITED,
    ACTIVE,
    FIVE_MINUTE_WARNING,
    MID_EMULATOR_60S_SAVE_WARNING,
    TIME_UP_LOCKED
}

data class ChildPlaytimeStatus(
    val profileIndex: Int,
    val profileName: String,
    val phase: ChildPlaytimePhase,
    val remainingSeconds: Long
) {
    val isLockedOut: Boolean
        get() = phase == ChildPlaytimePhase.TIME_UP_LOCKED

    val isWarningVisible: Boolean
        get() = phase == ChildPlaytimePhase.FIVE_MINUTE_WARNING ||
            phase == ChildPlaytimePhase.MID_EMULATOR_60S_SAVE_WARNING

    fun formattedRemaining(): String {
        if (phase == ChildPlaytimePhase.UNLIMITED) return "Unlimited"
        val clamped = remainingSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600L
        val mins = (clamped % 3600L) / 60L
        val secs = clamped % 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m left"
            mins > 0L -> "${mins}m ${secs}s left"
            else -> "${secs}s left"
        }
    }
}

object ParentalChildSandboxEngine {

    const val FIVE_MINUTES_SECONDS = 5L * 60L
    const val SIXTY_SECONDS_GRACE = 60L

    /**
     * Filters local games to the 3-tier Child Mode allowlist (`Console OR Collection OR Game`)
     * for [profileIndex], excludes hidden games, and remaps `isFavorite` to the profile's
     * isolated `childFavoriteMask` bit so Child Favorites never mutate Parent Favorites.
     */
    fun filterGamesForChildProfile(
        profileIndex: Int,
        games: List<GameEntity>,
        allowedPlatformIds: Set<String>,
        allowedCollectionIds: Set<Long>,
        collectionCrossRefs: List<GameCollectionCrossRef>
    ): List<GameEntity> {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return games
        val gameIdsInAllowedCollections: Set<Long> = if (allowedCollectionIds.isEmpty()) {
            emptySet()
        } else {
            collectionCrossRefs
                .asSequence()
                .filter { it.collectionId in allowedCollectionIds }
                .map { it.gameId }
                .toHashSet()
        }

        return games.mapNotNull { game ->
            if (game.isHidden) return@mapNotNull null
            if (game.childManualBlockMask.hasChildProfile(profileIndex)) return@mapNotNull null
            val allowed = game.childManualAllowMask.hasChildProfile(profileIndex) ||
                game.platformId in allowedPlatformIds ||
                game.id in gameIdsInAllowedCollections ||
                game.childAllowedMask.hasChildProfile(profileIndex)
            if (!allowed) return@mapNotNull null
            game.copy(isFavorite = game.childFavoriteMask.hasChildProfile(profileIndex))
        }
    }

    fun resolveAllowedPlatformIds(
        profileIndex: Int,
        platforms: List<PlatformWithCount>
    ): Set<String> {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return emptySet()
        return platforms
            .asSequence()
            .filter { it.platform.childAllowedMask.hasChildProfile(profileIndex) }
            .map { it.platform.id }
            .toHashSet()
    }

    fun resolveAllowedCollectionIds(
        profileIndex: Int,
        collections: List<CollectionWithCount>
    ): Set<Long> {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return emptySet()
        return collections
            .asSequence()
            .filter { it.collection.childAllowedMask.hasChildProfile(profileIndex) }
            .map { it.collection.id }
            .toHashSet()
    }

    fun filterPlatformsForChildProfile(
        platforms: List<PlatformWithCount>,
        allowedGames: List<GameEntity>,
        allowedAndroidAppsCount: Int
    ): List<PlatformWithCount> {
        val countByPlatform = allowedGames.groupingBy { it.platformId }.eachCount()
        return platforms.mapNotNull { item ->
            val count = if (item.platform.id == "android") {
                allowedAndroidAppsCount
            } else {
                countByPlatform[item.platform.id] ?: 0
            }
            if (count <= 0) null else item.copy(gameCount = count)
        }
    }

    fun filterCollectionsForChildProfile(
        profileIndex: Int,
        collections: List<CollectionWithCount>,
        allowedGameIds: Set<Long>,
        collectionCrossRefs: List<GameCollectionCrossRef>
    ): List<CollectionWithCount> {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return collections
        val allowedCountByCol = HashMap<Long, Int>()
        for (ref in collectionCrossRefs) {
            if (ref.gameId in allowedGameIds) {
                allowedCountByCol[ref.collectionId] = (allowedCountByCol[ref.collectionId] ?: 0) + 1
            }
        }
        return collections.mapNotNull { col ->
            val count = allowedCountByCol[col.collection.id] ?: 0
            if (count <= 0) null else col.copy(gameCount = count)
        }
    }

    fun filterAndroidAppsForChildProfile(
        profileIndex: Int,
        apps: List<AndroidAppInfo>
    ): List<AndroidAppInfo> {
        if (profileIndex !in 0 until MAX_CHILD_PROFILES) return apps
        return apps.mapNotNull { app ->
            if (app.isHidden || !app.childAllowedMask.hasChildProfile(profileIndex)) {
                null
            } else {
                app.copy(isFavorite = app.childFavoriteMask.hasChildProfile(profileIndex))
            }
        }
    }

    fun filterBottomDockPackagesForChildProfile(
        dockPackages: List<String>,
        allowedAndroidPackages: Set<String>
    ): List<String> = dockPackages.map { pkg ->
        if (pkg.isNotBlank() && pkg in allowedAndroidPackages) pkg else ""
    }

    fun computeMaxAllowedVolumeIndex(
        maxStreamVolume: Int,
        profile: ChildProfileConfig?
    ): Int {
        if (maxStreamVolume <= 0) return 0
        if (profile == null || !profile.hasVolumeCap) return maxStreamVolume
        val fraction = (profile.maxVolumePercent.coerceIn(10, 100) / 100f)
        return (maxStreamVolume * fraction).roundToInt().coerceIn(1, maxStreamVolume)
    }

    fun clampVolumeIndexForChildProfile(
        requestedIndex: Int,
        maxStreamVolume: Int,
        profile: ChildProfileConfig?
    ): Int {
        val ceiling = computeMaxAllowedVolumeIndex(maxStreamVolume, profile)
        return requestedIndex.coerceIn(0, ceiling)
    }

    fun evaluatePlaytimeStatus(
        profile: ChildProfileConfig,
        isExternalSessionRunning: Boolean
    ): ChildPlaytimeStatus {
        if (!profile.hasPlaytimeLimit) {
            return ChildPlaytimeStatus(
                profileIndex = profile.index,
                profileName = profile.name,
                phase = ChildPlaytimePhase.UNLIMITED,
                remainingSeconds = 0L
            )
        }
        val rem = profile.remainingSeconds.coerceAtLeast(0L)
        val phase = when {
            rem <= 0L -> ChildPlaytimePhase.TIME_UP_LOCKED
            isExternalSessionRunning && rem <= SIXTY_SECONDS_GRACE ->
                ChildPlaytimePhase.MID_EMULATOR_60S_SAVE_WARNING
            rem <= FIVE_MINUTES_SECONDS -> ChildPlaytimePhase.FIVE_MINUTE_WARNING
            else -> ChildPlaytimePhase.ACTIVE
        }
        return ChildPlaytimeStatus(
            profileIndex = profile.index,
            profileName = profile.name,
            phase = phase,
            remainingSeconds = rem
        )
    }
}
