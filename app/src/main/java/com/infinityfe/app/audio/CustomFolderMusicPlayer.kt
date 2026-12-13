package com.infinityfe.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Plays user-provided background soundtrack files (`.mp3`, `.ogg`, `.flac`, `.m4a`, `.wav`) from a
 * configured folder path or SAF DocumentTree URI while honoring Home Menu volume, modal/Settings
 * softening, AMOLED blackout mute, and instant pause during external emulator launches.
 */
class CustomFolderMusicPlayer(
    private val appContext: Context
) {
    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var scannedFolderKey: String = ""
    private var trackUris: List<Uri> = emptyList()
    private var currentTrackIndex: Int = 0
    private var isPrepared: Boolean = false
    private var shouldBePlaying: Boolean = false
    private var targetGain: Float = 0f

    fun hasPlayableTracks(folderPath: String): Boolean {
        val trimmed = folderPath.trim()
        if (trimmed.isEmpty()) return false
        synchronized(lock) {
            ensureScannedLocked(trimmed)
            return trackUris.isNotEmpty()
        }
    }

    fun updateState(
        folderPath: String,
        shouldPlay: Boolean,
        musicVolume: Float,
        softenForOverlayOrSettings: Boolean
    ) {
        val trimmed = folderPath.trim()
        val gain = (musicVolume.coerceIn(0f, 1f) * if (softenForOverlayOrSettings) 0.56f else 1f)
            .coerceIn(0f, 1f)

        synchronized(lock) {
            targetGain = gain
            if (trimmed.isEmpty() || !shouldPlay || gain <= 0.005f) {
                shouldBePlaying = false
                pauseLocked()
                return
            }
            ensureScannedLocked(trimmed)
            if (trackUris.isEmpty()) {
                shouldBePlaying = false
                pauseLocked()
                return
            }
            shouldBePlaying = true

            val existing = mediaPlayer
            if (existing != null && isPrepared) {
                runCatching {
                    existing.setVolume(gain, gain)
                    if (!existing.isPlaying) {
                        existing.start()
                    }
                }
                return
            }

            if (existing == null) {
                startTrackAtIndexLocked(currentTrackIndex.coerceIn(0, trackUris.lastIndex))
            }
        }
    }

    fun pauseImmediatelyForGameLaunch() {
        synchronized(lock) {
            shouldBePlaying = false
            pauseLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            shouldBePlaying = false
            releasePlayerLocked()
            trackUris = emptyList()
            scannedFolderKey = ""
        }
    }

    private fun pauseLocked() {
        val player = mediaPlayer ?: return
        if (isPrepared) {
            runCatching {
                if (player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun releasePlayerLocked() {
        isPrepared = false
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun startTrackAtIndexLocked(index: Int) {
        if (trackUris.isEmpty()) return
        releasePlayerLocked()
        val safeIdx = index.mod(trackUris.size)
        currentTrackIndex = safeIdx
        val uri = trackUris[safeIdx]
        runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(appContext, uri)
            mp.setOnPreparedListener { prepared ->
                synchronized(lock) {
                    if (mediaPlayer === prepared) {
                        isPrepared = true
                        prepared.setVolume(targetGain, targetGain)
                        if (shouldBePlaying && targetGain > 0.005f) {
                            runCatching { prepared.start() }
                        }
                    }
                }
            }
            mp.setOnCompletionListener {
                synchronized(lock) {
                    if (shouldBePlaying && trackUris.isNotEmpty()) {
                        val nextIdx = (currentTrackIndex + 1).mod(trackUris.size)
                        startTrackAtIndexLocked(nextIdx)
                    }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                synchronized(lock) {
                    releasePlayerLocked()
                }
                true
            }
            mediaPlayer = mp
            mp.prepareAsync()
        }.onFailure {
            releasePlayerLocked()
        }
    }

    private fun ensureScannedLocked(folderPath: String) {
        if (folderPath == scannedFolderKey) return
        releasePlayerLocked()
        scannedFolderKey = folderPath
        currentTrackIndex = 0
        trackUris = scanAudioUris(folderPath)
    }

    private fun scanAudioUris(folderPath: String): List<Uri> {
        if (folderPath.startsWith("content://")) {
            val treeUri = runCatching { Uri.parse(folderPath) }.getOrNull() ?: return emptyList()
            val rootDoc = runCatching { DocumentFile.fromTreeUri(appContext, treeUri) }.getOrNull()
                ?: return emptyList()
            val collected = mutableListOf<Pair<String, Uri>>()
            collectDocAudioFiles(rootDoc, depth = 0, maxDepth = 2, out = collected)
            return collected
                .sortedBy { it.first.lowercase() }
                .map { it.second }
        }

        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val collected = mutableListOf<File>()
        collectPosixAudioFiles(dir, depth = 0, maxDepth = 2, out = collected)
        return collected
            .sortedBy { it.name.lowercase() }
            .map { Uri.fromFile(it) }
    }

    private fun collectPosixAudioFiles(
        dir: File,
        depth: Int,
        maxDepth: Int,
        out: MutableList<File>
    ) {
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (out.size >= MAX_TRACKS) return
            if (child.name.startsWith(".")) continue
            if (child.isDirectory && depth < maxDepth) {
                collectPosixAudioFiles(child, depth + 1, maxDepth, out)
            } else if (child.isFile && isSupportedAudioFileName(child.name)) {
                out += child
            }
        }
    }

    private fun collectDocAudioFiles(
        dir: DocumentFile,
        depth: Int,
        maxDepth: Int,
        out: MutableList<Pair<String, Uri>>
    ) {
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (out.size >= MAX_TRACKS) return
            val name = child.name ?: continue
            if (name.startsWith(".")) continue
            if (child.isDirectory && depth < maxDepth) {
                collectDocAudioFiles(child, depth + 1, maxDepth, out)
            } else if (child.isFile && isSupportedAudioFileName(name)) {
                out += (name to child.uri)
            }
        }
    }

    companion object {
        private const val MAX_TRACKS = 128
        private val SUPPORTED_EXTENSIONS = setOf("mp3", "ogg", "flac", "m4a", "wav")

        fun isSupportedAudioFileName(name: String): Boolean {
            val ext = name.substringAfterLast('.', "").lowercase()
            return ext in SUPPORTED_EXTENSIONS
        }
    }
}
