package com.infinityfe.app.scanner

import com.infinityfe.app.data.prefs.normalizeAgeRatingCode
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

data class GamelistEntry(
    val fileKey: String,
    val title: String? = null,
    val synopsis: String? = null,
    val coverPath: String? = null,
    val heroPath: String? = null,
    val marqueePath: String? = null,
    val screenshotPath: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val releaseDate: String? = null,
    val genre: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    val ageRating: String? = null,
    val isFavorite: Boolean = false
)

object LocalMediaImporter {

    private val imageExtensions = listOf("png", "jpg", "jpeg", "webp")

    fun parseGamelistXml(xmlContent: String, baseDirPath: String? = null): Map<String, GamelistEntry> {
        if (xmlContent.isBlank()) return emptyMap()
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                isXIncludeAware = false
                isExpandEntityReferences = false
            }
            val builder = factory.newDocumentBuilder()
            val document = builder.parse(InputSource(StringReader(xmlContent)))
            val gameNodes = document.getElementsByTagName("game")
            val result = LinkedHashMap<String, GamelistEntry>()

            for (i in 0 until gameNodes.length) {
                val element = gameNodes.item(i) as? Element ?: continue
                val rawPath = element.firstChildText("path") ?: continue
                val fileName = rawPath.substringAfterLast('/').substringAfterLast('\\').trim()
                if (fileName.isEmpty()) continue

                val entry = GamelistEntry(
                    fileKey = fileName.lowercase(),
                    title = element.firstChildText("name"),
                    synopsis = element.firstChildText("desc"),
                    coverPath = resolveRelativeMedia(element.firstChildText("thumbnail") ?: element.firstChildText("image"), baseDirPath),
                    heroPath = resolveRelativeMedia(element.firstChildText("fanart"), baseDirPath),
                    marqueePath = resolveRelativeMedia(element.firstChildText("marquee"), baseDirPath),
                    screenshotPath = resolveRelativeMedia(element.firstChildText("image"), baseDirPath),
                    developer = element.firstChildText("developer"),
                    publisher = element.firstChildText("publisher"),
                    releaseDate = normalizeEsDate(element.firstChildText("releasedate")),
                    genre = element.firstChildText("genre"),
                    players = element.firstChildText("players"),
                    rating = element.firstChildText("rating")?.toFloatOrNull()?.coerceIn(0f, 1f),
                    ageRating = normalizeAgeRatingCode(
                        element.firstChildText("ageRating")
                            ?: element.firstChildText("agerating")
                            ?: element.firstChildText("esrb")
                            ?: element.firstChildText("pegi")
                    ) ?: if (element.firstChildText("kidgame")?.lowercase() in setOf("true", "1", "yes")) "E" else null,
                    isFavorite = element.firstChildText("favorite")
                        ?.lowercase() in setOf("true", "1", "yes")
                )
                result[entry.fileKey] = entry
                val stem = fileName.substringBeforeLast('.').lowercase()
                if (stem.isNotEmpty() && stem !in result) {
                    result[stem] = entry
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    data class LocalDiscoveredArt(
        val coverPath: String? = null,
        val heroPath: String? = null,
        val logoPath: String? = null,
        val screenshotPath: String? = null
    )

    data class PosixMediaIndex(
        val covers: Map<String, String> = emptyMap(),
        val heroes: Map<String, String> = emptyMap(),
        val logos: Map<String, String> = emptyMap(),
        val screenshots: Map<String, String> = emptyMap()
    ) {
        fun lookup(stem: String): LocalDiscoveredArt {
            val key = stem.lowercase()
            return LocalDiscoveredArt(
                coverPath = covers[key],
                heroPath = heroes[key],
                logoPath = logos[key],
                screenshotPath = screenshots[key]
            )
        }
    }

    fun buildPosixMediaIndex(
        romDir: File?,
        romRootDir: File?,
        platformFolderAliases: List<String>,
        mediaRootDir: File? = null
    ): PosixMediaIndex {
        val covers = LinkedHashMap<String, String>()
        val heroes = LinkedHashMap<String, String>()
        val logos = LinkedHashMap<String, String>()
        val screenshots = LinkedHashMap<String, String>()

        fun indexSubdirs(root: File, subdirs: List<String>, target: MutableMap<String, String>) {
            for (sub in subdirs) {
                val dir = File(root, sub)
                if (!dir.isDirectory) continue
                val children = dir.listFiles() ?: continue
                val perDirBest = HashMap<String, Pair<Int, String>>()
                for (file in children) {
                    if (!file.isFile || file.length() <= 0L) continue
                    val name = file.name
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val priority = imageExtensions.indexOf(ext)
                    if (priority < 0) continue
                    val stem = name.substringBeforeLast('.').lowercase()
                    if (stem.isEmpty()) continue
                    val current = perDirBest[stem]
                    if (current == null || priority < current.first) {
                        perDirBest[stem] = priority to file.absolutePath
                    }
                }
                perDirBest.forEach { (stem, pair) ->
                    target.putIfAbsent(stem, pair.second)
                }
            }
        }

        val esDeMediaRoots = ArrayList<File>()
        if (mediaRootDir != null && mediaRootDir.isDirectory) {
            esDeMediaRoots += mediaRootDir
            esDeMediaRoots += File(mediaRootDir, "downloaded_media")
            esDeMediaRoots += File(mediaRootDir, "ES-DE/downloaded_media")
        }

        val candidateDirs = buildList<File> {
            if (romDir != null) {
                add(romDir)
            }
            if (romRootDir != null) {
                add(romRootDir)
                romRootDir.parentFile?.let { add(it) }
            }
        }

        for (base in candidateDirs) {
            esDeMediaRoots += File(base, "ES-DE/downloaded_media")
            esDeMediaRoots += File(base, "downloaded_media")
        }

        for (mediaRoot in esDeMediaRoots.distinctBy { it.absolutePath }) {
            if (!mediaRoot.isDirectory) continue
            for (alias in platformFolderAliases) {
                val platformMedia = File(mediaRoot, alias)
                if (!platformMedia.isDirectory) continue
                indexSubdirs(platformMedia, listOf("covers", "box2dfront", "3dboxes", "miximages"), covers)
                indexSubdirs(platformMedia, listOf("fanart", "titlescreens"), heroes)
                indexSubdirs(platformMedia, listOf("marquees", "wheels"), logos)
                indexSubdirs(platformMedia, listOf("screenshots"), screenshots)
            }
        }

        if (romDir != null && romDir.isDirectory) {
            indexSubdirs(romDir, listOf("covers", "boxart", "media/covers", "media/boxart", "images"), covers)
            indexSubdirs(romDir, listOf("fanart", "hero", "media/fanart"), heroes)
            indexSubdirs(romDir, listOf("marquees", "logo", "media/marquees"), logos)
            indexSubdirs(romDir, listOf("screenshots", "snaps", "media/screenshots"), screenshots)
        }

        return PosixMediaIndex(
            covers = covers,
            heroes = heroes,
            logos = logos,
            screenshots = screenshots
        )
    }

    fun discoverLocalArtwork(
        romDir: File?,
        romRootDir: File?,
        platformFolderAliases: List<String>,
        stem: String,
        mediaRootDir: File? = null
    ): LocalDiscoveredArt {
        var cover: String? = null
        var hero: String? = null
        var logo: String? = null
        var screenshot: String? = null

        val esDeMediaRoots = ArrayList<File>()
        if (mediaRootDir != null && mediaRootDir.isDirectory) {
            esDeMediaRoots += mediaRootDir
            esDeMediaRoots += File(mediaRootDir, "downloaded_media")
            esDeMediaRoots += File(mediaRootDir, "ES-DE/downloaded_media")
        }

        val candidateDirs = buildList<File> {
            if (romDir != null) {
                add(romDir)
            }
            if (romRootDir != null) {
                add(romRootDir)
                romRootDir.parentFile?.let { add(it) }
            }
        }

        for (base in candidateDirs) {
            esDeMediaRoots += File(base, "ES-DE/downloaded_media")
            esDeMediaRoots += File(base, "downloaded_media")
        }

        // Check configured Scraped Media root and ES-DE downloaded_media/<platform>/...
        for (mediaRoot in esDeMediaRoots.distinctBy { it.absolutePath }) {
            if (!mediaRoot.isDirectory) continue
            for (alias in platformFolderAliases) {
                val platformMedia = File(mediaRoot, alias)
                if (!platformMedia.isDirectory) continue
                cover = cover ?: findImageInSubdirs(platformMedia, listOf("covers", "box2dfront", "3dboxes", "miximages"), stem)
                hero = hero ?: findImageInSubdirs(platformMedia, listOf("fanart", "titlescreens"), stem)
                logo = logo ?: findImageInSubdirs(platformMedia, listOf("marquees", "wheels"), stem)
                screenshot = screenshot ?: findImageInSubdirs(platformMedia, listOf("screenshots"), stem)
            }
        }

        // Check local media folders inside romDir (Daijisho / Pegasus / simple layout)
        if (romDir != null && romDir.isDirectory) {
            cover = cover ?: findImageInSubdirs(romDir, listOf("covers", "boxart", "media/covers", "media/boxart", "images"), stem)
            hero = hero ?: findImageInSubdirs(romDir, listOf("fanart", "hero", "media/fanart"), stem)
            logo = logo ?: findImageInSubdirs(romDir, listOf("marquees", "logo", "media/marquees"), stem)
            screenshot = screenshot ?: findImageInSubdirs(romDir, listOf("screenshots", "snaps", "media/screenshots"), stem)
        }

        return LocalDiscoveredArt(
            coverPath = cover,
            heroPath = hero,
            logoPath = logo,
            screenshotPath = screenshot
        )
    }

    private fun findImageInSubdirs(root: File, subdirs: List<String>, stem: String): String? {
        for (sub in subdirs) {
            val dir = File(root, sub)
            if (!dir.isDirectory) continue
            for (ext in imageExtensions) {
                val file = File(dir, "$stem.$ext")
                if (file.isFile && file.length() > 0L) {
                    return file.absolutePath
                }
            }
        }
        return null
    }

    private fun resolveRelativeMedia(raw: String?, baseDirPath: String?): String? {
        val cleaned = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val file = if (cleaned.startsWith("/")) {
            File(cleaned)
        } else if (baseDirPath != null) {
            File(baseDirPath, cleaned.removePrefix("./"))
        } else {
            return cleaned
        }
        return if (file.exists()) file.absolutePath else null
    }

    private fun normalizeEsDate(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val digits = raw.takeWhile { it.isDigit() }
        return if (digits.length >= 8) {
            "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}"
        } else {
            raw.trim()
        }
    }

    private fun Element.firstChildText(tag: String): String? {
        val list = getElementsByTagName(tag)
        if (list.length == 0) return null
        return list.item(0)?.textContent?.trim()?.takeIf { it.isNotEmpty() }
    }
}
