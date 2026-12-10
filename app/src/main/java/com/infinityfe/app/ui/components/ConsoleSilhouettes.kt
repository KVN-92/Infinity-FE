package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.CONSOLES_FOLDER_ID
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SilhouettePalette(
    val bodyTop: Color,
    val bodyBottom: Color,
    val bodySecondary: Color,
    val outline: Color,
    val recess: Color,
    val accent: Color,
    val accentSoft: Color,
    val screenBg: Color,
    val screenGlow: Color,
    val strokePx: Float
) {
    fun bodyBrush(topY: Float, bottomY: Float): Brush = Brush.verticalGradient(
        colors = listOf(bodyTop, bodySecondary, bodyBottom),
        startY = topY,
        endY = bottomY
    )
}

private data class ConsoleToneSpec(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val neon: Color
)

private fun resolveConsoleToneSpec(key: String, fallbackAccent: Color): ConsoleToneSpec = when (key) {
    // Nintendo Home
    "nes", "fds" -> ConsoleToneSpec(Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFF3F475E), Color(0xFFFF3B6B))
    "snes" -> ConsoleToneSpec(Color(0xFFC4B5FD), Color(0xFF7C3AED), Color(0xFF3730A3), Color(0xFFA855F7))
    "n64", "n64dd" -> ConsoleToneSpec(Color(0xFF60A5FA), Color(0xFF334155), Color(0xFF1E293B), Color(0xFF00E5FF))
    "gc" -> ConsoleToneSpec(Color(0xFFA855F7), Color(0xFF6D28D9), Color(0xFF3B0764), Color(0xFFE879F9))
    "wii", "wiiu" -> ConsoleToneSpec(Color(0xFFE2E8F0), Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFF00E5FF))
    "switch" -> ConsoleToneSpec(Color(0xFFFF5C7C), Color(0xFF6366F1), Color(0xFF00E5FF), Color(0xFF00E5FF))

    // Nintendo Handhelds
    "gb", "gbc" -> ConsoleToneSpec(Color(0xFFD8B4FE), Color(0xFF8B5CF6), Color(0xFF4C1D95), Color(0xFF84FF4E))
    "gba" -> ConsoleToneSpec(Color(0xFF818CF8), Color(0xFF4F46E5), Color(0xFF1E1B4B), Color(0xFF00E5FF))
    "nds", "n3ds" -> ConsoleToneSpec(Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFF172554), Color(0xFF22D3EE))
    "virtualboy" -> ConsoleToneSpec(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF4C0519), Color(0xFFFF2A55))
    "pokemini" -> ConsoleToneSpec(Color(0xFFFDE047), Color(0xFF2DD4BF), Color(0xFF0F766E), Color(0xFFFACC15))

    // Sony PlayStation
    "psx" -> ConsoleToneSpec(Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF334155), Color(0xFF38BDF8))
    "ps2", "ps3" -> ConsoleToneSpec(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF0F172A), Color(0xFF00E5FF))
    "psp", "psvita" -> ConsoleToneSpec(Color(0xFF38BDF8), Color(0xFF4338CA), Color(0xFF1E1B4B), Color(0xFF00E5FF))

    // Sega
    "sg1000", "mastersystem", "megadrive", "segacd", "sega32x" ->
        ConsoleToneSpec(Color(0xFF60A5FA), Color(0xFF1E40AF), Color(0xFF0F172A), Color(0xFFFF5C7C))
    "gamegear" -> ConsoleToneSpec(Color(0xFF22D3EE), Color(0xFF334155), Color(0xFF0F172A), Color(0xFF10F29A))
    "saturn" -> ConsoleToneSpec(Color(0xFF93C5FD), Color(0xFF3B82F6), Color(0xFF1E293B), Color(0xFF38BDF8))
    "dreamcast" -> ConsoleToneSpec(Color(0xFFFF9F5A), Color(0xFF64748B), Color(0xFF1E293B), Color(0xFFFF6B2B))
    "candycab", "arcade" -> ConsoleToneSpec(Color(0xFFE879F9), Color(0xFF7E22CE), Color(0xFF0F172A), Color(0xFF00E5FF))

    // Microsoft Xbox
    "xbox", "xbox360" -> ConsoleToneSpec(Color(0xFF4ADE80), Color(0xFF10B981), Color(0xFF064E3B), Color(0xFF10F29A))

    // Atari
    "atari2600", "atari5200", "atari7800", "atarilynx", "atarijaguar", "atarijaguarcd" ->
        ConsoleToneSpec(Color(0xFFFBBF24), Color(0xFFD97706), Color(0xFF451A03), Color(0xFFFF6B2B))

    // SNK & Bandai
    "neogeo", "neogeocd", "ngp" -> ConsoleToneSpec(Color(0xFFFACC15), Color(0xFFD97706), Color(0xFF292524), Color(0xFF00E5FF))
    "wonderswan", "pcengine", "tgcd", "pcfx" -> ConsoleToneSpec(Color(0xFFFB923C), Color(0xFFF43F5E), Color(0xFF1E293B), Color(0xFFFFB020))

    // Classics & Computers
    "3do", "classic", "vectrex", "ngage" -> ConsoleToneSpec(Color(0xFF2DD4BF), Color(0xFF6366F1), Color(0xFF1E1B4B), Color(0xFF2DD4BF))
    "desktop", "computer", "x68000", "fantasy" -> ConsoleToneSpec(Color(0xFF00E5FF), Color(0xFF7C3AED), Color(0xFF1E1B4B), Color(0xFFE879F9))

    // Android & Library Folders
    "android" -> ConsoleToneSpec(Color(0xFF34D399), Color(0xFF10B981), Color(0xFF064E3B), Color(0xFF10F29A))
    "favorites" -> ConsoleToneSpec(Color(0xFFFB7185), Color(0xFFE879F9), Color(0xFF831843), Color(0xFFFACC15))
    "recent" -> ConsoleToneSpec(Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFF1E1B4B), Color(0xFF00E5FF))
    "collections" -> ConsoleToneSpec(Color(0xFFFACC15), Color(0xFFFF6B2B), Color(0xFF7C2D12), Color(0xFFFACC15))
    "consoles_folder", "custom_folder" -> ConsoleToneSpec(Color(0xFFC084FC), Color(0xFF6366F1), Color(0xFF1E1B4B), fallbackAccent)
    else -> ConsoleToneSpec(Color(0xFFC084FC), Color(0xFF3B82F6), Color(0xFF1E293B), fallbackAccent)
}

/**
 * 100% hardware-accurate Canvas vector silhouette renderer for every supported console,
 * handheld, arcade system, computer, and library folder in Infinity-FE.
 */
@Composable
fun ConsoleSilhouette(
    consoleId: String,
    accentColor: Color,
    isFocused: Boolean,
    kind: ConsoleTileKind = ConsoleTileKind.ROM_PLATFORM,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height)
        if (unit <= 1f) return@Canvas
        val ox = (size.width - unit) / 2f
        val oy = (size.height - unit) / 2f

        val key = resolveSilhouetteKey(consoleId, kind)
        val tone = resolveConsoleToneSpec(key, accentColor)
        val bodyMix = if (isFocused) 1f else 0.80f
        val neonAccent = if (isFocused) lerp(tone.neon, accentColor, 0.25f) else tone.neon.copy(alpha = 0.85f)
        val palette = SilhouettePalette(
            bodyTop = tone.top.copy(alpha = bodyMix),
            bodyBottom = tone.bottom.copy(alpha = if (isFocused) 0.96f else 0.82f),
            bodySecondary = tone.mid.copy(alpha = bodyMix),
            outline = if (isFocused) lerp(Color.White, tone.neon, 0.35f).copy(alpha = 0.85f) else tone.top.copy(alpha = 0.42f),
            recess = Color(0xFF080A14),
            accent = neonAccent,
            accentSoft = neonAccent.copy(alpha = if (isFocused) 0.40f else 0.22f),
            screenBg = Color(0xFF050712),
            screenGlow = tone.neon.copy(alpha = if (isFocused) 0.42f else 0.16f),
            strokePx = (unit * 0.015f).coerceAtLeast(1.35f)
        )

        when (key) {
            // Nintendo Home Consoles
            "nes" -> drawNes(ox, oy, unit, palette)
            "fds" -> drawFds(ox, oy, unit, palette)
            "snes" -> drawSnes(ox, oy, unit, palette)
            "n64" -> drawN64(ox, oy, unit, palette, withDd = false)
            "n64dd" -> drawN64(ox, oy, unit, palette, withDd = true)
            "gc" -> drawGameCube(ox, oy, unit, palette)
            "wii" -> drawWii(ox, oy, unit, palette)
            "wiiu" -> drawWiiU(ox, oy, unit, palette)
            "switch" -> drawSwitch(ox, oy, unit, palette)

            // Nintendo Handhelds
            "gb" -> drawGameBoy(ox, oy, unit, palette)
            "gbc" -> drawGameBoyColor(ox, oy, unit, palette)
            "gba" -> drawGba(ox, oy, unit, palette)
            "nds" -> drawNds(ox, oy, unit, palette)
            "n3ds" -> drawN3ds(ox, oy, unit, palette)
            "virtualboy" -> drawVirtualBoy(ox, oy, unit, palette)
            "pokemini" -> drawPokeMini(ox, oy, unit, palette)

            // Sony PlayStation
            "psx" -> drawPs1(ox, oy, unit, palette)
            "ps2" -> drawPs2(ox, oy, unit, palette)
            "ps3" -> drawPs3(ox, oy, unit, palette)
            "psp" -> drawPsp(ox, oy, unit, palette)
            "psvita" -> drawPsVita(ox, oy, unit, palette)

            // Sega
            "sg1000" -> drawSg1000(ox, oy, unit, palette)
            "mastersystem" -> drawMasterSystem(ox, oy, unit, palette)
            "gamegear" -> drawGameGear(ox, oy, unit, palette)
            "megadrive" -> drawGenesis(ox, oy, unit, palette)
            "segacd" -> drawSegaCd(ox, oy, unit, palette)
            "sega32x" -> drawSega32x(ox, oy, unit, palette)
            "saturn" -> drawSaturn(ox, oy, unit, palette)
            "dreamcast" -> drawDreamcast(ox, oy, unit, palette)
            "candycab" -> drawCandyCab(ox, oy, unit, palette)

            // Microsoft Xbox
            "xbox" -> drawXbox(ox, oy, unit, palette)
            "xbox360" -> drawXbox360(ox, oy, unit, palette)

            // Atari
            "atari2600" -> drawAtari2600(ox, oy, unit, palette)
            "atari5200" -> drawAtari5200(ox, oy, unit, palette)
            "atari7800" -> drawAtari7800(ox, oy, unit, palette)
            "atarilynx" -> drawAtariLynx(ox, oy, unit, palette)
            "atarijaguar" -> drawAtariJaguar(ox, oy, unit, palette, withCd = false)
            "atarijaguarcd" -> drawAtariJaguar(ox, oy, unit, palette, withCd = true)

            // SNK & Bandai
            "neogeo" -> drawNeoGeo(ox, oy, unit, palette)
            "neogeocd" -> drawNeoGeoCd(ox, oy, unit, palette)
            "ngp" -> drawNeoGeoPocket(ox, oy, unit, palette)
            "wonderswan" -> drawWonderSwan(ox, oy, unit, palette)

            // NEC
            "pcengine" -> drawPcEngine(ox, oy, unit, palette)
            "tgcd" -> drawTgCd(ox, oy, unit, palette)
            "pcfx" -> drawPcFx(ox, oy, unit, palette)

            // Arcade & Classic Consoles
            "arcade" -> drawArcadeCabinet(ox, oy, unit, palette)
            "3do" -> draw3doCdi(ox, oy, unit, palette)
            "classic" -> drawClassicConsole(ox, oy, unit, palette)
            "vectrex" -> drawVectrex(ox, oy, unit, palette)
            "ngage" -> drawNGage(ox, oy, unit, palette)

            // Computers & Fantasy Consoles
            "desktop" -> drawDesktopPc(ox, oy, unit, palette)
            "computer" -> drawHomeComputer(ox, oy, unit, palette)
            "x68000" -> drawX68000(ox, oy, unit, palette)
            "fantasy" -> drawFantasyConsole(ox, oy, unit, palette)

            // Android & Smart Library Folders
            "android" -> drawAndroidHandheld(ox, oy, unit, palette)
            "favorites" -> drawFavoritesEmblem(ox, oy, unit, palette)
            "recent" -> drawRecentEmblem(ox, oy, unit, palette)
            "collections" -> drawCollectionsEmblem(ox, oy, unit, palette)
            "consoles_folder" -> drawConsolesFolderEmblem(ox, oy, unit, palette)
            "custom_folder" -> drawCustomFolderEmblem(ox, oy, unit, palette)

            else -> drawConsolesFolderEmblem(ox, oy, unit, palette)
        }
    }
}

private fun resolveSilhouetteKey(consoleId: String, kind: ConsoleTileKind): String {
    when (kind) {
        ConsoleTileKind.ALL_GAMES_FOLDER -> return "consoles_folder"
        ConsoleTileKind.FAVORITES_FOLDER -> return "favorites"
        ConsoleTileKind.RECENT_FOLDER -> return "recent"
        ConsoleTileKind.COLLECTIONS_FOLDER -> return "collections"
        ConsoleTileKind.CONSOLES_FOLDER -> return "consoles_folder"
        ConsoleTileKind.ANDROID_GAMES -> return "android"
        ConsoleTileKind.CUSTOM_FOLDER -> return "custom_folder"
        ConsoleTileKind.CONSOLE_CATEGORY -> return when (consoleId) {
            ConsoleCategory.HANDHELD.id -> "gba"
            ConsoleCategory.HOME_CONSOLE.id -> "snes"
            ConsoleCategory.HYBRID.id -> "switch"
            ConsoleCategory.ARCADE.id -> "arcade"
            ConsoleCategory.COMPUTERS_PORTS.id -> "desktop"
            else -> "consoles_folder"
        }
        ConsoleTileKind.ROM_PLATFORM -> Unit
    }

    val normalized = consoleId.lowercase().trim()
    return when (normalized) {
        ANDROID_APPS_PLATFORM_ID, "android" -> "android"
        ALL_GAMES_FOLDER_ID, "all-platforms", "all" -> "consoles_folder"
        FAVORITES_FOLDER_ID, "favorites" -> "favorites"
        RECENT_FOLDER_ID, "recent" -> "recent"
        COLLECTIONS_FOLDER_ID, "collections" -> "collections"
        CONSOLES_FOLDER_ID -> "consoles_folder"

        "nes", "famicom", "fc", "nintendo-entertainment-system" -> "nes"
        "fds", "famicom-disk-system" -> "fds"
        "snes", "sfc", "sfam", "superfamicom", "super-famicom", "super-nintendo-entertainment-system",
        "snesmsu1", "satellaview", "sufami" -> "snes"
        "n64", "nintendo64", "nintendo-64" -> "n64"
        "n64dd" -> "n64dd"
        "gc", "gamecube", "ngc", "nintendo-gamecube" -> "gc"
        "wii", "nintendowii", "nintendo-wii" -> "wii"
        "wiiu", "wii-u", "nintendo-wii-u" -> "wiiu"
        "switch", "ns", "nsw", "nintendo-switch" -> "switch"

        "gb", "gameboy", "game-boy" -> "gb"
        "gbc", "gameboycolor", "game-boy-color" -> "gbc"
        "gba", "gameboyadvance", "game-boy-advance" -> "gba"
        "nds", "ds", "dsi", "nintendods", "nintendo-ds", "nintendo-dsi" -> "nds"
        "n3ds", "3ds", "nintendo3ds", "nintendo-3ds", "new-nintendo-3ds" -> "n3ds"
        "virtualboy", "vb", "virtual-boy" -> "virtualboy"
        "pokemini", "pokemon-mini" -> "pokemini"

        "psx", "ps1", "ps", "playstation", "psone" -> "psx"
        "ps2", "playstation2", "playstation-2" -> "ps2"
        "ps3", "playstation3", "playstation-3", "ps4", "playstation-4", "ps5", "playstation-5" -> "ps3"
        "psp", "playstationportable", "playstation-portable" -> "psp"
        "psvita", "vita", "playstation-vita" -> "psvita"

        "sg-1000", "sg1000" -> "sg1000"
        "mastersystem", "sms", "ms", "sega-master-system" -> "mastersystem"
        "gamegear", "gg", "sega-game-gear" -> "gamegear"
        "megadrive", "genesis", "md", "gen", "genesis-slash-megadrive", "sega-mega-drive", "sega-genesis" -> "megadrive"
        "segacd", "megacd", "scd", "sega-cd", "mega-cd" -> "segacd"
        "sega32x", "32x", "sega-32x" -> "sega32x"
        "saturn", "segasaturn", "sega-saturn" -> "saturn"
        "dreamcast", "dc", "sega-dreamcast" -> "dreamcast"
        "naomi", "atomiswave", "model2", "model3" -> "candycab"

        "xbox" -> "xbox"
        "xbox360", "x360", "xbox-360", "xboxone", "xbox-one", "xboxseries", "xbox-series" -> "xbox360"

        "atari2600", "a2600", "atari-2600" -> "atari2600"
        "atari5200", "a5200", "atari-5200" -> "atari5200"
        "atari7800", "a7800", "atari-7800" -> "atari7800"
        "atarilynx", "lynx", "atari-lynx" -> "atarilynx"
        "atarijaguar", "jaguar", "atari-jaguar" -> "atarijaguar"
        "atarijaguarcd", "jaguarcd" -> "atarijaguarcd"

        "neogeo", "neo-geo", "aes", "mvs" -> "neogeo"
        "neogeocd", "neo-geo-cd", "ngcd" -> "neogeocd"
        "ngp", "ngpc", "neogeopocket", "neo-geo-pocket", "neogeopocketcolor", "neo-geo-pocket-color" -> "ngp"
        "wonderswan", "wonderswancolor", "wonderswan-color", "ws", "wsc" -> "wonderswan"

        "pcengine", "pc-engine", "tg16", "turbografx", "turbografx16", "turbografx-16", "turbografx16--1",
        "pce", "supergrafx", "sgx" -> "pcengine"
        "tg-cd", "tgcd", "turbografx-cd", "pcenginecd", "pcecd" -> "tgcd"
        "pcfx", "pc-fx" -> "pcfx"

        "arcade", "mame", "fbneo", "fba", "cps", "cps1", "cps2", "cps3", "daphne" -> "arcade"
        "3do", "cdi", "philips-cd-i" -> "3do"
        "channelf", "colecovision", "coleco", "intellivision", "odyssey2", "videopac" -> "classic"
        "vectrex" -> "vectrex"
        "ngage", "n-gage" -> "ngage"

        "dos", "ms-dos", "pc", "windows", "win", "scummvm", "ports" -> "desktop"
        "amiga", "amstradcpc", "cpc", "apple2", "apple-ii", "atari800", "atari-8-bit",
        "atarist", "atari-st", "c64", "commodore-64", "vic20", "msx", "msx2", "zxspectrum", "zx-spectrum" -> "computer"
        "x68000", "sharp-x68000" -> "x68000"
        "pico8", "pico-8", "tic80", "tic-80", "openbor" -> "fantasy"

        else -> "consoles_folder"
    }
}

// =============================================================================
// Shared Precision Hardware Primitives
// =============================================================================

private fun DrawScope.drawChassisRect(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    p: SilhouettePalette,
    fillColor: Color? = null
) {
    val tl = Offset(x, y)
    val sz = Size(w, h)
    val cr = CornerRadius(radius, radius)
    if (fillColor != null) {
        drawRoundRect(color = fillColor, topLeft = tl, size = sz, cornerRadius = cr)
    } else {
        drawRoundRect(brush = p.bodyBrush(y, y + h), topLeft = tl, size = sz, cornerRadius = cr)
    }
    drawRoundRect(
        color = p.outline,
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(width = p.strokePx)
    )
}

private fun DrawScope.drawScreen(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    p: SilhouettePalette
) {
    val tl = Offset(x, y)
    val sz = Size(w, h)
    val cr = CornerRadius(radius, radius)
    drawRoundRect(color = p.screenBg, topLeft = tl, size = sz, cornerRadius = cr)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(p.screenGlow, Color.Transparent),
            start = Offset(x, y),
            end = Offset(x + w, y + h)
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = cr
    )
    drawRoundRect(
        color = p.accent.copy(alpha = 0.32f),
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(width = (p.strokePx * 0.7f).coerceAtLeast(1f))
    )
}

private fun DrawScope.drawDPad(
    cx: Float,
    cy: Float,
    armLength: Float,
    armThick: Float,
    color: Color
) {
    val cr = CornerRadius(armThick * 0.25f, armThick * 0.25f)
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - armLength / 2f, cy - armThick / 2f),
        size = Size(armLength, armThick),
        cornerRadius = cr
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - armThick / 2f, cy - armLength / 2f),
        size = Size(armThick, armLength),
        cornerRadius = cr
    )
}

private fun DrawScope.drawFaceButtonsDiamond(
    cx: Float,
    cy: Float,
    spread: Float,
    btnRadius: Float,
    color: Color,
    accentTopOrRight: Color? = null
) {
    drawCircle(color = color, radius = btnRadius, center = Offset(cx, cy - spread))
    drawCircle(color = color, radius = btnRadius, center = Offset(cx, cy + spread))
    drawCircle(color = color, radius = btnRadius, center = Offset(cx - spread, cy))
    drawCircle(color = accentTopOrRight ?: color, radius = btnRadius, center = Offset(cx + spread, cy))
}

private fun DrawScope.drawThumbstick(
    cx: Float,
    cy: Float,
    outerR: Float,
    p: SilhouettePalette
) {
    drawCircle(color = p.recess, radius = outerR, center = Offset(cx, cy))
    drawCircle(
        color = p.bodySecondary,
        radius = outerR * 0.66f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = p.outline,
        radius = outerR * 0.66f,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx * 0.65f)
    )
}

private fun DrawScope.drawDiscLid(
    cx: Float,
    cy: Float,
    radius: Float,
    p: SilhouettePalette,
    withCenterJewel: Boolean = false
) {
    drawCircle(
        color = p.recess,
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx * 1.4f)
    )
    drawCircle(
        color = p.bodySecondary.copy(alpha = 0.45f),
        radius = radius * 0.90f,
        center = Offset(cx, cy)
    )
    if (withCenterJewel) {
        drawCircle(color = p.recess, radius = radius * 0.30f, center = Offset(cx, cy))
        drawCircle(color = p.accent, radius = radius * 0.14f, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawVentLines(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    count: Int,
    horizontal: Boolean,
    color: Color,
    strokeWidth: Float
) {
    if (count <= 0) return
    for (i in 0 until count) {
        val t = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
        if (horizontal) {
            val ly = y + h * t
            drawLine(color = color, start = Offset(x, ly), end = Offset(x + w, ly), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        } else {
            val lx = x + w * t
            drawLine(color = color, start = Offset(lx, y), end = Offset(lx, y + h), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        }
    }
}

// =============================================================================
// NINTENDO HOME CONSOLES
// =============================================================================

private fun DrawScope.drawNes(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic boxy two-tone front-loader NES "toaster"
    val x = ox + u * 0.08f
    val y = oy + u * 0.25f
    val w = u * 0.84f
    val h = u * 0.48f

    // Lower darker plinth
    drawChassisRect(x + u * 0.02f, y + h * 0.52f, w - u * 0.04f, h * 0.48f, u * 0.03f, p, fillColor = p.bodySecondary)
    // Upper light shell
    drawChassisRect(x, y, w, h * 0.58f, u * 0.03f, p)

    // Iconic black vertical stripe / vent band on right 34%
    val stripeX = x + w * 0.62f
    val stripeW = w * 0.24f
    drawRect(color = p.recess, topLeft = Offset(stripeX, y + p.strokePx), size = Size(stripeW, h - p.strokePx * 2f))
    drawVentLines(stripeX + stripeW * 0.18f, y + h * 0.08f, stripeW * 0.64f, h * 0.36f, 5, true, p.bodySecondary.copy(alpha = 0.5f), p.strokePx * 0.7f)

    // Front-loading hinged cartridge door on upper-left
    val doorX = x + w * 0.06f
    val doorY = y + h * 0.12f
    val doorW = w * 0.51f
    val doorH = h * 0.36f
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(doorX, doorY),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f),
        style = Stroke(width = p.strokePx * 1.15f)
    )
    // Door finger notch
    drawLine(
        color = p.recess,
        start = Offset(doorX + doorW * 0.35f, doorY + doorH),
        end = Offset(doorX + doorW * 0.65f, doorY + doorH),
        strokeWidth = p.strokePx * 2.2f
    )
    // Accent red stripe accent along front door bottom
    drawLine(
        color = p.accent,
        start = Offset(doorX + doorW * 0.08f, doorY + doorH * 0.76f),
        end = Offset(doorX + doorW * 0.52f, doorY + doorH * 0.76f),
        strokeWidth = p.strokePx * 1.3f,
        cap = StrokeCap.Round
    )

    // Lower-left Power LED + POWER + RESET buttons
    drawRect(color = p.accent, topLeft = Offset(x + w * 0.08f, y + h * 0.72f), size = Size(u * 0.032f, u * 0.032f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.14f, y + h * 0.67f), size = Size(w * 0.13f, h * 0.17f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.30f, y + h * 0.67f), size = Size(w * 0.13f, h * 0.17f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))

    // Two 7-pin controller ports inside right black recess
    val portW = stripeW * 0.34f
    val portH = h * 0.24f
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(stripeX + stripeW * 0.12f, y + h * 0.63f), size = Size(portW, portH), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(stripeX + stripeW * 0.54f, y + h * 0.63f), size = Size(portW, portH), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
}

private fun DrawScope.drawFds(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Stacked Famicom + Famicom Disk System red base
    val baseX = ox + u * 0.10f
    val baseY = oy + u * 0.52f
    val baseW = u * 0.80f
    val baseH = u * 0.28f
    drawChassisRect(baseX, baseY, baseW, baseH, u * 0.035f, p, fillColor = p.accent.copy(alpha = 0.85f))
    // Quick Disk slot on right half of Disk System
    drawRoundRect(color = p.recess, topLeft = Offset(baseX + baseW * 0.44f, baseY + baseH * 0.32f), size = Size(baseW * 0.46f, baseH * 0.24f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = u * 0.018f, center = Offset(baseX + baseW * 0.18f, baseY + baseH * 0.50f))

    // Top Famicom main deck
    val fcX = ox + u * 0.16f
    val fcY = oy + u * 0.22f
    val fcW = u * 0.68f
    val fcH = u * 0.32f
    drawChassisRect(fcX, fcY, fcW, fcH, u * 0.035f, p)
    // Cartridge slot + eject slider + side controller holsters
    drawRoundRect(color = p.recess, topLeft = Offset(fcX + fcW * 0.22f, fcY + fcH * 0.18f), size = Size(fcW * 0.56f, fcH * 0.24f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.accent, topLeft = Offset(fcX + fcW * 0.06f, fcY + fcH * 0.58f), size = Size(fcW * 0.16f, fcH * 0.24f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.accent, topLeft = Offset(fcX + fcW * 0.78f, fcY + fcH * 0.58f), size = Size(fcW * 0.16f, fcH * 0.24f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
}

private fun DrawScope.drawSnes(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic NA SNES boxy sculpted deck with stepped center ridge, twin purple sliders & recessed front ports
    val x = ox + u * 0.09f
    val y = oy + u * 0.18f
    val w = u * 0.82f
    val h = u * 0.64f

    // Main outer body
    drawChassisRect(x, y, w, h, u * 0.055f, p)

    // Upper sculpted dark center ridge & cartridge bay
    val bayX = x + w * 0.18f
    val bayW = w * 0.64f
    drawRoundRect(
        color = p.bodySecondary,
        topLeft = Offset(bayX, y + h * 0.08f),
        size = Size(bayW, h * 0.34f),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
    )
    // Wide horizontal cartridge slot
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(bayX + bayW * 0.10f, y + h * 0.17f),
        size = Size(bayW * 0.80f, h * 0.13f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )

    // Twin iconic purple/accent slide switches (POWER left, RESET right) + center EJECT bar
    drawRoundRect(color = p.accent, topLeft = Offset(x + w * 0.10f, y + h * 0.49f), size = Size(w * 0.14f, h * 0.15f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = p.accent.copy(alpha = 0.85f), topLeft = Offset(x + w * 0.34f, y + h * 0.51f), size = Size(w * 0.32f, h * 0.11f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = p.accent, topLeft = Offset(x + w * 0.76f, y + h * 0.49f), size = Size(w * 0.14f, h * 0.15f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))

    // Lower front recessed apron with twin D-shaped controller ports
    val apronY = y + h * 0.71f
    val apronH = h * 0.22f
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.08f, apronY), size = Size(w * 0.84f, apronH), cornerRadius = CornerRadius(u * 0.025f, u * 0.025f))
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.16f, apronY + apronH * 0.24f), size = Size(w * 0.26f, apronH * 0.52f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.58f, apronY + apronH * 0.24f), size = Size(w * 0.26f, apronH * 0.52f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
}

private fun DrawScope.drawN64(ox: Float, oy: Float, u: Float, p: SilhouettePalette, withDd: Boolean) {
    // Iconic sculpted Nintendo 64 wave-pod silhouette with 4 front semicircular controller ports
    val topShift = if (withDd) -u * 0.07f else 0f
    val cx = ox + u * 0.5f
    val baseY = oy + u * 0.70f + topShift

    if (withDd) {
        // 64DD magnetic disk drive dock underneath
        val ddX = ox + u * 0.10f
        val ddY = baseY - u * 0.02f
        val ddW = u * 0.80f
        val ddH = u * 0.19f
        drawChassisRect(ddX, ddY, ddW, ddH, u * 0.035f, p, fillColor = p.bodySecondary)
        drawRoundRect(color = p.recess, topLeft = Offset(ddX + ddW * 0.18f, ddY + ddH * 0.36f), size = Size(ddW * 0.64f, ddH * 0.26f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    }

    // Main curved sculpted shell (wide curved shoulder pods + domed center)
    val shell = Path().apply {
        moveTo(ox + u * 0.10f, baseY)
        cubicTo(
            ox + u * 0.06f, baseY - u * 0.28f,
            ox + u * 0.16f, baseY - u * 0.42f,
            ox + u * 0.30f, baseY - u * 0.42f
        )
        // Center raised cartridge crown
        cubicTo(
            ox + u * 0.36f, baseY - u * 0.48f,
            ox + u * 0.64f, baseY - u * 0.48f,
            ox + u * 0.70f, baseY - u * 0.42f
        )
        cubicTo(
            ox + u * 0.84f, baseY - u * 0.42f,
            ox + u * 0.94f, baseY - u * 0.28f,
            ox + u * 0.90f, baseY
        )
        // Curved front apron bottom
        quadraticTo(cx, baseY + u * 0.06f, ox + u * 0.10f, baseY)
        close()
    }
    drawPath(path = shell, brush = p.bodyBrush(baseY - u * 0.48f, baseY + u * 0.06f))
    drawPath(path = shell, color = p.outline, style = Stroke(width = p.strokePx, join = StrokeJoin.Round))

    // Center cartridge slot & Expansion Pak bay
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(cx - u * 0.18f, baseY - u * 0.39f),
        size = Size(u * 0.36f, u * 0.075f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    // Power LED jewel centered at front nose
    drawCircle(color = p.accent, radius = u * 0.022f, center = Offset(cx, baseY - u * 0.21f))
    // Power switch (left) & Reset button (right)
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.18f, baseY - u * 0.27f), size = Size(u * 0.08f, u * 0.048f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawCircle(color = p.recess, radius = u * 0.032f, center = Offset(ox + u * 0.78f, baseY - u * 0.25f))

    // Iconic 4 front controller ports across lower curved lip
    val portYs = baseY - u * 0.095f
    val portPositions = listOf(0.24f, 0.41f, 0.59f, 0.76f)
    portPositions.forEach { frac ->
        drawRoundRect(
            color = p.recess,
            topLeft = Offset(ox + u * frac - u * 0.045f, portYs),
            size = Size(u * 0.09f, u * 0.062f),
            cornerRadius = CornerRadius(u * 0.025f, u * 0.025f)
        )
    }
}

private fun DrawScope.drawGameCube(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic compact purple cube with top handle silhouette, 4 front ports & 2 Memory Card slots
    val x = ox + u * 0.18f
    val y = oy + u * 0.20f
    val s = u * 0.64f

    // Carrying handle peeking above rear top edge
    drawRoundRect(
        color = p.bodySecondary,
        topLeft = Offset(x + s * 0.18f, y - u * 0.075f),
        size = Size(s * 0.64f, u * 0.09f),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f),
        style = Stroke(width = p.strokePx * 2.4f)
    )

    // Main Cube body
    drawChassisRect(x, y, s, s, u * 0.055f, p)

    // Recessed pale front faceplate panel
    val faceX = x + s * 0.07f
    val faceY = y + s * 0.34f
    val faceW = s * 0.86f
    val faceH = s * 0.56f
    drawRoundRect(
        color = p.bodySecondary.copy(alpha = 0.55f),
        topLeft = Offset(faceX, faceY),
        size = Size(faceW, faceH),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
    )

    // Top circular mini-DVD lid lip + jewel + Power/Reset/Open buttons on upper deck
    drawOval(
        color = p.recess,
        topLeft = Offset(x + s * 0.22f, y + s * 0.07f),
        size = Size(s * 0.56f, s * 0.19f),
        style = Stroke(width = p.strokePx * 1.1f)
    )
    drawCircle(color = p.accent, radius = u * 0.028f, center = Offset(x + s * 0.50f, y + s * 0.165f))

    // Twin horizontal Memory Card slots (Slot A & Slot B)
    drawRoundRect(color = p.recess, topLeft = Offset(faceX + faceW * 0.08f, faceY + faceH * 0.16f), size = Size(faceW * 0.37f, faceH * 0.17f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.recess, topLeft = Offset(faceX + faceW * 0.55f, faceY + faceH * 0.16f), size = Size(faceW * 0.37f, faceH * 0.17f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))

    // Four iconic circular controller ports across bottom of faceplate
    val portY = faceY + faceH * 0.67f
    val portR = u * 0.044f
    listOf(0.16f, 0.39f, 0.61f, 0.84f).forEach { frac ->
        drawCircle(color = p.recess, radius = portR, center = Offset(faceX + faceW * frac, portY))
        drawCircle(color = p.bodyTop.copy(alpha = 0.35f), radius = portR * 0.38f, center = Offset(faceX + faceW * frac, portY))
    }
}

private fun DrawScope.drawWii(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek vertical Wii monolith canted slightly on its angled silver stand with glowing blue disc slot
    // Angled stand base
    val stand = Path().apply {
        moveTo(ox + u * 0.24f, oy + u * 0.88f)
        lineTo(ox + u * 0.78f, oy + u * 0.88f)
        lineTo(ox + u * 0.72f, oy + u * 0.79f)
        lineTo(ox + u * 0.30f, oy + u * 0.79f)
        close()
    }
    drawPath(stand, color = p.bodySecondary)
    drawPath(stand, color = p.outline, style = Stroke(width = p.strokePx))

    // Slight right tilt (~7 degrees) parallelogram tower
    val body = Path().apply {
        moveTo(ox + u * 0.40f, oy + u * 0.11f)
        lineTo(ox + u * 0.65f, oy + u * 0.11f)
        lineTo(ox + u * 0.58f, oy + u * 0.82f)
        lineTo(ox + u * 0.33f, oy + u * 0.82f)
        close()
    }
    drawPath(body, brush = p.bodyBrush(oy + u * 0.11f, oy + u * 0.82f))
    drawPath(body, color = p.outline, style = Stroke(width = p.strokePx, join = StrokeJoin.Round))

    // Glowing vertical slot-loading optical drive slit on right front edge
    drawLine(
        color = p.accent,
        start = Offset(ox + u * 0.58f, oy + u * 0.18f),
        end = Offset(ox + u * 0.535f, oy + u * 0.62f),
        strokeWidth = p.strokePx * 2.1f,
        cap = StrokeCap.Round
    )
    // Power / Reset / Eject tiny buttons & SD flap on left front edge
    drawCircle(color = p.accent, radius = u * 0.017f, center = Offset(ox + u * 0.445f, oy + u * 0.20f))
    drawCircle(color = p.recess, radius = u * 0.014f, center = Offset(ox + u * 0.438f, oy + u * 0.26f))
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(ox + u * 0.39f, oy + u * 0.42f),
        size = Size(u * 0.055f, u * 0.18f),
        cornerRadius = CornerRadius(u * 0.012f, u * 0.012f)
    )
    drawCircle(color = p.recess, radius = u * 0.016f, center = Offset(ox + u * 0.40f, oy + u * 0.68f))
}

private fun DrawScope.drawWiiU(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic pillow-rounded Wii U GamePad tablet controller + pill-rounded console slab beneath
    val padX = ox + u * 0.07f
    val padY = oy + u * 0.19f
    val padW = u * 0.86f
    val padH = u * 0.48f
    drawChassisRect(padX, padY, padW, padH, u * 0.10f, p)

    // Wide 16:9 central GamePad screen
    drawScreen(padX + padW * 0.24f, padY + padH * 0.16f, padW * 0.52f, padH * 0.64f, u * 0.025f, p)
    // Top camera dot
    drawCircle(color = p.recess, radius = u * 0.012f, center = Offset(ox + u * 0.50f, padY + padH * 0.08f))
    // Bottom Home button
    drawCircle(color = p.accent, radius = u * 0.018f, center = Offset(ox + u * 0.50f, padY + padH * 0.89f))

    // Symmetric top left & right thumbsticks (signature Wii U layout!)
    drawThumbstick(padX + padW * 0.12f, padY + padH * 0.32f, u * 0.052f, p)
    drawThumbstick(padX + padW * 0.88f, padY + padH * 0.32f, u * 0.052f, p)
    // Lower left D-pad & right ABXY diamond
    drawDPad(padX + padW * 0.12f, padY + padH * 0.66f, u * 0.095f, u * 0.032f, p.recess)
    drawFaceButtonsDiamond(padX + padW * 0.88f, padY + padH * 0.66f, u * 0.038f, u * 0.016f, p.recess, p.accent)

    // Slim pill-rounded Wii U console deck peeking cleanly underneath
    val boxX = ox + u * 0.18f
    val boxY = oy + u * 0.72f
    val boxW = u * 0.64f
    val boxH = u * 0.12f
    drawChassisRect(boxX, boxY, boxW, boxH, u * 0.06f, p, fillColor = p.bodySecondary)
    drawLine(color = p.recess, start = Offset(boxX + boxW * 0.22f, boxY + boxH * 0.50f), end = Offset(boxX + boxW * 0.72f, boxY + boxH * 0.50f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
    drawCircle(color = p.accent, radius = u * 0.016f, center = Offset(boxX + boxW * 0.85f, boxY + boxH * 0.50f))
}

private fun DrawScope.drawSwitch(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // 100% unmistakable Nintendo Switch: center tablet + curved left/right Joy-Con rails
    val x = ox + u * 0.05f
    val y = oy + u * 0.27f
    val w = u * 0.90f
    val h = u * 0.46f
    val joyW = w * 0.18f
    val tabX = x + joyW
    val tabW = w - joyW * 2f
    val cr = u * 0.11f

    // Left Joy-Con (rounded left corners only)
    val leftJc = Path().apply {
        moveTo(tabX, y)
        lineTo(x + cr, y)
        quadraticTo(x, y, x, y + cr)
        lineTo(x, y + h - cr)
        quadraticTo(x, y + h, x + cr, y + h)
        lineTo(tabX, y + h)
        close()
    }
    drawPath(leftJc, color = p.accent.copy(alpha = 0.88f))
    drawPath(leftJc, color = p.outline, style = Stroke(width = p.strokePx))

    // Right Joy-Con (rounded right corners only)
    val rightJc = Path().apply {
        moveTo(tabX + tabW, y)
        lineTo(x + w - cr, y)
        quadraticTo(x + w, y, x + w, y + cr)
        lineTo(x + w, y + h - cr)
        quadraticTo(x + w, y + h, x + w - cr, y + h)
        lineTo(tabX + tabW, y + h)
        close()
    }
    drawPath(rightJc, color = p.bodyTop)
    drawPath(rightJc, color = p.outline, style = Stroke(width = p.strokePx))

    // Center tablet body & bezel-less 16:9 screen
    drawRect(brush = p.bodyBrush(y, y + h), topLeft = Offset(tabX, y), size = Size(tabW, h))
    drawRect(color = p.outline, topLeft = Offset(tabX, y), size = Size(tabW, h), style = Stroke(width = p.strokePx))
    drawScreen(tabX + tabW * 0.06f, y + h * 0.09f, tabW * 0.88f, h * 0.82f, u * 0.02f, p)

    // Left Joy-Con controls: upper stick, lower 4-button directional diamond, - button
    val lx = x + joyW * 0.52f
    drawLine(color = p.recess, start = Offset(lx + joyW * 0.08f, y + h * 0.13f), end = Offset(lx + joyW * 0.30f, y + h * 0.13f), strokeWidth = p.strokePx * 1.2f, cap = StrokeCap.Round)
    drawThumbstick(lx, y + h * 0.32f, u * 0.044f, p)
    drawFaceButtonsDiamond(lx, y + h * 0.65f, u * 0.032f, u * 0.014f, p.recess)

    // Right Joy-Con controls: + button, upper ABXY diamond, lower offset stick, Home circle
    val rx = x + w - joyW * 0.52f
    drawDPad(rx - joyW * 0.16f, y + h * 0.13f, u * 0.036f, u * 0.012f, p.recess)
    drawFaceButtonsDiamond(rx, y + h * 0.32f, u * 0.032f, u * 0.014f, p.recess)
    drawThumbstick(rx, y + h * 0.64f, u * 0.044f, p)
    drawCircle(color = p.recess, radius = u * 0.016f, center = Offset(rx - joyW * 0.12f, y + h * 0.84f))
}

// =============================================================================
// NINTENDO HANDHELDS
// =============================================================================

private fun DrawScope.drawGameBoy(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic DMG-01 brick with the signature dramatically rounded bottom-right corner
    val x = ox + u * 0.22f
    val y = oy + u * 0.07f
    val w = u * 0.56f
    val h = u * 0.86f
    val sm = u * 0.04f
    val bigR = u * 0.16f

    val dmg = Path().apply {
        moveTo(x + sm, y)
        lineTo(x + w - sm, y)
        quadraticTo(x + w, y, x + w, y + sm)
        lineTo(x + w, y + h - bigR)
        quadraticTo(x + w, y + h, x + w - bigR, y + h)
        lineTo(x + sm, y + h)
        quadraticTo(x, y + h, x, y + h - sm)
        lineTo(x, y + sm)
        quadraticTo(x, y, x + sm, y)
        close()
    }
    drawPath(dmg, brush = p.bodyBrush(y, y + h))
    drawPath(dmg, color = p.outline, style = Stroke(width = p.strokePx))

    // Recessed screen lens bezel + dot-matrix LCD + battery LED
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.09f, y + h * 0.08f), size = Size(w * 0.82f, h * 0.39f), cornerRadius = CornerRadius(u * 0.025f, u * 0.025f))
    drawScreen(x + w * 0.20f, y + h * 0.13f, w * 0.60f, h * 0.29f, u * 0.012f, p)
    drawCircle(color = p.accent, radius = u * 0.015f, center = Offset(x + w * 0.145f, y + h * 0.25f))

    // D-pad left, diagonal A/B buttons right
    drawDPad(x + w * 0.25f, y + h * 0.64f, u * 0.145f, u * 0.048f, p.recess)
    drawCircle(color = p.accent, radius = u * 0.043f, center = Offset(x + w * 0.80f, y + h * 0.60f))
    drawCircle(color = p.accent, radius = u * 0.043f, center = Offset(x + w * 0.64f, y + h * 0.67f))

    // Angled Start/Select pills
    drawLine(color = p.recess, start = Offset(x + w * 0.32f, y + h * 0.83f), end = Offset(x + w * 0.44f, y + h * 0.79f), strokeWidth = p.strokePx * 2.2f, cap = StrokeCap.Round)
    drawLine(color = p.recess, start = Offset(x + w * 0.50f, y + h * 0.83f), end = Offset(x + w * 0.62f, y + h * 0.79f), strokeWidth = p.strokePx * 2.2f, cap = StrokeCap.Round)

    // Diagonal speaker slits in bottom-right rounded corner
    for (i in 0..3) {
        val dx = x + w * (0.72f + i * 0.048f)
        drawLine(color = p.recess.copy(alpha = 0.75f), start = Offset(dx, y + h * 0.85f), end = Offset(dx + u * 0.03f, y + h * 0.92f), strokeWidth = p.strokePx * 0.9f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawGameBoyColor(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Slimmer GBC with soft curved bottom silhouette and prominent colored chassis
    val x = ox + u * 0.24f
    val y = oy + u * 0.08f
    val w = u * 0.52f
    val h = u * 0.84f
    val topR = u * 0.045f
    val botR = u * 0.11f

    val gbc = Path().apply {
        moveTo(x + topR, y)
        lineTo(x + w - topR, y)
        quadraticTo(x + w, y, x + w, y + topR)
        lineTo(x + w, y + h - botR)
        quadraticTo(x + w, y + h, x + w - botR, y + h)
        lineTo(x + botR, y + h)
        quadraticTo(x, y + h, x, y + h - botR)
        lineTo(x, y + topR)
        quadraticTo(x, y, x + topR, y)
        close()
    }
    drawPath(gbc, brush = p.bodyBrush(y, y + h))
    drawPath(gbc, color = p.outline, style = Stroke(width = p.strokePx))

    // Screen bezel + TFT square screen + left power LED
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.09f, y + h * 0.07f), size = Size(w * 0.82f, h * 0.42f), cornerRadius = CornerRadius(u * 0.035f, u * 0.035f))
    drawScreen(x + w * 0.19f, y + h * 0.12f, w * 0.62f, h * 0.30f, u * 0.015f, p)
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(x + w * 0.14f, y + h * 0.24f))

    // D-pad & A/B buttons
    drawDPad(x + w * 0.25f, y + h * 0.65f, u * 0.135f, u * 0.045f, p.recess)
    drawCircle(color = p.recess, radius = u * 0.041f, center = Offset(x + w * 0.78f, y + h * 0.61f))
    drawCircle(color = p.recess, radius = u * 0.041f, center = Offset(x + w * 0.63f, y + h * 0.68f))

    // Horizontal Start/Select pills
    drawLine(color = p.recess, start = Offset(x + w * 0.34f, y + h * 0.83f), end = Offset(x + w * 0.45f, y + h * 0.83f), strokeWidth = p.strokePx * 2f, cap = StrokeCap.Round)
    drawLine(color = p.recess, start = Offset(x + w * 0.55f, y + h * 0.83f), end = Offset(x + w * 0.66f, y + h * 0.83f), strokeWidth = p.strokePx * 2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawGba(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // 100% unmistakable AGB-001 organic swooping oval horizontal chassis with curved L/R shoulders
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.50f
    val w = u * 0.88f
    val h = u * 0.52f
    val x = cx - w / 2f
    val y = cy - h / 2f

    // Sculpted GBA silhouette (convex sides, gently pinched top/bottom waist)
    val body = Path().apply {
        moveTo(x + w * 0.14f, y + h * 0.06f)
        quadraticTo(cx, y - h * 0.02f, x + w * 0.86f, y + h * 0.06f)
        cubicTo(x + w * 1.03f, y + h * 0.16f, x + w * 1.03f, y + h * 0.86f, x + w * 0.84f, y + h * 0.94f)
        quadraticTo(cx, y + h * 1.04f, x + w * 0.16f, y + h * 0.94f)
        cubicTo(x - w * 0.03f, y + h * 0.86f, x - w * 0.03f, y + h * 0.16f, x + w * 0.14f, y + h * 0.06f)
        close()
    }
    drawPath(body, brush = p.bodyBrush(y, y + h))
    drawPath(body, color = p.outline, style = Stroke(width = p.strokePx))

    // Curved L & R shoulder bumper accents
    drawLine(color = p.bodySecondary, start = Offset(x + w * 0.08f, y + h * 0.07f), end = Offset(x + w * 0.26f, y + h * 0.03f), strokeWidth = p.strokePx * 2.5f, cap = StrokeCap.Round)
    drawLine(color = p.bodySecondary, start = Offset(x + w * 0.74f, y + h * 0.03f), end = Offset(x + w * 0.92f, y + h * 0.07f), strokeWidth = p.strokePx * 2.5f, cap = StrokeCap.Round)

    // Wide dark bezel + 3:2 center screen
    drawRoundRect(color = p.recess, topLeft = Offset(cx - w * 0.28f, y + h * 0.11f), size = Size(w * 0.56f, h * 0.76f), cornerRadius = CornerRadius(u * 0.045f, u * 0.045f))
    drawScreen(cx - w * 0.23f, y + h * 0.18f, w * 0.46f, h * 0.58f, u * 0.015f, p)
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(cx + w * 0.255f, y + h * 0.22f))

    // Left D-pad + stacked Start/Select dots
    drawDPad(x + w * 0.12f, y + h * 0.40f, u * 0.115f, u * 0.038f, p.recess)
    drawCircle(color = p.recess, radius = u * 0.016f, center = Offset(x + w * 0.16f, y + h * 0.67f))
    drawCircle(color = p.recess, radius = u * 0.016f, center = Offset(x + w * 0.16f, y + h * 0.78f))

    // Right diagonal A/B buttons
    drawCircle(color = p.recess, radius = u * 0.034f, center = Offset(x + w * 0.90f, y + h * 0.36f))
    drawCircle(color = p.recess, radius = u * 0.034f, center = Offset(x + w * 0.81f, y + h * 0.45f))
}

private fun DrawScope.drawNds(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Open Nintendo DS Lite clamshell: matching 4:3 top & bottom screens separated by cylindrical hinge
    val w = u * 0.76f
    val x = ox + (u - w) / 2f
    val topY = oy + u * 0.08f
    val halfH = u * 0.39f
    val hingeY = topY + halfH
    val hingeH = u * 0.055f
    val botY = hingeY + hingeH

    // Upper lid + 4:3 screen + stereo speaker dots
    drawChassisRect(x, topY, w, halfH, u * 0.05f, p)
    drawScreen(x + w * 0.22f, topY + halfH * 0.14f, w * 0.56f, halfH * 0.72f, u * 0.015f, p)
    // Left & right speaker dot clusters
    listOf(x + w * 0.11f, x + w * 0.89f).forEach { sx ->
        drawCircle(color = p.recess, radius = u * 0.011f, center = Offset(sx, topY + halfH * 0.42f))
        drawCircle(color = p.recess, radius = u * 0.011f, center = Offset(sx, topY + halfH * 0.58f))
    }

    // Center cylindrical hinge barrel + green/accent LEDs
    drawChassisRect(x + w * 0.06f, hingeY, w * 0.88f, hingeH, hingeH * 0.5f, p, fillColor = p.bodySecondary)
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(x + w * 0.88f, hingeY + hingeH * 0.5f))

    // Lower deck + matching 4:3 touchscreen + D-pad + ABXY + Start/Select
    drawChassisRect(x, botY, w, halfH, u * 0.05f, p)
    drawScreen(x + w * 0.22f, botY + halfH * 0.14f, w * 0.56f, halfH * 0.72f, u * 0.015f, p)
    drawDPad(x + w * 0.11f, botY + halfH * 0.46f, u * 0.095f, u * 0.032f, p.recess)
    drawFaceButtonsDiamond(x + w * 0.89f, botY + halfH * 0.44f, u * 0.036f, u * 0.015f, p.recess, p.accent)
    drawCircle(color = p.recess, radius = u * 0.013f, center = Offset(x + w * 0.85f, botY + halfH * 0.76f))
    drawCircle(color = p.recess, radius = u * 0.013f, center = Offset(x + w * 0.85f, botY + halfH * 0.86f))
}

private fun DrawScope.drawN3ds(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Open Nintendo 3DS: WIDER 5:3 top 3D screen, 3D slider, Circle Pad above D-pad, Select/Home/Start bar
    val w = u * 0.78f
    val x = ox + (u - w) / 2f
    val topY = oy + u * 0.07f
    val halfH = u * 0.40f
    val hingeY = topY + halfH
    val hingeH = u * 0.05f
    val botY = hingeY + hingeH

    // Upper lid + wider 5:3 screen + top camera + 3D depth slider
    drawChassisRect(x, topY, w, halfH, u * 0.055f, p)
    drawScreen(x + w * 0.14f, topY + halfH * 0.15f, w * 0.72f, halfH * 0.72f, u * 0.016f, p)
    drawCircle(color = p.recess, radius = u * 0.011f, center = Offset(ox + u * 0.50f, topY + halfH * 0.075f))
    drawLine(color = p.accent, start = Offset(x + w * 0.93f, topY + halfH * 0.28f), end = Offset(x + w * 0.93f, topY + halfH * 0.62f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)

    // Center hinge
    drawChassisRect(x + w * 0.05f, hingeY, w * 0.90f, hingeH, hingeH * 0.5f, p, fillColor = p.bodySecondary)

    // Lower deck + narrower 4:3 touchscreen + Circle Pad ABOVE D-pad + ABXY + Select/Home/Start
    drawChassisRect(x, botY, w, halfH, u * 0.055f, p)
    drawScreen(x + w * 0.24f, botY + halfH * 0.12f, w * 0.52f, halfH * 0.65f, u * 0.015f, p)
    // Iconic Circle Pad
    drawThumbstick(x + w * 0.12f, botY + halfH * 0.34f, u * 0.050f, p)
    drawDPad(x + w * 0.12f, botY + halfH * 0.72f, u * 0.082f, u * 0.026f, p.recess)
    drawFaceButtonsDiamond(x + w * 0.88f, botY + halfH * 0.44f, u * 0.036f, u * 0.015f, p.recess, p.accent)
    // Select / Home / Start bar below bottom screen
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.26f, botY + halfH * 0.83f), size = Size(w * 0.48f, halfH * 0.10f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
}

private fun DrawScope.drawVirtualBoy(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic red tabletop stereoscopic visor perched on its splayed twin metal bipod stand
    val visorX = ox + u * 0.18f
    val visorY = oy + u * 0.14f
    val visorW = u * 0.64f
    val visorH = u * 0.38f

    // Splayed twin bipod legs
    val legStroke = p.strokePx * 3.0f
    drawLine(color = p.bodySecondary, start = Offset(ox + u * 0.44f, visorY + visorH - u * 0.02f), end = Offset(ox + u * 0.24f, oy + u * 0.86f), strokeWidth = legStroke, cap = StrokeCap.Round)
    drawLine(color = p.bodySecondary, start = Offset(ox + u * 0.56f, visorY + visorH - u * 0.02f), end = Offset(ox + u * 0.76f, oy + u * 0.86f), strokeWidth = legStroke, cap = StrokeCap.Round)
    // Foot pads
    drawLine(color = p.recess, start = Offset(ox + u * 0.18f, oy + u * 0.87f), end = Offset(ox + u * 0.30f, oy + u * 0.87f), strokeWidth = legStroke, cap = StrokeCap.Round)
    drawLine(color = p.recess, start = Offset(ox + u * 0.70f, oy + u * 0.87f), end = Offset(ox + u * 0.82f, oy + u * 0.87f), strokeWidth = legStroke, cap = StrokeCap.Round)

    // Brushed visor hood
    drawChassisRect(visorX, visorY, visorW, visorH, u * 0.10f, p)
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(visorX + visorW * 0.50f, visorY + visorH * 0.16f))
    // Twin stereoscopic eyepiece cups
    drawRoundRect(color = p.recess, topLeft = Offset(visorX + visorW * 0.14f, visorY + visorH * 0.28f), size = Size(visorW * 0.30f, visorH * 0.46f), cornerRadius = CornerRadius(u * 0.05f, u * 0.05f))
    drawRoundRect(color = p.recess, topLeft = Offset(visorX + visorW * 0.56f, visorY + visorH * 0.28f), size = Size(visorW * 0.30f, visorH * 0.46f), cornerRadius = CornerRadius(u * 0.05f, u * 0.05f))
}

private fun DrawScope.drawPokeMini(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val x = ox + u * 0.28f
    val y = oy + u * 0.14f
    val w = u * 0.44f
    val h = u * 0.72f
    drawChassisRect(x, y, w, h, u * 0.12f, p)
    drawScreen(x + w * 0.18f, y + h * 0.14f, w * 0.64f, h * 0.34f, u * 0.025f, p)
    drawDPad(x + w * 0.28f, y + h * 0.68f, u * 0.105f, u * 0.036f, p.recess)
    drawCircle(color = p.accent, radius = u * 0.032f, center = Offset(x + w * 0.76f, y + h * 0.64f))
    drawCircle(color = p.recess, radius = u * 0.028f, center = Offset(x + w * 0.62f, y + h * 0.73f))
}

// =============================================================================
// SONY PLAYSTATION FAMILY
// =============================================================================

private fun DrawScope.drawPs1(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // 100% unmistakable top-down flat PS1 box with giant central CD lid, circular side buttons & front port bays
    val x = ox + u * 0.10f
    val y = oy + u * 0.17f
    val w = u * 0.80f
    val h = u * 0.66f
    drawChassisRect(x, y, w, h, u * 0.04f, p)

    // Prominent giant centered circular CD lid
    val cx = ox + u * 0.50f
    val cy = y + h * 0.46f
    drawDiscLid(cx, cy, u * 0.23f, p, withCenterJewel = true)

    // Left circular POWER & small RESET buttons; right circular OPEN button
    drawCircle(color = p.recess, radius = u * 0.044f, center = Offset(x + w * 0.14f, y + h * 0.62f))
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(x + w * 0.14f, y + h * 0.48f))
    drawCircle(color = p.recess, radius = u * 0.024f, center = Offset(x + w * 0.14f, y + h * 0.34f))
    drawCircle(color = p.recess, radius = u * 0.044f, center = Offset(x + w * 0.86f, y + h * 0.62f))

    // Twin front controller + memory card port bays along bottom edge
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.16f, y + h * 0.82f), size = Size(w * 0.28f, h * 0.12f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.56f, y + h * 0.82f), size = Size(w * 0.28f, h * 0.12f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
}

private fun DrawScope.drawPs2(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic Fat PS2 stepped two-tier asymmetric slab with ribbed cooling louvers & blue/green LEDs
    val x = ox + u * 0.08f
    val y = oy + u * 0.24f
    val w = u * 0.84f
    val upperH = u * 0.31f
    val lowerH = u * 0.21f

    // Narrower recessed lower tier
    drawChassisRect(x + w * 0.06f, y + upperH - u * 0.02f, w * 0.88f, lowerH, u * 0.02f, p, fillColor = p.bodySecondary)
    // Wider upper monolith slab
    drawChassisRect(x, y, w, upperH, u * 0.025f, p)

    // Left ribbed horizontal louver vents
    drawVentLines(x + w * 0.05f, y + upperH * 0.22f, w * 0.42f, upperH * 0.56f, 5, true, p.recess, p.strokePx * 1.15f)
    // Right sleek optical DVD tray
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.52f, y + upperH * 0.22f), size = Size(w * 0.42f, upperH * 0.34f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    // Iconic tiny glowing Eject & Power LEDs
    drawRect(color = p.accent, topLeft = Offset(x + w * 0.84f, y + upperH * 0.68f), size = Size(u * 0.032f, u * 0.018f))
    drawRect(color = p.accent.copy(alpha = 0.65f), topLeft = Offset(x + w * 0.90f, y + upperH * 0.68f), size = Size(u * 0.032f, u * 0.018f))

    // Twin controller & memory card slots in recessed lower tier
    val lowY = y + upperH + lowerH * 0.28f
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.14f, lowY), size = Size(w * 0.26f, lowerH * 0.42f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.46f, lowY), size = Size(w * 0.26f, lowerH * 0.42f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
}

private fun DrawScope.drawPs3(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic Fat PS3 convex domed arch silhouette with horizontal chrome accent bar & slot-loading Blu-ray
    val x = ox + u * 0.08f
    val baseY = oy + u * 0.69f
    val w = u * 0.84f

    // Lower flat rectangular base
    drawChassisRect(x + w * 0.04f, baseY - u * 0.14f, w * 0.92f, u * 0.15f, u * 0.025f, p, fillColor = p.bodySecondary)

    // Signature convex domed top shell
    val dome = Path().apply {
        moveTo(x, baseY - u * 0.10f)
        cubicTo(
            x + w * 0.14f, oy + u * 0.24f,
            x + w * 0.86f, oy + u * 0.24f,
            x + w, baseY - u * 0.10f
        )
        close()
    }
    drawPath(dome, brush = p.bodyBrush(oy + u * 0.24f, baseY - u * 0.10f))
    drawPath(dome, color = p.outline, style = Stroke(width = p.strokePx))

    // Chrome trim strip + slot-loading disc slit + touch LEDs
    drawLine(color = p.accent, start = Offset(x + w * 0.06f, baseY - u * 0.11f), end = Offset(x + w * 0.94f, baseY - u * 0.11f), strokeWidth = p.strokePx * 1.5f)
    drawLine(color = p.recess, start = Offset(x + w * 0.20f, baseY - u * 0.055f), end = Offset(x + w * 0.72f, baseY - u * 0.055f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(x + w * 0.84f, baseY - u * 0.055f))
    drawCircle(color = p.accent.copy(alpha = 0.65f), radius = u * 0.014f, center = Offset(x + w * 0.90f, baseY - u * 0.055f))
}

private fun DrawScope.drawPsp(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek pill-ended horizontal widescreen PSP-1000/3000 with single left analog nub & bottom function strip
    val x = ox + u * 0.06f
    val y = oy + u * 0.27f
    val w = u * 0.88f
    val h = u * 0.46f
    drawChassisRect(x, y, w, h, h * 0.48f, p)

    // Wide 16:9 glossy center screen
    drawScreen(x + w * 0.22f, y + h * 0.14f, w * 0.56f, h * 0.66f, u * 0.018f, p)

    // Left segmented PlayStation D-pad + iconic single lower-left analog nub
    drawDPad(x + w * 0.12f, y + h * 0.36f, u * 0.095f, u * 0.032f, p.recess)
    drawThumbstick(x + w * 0.125f, y + h * 0.69f, u * 0.034f, p)

    // Right PlayStation 4-button diamond
    drawFaceButtonsDiamond(x + w * 0.88f, y + h * 0.44f, u * 0.038f, u * 0.016f, p.recess, p.accent)

    // Bottom horizontal function bar (Home, Vol, Select, Start)
    drawLine(color = p.recess, start = Offset(x + w * 0.28f, y + h * 0.88f), end = Offset(x + w * 0.72f, y + h * 0.88f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPsVita(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek elongated oval PS Vita PCH-1000 with DUAL symmetrical thumbsticks + large OLED screen
    val x = ox + u * 0.05f
    val y = oy + u * 0.26f
    val w = u * 0.90f
    val h = u * 0.48f
    drawChassisRect(x, y, w, h, h * 0.50f, p)

    // Large edge-to-edge 5" OLED screen
    drawScreen(x + w * 0.23f, y + h * 0.14f, w * 0.54f, h * 0.72f, u * 0.022f, p)

    // Left D-pad + prominent left circular thumbstick + oval PS button
    drawDPad(x + w * 0.12f, y + h * 0.32f, u * 0.088f, u * 0.028f, p.recess)
    drawThumbstick(x + w * 0.14f, y + h * 0.64f, u * 0.042f, p)
    drawCircle(color = p.accent, radius = u * 0.014f, center = Offset(x + w * 0.18f, y + h * 0.83f))

    // Right face buttons + matching right circular thumbstick + angled Select/Start
    drawFaceButtonsDiamond(x + w * 0.88f, y + h * 0.32f, u * 0.034f, u * 0.014f, p.recess, p.accent)
    drawThumbstick(x + w * 0.86f, y + h * 0.64f, u * 0.042f, p)
    drawLine(color = p.recess, start = Offset(x + w * 0.80f, y + h * 0.83f), end = Offset(x + w * 0.86f, y + h * 0.81f), strokeWidth = p.strokePx * 1.5f, cap = StrokeCap.Round)
}

// =============================================================================
// SEGA FAMILY
// =============================================================================

private fun DrawScope.drawGenesis(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // 100% unmistakable Sega Genesis Model 1 with iconic large right-center circular ring & top cartridge slot
    val x = ox + u * 0.08f
    val y = oy + u * 0.18f
    val w = u * 0.84f
    val h = u * 0.64f
    drawChassisRect(x, y, w, h, u * 0.045f, p)

    // Upper-left diagonal ribbed vent deck
    drawVentLines(x + w * 0.07f, y + h * 0.12f, w * 0.25f, h * 0.26f, 4, true, p.recess, p.strokePx * 1.0f)

    // Large iconic circular ring centered slightly right
    val ringCx = x + w * 0.56f
    val ringCy = y + h * 0.45f
    val ringR = u * 0.22f
    drawCircle(color = p.recess, radius = ringR, center = Offset(ringCx, ringCy), style = Stroke(width = p.strokePx * 1.8f))
    drawCircle(color = p.accent.copy(alpha = 0.65f), radius = ringR * 0.82f, center = Offset(ringCx, ringCy), style = Stroke(width = p.strokePx * 0.9f))

    // Wide central cartridge slot cutting across top of the circle
    drawRoundRect(
        color = p.recess,
        topLeft = Offset(ringCx - w * 0.21f, y + h * 0.25f),
        size = Size(w * 0.42f, h * 0.14f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )

    // Left volume slider + right POWER slider & RESET button
    drawLine(color = p.recess, start = Offset(x + w * 0.12f, y + h * 0.62f), end = Offset(x + w * 0.12f, y + h * 0.82f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.22f, y + h * 0.66f), size = Size(w * 0.13f, h * 0.11f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawCircle(color = p.accent, radius = u * 0.017f, center = Offset(x + w * 0.28f, y + h * 0.56f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.78f, y + h * 0.68f), size = Size(w * 0.10f, h * 0.11f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
}

private fun DrawScope.drawSegaCd(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Genesis Model 2 docked seamlessly into the wider Sega CD Model 2 side-car unit
    val x = ox + u * 0.06f
    val y = oy + u * 0.24f
    val w = u * 0.88f
    val h = u * 0.52f

    // Right curved Sega CD side-car unit
    drawChassisRect(x + w * 0.42f, y + h * 0.08f, w * 0.58f, h * 0.86f, u * 0.06f, p, fillColor = p.bodySecondary)
    drawDiscLid(x + w * 0.72f, y + h * 0.50f, u * 0.17f, p)
    drawCircle(color = p.accent, radius = u * 0.015f, center = Offset(x + w * 0.88f, y + h * 0.78f))

    // Left compact Genesis Model 2 unit
    drawChassisRect(x, y, w * 0.48f, h, u * 0.045f, p)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.08f, y + h * 0.20f), size = Size(w * 0.32f, h * 0.16f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawCircle(color = p.accent, radius = u * 0.022f, center = Offset(x + w * 0.14f, y + h * 0.72f))
    drawCircle(color = p.recess, radius = u * 0.022f, center = Offset(x + w * 0.28f, y + h * 0.72f))
}

private fun DrawScope.drawSega32x(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Genesis base crowned by the unmistakable bulbous 32X "mushroom" booster tower
    val baseX = ox + u * 0.10f
    val baseY = oy + u * 0.52f
    val baseW = u * 0.80f
    val baseH = u * 0.30f
    drawChassisRect(baseX, baseY, baseW, baseH, u * 0.04f, p, fillColor = p.bodySecondary)
    drawRoundRect(color = p.recess, topLeft = Offset(baseX + baseW * 0.14f, baseY + baseH * 0.46f), size = Size(baseW * 0.20f, baseH * 0.26f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(color = p.recess, topLeft = Offset(baseX + baseW * 0.66f, baseY + baseH * 0.46f), size = Size(baseW * 0.20f, baseH * 0.26f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))

    // Iconic bulbous 32X tower plugged into top
    val neckX = ox + u * 0.34f
    drawChassisRect(neckX, oy + u * 0.40f, u * 0.32f, u * 0.16f, u * 0.02f, p)
    drawChassisRect(ox + u * 0.22f, oy + u * 0.16f, u * 0.56f, u * 0.28f, u * 0.11f, p)
    // Top 32X cartridge slot + accent badge
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.32f, oy + u * 0.24f), size = Size(u * 0.36f, u * 0.075f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawLine(color = p.accent, start = Offset(ox + u * 0.38f, oy + u * 0.37f), end = Offset(ox + u * 0.62f, oy + u * 0.37f), strokeWidth = p.strokePx * 1.5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSaturn(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic sculpted Sega Saturn with prominent raised flanking ridges & central circular CD lid
    val x = ox + u * 0.08f
    val y = oy + u * 0.18f
    val w = u * 0.84f
    val h = u * 0.64f
    drawChassisRect(x, y, w, h, u * 0.05f, p)

    // Left & right raised sculpted wing lines
    drawLine(color = p.recess, start = Offset(x + w * 0.22f, y + h * 0.06f), end = Offset(x + w * 0.22f, y + h * 0.78f), strokeWidth = p.strokePx * 1.2f)
    drawLine(color = p.recess, start = Offset(x + w * 0.78f, y + h * 0.06f), end = Offset(x + w * 0.78f, y + h * 0.78f), strokeWidth = p.strokePx * 1.2f)

    // Central circular CD lid
    drawDiscLid(ox + u * 0.50f, y + h * 0.43f, u * 0.20f, p)

    // Left oval POWER & RESET buttons; right vent louvers
    drawOval(color = p.recess, topLeft = Offset(x + w * 0.06f, y + h * 0.56f), size = Size(w * 0.11f, h * 0.14f))
    drawOval(color = p.recess, topLeft = Offset(x + w * 0.06f, y + h * 0.38f), size = Size(w * 0.11f, h * 0.12f))
    drawCircle(color = p.accent, radius = u * 0.015f, center = Offset(x + w * 0.115f, y + h * 0.26f))
    drawVentLines(x + w * 0.83f, y + h * 0.24f, w * 0.10f, h * 0.44f, 5, true, p.recess, p.strokePx * 0.9f)

    // Twin front controller ports
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.25f, y + h * 0.83f), size = Size(w * 0.20f, h * 0.10f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.55f, y + h * 0.83f), size = Size(w * 0.20f, h * 0.10f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
}

private fun DrawScope.drawDreamcast(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // 100% unmistakable rounded square white Dreamcast: large circular lid, front orange triangle LED, 4 circular ports
    val x = ox + u * 0.13f
    val y = oy + u * 0.14f
    val s = u * 0.74f
    drawChassisRect(x, y, s, s, u * 0.09f, p)

    // Large centered circular CD lid
    val cx = ox + u * 0.50f
    drawDiscLid(cx, y + s * 0.42f, u * 0.22f, p, withCenterJewel = false)

    // Signature Dreamcast orange/accent triangular LED notch at front-center
    val tri = Path().apply {
        moveTo(cx, y + s * 0.73f)
        lineTo(cx - u * 0.036f, y + s * 0.65f)
        lineTo(cx + u * 0.036f, y + s * 0.65f)
        close()
    }
    drawPath(tri, color = p.accent)

    // Left POWER & right OPEN curved buttons flanking the front
    drawOval(color = p.recess, topLeft = Offset(x + s * 0.09f, y + s * 0.57f), size = Size(s * 0.14f, s * 0.11f))
    drawOval(color = p.recess, topLeft = Offset(x + s * 0.77f, y + s * 0.57f), size = Size(s * 0.14f, s * 0.11f))

    // Iconic 4 circular front controller ports across recessed bottom bezel
    val portY = y + s * 0.86f
    listOf(0.20f, 0.40f, 0.60f, 0.80f).forEach { frac ->
        drawCircle(color = p.recess, radius = u * 0.038f, center = Offset(x + s * frac, portY))
    }
}

private fun DrawScope.drawMasterSystem(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Angular 80s geometric Sega Master System Model 1 wedge with red accent stripe & card slot
    val x = ox + u * 0.08f
    val y = oy + u * 0.24f
    val w = u * 0.84f
    val h = u * 0.50f
    drawChassisRect(x, y, w, h, u * 0.025f, p)

    // Left recessed cartridge well
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.07f, y + h * 0.18f), size = Size(w * 0.42f, h * 0.34f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    // Right bold red/accent geometric bezel & Sega Card slot
    drawLine(color = p.accent, start = Offset(x + w * 0.54f, y + h * 0.16f), end = Offset(x + w * 0.93f, y + h * 0.16f), strokeWidth = p.strokePx * 2.0f)
    drawLine(color = p.accent, start = Offset(x + w * 0.54f, y + h * 0.50f), end = Offset(x + w * 0.93f, y + h * 0.50f), strokeWidth = p.strokePx * 1.4f)
    // Front Sega Card slit + Pause/Reset buttons
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.56f, y + h * 0.68f), size = Size(w * 0.32f, h * 0.13f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.12f, y + h * 0.68f), size = Size(w * 0.12f, h * 0.14f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.28f, y + h * 0.68f), size = Size(w * 0.12f, h * 0.14f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
}

private fun DrawScope.drawSg1000(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val x = ox + u * 0.10f
    val y = oy + u * 0.26f
    val w = u * 0.80f
    val h = u * 0.46f
    drawChassisRect(x, y, w, h, u * 0.035f, p)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.18f, y + h * 0.18f), size = Size(w * 0.64f, h * 0.22f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawLine(color = p.accent, start = Offset(x + w * 0.06f, y + h * 0.64f), end = Offset(x + w * 0.94f, y + h * 0.64f), strokeWidth = p.strokePx * 2.0f)
}

private fun DrawScope.drawGameGear(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Chunky curved horizontal Sega Game Gear brick with oval screen bezel, circular pad & angled Start/1/2
    val x = ox + u * 0.06f
    val y = oy + u * 0.23f
    val w = u * 0.88f
    val h = u * 0.54f
    val cx = ox + u * 0.50f

    val gg = Path().apply {
        moveTo(x + w * 0.14f, y + h * 0.05f)
        quadraticTo(cx, y - h * 0.06f, x + w * 0.86f, y + h * 0.05f)
        cubicTo(x + w * 1.03f, y + h * 0.15f, x + w * 1.03f, y + h * 0.85f, x + w * 0.86f, y + h * 0.95f)
        quadraticTo(cx, y + h * 1.06f, x + w * 0.14f, y + h * 0.95f)
        cubicTo(x - w * 0.03f, y + h * 0.85f, x - w * 0.03f, y + h * 0.15f, x + w * 0.14f, y + h * 0.05f)
        close()
    }
    drawPath(gg, brush = p.bodyBrush(y, y + h))
    drawPath(gg, color = p.outline, style = Stroke(width = p.strokePx))

    // Recessed curved center lens bezel + 4:3 backlit screen
    drawRoundRect(color = p.recess, topLeft = Offset(cx - w * 0.25f, y + h * 0.14f), size = Size(w * 0.50f, h * 0.72f), cornerRadius = CornerRadius(u * 0.07f, u * 0.07f))
    drawScreen(cx - w * 0.20f, y + h * 0.22f, w * 0.40f, h * 0.54f, u * 0.015f, p)

    // Left circular 8-way Sega pad
    drawCircle(color = p.recess, radius = u * 0.078f, center = Offset(x + w * 0.13f, y + h * 0.50f))
    drawDPad(x + w * 0.13f, y + h * 0.50f, u * 0.11f, u * 0.034f, p.bodySecondary)

    // Right oval blue/accent START button + twin diagonal 1 & 2 buttons
    drawRoundRect(color = p.accent, topLeft = Offset(x + w * 0.80f, y + h * 0.22f), size = Size(u * 0.068f, u * 0.034f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawCircle(color = p.recess, radius = u * 0.036f, center = Offset(x + w * 0.90f, y + h * 0.52f))
    drawCircle(color = p.recess, radius = u * 0.036f, center = Offset(x + w * 0.81f, y + h * 0.62f))
}

// =============================================================================
// MICROSOFT XBOX FAMILY
// =============================================================================

private fun DrawScope.drawXbox(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Original Xbox: heavy slab stamped with bold giant X across top + glowing central green jewel + 4 front ports
    val x = ox + u * 0.08f
    val y = oy + u * 0.19f
    val w = u * 0.84f
    val h = u * 0.62f
    drawChassisRect(x, y, w, h, u * 0.04f, p)

    // Signature giant recessed X across top surface
    val xStroke = p.strokePx * 3.8f
    drawLine(color = p.recess, start = Offset(x + w * 0.08f, y + h * 0.08f), end = Offset(x + w * 0.92f, y + h * 0.72f), strokeWidth = xStroke, cap = StrokeCap.Round)
    drawLine(color = p.recess, start = Offset(x + w * 0.92f, y + h * 0.08f), end = Offset(x + w * 0.08f, y + h * 0.72f), strokeWidth = xStroke, cap = StrokeCap.Round)

    // Center circular Xbox jewel
    val cx = ox + u * 0.50f
    val jCy = y + h * 0.40f
    drawCircle(color = p.recess, radius = u * 0.095f, center = Offset(cx, jCy))
    drawCircle(color = p.accent, radius = u * 0.068f, center = Offset(cx, jCy))

    // Lower front faceplate: DVD tray (left) + 4 controller ports (right)
    val fY = y + h * 0.77f
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.08f, fY), size = Size(w * 0.34f, h * 0.14f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    listOf(0.50f, 0.62f, 0.74f, 0.86f).forEach { frac ->
        drawRoundRect(color = p.recess, topLeft = Offset(x + w * frac, fY), size = Size(w * 0.085f, h * 0.14f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    }
}

private fun DrawScope.drawXbox360(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // 100% unmistakable vertical concave "hourglass" Xbox 360 tower with glowing Ring of Light
    val cx = ox + u * 0.50f
    val topY = oy + u * 0.08f
    val botY = oy + u * 0.92f
    val topHalfW = u * 0.21f
    val waistHalfW = u * 0.165f

    // Concave hourglass body
    val body = Path().apply {
        moveTo(cx - topHalfW, topY)
        lineTo(cx + topHalfW, topY)
        quadraticTo(cx + waistHalfW, oy + u * 0.50f, cx + topHalfW, botY)
        lineTo(cx - topHalfW, botY)
        quadraticTo(cx - waistHalfW, oy + u * 0.50f, cx - topHalfW, topY)
        close()
    }
    drawPath(body, brush = p.bodyBrush(topY, botY))
    drawPath(body, color = p.outline, style = Stroke(width = p.strokePx, join = StrokeJoin.Round))

    // Top hard drive module seam
    drawLine(color = p.recess, start = Offset(cx - topHalfW * 0.95f, topY + u * 0.075f), end = Offset(cx + topHalfW * 0.95f, topY + u * 0.075f), strokeWidth = p.strokePx * 1.1f)

    // Vertical optical disc tray on upper face
    drawRoundRect(
        color = p.bodySecondary,
        topLeft = Offset(cx - u * 0.055f, topY + u * 0.14f),
        size = Size(u * 0.11f, u * 0.34f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawLine(color = p.recess, start = Offset(cx - u * 0.055f, topY + u * 0.14f), end = Offset(cx - u * 0.055f, topY + u * 0.48f), strokeWidth = p.strokePx)

    // Iconic glowing Ring of Light power button
    val rolY = oy + u * 0.67f
    drawCircle(color = p.recess, radius = u * 0.072f, center = Offset(cx, rolY))
    drawCircle(color = p.accent, radius = u * 0.055f, center = Offset(cx, rolY), style = Stroke(width = p.strokePx * 1.9f))
    drawCircle(color = p.bodyTop, radius = u * 0.026f, center = Offset(cx, rolY))

    // Lower twin memory unit flaps
    drawRoundRect(color = p.recess, topLeft = Offset(cx - u * 0.12f, oy + u * 0.80f), size = Size(u * 0.10f, u * 0.045f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(cx + u * 0.02f, oy + u * 0.80f), size = Size(u * 0.10f, u * 0.045f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
}

// =============================================================================
// ATARI FAMILY
// =============================================================================

private fun DrawScope.drawAtari2600(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic Atari 2600 "Woody": wide sloped wedge with full-width ribbed top deck, central cart slot, metallic switches & woodgrain bar
    val topY = oy + u * 0.22f
    val botY = oy + u * 0.78f
    val wedge = Path().apply {
        moveTo(ox + u * 0.12f, topY)
        lineTo(ox + u * 0.88f, topY)
        lineTo(ox + u * 0.94f, botY)
        lineTo(ox + u * 0.06f, botY)
        close()
    }
    drawPath(wedge, brush = p.bodyBrush(topY, botY))
    drawPath(wedge, color = p.outline, style = Stroke(width = p.strokePx, join = StrokeJoin.Round))

    // Horizontal ribbed vent slats across upper deck
    drawVentLines(ox + u * 0.15f, topY + u * 0.05f, u * 0.70f, u * 0.20f, 5, true, p.recess, p.strokePx * 1.15f)
    // Center cartridge slot cutting through slats
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.34f, topY + u * 0.10f), size = Size(u * 0.32f, u * 0.095f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))

    // Iconic metallic toggle switch row (6 switches)
    val swY = topY + u * 0.30f
    listOf(0.18f, 0.28f, 0.38f, 0.62f, 0.72f, 0.82f).forEach { frac ->
        drawRoundRect(
            color = p.recess,
            topLeft = Offset(ox + u * frac - u * 0.018f, swY),
            size = Size(u * 0.036f, u * 0.09f),
            cornerRadius = CornerRadius(u * 0.01f, u * 0.01f)
        )
    }

    // Iconic front woodgrain accent fascia strip
    drawRoundRect(
        color = p.accent.copy(alpha = 0.85f),
        topLeft = Offset(ox + u * 0.10f, botY - u * 0.125f),
        size = Size(u * 0.80f, u * 0.095f),
        cornerRadius = CornerRadius(u * 0.015f, u * 0.015f)
    )
}

private fun DrawScope.drawAtari5200(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val x = ox + u * 0.07f
    val y = oy + u * 0.24f
    val w = u * 0.86f
    val h = u * 0.52f
    drawChassisRect(x, y, w, h, u * 0.04f, p)
    drawLine(color = p.accent, start = Offset(x + w * 0.04f, y + h * 0.44f), end = Offset(x + w * 0.96f, y + h * 0.44f), strokeWidth = p.strokePx * 2.2f)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.34f, y + h * 0.54f), size = Size(w * 0.32f, h * 0.16f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawVentLines(x + w * 0.10f, y + h * 0.12f, w * 0.80f, h * 0.20f, 3, true, p.recess, p.strokePx)
}

private fun DrawScope.drawAtari7800(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek angular Atari 7800 wedge bisected by full-width brushed metal strip & rainbow accent
    val topY = oy + u * 0.24f
    val botY = oy + u * 0.76f
    val body = Path().apply {
        moveTo(ox + u * 0.11f, topY)
        lineTo(ox + u * 0.89f, topY)
        lineTo(ox + u * 0.93f, botY)
        lineTo(ox + u * 0.07f, botY)
        close()
    }
    drawPath(body, brush = p.bodyBrush(topY, botY))
    drawPath(body, color = p.outline, style = Stroke(width = p.strokePx))

    // Upper ribbed deck + cart slot
    drawVentLines(ox + u * 0.14f, topY + u * 0.05f, u * 0.72f, u * 0.15f, 4, true, p.recess, p.strokePx)
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.35f, topY + u * 0.08f), size = Size(u * 0.30f, u * 0.09f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))

    // Signature full-width metallic horizontal band + rainbow/accent bar
    drawRect(color = p.bodySecondary, topLeft = Offset(ox + u * 0.095f, oy + u * 0.48f), size = Size(u * 0.81f, u * 0.095f))
    drawLine(color = p.accent, start = Offset(ox + u * 0.10f, oy + u * 0.575f), end = Offset(ox + u * 0.90f, oy + u * 0.575f), strokeWidth = p.strokePx * 1.8f)

    // 4 slim rectangular front buttons
    listOf(0.24f, 0.41f, 0.59f, 0.76f).forEach { frac ->
        drawRoundRect(color = p.recess, topLeft = Offset(ox + u * frac - u * 0.04f, oy + u * 0.64f), size = Size(u * 0.08f, u * 0.045f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    }
}

private fun DrawScope.drawAtariLynx(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Long symmetrical ambidextrous Atari Lynx handheld with dual top/bottom A+B button pairs
    val x = ox + u * 0.05f
    val y = oy + u * 0.30f
    val w = u * 0.90f
    val h = u * 0.40f
    drawChassisRect(x, y, w, h, u * 0.09f, p)

    // Center LCD screen
    drawScreen(ox + u * 0.32f, y + h * 0.17f, u * 0.36f, h * 0.66f, u * 0.018f, p)
    // Left D-pad
    drawDPad(x + w * 0.12f, y + h * 0.50f, u * 0.11f, u * 0.036f, p.recess)
    // Ambidextrous right controls: upper pair AND lower pair of A/B buttons!
    drawCircle(color = p.recess, radius = u * 0.025f, center = Offset(x + w * 0.83f, y + h * 0.27f))
    drawCircle(color = p.accent, radius = u * 0.025f, center = Offset(x + w * 0.91f, y + h * 0.27f))
    drawCircle(color = p.recess, radius = u * 0.025f, center = Offset(x + w * 0.83f, y + h * 0.73f))
    drawCircle(color = p.accent, radius = u * 0.025f, center = Offset(x + w * 0.91f, y + h * 0.73f))
}

private fun DrawScope.drawAtariJaguar(ox: Float, oy: Float, u: Float, p: SilhouettePalette, withCd: Boolean) {
    // Sculpted winged Atari Jaguar chassis (+ optional domed Jaguar CD add-on)
    val baseY = if (withCd) oy + u * 0.44f else oy + u * 0.26f
    val h = if (withCd) u * 0.38f else u * 0.48f
    val x = ox + u * 0.08f
    val w = u * 0.84f

    drawChassisRect(x, baseY, w, h, u * 0.11f, p)
    // Raised center spine
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.24f, baseY + h * 0.12f), size = Size(w * 0.52f, h * 0.62f), cornerRadius = CornerRadius(u * 0.04f, u * 0.04f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.32f, baseY + h * 0.26f), size = Size(w * 0.36f, h * 0.20f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawCircle(color = p.accent, radius = u * 0.022f, center = Offset(x + w * 0.16f, baseY + h * 0.64f))

    if (withCd) {
        // Domed Jaguar CD unit mounted atop cartridge bay
        drawChassisRect(ox + u * 0.26f, oy + u * 0.15f, u * 0.48f, u * 0.33f, u * 0.14f, p)
        drawDiscLid(ox + u * 0.50f, oy + u * 0.31f, u * 0.115f, p)
    }
}

// =============================================================================
// SNK, BANDAI & NEC
// =============================================================================

private fun DrawScope.drawNeoGeo(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek wide Neo Geo AES luxury console with prominent wide arched cartridge bay & gold accent bar
    val x = ox + u * 0.06f
    val y = oy + u * 0.22f
    val w = u * 0.88f
    val h = u * 0.54f
    drawChassisRect(x, y, w, h, u * 0.07f, p)

    // Wide raised arched cartridge slot
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.18f, y + h * 0.12f), size = Size(w * 0.64f, h * 0.32f), cornerRadius = CornerRadius(u * 0.04f, u * 0.04f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.24f, y + h * 0.20f), size = Size(w * 0.52f, h * 0.16f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))

    // Gold/accent Neo Geo front trim bar
    drawLine(color = p.accent, start = Offset(x + w * 0.22f, y + h * 0.58f), end = Offset(x + w * 0.78f, y + h * 0.58f), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)

    // Front Memory Card slot + twin wide DB-15 arcade controller ports
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.10f, y + h * 0.74f), size = Size(w * 0.18f, h * 0.11f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.36f, y + h * 0.72f), size = Size(w * 0.22f, h * 0.15f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.64f, y + h * 0.72f), size = Size(w * 0.22f, h * 0.15f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
}

private fun DrawScope.drawNeoGeoCd(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val x = ox + u * 0.10f
    val y = oy + u * 0.19f
    val w = u * 0.80f
    val h = u * 0.62f
    drawChassisRect(x, y, w, h, u * 0.08f, p)
    drawDiscLid(ox + u * 0.50f, y + h * 0.44f, u * 0.21f, p, withCenterJewel = true)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.18f, y + h * 0.80f), size = Size(w * 0.25f, h * 0.11f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.57f, y + h * 0.80f), size = Size(w * 0.25f, h * 0.11f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
}

private fun DrawScope.drawNeoGeoPocket(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Compact curved horizontal NGPC with unmistakable clicky circular microswitch thumbstick on left
    val x = ox + u * 0.08f
    val y = oy + u * 0.25f
    val w = u * 0.84f
    val h = u * 0.50f
    drawChassisRect(x, y, w, h, u * 0.14f, p)
    drawScreen(ox + u * 0.30f, y + h * 0.16f, u * 0.40f, h * 0.66f, u * 0.02f, p)
    // Signature circular microswitch click-stick
    drawThumbstick(x + w * 0.15f, y + h * 0.50f, u * 0.068f, p)
    // Right diagonal A/B buttons + Option button
    drawCircle(color = p.accent, radius = u * 0.036f, center = Offset(x + w * 0.88f, y + h * 0.44f))
    drawCircle(color = p.recess, radius = u * 0.036f, center = Offset(x + w * 0.78f, y + h * 0.57f))
}

private fun DrawScope.drawWonderSwan(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Slim rectangular WonderSwan with dual 4-button directional clusters (X1-X4, Y1-Y4) on left
    val x = ox + u * 0.07f
    val y = oy + u * 0.27f
    val w = u * 0.86f
    val h = u * 0.46f
    drawChassisRect(x, y, w, h, u * 0.07f, p)
    drawScreen(ox + u * 0.32f, y + h * 0.16f, u * 0.40f, h * 0.60f, u * 0.016f, p)
    // Upper Y1-Y4 & lower X1-X4 directional clusters on left
    drawFaceButtonsDiamond(x + w * 0.15f, y + h * 0.30f, u * 0.028f, u * 0.013f, p.recess)
    drawFaceButtonsDiamond(x + w * 0.15f, y + h * 0.68f, u * 0.028f, u * 0.013f, p.recess)
    // Right A & B buttons
    drawCircle(color = p.accent, radius = u * 0.032f, center = Offset(x + w * 0.87f, y + h * 0.34f))
    drawCircle(color = p.recess, radius = u * 0.032f, center = Offset(x + w * 0.87f, y + h * 0.58f))
    // Bottom Start / Sound / Power strip
    drawLine(color = p.recess, start = Offset(x + w * 0.34f, y + h * 0.87f), end = Offset(x + w * 0.66f, y + h * 0.87f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPcEngine(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic compact NEC TurboGrafx-16 / PC Engine stepped deck with front HuCard slot & rear ribbed vents
    val x = ox + u * 0.12f
    val y = oy + u * 0.18f
    val w = u * 0.76f
    val h = u * 0.64f
    // Upper rear ribbed hood
    drawChassisRect(x, y, w, h * 0.54f, u * 0.04f, p, fillColor = p.bodySecondary)
    drawVentLines(x + w * 0.10f, y + h * 0.10f, w * 0.80f, h * 0.30f, 5, true, p.recess, p.strokePx * 1.0f)
    // Lower sleek front deck with HuCard slot
    drawChassisRect(x, y + h * 0.44f, w, h * 0.56f, u * 0.04f, p)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.18f, y + h * 0.60f), size = Size(w * 0.54f, h * 0.11f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawLine(color = p.accent, start = Offset(x + w * 0.18f, y + h * 0.78f), end = Offset(x + w * 0.72f, y + h * 0.78f), strokeWidth = p.strokePx * 1.6f, cap = StrokeCap.Round)
    // Single DIN controller port on right front
    drawCircle(color = p.recess, radius = u * 0.042f, center = Offset(x + w * 0.84f, y + h * 0.72f))
}

private fun DrawScope.drawTgCd(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // TurboDuo / TurboGrafx-CD integrated horizontal console: left CD lid + right HuCard slot
    val x = ox + u * 0.07f
    val y = oy + u * 0.22f
    val w = u * 0.86f
    val h = u * 0.56f
    drawChassisRect(x, y, w, h, u * 0.06f, p)
    drawDiscLid(x + w * 0.32f, y + h * 0.50f, u * 0.185f, p)
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.58f, y + h * 0.34f), size = Size(w * 0.32f, h * 0.14f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawCircle(color = p.accent, radius = u * 0.018f, center = Offset(x + w * 0.82f, y + h * 0.68f))
}

private fun DrawScope.drawPcFx(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Unmistakable NEC PC-FX vertical mini-PC tower console
    val x = ox + u * 0.28f
    val y = oy + u * 0.09f
    val w = u * 0.44f
    val h = u * 0.82f
    drawChassisRect(x, y, w, h, u * 0.045f, p)
    // Top vertical CD lid bay
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.12f, y + h * 0.08f), size = Size(w * 0.76f, h * 0.44f), cornerRadius = CornerRadius(u * 0.03f, u * 0.03f))
    drawCircle(color = p.recess, radius = u * 0.11f, center = Offset(ox + u * 0.50f, y + h * 0.30f), style = Stroke(width = p.strokePx * 1.2f))
    // Accent power bar & twin front controller ports
    drawLine(color = p.accent, start = Offset(x + w * 0.16f, y + h * 0.62f), end = Offset(x + w * 0.84f, y + h * 0.62f), strokeWidth = p.strokePx * 1.8f, cap = StrokeCap.Round)
    drawCircle(color = p.recess, radius = u * 0.042f, center = Offset(x + w * 0.32f, y + h * 0.78f))
    drawCircle(color = p.recess, radius = u * 0.042f, center = Offset(x + w * 0.68f, y + h * 0.78f))
}

// =============================================================================
// ARCADE, CLASSIC CONSOLES, COMPUTERS & ANDROID
// =============================================================================

private fun DrawScope.drawArcadeCabinet(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic upright classic Arcade Cabinet with illuminated marquee, angled CRT, joystick+buttons & twin coin doors
    val cx = ox + u * 0.50f
    val w = u * 0.56f
    val x = cx - w / 2f
    val topY = oy + u * 0.07f
    val botY = oy + u * 0.93f

    // Main cabinet chassis
    drawChassisRect(x, topY, w, botY - topY, u * 0.035f, p)

    // Illuminated top marquee header
    drawRoundRect(color = p.accent.copy(alpha = 0.88f), topLeft = Offset(x + w * 0.08f, topY + u * 0.04f), size = Size(w * 0.84f, u * 0.11f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))

    // Recessed CRT monitor bezel & 4:3 screen
    drawScreen(x + w * 0.10f, topY + u * 0.19f, w * 0.80f, u * 0.29f, u * 0.03f, p)

    // Protruding angled control deck with ball-top joystick & arcade buttons
    val deckY = topY + u * 0.51f
    val deckH = u * 0.11f
    drawChassisRect(x - u * 0.04f, deckY, w + u * 0.08f, deckH, u * 0.02f, p, fillColor = p.bodySecondary)
    // Joystick shaft & glowing ball-top
    drawLine(color = p.recess, start = Offset(x + w * 0.24f, deckY + deckH * 0.45f), end = Offset(x + w * 0.24f, deckY - u * 0.035f), strokeWidth = p.strokePx * 1.6f)
    drawCircle(color = p.accent, radius = u * 0.028f, center = Offset(x + w * 0.24f, deckY - u * 0.048f))
    // 6-button arcade layout
    for (r in 0..1) {
        for (c in 0..2) {
            drawCircle(
                color = if (r == 0 && c == 0) p.accent else p.recess,
                radius = u * 0.015f,
                center = Offset(x + w * (0.54f + c * 0.12f), deckY + deckH * (0.34f + r * 0.34f))
            )
        }
    }

    // Lower coin door with twin glowing coin return slots
    val coinY = deckY + deckH + u * 0.05f
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.20f, coinY), size = Size(w * 0.60f, u * 0.14f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRect(color = p.accent, topLeft = Offset(x + w * 0.30f, coinY + u * 0.035f), size = Size(w * 0.14f, u * 0.065f))
    drawRect(color = p.accent, topLeft = Offset(x + w * 0.56f, coinY + u * 0.035f), size = Size(w * 0.14f, u * 0.065f))
}

private fun DrawScope.drawCandyCab(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Japanese Sega Astro City / NAOMI sit-down Candy Cabinet with curved canopy & 2P control deck
    val cx = ox + u * 0.50f
    val w = u * 0.62f
    val x = cx - w / 2f
    val topY = oy + u * 0.09f
    val h = u * 0.82f

    // Curved candy cabinet shell
    drawChassisRect(x, topY, w, h, u * 0.14f, p)
    // Large wide CRT screen inside upper dome
    drawScreen(x + w * 0.12f, topY + h * 0.14f, w * 0.76f, h * 0.34f, u * 0.04f, p)
    // Wide protruding 2-player control panel
    val deckY = topY + h * 0.53f
    drawChassisRect(x - u * 0.05f, deckY, w + u * 0.10f, h * 0.13f, u * 0.035f, p, fillColor = p.bodySecondary)
    drawCircle(color = p.accent, radius = u * 0.026f, center = Offset(x + w * 0.18f, deckY + h * 0.055f))
    drawCircle(color = p.accent, radius = u * 0.026f, center = Offset(x + w * 0.62f, deckY + h * 0.055f))
    // Lower pedestal panel
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.28f, topY + h * 0.72f), size = Size(w * 0.44f, h * 0.18f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
}

private fun DrawScope.draw3doCdi(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek Panasonic 3DO FZ-1 / Philips CD-i AV component deck with motorized tray & pillar feet
    val x = ox + u * 0.08f
    val y = oy + u * 0.28f
    val w = u * 0.84f
    val h = u * 0.40f
    // Corner pillar feet
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.04f, y + h - u * 0.03f), size = Size(w * 0.14f, u * 0.08f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.82f, y + h - u * 0.03f), size = Size(w * 0.14f, u * 0.08f), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    drawChassisRect(x, y, w, h, u * 0.04f, p)
    // Motorized front disc drawer & LED display
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.14f, y + h * 0.24f), size = Size(w * 0.52f, h * 0.26f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(color = p.accent.copy(alpha = 0.75f), topLeft = Offset(x + w * 0.72f, y + h * 0.28f), size = Size(w * 0.16f, h * 0.18f), cornerRadius = CornerRadius(u * 0.012f, u * 0.012f))
    drawLine(color = p.recess, start = Offset(x + w * 0.10f, y + h * 0.72f), end = Offset(x + w * 0.90f, y + h * 0.72f), strokeWidth = p.strokePx * 1.2f)
}

private fun DrawScope.drawClassicConsole(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Classic 2nd-gen console (ColecoVision / Intellivision) with twin recessed controller docking bays
    val x = ox + u * 0.08f
    val y = oy + u * 0.22f
    val w = u * 0.84f
    val h = u * 0.54f
    drawChassisRect(x, y, w, h, u * 0.04f, p)
    // Twin docked controller bays
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.07f, y + h * 0.14f), size = Size(w * 0.22f, h * 0.68f), cornerRadius = CornerRadius(u * 0.025f, u * 0.025f))
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.71f, y + h * 0.14f), size = Size(w * 0.22f, h * 0.68f), cornerRadius = CornerRadius(u * 0.025f, u * 0.025f))
    // Center cartridge bay + metallic trim
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.35f, y + h * 0.20f), size = Size(w * 0.30f, h * 0.22f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
    drawLine(color = p.accent, start = Offset(x + w * 0.34f, y + h * 0.66f), end = Offset(x + w * 0.66f, y + h * 0.66f), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)
}

private fun DrawScope.drawVectrex(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Unmistakable self-contained portrait CRT GCE Vectrex with docked base controller
    val x = ox + u * 0.23f
    val y = oy + u * 0.08f
    val w = u * 0.54f
    val h = u * 0.84f
    drawChassisRect(x, y, w, h, u * 0.055f, p)
    // Vertical portrait 9" vector CRT screen
    val sx = x + w * 0.12f
    val sy = y + h * 0.10f
    val sw = w * 0.76f
    val sh = h * 0.56f
    drawScreen(sx, sy, sw, sh, u * 0.055f, p)
    // Crisp glowing vector wireframe diamond inside CRT
    val cx = sx + sw / 2f
    val cy = sy + sh / 2f
    val vecPath = Path().apply {
        moveTo(cx, cy - sh * 0.26f)
        lineTo(cx + sw * 0.28f, cy)
        lineTo(cx, cy + sh * 0.26f)
        lineTo(cx - sw * 0.28f, cy)
        close()
    }
    drawPath(vecPath, color = p.accent, style = Stroke(width = p.strokePx * 1.2f))
    // Docked horizontal controller bay across bottom
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(x + w * 0.09f, y + h * 0.73f), size = Size(w * 0.82f, h * 0.18f), cornerRadius = CornerRadius(u * 0.025f, u * 0.025f))
    drawCircle(color = p.recess, radius = u * 0.032f, center = Offset(x + w * 0.25f, y + h * 0.82f))
    for (i in 0..3) {
        drawCircle(color = if (i == 3) p.accent else p.recess, radius = u * 0.015f, center = Offset(x + w * (0.48f + i * 0.11f), y + h * 0.82f))
    }
}

private fun DrawScope.drawNGage(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Iconic horizontal "taco" oval Nokia N-Gage gaming phone with vertical center screen & 3x4 keypad
    val x = ox + u * 0.07f
    val y = oy + u * 0.26f
    val w = u * 0.86f
    val h = u * 0.48f
    drawChassisRect(x, y, w, h, h * 0.46f, p)
    drawScreen(ox + u * 0.37f, y + h * 0.16f, u * 0.26f, h * 0.68f, u * 0.02f, p)
    drawDPad(x + w * 0.17f, y + h * 0.50f, u * 0.11f, u * 0.036f, p.recess)
    // Right 3x4 phone keypad dot matrix
    for (r in 0..3) {
        for (c in 0..2) {
            drawCircle(
                color = if (r == 1 && c == 1) p.accent else p.recess,
                radius = u * 0.014f,
                center = Offset(x + w * (0.74f + c * 0.065f), y + h * (0.28f + r * 0.15f))
            )
        }
    }
}

private fun DrawScope.drawDesktopPc(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Classic retro-modern desktop PC: monitor atop desktop tower with floppy/disc drive & slim keyboard
    val monX = ox + u * 0.21f
    val monY = oy + u * 0.10f
    val monW = u * 0.58f
    val monH = u * 0.44f
    drawChassisRect(monX, monY, monW, monH, u * 0.045f, p)
    drawScreen(monX + monW * 0.10f, monY + monH * 0.12f, monW * 0.80f, monH * 0.72f, u * 0.02f, p)

    // Monitor neck
    drawRect(color = p.bodySecondary, topLeft = Offset(ox + u * 0.42f, monY + monH), size = Size(u * 0.16f, u * 0.055f))

    // Horizontal desktop computer case
    val caseX = ox + u * 0.12f
    val caseY = oy + u * 0.59f
    val caseW = u * 0.76f
    val caseH = u * 0.19f
    drawChassisRect(caseX, caseY, caseW, caseH, u * 0.025f, p)
    drawRoundRect(color = p.recess, topLeft = Offset(caseX + caseW * 0.52f, caseY + caseH * 0.28f), size = Size(caseW * 0.36f, caseH * 0.24f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawCircle(color = p.accent, radius = u * 0.018f, center = Offset(caseX + caseW * 0.12f, caseY + caseH * 0.50f))

    // Slim keyboard bar beneath
    drawChassisRect(ox + u * 0.16f, oy + u * 0.82f, u * 0.68f, u * 0.08f, u * 0.02f, p, fillColor = p.bodySecondary)
}

private fun DrawScope.drawHomeComputer(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Classic wedge all-in-one keyboard microcomputer (C64 / Amiga 500 / ZX Spectrum / MSX)
    val x = ox + u * 0.07f
    val y = oy + u * 0.23f
    val w = u * 0.86f
    val h = u * 0.54f
    drawChassisRect(x, y, w, h, u * 0.045f, p)

    // Top-right badge & vents
    drawVentLines(x + w * 0.08f, y + h * 0.12f, w * 0.52f, h * 0.14f, 3, true, p.recess, p.strokePx * 0.9f)
    drawLine(color = p.accent, start = Offset(x + w * 0.70f, y + h * 0.19f), end = Offset(x + w * 0.92f, y + h * 0.19f), strokeWidth = p.strokePx * 2.2f, cap = StrokeCap.Round)

    // Recessed keyboard well with crisp key rows & spacebar
    val kbX = x + w * 0.07f
    val kbY = y + h * 0.34f
    val kbW = w * 0.86f
    val kbH = h * 0.54f
    drawRoundRect(color = p.recess, topLeft = Offset(kbX, kbY), size = Size(kbW, kbH), cornerRadius = CornerRadius(u * 0.02f, u * 0.02f))
    for (r in 0..2) {
        val ky = kbY + kbH * (0.12f + r * 0.24f)
        for (c in 0..8) {
            drawRoundRect(
                color = p.bodySecondary,
                topLeft = Offset(kbX + kbW * (0.04f + c * 0.104f), ky),
                size = Size(kbW * 0.082f, kbH * 0.17f),
                cornerRadius = CornerRadius(u * 0.008f, u * 0.008f)
            )
        }
    }
    // Spacebar
    drawRoundRect(color = p.bodySecondary, topLeft = Offset(kbX + kbW * 0.24f, kbY + kbH * 0.82f), size = Size(kbW * 0.52f, kbH * 0.13f), cornerRadius = CornerRadius(u * 0.008f, u * 0.008f))
}

private fun DrawScope.drawX68000(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Unmistakable Sharp X68000 twin-tower "Manhattan" split monolith
    val topY = oy + u * 0.12f
    val h = u * 0.76f
    val towerW = u * 0.24f
    // Bridge bar
    drawRect(color = p.bodySecondary, topLeft = Offset(ox + u * 0.42f, topY + h * 0.22f), size = Size(u * 0.16f, h * 0.58f))
    // Left tower
    drawChassisRect(ox + u * 0.20f, topY, towerW, h, u * 0.03f, p)
    drawVentLines(ox + u * 0.24f, topY + h * 0.14f, towerW * 0.66f, h * 0.56f, 6, true, p.recess, p.strokePx)
    // Right tower with twin vertical 5.25" floppy slots
    drawChassisRect(ox + u * 0.56f, topY, towerW, h, u * 0.03f, p)
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.61f, topY + h * 0.18f), size = Size(u * 0.045f, h * 0.42f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawRoundRect(color = p.recess, topLeft = Offset(ox + u * 0.70f, topY + h * 0.18f), size = Size(u * 0.045f, h * 0.42f), cornerRadius = CornerRadius(u * 0.01f, u * 0.01f))
    drawCircle(color = p.accent, radius = u * 0.018f, center = Offset(ox + u * 0.68f, topY + h * 0.76f))
}

private fun DrawScope.drawFantasyConsole(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Crisp PICO-8 / TIC-80 fantasy-console notched cartridge with pixel screen emblem
    val x = ox + u * 0.20f
    val y = oy + u * 0.14f
    val w = u * 0.60f
    val h = u * 0.72f
    drawChassisRect(x, y, w, h, u * 0.055f, p)
    drawVentLines(x + w * 0.12f, y + h * 0.07f, w * 0.76f, h * 0.08f, 2, true, p.recess, p.strokePx)
    // Pixel art screen label
    drawScreen(x + w * 0.14f, y + h * 0.22f, w * 0.72f, h * 0.46f, u * 0.025f, p)
    // Pixel heart/diamond sprite inside screen
    val px = u * 0.045f
    val cx = ox + u * 0.50f
    val cy = y + h * 0.45f
    drawRect(color = p.accent, topLeft = Offset(cx - px * 0.5f, cy - px * 1.5f), size = Size(px, px))
    drawRect(color = p.accent, topLeft = Offset(cx - px * 1.5f, cy - px * 0.5f), size = Size(px * 3f, px))
    drawRect(color = p.accent, topLeft = Offset(cx - px * 0.5f, cy + px * 0.5f), size = Size(px, px))
    // Bottom cartridge pin notch
    drawRoundRect(color = p.recess, topLeft = Offset(x + w * 0.20f, y + h * 0.78f), size = Size(w * 0.60f, h * 0.12f), cornerRadius = CornerRadius(u * 0.015f, u * 0.015f))
}

private fun DrawScope.drawAndroidHandheld(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek modern Android handheld gaming console (AYN / modern handheld ergonomics + Android antennae emblem)
    val x = ox + u * 0.05f
    val y = oy + u * 0.26f
    val w = u * 0.90f
    val h = u * 0.48f
    drawChassisRect(x, y, w, h, u * 0.14f, p)
    // Edge-to-edge OLED screen
    drawScreen(x + w * 0.22f, y + h * 0.11f, w * 0.56f, h * 0.78f, u * 0.03f, p)

    // Minimal crisp Android head emblem centered subtly inside screen
    val cx = ox + u * 0.50f
    val cy = y + h * 0.54f
    val r = u * 0.09f
    drawArc(
        color = p.accent,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f)
    )
    drawLine(color = p.accent, start = Offset(cx - r * 0.48f, cy - r * 0.78f), end = Offset(cx - r * 0.78f, cy - r * 1.25f), strokeWidth = p.strokePx * 1.3f, cap = StrokeCap.Round)
    drawLine(color = p.accent, start = Offset(cx + r * 0.48f, cy - r * 0.78f), end = Offset(cx + r * 0.78f, cy - r * 1.25f), strokeWidth = p.strokePx * 1.3f, cap = StrokeCap.Round)
    drawCircle(color = p.screenBg, radius = u * 0.012f, center = Offset(cx - r * 0.36f, cy - r * 0.36f))
    drawCircle(color = p.screenBg, radius = u * 0.012f, center = Offset(cx + r * 0.36f, cy - r * 0.36f))

    // Left stick + D-pad; right ABXY + stick
    drawThumbstick(x + w * 0.11f, y + h * 0.34f, u * 0.042f, p)
    drawDPad(x + w * 0.13f, y + h * 0.68f, u * 0.082f, u * 0.026f, p.recess)
    drawFaceButtonsDiamond(x + w * 0.89f, y + h * 0.34f, u * 0.033f, u * 0.014f, p.recess, p.accent)
    drawThumbstick(x + w * 0.87f, y + h * 0.68f, u * 0.042f, p)
}

// =============================================================================
// SMART LIBRARY FOLDERS
// =============================================================================

private fun DrawScope.drawFavoritesEmblem(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.51f
    val outerR = u * 0.34f
    val innerR = u * 0.15f
    val star = Path().apply {
        for (i in 0 until 10) {
            val angle = (-90.0 + i * 36.0) * PI / 180.0
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(star, brush = Brush.verticalGradient(listOf(p.accent, p.bodyTop), cy - outerR, cy + outerR))
    drawPath(star, color = p.outline, style = Stroke(width = p.strokePx * 1.2f, join = StrokeJoin.Round))
}

private fun DrawScope.drawRecentEmblem(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.50f
    val r = u * 0.32f
    drawCircle(brush = p.bodyBrush(cy - r, cy + r), radius = r, center = Offset(cx, cy))
    drawCircle(color = p.outline, radius = r, center = Offset(cx, cy), style = Stroke(width = p.strokePx * 1.2f))
    drawCircle(color = p.recess, radius = r * 0.78f, center = Offset(cx, cy))
    drawLine(color = p.accent, start = Offset(cx, cy), end = Offset(cx, cy - r * 0.48f), strokeWidth = p.strokePx * 2.2f, cap = StrokeCap.Round)
    drawLine(color = p.bodyTop, start = Offset(cx, cy), end = Offset(cx + r * 0.38f, cy + r * 0.18f), strokeWidth = p.strokePx * 2.0f, cap = StrokeCap.Round)
    drawCircle(color = p.accent, radius = u * 0.03f, center = Offset(cx, cy))
}

private fun DrawScope.drawCollectionsEmblem(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Layered game-case stack
    drawChassisRect(ox + u * 0.24f, oy + u * 0.16f, u * 0.58f, u * 0.62f, u * 0.05f, p, fillColor = p.bodySecondary)
    drawChassisRect(ox + u * 0.16f, oy + u * 0.24f, u * 0.58f, u * 0.62f, u * 0.05f, p)
    drawLine(color = p.accent, start = Offset(ox + u * 0.24f, oy + u * 0.24f), end = Offset(ox + u * 0.24f, oy + u * 0.86f), strokeWidth = p.strokePx * 2.2f)
    drawScreen(ox + u * 0.30f, oy + u * 0.34f, u * 0.36f, u * 0.38f, u * 0.025f, p)
}

private fun DrawScope.drawConsolesFolderEmblem(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    // Sleek modern ergonomic controller silhouette
    val cx = ox + u * 0.50f
    val y = oy + u * 0.26f
    val pad = Path().apply {
        moveTo(ox + u * 0.26f, y)
        lineTo(ox + u * 0.74f, y)
        cubicTo(ox + u * 0.88f, y, ox + u * 0.94f, oy + u * 0.58f, ox + u * 0.86f, oy + u * 0.74f)
        cubicTo(ox + u * 0.80f, oy + u * 0.84f, ox + u * 0.68f, oy + u * 0.76f, ox + u * 0.63f, oy + u * 0.62f)
        lineTo(ox + u * 0.37f, oy + u * 0.62f)
        cubicTo(ox + u * 0.32f, oy + u * 0.76f, ox + u * 0.20f, oy + u * 0.84f, ox + u * 0.14f, oy + u * 0.74f)
        cubicTo(ox + u * 0.06f, oy + u * 0.58f, ox + u * 0.12f, y, ox + u * 0.26f, y)
        close()
    }
    drawPath(pad, brush = p.bodyBrush(y, oy + u * 0.82f))
    drawPath(pad, color = p.outline, style = Stroke(width = p.strokePx))
    drawDPad(ox + u * 0.28f, oy + u * 0.44f, u * 0.13f, u * 0.044f, p.recess)
    drawFaceButtonsDiamond(ox + u * 0.72f, oy + u * 0.44f, u * 0.046f, u * 0.020f, p.recess, p.accent)
    drawThumbstick(ox + u * 0.41f, oy + u * 0.52f, u * 0.048f, p)
    drawThumbstick(ox + u * 0.59f, oy + u * 0.52f, u * 0.048f, p)
}

private fun DrawScope.drawCustomFolderEmblem(ox: Float, oy: Float, u: Float, p: SilhouettePalette) {
    val x = ox + u * 0.12f
    val y = oy + u * 0.24f
    val w = u * 0.76f
    val h = u * 0.54f
    // Folder tab
    drawChassisRect(x, y - u * 0.07f, w * 0.40f, u * 0.14f, u * 0.035f, p, fillColor = p.accent.copy(alpha = 0.85f))
    drawChassisRect(x, y, w, h, u * 0.055f, p)
    drawLine(color = p.accent, start = Offset(x + w * 0.12f, y + h * 0.32f), end = Offset(x + w * 0.88f, y + h * 0.32f), strokeWidth = p.strokePx * 1.4f, cap = StrokeCap.Round)
}
