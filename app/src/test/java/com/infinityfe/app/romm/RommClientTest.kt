package com.infinityfe.app.romm

import com.infinityfe.app.data.catalog.DefaultPlatforms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RommClientTest {

    private val client = RommClient()

    @Test
    fun normalizesBaseUrlAndResolvesAssets() {
        assertEquals("http://192.168.1.10:3000", client.normalizeBaseUrl("192.168.1.10:3000/"))
        assertEquals("https://romm.example.com", client.normalizeBaseUrl("https://romm.example.com/api/"))
        assertEquals(
            "https://romm.example.com/assets/covers/1.png",
            client.resolveAssetUrl("https://romm.example.com/", "/assets/covers/1.png")
        )
        assertEquals(
            "https://cdn.example.com/cover.png",
            client.resolveAssetUrl("https://romm.example.com", "https://cdn.example.com/cover.png")
        )
        assertNull(client.resolveAssetUrl("https://romm.example.com", null))
    }

    @Test
    fun normalizesBareIpAndHostPortSafelyWithoutExceptions() {
        assertEquals("http://192.168.1.100", client.normalizeBaseUrl("192.168.1.100"))
        assertEquals("http://192.168.1.100:8080", client.normalizeBaseUrl("192.168.1.100:8080"))
        assertEquals("http://192.168.1.100:8080", client.normalizeBaseUrl("  192.168.1.100:8080/  "))
        assertEquals("http://nas:3000", client.normalizeBaseUrl("nas:3000"))
        assertEquals("http://nas:3000", client.normalizeBaseUrl("nas:3000/api/"))
        assertEquals("http://192.168.1.50:3000", client.normalizeBaseUrl("192.168.1.50:3000/api"))
        assertEquals("http://romm.local:8080", client.normalizeBaseUrl("http://romm.local:8080/"))
        assertEquals("", client.normalizeBaseUrl(""))
        assertEquals("", client.normalizeBaseUrl("   "))
        assertEquals("", client.normalizeBaseUrl("http://:80"))
        assertEquals("", client.normalizeBaseUrl("bad url with spaces and :::"))
    }

    @Test
    fun buildDownloadUrlEncodesSpecialCharactersInFileName() {
        val rom = RommRom(
            id = 42,
            platformId = 1,
            platformSlug = "snes",
            platformName = "Super Nintendo",
            name = "Chrono Trigger",
            fileName = "Chrono Trigger #1? (USA) [Rev 1].sfc",
            sizeBytes = 4_194_304L
        )
        val url = client.buildDownloadUrl("https://romm.local:3000", rom)
        assertEquals(
            "https://romm.local:3000/api/roms/42/content/Chrono%20Trigger%20%231%3F%20(USA)%20[Rev%201].sfc",
            url
        )
    }

    @Test
    fun parsesPlatformsJsonCorrectly() {
        val json = """
            [
              {
                "id": 4,
                "slug": "sfam",
                "fs_slug": "snes",
                "display_name": "Super Nintendo",
                "rom_count": 128,
                "fs_size_bytes": 536870912,
                "url_logo": "/assets/platforms/snes.png"
              },
              {
                "id": 9,
                "slug": "ngc",
                "fs_slug": "gc",
                "name": "Nintendo GameCube",
                "rom_count": 14,
                "fs_size_bytes": 19327352832
              }
            ]
        """.trimIndent()

        val platforms = client.parsePlatformsJson(json, "http://10.0.0.5:3000")
        assertEquals(2, platforms.size)
        assertEquals("Nintendo GameCube", platforms[0].name)
        assertEquals(19_327_352_832L, platforms[0].sizeBytes)
        assertEquals("Super Nintendo", platforms[1].name)
        assertEquals("http://10.0.0.5:3000/assets/platforms/snes.png", platforms[1].logoUrl)
    }

    @Test
    fun parsesPaginatedAndArrayRomsIncludingLargeFilesAndObjectGenres() {
        val pagedJson = """
            {
              "items": [
                {
                  "id": 77,
                  "platform_id": 8,
                  "platform_slug": "ps2",
                  "platform_display_name": "PlayStation 2",
                  "name": "Gran Turismo 4",
                  "fs_name": "Gran Turismo 4 (USA).iso",
                  "fs_size_bytes": 5497558138,
                  "url_cover": "/assets/romm/resources/roms/77/cover.png",
                  "summary": "Classic PS2 racing simulator.",
                  "regions": ["USA"],
                  "genres": [{"id": 1, "name": "Racing"}],
                  "companies": [{"id": 2, "name": "Polyphony Digital"}],
                  "ra_id": 20512
                }
              ],
              "total": 120,
              "offset": 0,
              "limit": 60
            }
        """.trimIndent()

        val page = client.parseRomsPageJson(pagedJson, "https://romm.example.com")
        assertEquals(120, page.total)
        assertEquals(1, page.items.size)
        val gt4 = page.items[0]
        assertEquals(5_497_558_138L, gt4.sizeBytes)
        assertTrue(gt4.sizeBytes > Int.MAX_VALUE.toLong())
        assertEquals(listOf("Racing"), gt4.genres)
        assertEquals(listOf("Polyphony Digital"), gt4.companies)
        assertEquals(20512, gt4.raGameId)
        assertEquals("https://romm.example.com/assets/romm/resources/roms/77/cover.png", gt4.coverUrl)

        val legacyArrayJson = """
            [
              {
                "id": 10,
                "platform_id": 2,
                "platform_slug": "gba",
                "name": "Metroid Fusion",
                "fs_name": "Metroid Fusion (USA).gba",
                "fs_size_bytes": 8388608,
                "genres": ["Action", "Adventure"]
              }
            ]
        """.trimIndent()
        val legacyPage = client.parseRomsPageJson(legacyArrayJson, "http://192.168.1.50:3000")
        assertEquals(1, legacyPage.total)
        assertEquals(listOf("Action", "Adventure"), legacyPage.items[0].genres)
    }

    @Test
    fun mapsRommPlatformSlugsToLocalPlatforms() {
        val local = DefaultPlatforms.all
        val gc = RommPlatformMapper.resolveLocalPlatform("ngc", "ngc", "Nintendo GameCube", local)
        assertNotNull(gc)
        assertEquals("gc", gc?.id)

        val snes = RommPlatformMapper.resolveLocalPlatform("sfam", "super-famicom", "Super Famicom", local)
        assertNotNull(snes)
        assertEquals("snes", snes?.id)

        val gen = RommPlatformMapper.resolveLocalPlatform("genesis-slash-megadrive", "genesis", "Sega Genesis", local)
        assertNotNull(gen)
        assertEquals("megadrive", gen?.id)
        assertEquals("genesis", RommPlatformMapper.preferredFolderName("genesis-slash-megadrive", "genesis", gen))

        assertEquals("snes", RommPlatformMapper.preferredFolderName("sfam", "snes", snes))

        val atari2600 = RommPlatformMapper.resolveLocalPlatform("atari2600", "atari2600", "Atari 2600", local)
        assertEquals("atari2600", atari2600?.id)
        assertEquals("atari2600", RommPlatformMapper.preferredFolderName("atari2600", "atari2600", atari2600))

        val tgCd = RommPlatformMapper.resolveLocalPlatform("turbografx-cd", "tg-cd", "TurboGrafx-CD", local)
        assertEquals("tg-cd", tgCd?.id)
        assertEquals("tg-cd", RommPlatformMapper.preferredFolderName("turbografx-cd", "tg-cd", tgCd))

        val fbneo = RommPlatformMapper.resolveLocalPlatform("fbneo", "fbneo", "FinalBurn Neo", local)
        assertEquals("fbneo", fbneo?.id)

        val dos = RommPlatformMapper.resolveLocalPlatform("dos", "dos", "DOS", local)
        assertEquals("dos", dos?.id)

        val pico8 = RommPlatformMapper.resolveLocalPlatform("pico8", "pico-8", "PICO-8", local)
        assertEquals("pico8", pico8?.id)
    }
}
