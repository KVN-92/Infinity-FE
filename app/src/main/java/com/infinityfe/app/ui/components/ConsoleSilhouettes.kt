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
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Authentic factory material, button, LED, and era-accurate screen specification for 3/4 3D hardware.
 */
internal data class Hardware3DPalette(
    val shellTop: Color,
    val shellFront: Color,
    val shellSide: Color,
    val trimLight: Color,
    val trimDark: Color,
    val recess: Color,
    val outline: Color,
    val specular: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val ledColor: Color,
    val screenTop: Color,
    val screenBottom: Color,
    val screenGlow: Color,
    val strokePx: Float,
    val isFocused: Boolean
) {
    fun topDeckBrush(startY: Float, endY: Float): Brush = Brush.verticalGradient(
        colors = listOf(
            lerp(shellTop, Color.White, if (isFocused) 0.14f else 0.06f),
            shellTop,
            lerp(shellTop, shellFront, 0.45f)
        ),
        startY = startY,
        endY = endY
    )

    fun frontFaceBrush(startY: Float, endY: Float): Brush = Brush.verticalGradient(
        colors = listOf(shellFront, lerp(shellFront, shellSide, 0.65f)),
        startY = startY,
        endY = endY
    )
}

internal data class FactoryHardwareColors(
    val shellTop: Color,
    val shellFront: Color,
    val shellSide: Color,
    val trimLight: Color,
    val trimDark: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val ledColor: Color,
    val screenTop: Color = Color(0xFF15202B),
    val screenBottom: Color = Color(0xFF0A1017),
    val screenGlow: Color = Color(0xFF38BDF8)
)

internal fun resolveFactoryHardwareColors(key: String, fallbackAccent: Color): FactoryHardwareColors = when (key) {
    // Nintendo Home Consoles (Authentic Factory Plastics)
    "nes" -> FactoryHardwareColors(
        shellTop = Color(0xFFD8DCE3),
        shellFront = Color(0xFFBFC4CE),
        shellSide = Color(0xFF6B7280),
        trimLight = Color(0xFF888E9B),
        trimDark = Color(0xFF1A1D24),
        primaryAccent = Color(0xFFDC2626),
        secondaryAccent = Color(0xFF232730),
        ledColor = Color(0xFFFF2E43)
    )
    "fds" -> FactoryHardwareColors(
        shellTop = Color(0xFFF3EAD8),
        shellFront = Color(0xFFDDD1BC),
        shellSide = Color(0xFF9A1B2E),
        trimLight = Color(0xFFD4AF37),
        trimDark = Color(0xFF7F1D1D),
        primaryAccent = Color(0xFFB91C1C),
        secondaryAccent = Color(0xFFFACC15),
        ledColor = Color(0xFFFF3B3B)
    )
    // North American Boxy Grey & Purple SNES
    "snes" -> FactoryHardwareColors(
        shellTop = Color(0xFFD2D5DC),
        shellFront = Color(0xFFB6BAC5),
        shellSide = Color(0xFF7C818F),
        trimLight = Color(0xFF8C919F),
        trimDark = Color(0xFF555A66),
        primaryAccent = Color(0xFF6D4AFF), // Deep NA SNES Purple
        secondaryAccent = Color(0xFFB59CFF), // NA SNES Lavender
        ledColor = Color(0xFFFF2E43)
    )
    "n64", "n64dd" -> FactoryHardwareColors(
        shellTop = Color(0xFF3A3F4B),
        shellFront = Color(0xFF282C35),
        shellSide = Color(0xFF191C22),
        trimLight = Color(0xFF9CA3AF),
        trimDark = Color(0xFF12141A),
        primaryAccent = Color(0xFFEF4444),
        secondaryAccent = Color(0xFFFACC15),
        ledColor = Color(0xFFFF2A3C)
    )
    // Indigo Purple Nintendo GameCube
    "gc" -> FactoryHardwareColors(
        shellTop = Color(0xFF5B4BC4),
        shellFront = Color(0xFF4536A3),
        shellSide = Color(0xFF2D2175),
        trimLight = Color(0xFFC4C8D4),
        trimDark = Color(0xFF181924),
        primaryAccent = Color(0xFFFACC15), // C-Stick Yellow
        secondaryAccent = Color(0xFF10B981), // A-Button Emerald
        ledColor = Color(0xFFFF8C24) // Authentic Orange GC Power LED
    )
    "wii" -> FactoryHardwareColors(
        shellTop = Color(0xFFF8FAFC),
        shellFront = Color(0xFFE2E8F0),
        shellSide = Color(0xFF94A3B8),
        trimLight = Color(0xFFCBD5E1),
        trimDark = Color(0xFF475569),
        primaryAccent = Color(0xFF00D4FF), // Glowing Blue Disc Slot
        secondaryAccent = Color(0xFFCBD5E1),
        ledColor = Color(0xFF22C55E)
    )
    "wiiu" -> FactoryHardwareColors(
        shellTop = Color(0xFF262A34),
        shellFront = Color(0xFF181B22),
        shellSide = Color(0xFF0E1015),
        trimLight = Color(0xFF4B5563),
        trimDark = Color(0xFF090B0E),
        primaryAccent = Color(0xFF0EA5E9),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFF38BDF8),
        screenTop = Color(0xFF1B3A52),
        screenBottom = Color(0xFF0D1E2E),
        screenGlow = Color(0xFF38BDF8)
    )
    // Nintendo Switch (Matte Tablet + Neon Blue & Neon Red Joy-Cons)
    "switch" -> FactoryHardwareColors(
        shellTop = Color(0xFF2A2E37),
        shellFront = Color(0xFF1A1D24),
        shellSide = Color(0xFF0F1116),
        trimLight = Color(0xFF00C3E3), // Neon Blue Joy-Con
        trimDark = Color(0xFF111318),
        primaryAccent = Color(0xFFFF4554), // Neon Red Joy-Con
        secondaryAccent = Color(0xFF00C3E3),
        ledColor = Color(0xFF4ADE80),
        screenTop = Color(0xFF1A3048),
        screenBottom = Color(0xFF0E1826),
        screenGlow = Color(0xFF38BDF8)
    )

    // Nintendo Handhelds (Authentic Era Screen Tints!)
    // DMG-01 Classic Putty Grey + Pea-Green Dot-Matrix LCD + Burgundy A/B
    "gb" -> FactoryHardwareColors(
        shellTop = Color(0xFFD5D3CA),
        shellFront = Color(0xFFBBB8AE),
        shellSide = Color(0xFF858278),
        trimLight = Color(0xFF6B6E78),
        trimDark = Color(0xFF22252C),
        primaryAccent = Color(0xFF9B1C4C), // Iconic DMG Magenta/Burgundy A/B
        secondaryAccent = Color(0xFF3B3363),
        ledColor = Color(0xFFFF2E3B),
        screenTop = Color(0xFF9BBC0F), // Pea-green DMG LCD
        screenBottom = Color(0xFF6B8412),
        screenGlow = Color(0xFFB8D838)
    )
    // Game Boy Color (Atomic Grape Purple + Reflective Color TFT)
    "gbc" -> FactoryHardwareColors(
        shellTop = Color(0xFF6E47C7),
        shellFront = Color(0xFF5332A3),
        shellSide = Color(0xFF361E73),
        trimLight = Color(0xFF383C47),
        trimDark = Color(0xFF191B22),
        primaryAccent = Color(0xFFEC4899),
        secondaryAccent = Color(0xFF22D3EE),
        ledColor = Color(0xFFFF2E3B),
        screenTop = Color(0xFF2D4A47),
        screenBottom = Color(0xFF1B2E2D),
        screenGlow = Color(0xFF5EEAD4)
    )
    // Original Horizontal Indigo Purple Game Boy Advance (AGB-001)
    "gba" -> FactoryHardwareColors(
        shellTop = Color(0xFF5447B8), // Iconic AGB-001 Indigo Purple
        shellFront = Color(0xFF3F3396),
        shellSide = Color(0xFF292069),
        trimLight = Color(0xFFCFD4DF), // Light-grey bumpers, D-pad & A/B buttons
        trimDark = Color(0xFF1D2028), // Dark charcoal trapezoidal screen lens
        primaryAccent = Color(0xFFCFD4DF),
        secondaryAccent = Color(0xFF9AA1B2),
        ledColor = Color(0xFF34D399), // Iconic GBA green power LED
        screenTop = Color(0xFF2E4B52), // Era-accurate reflective color TFT tint
        screenBottom = Color(0xFF1A2D33),
        screenGlow = Color(0xFF67E8F9)
    )
    "nds" -> FactoryHardwareColors(
        shellTop = Color(0xFFF1F5F9),
        shellFront = Color(0xFFCBD5E1),
        shellSide = Color(0xFF7D899B),
        trimLight = Color(0xFFE2E8F0),
        trimDark = Color(0xFF334155),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF94A3B8),
        ledColor = Color(0xFF4ADE80),
        screenTop = Color(0xFF1F3F58),
        screenBottom = Color(0xFF102436),
        screenGlow = Color(0xFF38BDF8)
    )
    "n3ds" -> FactoryHardwareColors(
        shellTop = Color(0xFF0E94A8), // Iconic Aqua Blue Launch 3DS
        shellFront = Color(0xFF0A7285),
        shellSide = Color(0xFF084B59),
        trimLight = Color(0xFFD1D5DB), // Light grey Circle Pad
        trimDark = Color(0xFF11151C), // Gloss black upper lid inner bezel
        primaryAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFFD1D5DB),
        ledColor = Color(0xFF38BDF8),
        screenTop = Color(0xFF1C3B54),
        screenBottom = Color(0xFF102334),
        screenGlow = Color(0xFF67E8F9)
    )
    "virtualboy" -> FactoryHardwareColors(
        shellTop = Color(0xFFE11D48),
        shellFront = Color(0xFFBE123C),
        shellSide = Color(0xFF7F1D1D),
        trimLight = Color(0xFF94A3B8), // Brushed metal bipod stand
        trimDark = Color(0xFF121318), // Neoprene eye hood
        primaryAccent = Color(0xFFFF2A55),
        secondaryAccent = Color(0xFFCBD5E1),
        ledColor = Color(0xFFFF2A55),
        screenTop = Color(0xFF450A14),
        screenBottom = Color(0xFF1F0409),
        screenGlow = Color(0xFFFF2A55)
    )
    "pokemini" -> FactoryHardwareColors(
        shellTop = Color(0xFFFACC15),
        shellFront = Color(0xFFEAB308),
        shellSide = Color(0xFFA16207),
        trimLight = Color(0xFF2563EB),
        trimDark = Color(0xFF1E293B),
        primaryAccent = Color(0xFFEF4444),
        secondaryAccent = Color(0xFF3B82F6),
        ledColor = Color(0xFFEF4444),
        screenTop = Color(0xFF7A8F52),
        screenBottom = Color(0xFF556636),
        screenGlow = Color(0xFFA3E635)
    )

    // Sony PlayStation Family (Original Launch Fat Editions + Modern PS4/PS5)
    "psx" -> FactoryHardwareColors(
        shellTop = Color(0xFFC2C6CF), // Classic SCPH-1001 PlayStation Grey
        shellFront = Color(0xFFA3A8B4),
        shellSide = Color(0xFF6E7380),
        trimLight = Color(0xFFD6DAE2),
        trimDark = Color(0xFF272A33),
        primaryAccent = Color(0xFF22C55E),
        secondaryAccent = Color(0xFF3B82F6),
        ledColor = Color(0xFF22C55E)
    )
    "ps2" -> FactoryHardwareColors(
        shellTop = Color(0xFF282C36), // Matte Charcoal-Black Fat PS2
        shellFront = Color(0xFF1B1E26),
        shellSide = Color(0xFF101218),
        trimLight = Color(0xFF2563EB), // Cobalt PS2 Blue Accent
        trimDark = Color(0xFF0A0C10),
        primaryAccent = Color(0xFF2563EB),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFF22C55E) // Green Reset + Blue Eject LEDs
    )
    "ps3" -> FactoryHardwareColors(
        shellTop = Color(0xFF2A2E38), // Piano-Black Domed Fat PS3
        shellFront = Color(0xFF171A21),
        shellSide = Color(0xFF0C0E13),
        trimLight = Color(0xFFD8DEE9), // Gleaming Chrome Trim
        trimDark = Color(0xFF080A0E),
        primaryAccent = Color(0xFFCBD5E1),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFF22C55E)
    )
    "ps4" -> FactoryHardwareColors(
        shellTop = Color(0xFF2B303B), // Two-Tier Matte/Gloss Parallelogram PS4
        shellFront = Color(0xFF191C23),
        shellSide = Color(0xFF0E1015),
        trimLight = Color(0xFF38BDF8),
        trimDark = Color(0xFF090B0F),
        primaryAccent = Color(0xFF2563EB), // Glowing Blue Light Bar
        secondaryAccent = Color(0xFF60A5FA),
        ledColor = Color(0xFF38BDF8)
    )
    "ps5" -> FactoryHardwareColors(
        shellTop = Color(0xFFF4F6FA), // White Winged Faceplates
        shellFront = Color(0xFFDCE1EC),
        shellSide = Color(0xFF9AA3B5),
        trimLight = Color(0xFF1A1D24), // Gloss Black Inner Core
        trimDark = Color(0xFF0B0D12),
        primaryAccent = Color(0xFF2563EB), // Blue V-Glow Strip
        secondaryAccent = Color(0xFF60A5FA),
        ledColor = Color(0xFF3B82F6)
    )
    "psp" -> FactoryHardwareColors(
        shellTop = Color(0xFF272B35), // Piano Black PSP-1000
        shellFront = Color(0xFF171A21),
        shellSide = Color(0xFF0D0F14),
        trimLight = Color(0xFFCBD5E1), // Silver side rim & shoulder trim
        trimDark = Color(0xFF090B0E),
        primaryAccent = Color(0xFF60A5FA),
        secondaryAccent = Color(0xFFCBD5E1),
        ledColor = Color(0xFF22C55E),
        screenTop = Color(0xFF1D3B56),
        screenBottom = Color(0xFF0E1E2E),
        screenGlow = Color(0xFF60A5FA)
    )
    "psvita" -> FactoryHardwareColors(
        shellTop = Color(0xFF252933),
        shellFront = Color(0xFF161920),
        shellSide = Color(0xFF0C0E13),
        trimLight = Color(0xFFB8C1D1), // Metallic Vita outer chamfer
        trimDark = Color(0xFF090B0F),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF6366F1),
        ledColor = Color(0xFF38BDF8),
        screenTop = Color(0xFF1A2F4E),
        screenBottom = Color(0xFF0C1729),
        screenGlow = Color(0xFF38BDF8)
    )

    // Sega Family
    "megadrive", "segacd", "sega32x" -> FactoryHardwareColors(
        shellTop = Color(0xFF2A2E38), // Matte Black Genesis Model 1
        shellFront = Color(0xFF1A1D24),
        shellSide = Color(0xFF0F1117),
        trimLight = Color(0xFFE2E8F0),
        trimDark = Color(0xFF0A0C10),
        primaryAccent = Color(0xFFDC2626), // Crimson Genesis Accent
        secondaryAccent = Color(0xFFF8FAFC),
        ledColor = Color(0xFFFF2E43)
    )
    "mastersystem", "sg1000" -> FactoryHardwareColors(
        shellTop = Color(0xFF272B34),
        shellFront = Color(0xFF181B22),
        shellSide = Color(0xFF0E1015),
        trimLight = Color(0xFFE2E8F0),
        trimDark = Color(0xFF0A0C10),
        primaryAccent = Color(0xFFEF4444), // Master System Red Geometric Pin-Stripes
        secondaryAccent = Color(0xFF3B82F6),
        ledColor = Color(0xFF22C55E)
    )
    "gamegear" -> FactoryHardwareColors(
        shellTop = Color(0xFF2F3440),
        shellFront = Color(0xFF1F232C),
        shellSide = Color(0xFF12151B),
        trimLight = Color(0xFF64748B),
        trimDark = Color(0xFF0B0D12),
        primaryAccent = Color(0xFF2563EB), // Iconic Blue Oval START Button
        secondaryAccent = Color(0xFFEF4444),
        ledColor = Color(0xFFFF2E3B),
        screenTop = Color(0xFF20404F),
        screenBottom = Color(0xFF11242E),
        screenGlow = Color(0xFF38BDF8)
    )
    "saturn" -> FactoryHardwareColors(
        shellTop = Color(0xFF383D4A), // Charcoal NA/JP Saturn
        shellFront = Color(0xFF252933),
        shellSide = Color(0xFF161920),
        trimLight = Color(0xFF64748B),
        trimDark = Color(0xFF0E1015),
        primaryAccent = Color(0xFF2563EB),
        secondaryAccent = Color(0xFF14B8A6),
        ledColor = Color(0xFF22C55E)
    )
    "dreamcast" -> FactoryHardwareColors(
        shellTop = Color(0xFFF1F3F7), // Crisp White Dreamcast
        shellFront = Color(0xFFD5DAE3),
        shellSide = Color(0xFF8F97A6),
        trimLight = Color(0xFFB4BCCB),
        trimDark = Color(0xFF333945),
        primaryAccent = Color(0xFFFF6B1A), // Dreamcast Swirl/Triangle Orange
        secondaryAccent = Color(0xFF2563EB),
        ledColor = Color(0xFFFF6B1A)
    )
    "candycab" -> FactoryHardwareColors(
        shellTop = Color(0xFFF4F6FA), // Sega Astro City White Fiberglass
        shellFront = Color(0xFFD8DEE8),
        shellSide = Color(0xFF94A3B8),
        trimLight = Color(0xFF22C55E), // Astro City Lime Header & 1P Stick
        trimDark = Color(0xFF1E293B),
        primaryAccent = Color(0xFF22C55E),
        secondaryAccent = Color(0xFFEC4899), // 2P Pink Sanwa Buttons
        ledColor = Color(0xFF4ADE80),
        screenTop = Color(0xFF1A3A54),
        screenBottom = Color(0xFF0E1F30),
        screenGlow = Color(0xFF38BDF8)
    )

    // Microsoft Xbox
    "xbox" -> FactoryHardwareColors(
        shellTop = Color(0xFF252A27), // Matte Dark Charcoal-Green Original Xbox
        shellFront = Color(0xFF171A18),
        shellSide = Color(0xFF0E100F),
        trimLight = Color(0xFF4ADE80),
        trimDark = Color(0xFF090B0A),
        primaryAccent = Color(0xFF65E01E), // Iconic Translucent Lime Xbox Jewel
        secondaryAccent = Color(0xFF16A34A),
        ledColor = Color(0xFF65E01E)
    )
    "xbox360" -> FactoryHardwareColors(
        shellTop = Color(0xFFF3F4F0), // Creamy Matte White Launch Xbox 360
        shellFront = Color(0xFFD9DCD5),
        shellSide = Color(0xFF949991),
        trimLight = Color(0xFFCBD5E1), // Chrome Disc Tray
        trimDark = Color(0xFF475569),
        primaryAccent = Color(0xFF65E01E), // Green Ring of Light
        secondaryAccent = Color(0xFF94A3B8),
        ledColor = Color(0xFF65E01E)
    )

    // Atari Family
    "atari2600" -> FactoryHardwareColors(
        shellTop = Color(0xFF26282E), // Ribbed Black Top Deck
        shellFront = Color(0xFF9A5220), // Walnut Woodgrain Front Fascia!
        shellSide = Color(0xFF14161A),
        trimLight = Color(0xFFCBD5E1), // Aluminum Toggle Switches
        trimDark = Color(0xFF0D0E12),
        primaryAccent = Color(0xFFEA580C),
        secondaryAccent = Color(0xFFEF4444), // CX40 Red Fire Button
        ledColor = Color(0xFFEF4444)
    )
    "atari5200", "atari7800" -> FactoryHardwareColors(
        shellTop = Color(0xFF2A2D35),
        shellFront = Color(0xFF1B1E24),
        shellSide = Color(0xFF101217),
        trimLight = Color(0xFFD1D5DB), // Brushed Metal Fascia Strip
        trimDark = Color(0xFF0B0D10),
        primaryAccent = Color(0xFFEF4444),
        secondaryAccent = Color(0xFFF59E0B),
        ledColor = Color(0xFFEF4444)
    )
    "atarilynx" -> FactoryHardwareColors(
        shellTop = Color(0xFF333842),
        shellFront = Color(0xFF22262E),
        shellSide = Color(0xFF14171D),
        trimLight = Color(0xFF64748B),
        trimDark = Color(0xFF0C0E12),
        primaryAccent = Color(0xFFF59E0B), // Lynx Yellow/Orange Face Buttons
        secondaryAccent = Color(0xFFEF4444),
        ledColor = Color(0xFFEF4444),
        screenTop = Color(0xFF213C44),
        screenBottom = Color(0xFF122329),
        screenGlow = Color(0xFF38BDF8)
    )
    "atarijaguar", "atarijaguarcd" -> FactoryHardwareColors(
        shellTop = Color(0xFF282B33),
        shellFront = Color(0xFF191B21),
        shellSide = Color(0xFF0F1015),
        trimLight = Color(0xFF4B5563),
        trimDark = Color(0xFF0A0B0E),
        primaryAccent = Color(0xFFDC2626), // Jaguar Red Logo & Buttons
        secondaryAccent = Color(0xFF9CA3AF),
        ledColor = Color(0xFFEF4444)
    )

    // SNK, Bandai & NEC
    "neogeo", "neogeocd" -> FactoryHardwareColors(
        shellTop = Color(0xFF262930), // Luxury Matte Black Neo Geo AES
        shellFront = Color(0xFF17191E),
        shellSide = Color(0xFF0D0E12),
        trimLight = Color(0xFFEAB308), // Gold Neo Geo Logo & Stripe
        trimDark = Color(0xFF090A0D),
        primaryAccent = Color(0xFFEAB308),
        secondaryAccent = Color(0xFFEF4444), // Red/Yellow/Green/Blue 4-Button Arc
        ledColor = Color(0xFFEF4444)
    )
    "ngp" -> FactoryHardwareColors(
        shellTop = Color(0xFF94A3B8), // Metallic Silver/Blue NGPC
        shellFront = Color(0xFF64748B),
        shellSide = Color(0xFF334155),
        trimLight = Color(0xFFE2E8F0),
        trimDark = Color(0xFF1E293B),
        primaryAccent = Color(0xFFEF4444),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFFEF4444),
        screenTop = Color(0xFF28484C),
        screenBottom = Color(0xFF172C30),
        screenGlow = Color(0xFF5EEAD4)
    )
    "wonderswan" -> FactoryHardwareColors(
        shellTop = Color(0xFF3B669E), // Crystal Blue WonderSwan Color
        shellFront = Color(0xFF2A4D7A),
        shellSide = Color(0xFF1A3252),
        trimLight = Color(0xFFCBD5E1),
        trimDark = Color(0xFF151C28),
        primaryAccent = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFF4ADE80),
        screenTop = Color(0xFF26444E),
        screenBottom = Color(0xFF162830),
        screenGlow = Color(0xFF67E8F9)
    )
    "pcengine", "tgcd" -> FactoryHardwareColors(
        shellTop = Color(0xFF2D313B), // Charcoal TurboGrafx-16 / Duo
        shellFront = Color(0xFF1D2028),
        shellSide = Color(0xFF111318),
        trimLight = Color(0xFF64748B),
        trimDark = Color(0xFF0A0C10),
        primaryAccent = Color(0xFFFF6B1A), // TG-16 Orange Accent
        secondaryAccent = Color(0xFF14B8A6),
        ledColor = Color(0xFFFF453A)
    )
    "pcfx" -> FactoryHardwareColors(
        shellTop = Color(0xFFD6D3CB), // Warm Computer Grey PC-FX Tower
        shellFront = Color(0xFFB8B4AA),
        shellSide = Color(0xFF7D7970),
        trimLight = Color(0xFF8E8A80),
        trimDark = Color(0xFF2B2D33),
        primaryAccent = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFFEF4444),
        ledColor = Color(0xFF22C55E)
    )

    // Arcade, Classics, Computers & Fantasy
    "arcade" -> FactoryHardwareColors(
        shellTop = Color(0xFF262A36), // Classic Upright Black/Blue T-Molding Cabinet
        shellFront = Color(0xFF181B24),
        shellSide = Color(0xFF1E3A6E), // Painted Blue Arcade Side-Art Panel
        trimLight = Color(0xFF38BDF8), // Bright T-Molding Edge
        trimDark = Color(0xFF0A0C10),
        primaryAccent = Color(0xFFFACC15), // Illuminated Marquee Gold
        secondaryAccent = Color(0xFFEF4444), // Red Ball-Top Joystick & Coin Reject Glow
        ledColor = Color(0xFFFF5722),
        screenTop = Color(0xFF1A3A54),
        screenBottom = Color(0xFF0D1D2C),
        screenGlow = Color(0xFF38BDF8)
    )
    "3do" -> FactoryHardwareColors(
        shellTop = Color(0xFF2E323C),
        shellFront = Color(0xFF1D2028),
        shellSide = Color(0xFF111318),
        trimLight = Color(0xFFD4AF37),
        trimDark = Color(0xFF0A0C10),
        primaryAccent = Color(0xFFD4AF37),
        secondaryAccent = Color(0xFFEF4444),
        ledColor = Color(0xFF22C55E)
    )
    "classic" -> FactoryHardwareColors(
        shellTop = Color(0xFF302B27), // Classic Wood/Bronze Intellivision & ColecoVision
        shellFront = Color(0xFF784522),
        shellSide = Color(0xFF1B1816),
        trimLight = Color(0xFFD4AF37),
        trimDark = Color(0xFF110F0E),
        primaryAccent = Color(0xFFD4AF37),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFFEF4444)
    )
    "vectrex" -> FactoryHardwareColors(
        shellTop = Color(0xFF2B2F3A),
        shellFront = Color(0xFF1B1E26),
        shellSide = Color(0xFF101218),
        trimLight = Color(0xFF94A3B8),
        trimDark = Color(0xFF090B0E),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFA3E635),
        ledColor = Color(0xFFA3E635),
        screenTop = Color(0xFF0B1C24),
        screenBottom = Color(0xFF050D12),
        screenGlow = Color(0xFF67E8F9)
    )
    "ngage" -> FactoryHardwareColors(
        shellTop = Color(0xFF475569),
        shellFront = Color(0xFF334155),
        shellSide = Color(0xFF1E293B),
        trimLight = Color(0xFFCBD5E1),
        trimDark = Color(0xFF0F172A),
        primaryAccent = Color(0xFFFF6B1A),
        secondaryAccent = Color(0xFF10B981),
        ledColor = Color(0xFF10B981),
        screenTop = Color(0xFF22424C),
        screenBottom = Color(0xFF12242B),
        screenGlow = Color(0xFF5EEAD4)
    )
    "desktop" -> FactoryHardwareColors(
        shellTop = Color(0xFFDDD8CA), // Vintage Warm Beige CRT PC
        shellFront = Color(0xFFC4BEB0),
        shellSide = Color(0xFF8C8679),
        trimLight = Color(0xFFEAE6DA),
        trimDark = Color(0xFF2B2E33),
        primaryAccent = Color(0xFF22C55E), // Phosphor DOS Green
        secondaryAccent = Color(0xFFF59E0B),
        ledColor = Color(0xFF22C55E),
        screenTop = Color(0xFF112C1E),
        screenBottom = Color(0xFF081710),
        screenGlow = Color(0xFF4ADE80)
    )
    "computer" -> FactoryHardwareColors(
        shellTop = Color(0xFFC8BFA8), // Classic C64 Breadbin / Amiga Taupe-Beige
        shellFront = Color(0xFFACA28B),
        shellSide = Color(0xFF756D5B),
        trimLight = Color(0xFF5A5347), // Dark Brown Mechanical Keycaps
        trimDark = Color(0xFF23201C),
        primaryAccent = Color(0xFFEF4444), // Rainbow Badge Red/Orange/Blue
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFFEF4444)
    )
    "x68000" -> FactoryHardwareColors(
        shellTop = Color(0xFF3A3F4A), // Sharp X68000 Charcoal Twin-Tower
        shellFront = Color(0xFF262A33),
        shellSide = Color(0xFF161920),
        trimLight = Color(0xFF64748B),
        trimDark = Color(0xFF0D0F14),
        primaryAccent = Color(0xFFEF4444),
        secondaryAccent = Color(0xFF22C55E),
        ledColor = Color(0xFF22C55E)
    )
    "fantasy" -> FactoryHardwareColors(
        shellTop = Color(0xFF333846),
        shellFront = Color(0xFF232733),
        shellSide = Color(0xFF151821),
        trimLight = Color(0xFFFF77A8), // PICO-8 Pink
        trimDark = Color(0xFF0E1016),
        primaryAccent = Color(0xFFFF004D),
        secondaryAccent = Color(0xFF29ADFF),
        ledColor = Color(0xFF00E436),
        screenTop = Color(0xFF1D2B53),
        screenBottom = Color(0xFF0F172E),
        screenGlow = Color(0xFF29ADFF)
    )

    // Open Matte-Black Clamshell AYN Thor (Android Card — Dual-Screen Mode)
    "android" -> FactoryHardwareColors(
        shellTop = Color(0xFF242832), // Matte Obsidian Black AYN Thor Shell
        shellFront = Color(0xFF161920),
        shellSide = Color(0xFF0B0D12),
        trimLight = Color(0xFF3B4252),
        trimDark = Color(0xFF07090D),
        primaryAccent = Color(0xFF22D3EE), // Signature Hall-Stick Cyan RGB LED Ring & Top OLED Sheen
        secondaryAccent = Color(0xFF10B981), // Android Emerald Accent
        ledColor = Color(0xFF10F29A),
        screenTop = Color(0xFF162C46), // Dual AMOLED Subtle Backlit Glow
        screenBottom = Color(0xFF0B1524),
        screenGlow = Color(0xFF22D3EE)
    )
    // Matte-Black Seamless All-Glass AYN Odin 3 (Android Card — Single-Screen Mode)
    "android_odin3" -> FactoryHardwareColors(
        shellTop = Color(0xFF262B36), // Matte Carbon-Black Odin 3 Chassis
        shellFront = Color(0xFF141820),
        shellSide = Color(0xFF0A0C11),
        trimLight = Color(0xFF434C60),
        trimDark = Color(0xFF07090D),
        primaryAccent = Color(0xFF22D3EE), // Matching Signature Cyan Hall-Stick RGB LED Rings
        secondaryAccent = Color(0xFF10B981),
        ledColor = Color(0xFF22D3EE),
        screenTop = Color(0xFF172E48), // 6" 16:9 AMOLED Subtle Backlit Glow
        screenBottom = Color(0xFF0B1524),
        screenGlow = Color(0xFF22D3EE)
    )

    // Smart Library Folders (Clean Glowing Glass Emblems)
    "favorites" -> FactoryHardwareColors(
        shellTop = Color(0xFFFB7185),
        shellFront = Color(0xFFE11D48),
        shellSide = Color(0xFF881337),
        trimLight = Color(0xFFFDE047),
        trimDark = Color(0xFF4C0519),
        primaryAccent = Color(0xFFFACC15),
        secondaryAccent = Color(0xFFF43F5E),
        ledColor = Color(0xFFFACC15)
    )
    "recent" -> FactoryHardwareColors(
        shellTop = Color(0xFF38BDF8),
        shellFront = Color(0xFF0284C7),
        shellSide = Color(0xFF0C4A6E),
        trimLight = Color(0xFFE0F2FE),
        trimDark = Color(0xFF082F49),
        primaryAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFF38BDF8),
        ledColor = Color(0xFF22D3EE)
    )
    "collections" -> FactoryHardwareColors(
        shellTop = Color(0xFFFBBF24),
        shellFront = Color(0xFFD97706),
        shellSide = Color(0xFF78350F),
        trimLight = Color(0xFFFEF3C7),
        trimDark = Color(0xFF451A03),
        primaryAccent = Color(0xFFFACC15),
        secondaryAccent = Color(0xFFFB923C),
        ledColor = Color(0xFFFACC15)
    )
    else -> FactoryHardwareColors(
        shellTop = Color(0xFFA855F7),
        shellFront = Color(0xFF6366F1),
        shellSide = Color(0xFF312E81),
        trimLight = Color(0xFFE0E7FF),
        trimDark = Color(0xFF1E1B4B),
        primaryAccent = fallbackAccent,
        secondaryAccent = Color(0xFF22D3EE),
        ledColor = fallbackAccent
    )
}

/**
 * 100% hardware-accurate angled three-quarter 3D Canvas renderer for every supported console,
 * handheld, arcade machine, retro computer, open-clamshell AYN Thor (Android), and library folder.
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
        val spec = resolveFactoryHardwareColors(key, accentColor)
        val dimFactor = if (isFocused) 0f else 0.14f

        fun tone(c: Color): Color = if (dimFactor <= 0f) c else lerp(c, Color(0xFF0A0C12), dimFactor)

        val palette = Hardware3DPalette(
            shellTop = tone(spec.shellTop),
            shellFront = tone(spec.shellFront),
            shellSide = tone(spec.shellSide),
            trimLight = tone(spec.trimLight),
            trimDark = spec.trimDark,
            recess = Color(0xFF080A0F),
            outline = if (isFocused) {
                lerp(spec.shellTop, Color.White, 0.36f).copy(alpha = 0.72f)
            } else {
                lerp(spec.shellTop, Color.White, 0.18f).copy(alpha = 0.44f)
            },
            specular = Color.White.copy(alpha = if (isFocused) 0.42f else 0.24f),
            primaryAccent = tone(spec.primaryAccent),
            secondaryAccent = tone(spec.secondaryAccent),
            ledColor = spec.ledColor,
            screenTop = if (isFocused) lerp(spec.screenTop, spec.screenGlow, 0.14f) else spec.screenTop,
            screenBottom = spec.screenBottom,
            screenGlow = spec.screenGlow.copy(alpha = if (isFocused) 0.38f else 0.20f),
            strokePx = (unit * 0.013f).coerceAtLeast(1.15f),
            isFocused = isFocused
        )

        when (key) {
            // Nintendo Home Consoles + Paired Controllers
            "nes" -> drawNes3D(ox, oy, unit, palette)
            "fds" -> drawFds3D(ox, oy, unit, palette)
            "snes" -> drawSnesNa3D(ox, oy, unit, palette)
            "n64" -> drawN643D(ox, oy, unit, palette, withDd = false)
            "n64dd" -> drawN643D(ox, oy, unit, palette, withDd = true)
            "gc" -> drawGameCube3D(ox, oy, unit, palette)
            "wii" -> drawWii3D(ox, oy, unit, palette)
            "wiiu" -> drawWiiU3D(ox, oy, unit, palette)
            "switch" -> drawSwitch3D(ox, oy, unit, palette)

            // Nintendo Handhelds
            "gb" -> drawGameBoyDmg3D(ox, oy, unit, palette)
            "gbc" -> drawGameBoyColor3D(ox, oy, unit, palette)
            "gba" -> drawIndigoGba3D(ox, oy, unit, palette)
            "nds" -> drawNdsLite3D(ox, oy, unit, palette)
            "n3ds" -> drawN3ds3D(ox, oy, unit, palette)
            "virtualboy" -> drawVirtualBoy3D(ox, oy, unit, palette)
            "pokemini" -> drawPokeMini3D(ox, oy, unit, palette)

            // Sony PlayStation Launch Fat & Modern Consoles + Handhelds
            "psx" -> drawPs1Fat3D(ox, oy, unit, palette)
            "ps2" -> drawPs2Fat3D(ox, oy, unit, palette)
            "ps3" -> drawPs3Fat3D(ox, oy, unit, palette)
            "ps4" -> drawPs43D(ox, oy, unit, palette)
            "ps5" -> drawPs53D(ox, oy, unit, palette)
            "psp" -> drawPsp10003D(ox, oy, unit, palette)
            "psvita" -> drawPsVita3D(ox, oy, unit, palette)

            // Sega Home Consoles, Handhelds & Candy Cab
            "sg1000" -> drawSg10003D(ox, oy, unit, palette)
            "mastersystem" -> drawMasterSystem3D(ox, oy, unit, palette)
            "gamegear" -> drawGameGear3D(ox, oy, unit, palette)
            "megadrive" -> drawGenesisModel13D(ox, oy, unit, palette)
            "segacd" -> drawSegaCd3D(ox, oy, unit, palette)
            "sega32x" -> drawSega32x3D(ox, oy, unit, palette)
            "saturn" -> drawSaturn3D(ox, oy, unit, palette)
            "dreamcast" -> drawDreamcast3D(ox, oy, unit, palette)
            "candycab" -> drawCandyCab3D(ox, oy, unit, palette)

            // Microsoft Xbox
            "xbox" -> drawOriginalXbox3D(ox, oy, unit, palette)
            "xbox360" -> drawXbox3603D(ox, oy, unit, palette)

            // Atari
            "atari2600" -> drawAtari2600Woody3D(ox, oy, unit, palette)
            "atari5200" -> drawAtari52003D(ox, oy, unit, palette)
            "atari7800" -> drawAtari78003D(ox, oy, unit, palette)
            "atarilynx" -> drawAtariLynx3D(ox, oy, unit, palette)
            "atarijaguar" -> drawAtariJaguar3D(ox, oy, unit, palette, withCd = false)
            "atarijaguarcd" -> drawAtariJaguar3D(ox, oy, unit, palette, withCd = true)

            // SNK, Bandai & NEC
            "neogeo" -> drawNeoGeoAes3D(ox, oy, unit, palette)
            "neogeocd" -> drawNeoGeoCd3D(ox, oy, unit, palette)
            "ngp" -> drawNeoGeoPocket3D(ox, oy, unit, palette)
            "wonderswan" -> drawWonderSwan3D(ox, oy, unit, palette)
            "pcengine" -> drawPcEngine3D(ox, oy, unit, palette)
            "tgcd" -> drawTgCd3D(ox, oy, unit, palette)
            "pcfx" -> drawPcFx3D(ox, oy, unit, palette)

            // Arcade, Classics & Computers
            "arcade" -> drawArcadeCabinet3D(ox, oy, unit, palette)
            "3do" -> draw3doCdi3D(ox, oy, unit, palette)
            "classic" -> drawClassicConsole3D(ox, oy, unit, palette)
            "vectrex" -> drawVectrex3D(ox, oy, unit, palette)
            "ngage" -> drawNGage3D(ox, oy, unit, palette)
            "desktop" -> drawDesktopPc3D(ox, oy, unit, palette)
            "computer" -> drawHomeComputer3D(ox, oy, unit, palette)
            "x68000" -> drawX680003D(ox, oy, unit, palette)
            "fantasy" -> drawFantasyConsole3D(ox, oy, unit, palette)

            // Straight-On Matte-Black AYN Thor (Dual-Screen) / AYN Odin 3 (Single-Screen) & 3D Smart Folders
            "android" -> drawAynThorStraightOn(ox, oy, unit, palette)
            "android_odin3" -> drawAynOdin3StraightOn(ox, oy, unit, palette)
            "favorites" -> drawFavoritesEmblem(ox, oy, unit, palette)
            "recent" -> drawRecentEmblem(ox, oy, unit, palette)
            "collections" -> drawCollectionsEmblem(ox, oy, unit, palette)
            "consoles_folder" -> drawConsolesFolderEmblem(ox, oy, unit, palette)
            "custom_folder" -> drawCustomFolderEmblem(ox, oy, unit, palette)
            else -> drawConsolesFolderEmblem(ox, oy, unit, palette)
        }
    }
}

internal fun resolveSilhouetteKey(consoleId: String, kind: ConsoleTileKind): String {
    val normalized = consoleId.lowercase().trim()
    if (normalized == "android_odin3" || normalized == "ayn_odin3" || normalized == "odin3") {
        return "android_odin3"
    }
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

    return when (normalized) {
        ANDROID_APPS_PLATFORM_ID, "android", "ayn_thor" -> "android"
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
        "ps3", "playstation3", "playstation-3" -> "ps3"
        "ps4", "playstation4", "playstation-4" -> "ps4"
        "ps5", "playstation5", "playstation-5" -> "ps5"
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
// Shared Angled Three-Quarter 3D Studio Primitives
// =============================================================================

internal fun DrawScope.drawStudioFloorShadow(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    alpha: Float = 0.50f
) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = alpha),
                Color.Black.copy(alpha = alpha * 0.36f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = maxOf(rx, ry).coerceAtLeast(2f)
        ),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )
}

/**
 * Draws an angled three-quarter 3D extruded rectangular deck:
 * - Top deck face tilted backward-right by (`depthX`, `-depthY`)
 * - Front fascia face (`x..x+frontW`, `frontY..frontY+frontH`)
 * - Right side depth extrusion connecting top-right edge to bottom-right edge
 * - Specular top-front ridge highlight + crisp contour strokes
 */
internal fun DrawScope.draw3DExtrudedDeck(
    frontX: Float,
    frontY: Float,
    frontW: Float,
    frontH: Float,
    depthX: Float,
    depthY: Float,
    p: Hardware3DPalette,
    topColorOverride: Color? = null,
    frontColorOverride: Color? = null,
    sideColorOverride: Color? = null
) {
    val backX = frontX + depthX
    val backY = frontY - depthY

    // 1. Top Plane
    val topPath = Path().apply {
        moveTo(backX, backY)
        lineTo(backX + frontW, backY)
        lineTo(frontX + frontW, frontY)
        lineTo(frontX, frontY)
        close()
    }
    if (topColorOverride != null) {
        drawPath(
            topPath,
            brush = Brush.verticalGradient(
                listOf(lerp(topColorOverride, Color.White, 0.10f), topColorOverride),
                startY = backY,
                endY = frontY
            )
        )
    } else {
        drawPath(topPath, brush = p.topDeckBrush(backY, frontY))
    }

    // 2. Right Side Extrusion Plane
    val sidePath = Path().apply {
        moveTo(frontX + frontW, frontY)
        lineTo(backX + frontW, backY)
        lineTo(backX + frontW, backY + frontH * 0.92f)
        lineTo(frontX + frontW, frontY + frontH)
        close()
    }
    drawPath(sidePath, color = sideColorOverride ?: p.shellSide)

    // 3. Front Fascia Plane
    val frontPath = Path().apply {
        moveTo(frontX, frontY)
        lineTo(frontX + frontW, frontY)
        lineTo(frontX + frontW, frontY + frontH)
        lineTo(frontX, frontY + frontH)
        close()
    }
    if (frontColorOverride != null) {
        drawPath(
            frontPath,
            brush = Brush.verticalGradient(
                listOf(frontColorOverride, lerp(frontColorOverride, Color.Black, 0.22f)),
                startY = frontY,
                endY = frontY + frontH
            )
        )
    } else {
        drawPath(frontPath, brush = p.frontFaceBrush(frontY, frontY + frontH))
    }

    // 4. Studio Edge Lighting & Crisp Contours
    drawPath(topPath, color = p.outline, style = Stroke(width = p.strokePx * 0.85f, join = StrokeJoin.Round))
    drawPath(sidePath, color = p.outline.copy(alpha = 0.55f), style = Stroke(width = p.strokePx * 0.85f, join = StrokeJoin.Round))
    drawPath(frontPath, color = p.outline, style = Stroke(width = p.strokePx * 0.90f, join = StrokeJoin.Round))
    // Specular ridge along the front-top bevel
    drawLine(
        color = p.specular,
        start = Offset(frontX + p.strokePx, frontY),
        end = Offset(frontX + frontW - p.strokePx, frontY),
        strokeWidth = p.strokePx * 0.95f,
        cap = StrokeCap.Round
    )
}

/**
 * Draws a tilted 3D perspective disc lid ellipse on an angled top deck.
 */
internal fun DrawScope.draw3DDiscLid(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    p: Hardware3DPalette,
    centerJewelColor: Color? = null
) {
    drawOval(
        color = p.shellFront.copy(alpha = 0.55f),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = p.recess.copy(alpha = 0.82f),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = p.strokePx * 1.1f)
    )
    // Specular top arc
    drawArc(
        color = p.specular.copy(alpha = 0.35f),
        startAngle = 195f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - rx * 0.92f, cy - ry * 0.92f),
        size = Size(rx * 1.84f, ry * 1.84f),
        style = Stroke(width = p.strokePx * 0.8f)
    )
    if (centerJewelColor != null) {
        drawOval(
            color = p.recess,
            topLeft = Offset(cx - rx * 0.24f, cy - ry * 0.24f),
            size = Size(rx * 0.48f, ry * 0.48f)
        )
        drawOval(
            color = centerJewelColor,
            topLeft = Offset(cx - rx * 0.13f, cy - ry * 0.13f),
            size = Size(rx * 0.26f, ry * 0.26f)
        )
    }
}

/**
 * Draws an era-accurate backlit LCD / TFT / AMOLED / CRT screen with recessed bezel and glass sheen.
 */
internal fun DrawScope.drawEraBacklitScreen(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    radius: Float,
    p: Hardware3DPalette,
    dotMatrixGrid: Boolean = false
) {
    val tl = Offset(x, y)
    val sz = Size(w, h)
    val cr = CornerRadius(radius, radius)

    // Deep inner shadow step
    drawRoundRect(
        color = Color(0xFF05070B),
        topLeft = Offset(x - p.strokePx * 0.6f, y - p.strokePx * 0.6f),
        size = Size(w + p.strokePx * 1.2f, h + p.strokePx * 1.2f),
        cornerRadius = cr
    )

    // Era-accurate screen gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.screenTop, p.screenBottom),
            startY = y,
            endY = y + h
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = cr
    )

    // Subtle internal backlight bloom
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(p.screenGlow, Color.Transparent),
            center = Offset(x + w * 0.46f, y + h * 0.44f),
            radius = maxOf(w, h) * 0.68f
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = cr
    )

    if (dotMatrixGrid) {
        // Subtle DMG-01 dot-matrix inner pixel border
        drawRoundRect(
            color = Color(0xFF304406).copy(alpha = 0.45f),
            topLeft = Offset(x + w * 0.08f, y + h * 0.09f),
            size = Size(w * 0.84f, h * 0.82f),
            cornerRadius = CornerRadius(radius * 0.4f, radius * 0.4f),
            style = Stroke(width = p.strokePx * 0.7f)
        )
    }

    // Diagonal glass reflection streak
    val glare = Path().apply {
        moveTo(x + w * 0.08f, y)
        lineTo(x + w * 0.36f, y)
        lineTo(x + w * 0.14f, y + h)
        lineTo(x, y + h)
        close()
    }
    drawPath(glare, color = Color.White.copy(alpha = if (p.isFocused) 0.13f else 0.08f))

    // Crisp screen rim
    drawRoundRect(
        color = Color.White.copy(alpha = 0.18f),
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(width = (p.strokePx * 0.65f).coerceAtLeast(0.9f))
    )
}

/**
 * Draws a glowing power / status LED pinpoint with soft radial halo.
 */
internal fun DrawScope.drawGlowingLed(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    isFocused: Boolean
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = if (isFocused) 0.62f else 0.38f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = radius * 3.4f
        ),
        radius = radius * 3.4f,
        center = Offset(cx, cy)
    )
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
    drawCircle(color = Color.White.copy(alpha = 0.65f), radius = radius * 0.38f, center = Offset(cx - radius * 0.2f, cy - radius * 0.2f))
}

/**
 * Draws a 3D tactile cross D-pad with drop shadow and center pivot dimple.
 */
internal fun DrawScope.draw3DDPad(
    cx: Float,
    cy: Float,
    armLength: Float,
    armThick: Float,
    capColor: Color,
    shadowColor: Color = Color(0xFF06080C)
) {
    val cr = CornerRadius(armThick * 0.24f, armThick * 0.24f)
    val drop = armThick * 0.18f
    // 3D base shadow
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(cx - armLength / 2f + drop * 0.5f, cy - armThick / 2f + drop),
        size = Size(armLength, armThick),
        cornerRadius = cr
    )
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(cx - armThick / 2f + drop * 0.5f, cy - armLength / 2f + drop),
        size = Size(armThick, armLength),
        cornerRadius = cr
    )
    // Raised cap
    drawRoundRect(
        color = capColor,
        topLeft = Offset(cx - armLength / 2f, cy - armThick / 2f),
        size = Size(armLength, armThick),
        cornerRadius = cr
    )
    drawRoundRect(
        color = capColor,
        topLeft = Offset(cx - armThick / 2f, cy - armLength / 2f),
        size = Size(armThick, armLength),
        cornerRadius = cr
    )
    // Center pivot dimple
    drawCircle(
        color = lerp(capColor, Color.Black, 0.28f),
        radius = armThick * 0.26f,
        center = Offset(cx, cy)
    )
}

/**
 * Draws a raised 3D circular button cap with drop shadow and top-left specular gleam.
 */
internal fun DrawScope.draw3DButtonCap(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    concave: Boolean = false
) {
    drawCircle(
        color = Color(0xFF06080D),
        radius = radius,
        center = Offset(cx + radius * 0.12f, cy + radius * 0.22f)
    )
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
    if (concave) {
        drawCircle(
            color = lerp(color, Color.Black, 0.20f),
            radius = radius * 0.62f,
            center = Offset(cx, cy)
        )
    } else {
        drawCircle(
            color = lerp(color, Color.White, 0.35f),
            radius = radius * 0.34f,
            center = Offset(cx - radius * 0.26f, cy - radius * 0.26f)
        )
    }
}

/**
 * Draws a 3D recessed analog / Hall-effect thumbstick with optional accent ring collar.
 */
internal fun DrawScope.draw3DThumbstick(
    cx: Float,
    cy: Float,
    outerR: Float,
    capColor: Color,
    p: Hardware3DPalette,
    ringAccent: Color? = null
) {
    drawCircle(color = p.recess, radius = outerR, center = Offset(cx, cy))
    if (ringAccent != null) {
        drawCircle(
            color = ringAccent.copy(alpha = if (p.isFocused) 0.78f else 0.48f),
            radius = outerR * 0.88f,
            center = Offset(cx, cy),
            style = Stroke(width = (p.strokePx * 0.75f).coerceAtLeast(1f))
        )
    }
    // Slight 3/4 offset raised cap
    val capCx = cx - outerR * 0.05f
    val capCy = cy - outerR * 0.08f
    drawCircle(color = Color.Black.copy(alpha = 0.6f), radius = outerR * 0.68f, center = Offset(cx + outerR * 0.06f, cy + outerR * 0.08f))
    drawCircle(color = capColor, radius = outerR * 0.68f, center = Offset(capCx, capCy))
    drawCircle(
        color = lerp(capColor, Color.Black, 0.25f),
        radius = outerR * 0.44f,
        center = Offset(capCx, capCy),
        style = Stroke(width = (p.strokePx * 0.65f).coerceAtLeast(0.8f))
    )
}

internal fun DrawScope.drawVentSlats(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    count: Int,
    horizontal: Boolean,
    color: Color,
    strokeWidth: Float,
    skewX: Float = 0f
) {
    if (count <= 0) return
    for (i in 0 until count) {
        val t = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
        if (horizontal) {
            val ly = y + h * t
            val sx = skewX * (1f - t)
            drawLine(
                color = color,
                start = Offset(x + sx, ly),
                end = Offset(x + w + sx, ly),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        } else {
            val lx = x + w * t
            drawLine(
                color = color,
                start = Offset(lx + skewX, y),
                end = Offset(lx, y + h),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

// =============================================================================
// Collector-Grade 3D Smart Library Folder Emblems
// =============================================================================

/**
 * Favorites Card: Faceted 3D ruby crystal heart with multi-plane bevelled facets & golden 4-point sparkles.
 */
private fun DrawScope.drawFavoritesEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.51f
    drawStudioFloorShadow(cx, oy + u * 0.89f, u * 0.30f, u * 0.052f, alpha = 0.48f)

    // Soft ruby ambient back-glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF43F5E).copy(alpha = if (p.isFocused) 0.34f else 0.18f),
                Color.Transparent
            ),
            center = Offset(cx, cy - u * 0.02f),
            radius = u * 0.42f
        ),
        radius = u * 0.42f,
        center = Offset(cx, cy - u * 0.02f)
    )

    val topValley = Offset(cx, oy + u * 0.28f)
    val leftCrown = Offset(cx - u * 0.21f, oy + u * 0.16f)
    val leftShoulder = Offset(cx - u * 0.36f, oy + u * 0.33f)
    val leftCheek = Offset(cx - u * 0.28f, oy + u * 0.56f)
    val bottomTip = Offset(cx, oy + u * 0.82f)
    val rightCheek = Offset(cx + u * 0.28f, oy + u * 0.56f)
    val rightShoulder = Offset(cx + u * 0.36f, oy + u * 0.33f)
    val rightCrown = Offset(cx + u * 0.21f, oy + u * 0.16f)

    // Inner crystal table vertices
    val tableTop = Offset(cx, oy + u * 0.35f)
    val tableLeft = Offset(cx - u * 0.16f, oy + u * 0.36f)
    val tableRight = Offset(cx + u * 0.16f, oy + u * 0.36f)
    val tableLowLeft = Offset(cx - u * 0.11f, oy + u * 0.54f)
    val tableLowRight = Offset(cx + u * 0.11f, oy + u * 0.54f)
    val tableBottom = Offset(cx, oy + u * 0.64f)

    // 3D drop rim thickness underneath heart
    val rimShadow = Path().apply {
        moveTo(leftShoulder.x, leftShoulder.y + u * 0.024f)
        lineTo(leftCheek.x, leftCheek.y + u * 0.026f)
        lineTo(bottomTip.x, bottomTip.y + u * 0.028f)
        lineTo(rightCheek.x, rightCheek.y + u * 0.026f)
        lineTo(rightShoulder.x, rightShoulder.y + u * 0.024f)
        close()
    }
    drawPath(rimShadow, color = Color(0xFF380412).copy(alpha = 0.85f))

    fun poly(pts: List<Offset>) = Path().apply {
        pts.forEachIndexed { idx, pt -> if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
        close()
    }

    // Upper-left sunlit rose-ruby crown facets
    drawPath(poly(listOf(topValley, leftCrown, leftShoulder, tableLeft, tableTop)), color = Color(0xFFFDA4AF))
    drawPath(poly(listOf(leftShoulder, leftCheek, tableLowLeft, tableLeft)), color = Color(0xFFFB7185))
    drawPath(poly(listOf(leftCheek, bottomTip, tableBottom, tableLowLeft)), color = Color(0xFFE11D48))

    // Upper-right rich crimson & deep garnet pavilion facets
    drawPath(poly(listOf(topValley, rightCrown, rightShoulder, tableRight, tableTop)), color = Color(0xFFF43F5E))
    drawPath(poly(listOf(rightShoulder, rightCheek, tableLowRight, tableRight)), color = Color(0xFFBE123C))
    drawPath(poly(listOf(rightCheek, bottomTip, tableBottom, tableLowRight)), color = Color(0xFF881337))

    // Central cut-ruby crystal table facet
    val centerTable = poly(listOf(tableTop, tableRight, tableLowRight, tableBottom, tableLowLeft, tableLeft))
    drawPath(
        centerTable,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFE4E6), Color(0xFFF43F5E), Color(0xFF9F1239)),
            start = tableLeft,
            end = tableLowRight
        )
    )

    // Specular facet ridge lines
    val ridgeColor = Color.White.copy(alpha = if (p.isFocused) 0.50f else 0.32f)
    val ridgeStroke = (p.strokePx * 0.72f).coerceAtLeast(0.85f)
    drawPath(centerTable, color = ridgeColor, style = Stroke(width = ridgeStroke, join = StrokeJoin.Round))
    listOf(
        topValley to tableTop,
        leftCrown to tableLeft,
        leftShoulder to tableLeft,
        leftCheek to tableLowLeft,
        bottomTip to tableBottom,
        rightCrown to tableRight,
        rightShoulder to tableRight,
        rightCheek to tableLowRight
    ).forEach { (a, b) ->
        drawLine(color = ridgeColor.copy(alpha = 0.34f), start = a, end = b, strokeWidth = ridgeStroke * 0.85f)
    }

    // Outer perimeter crystal contour
    val outerHeart = poly(
        listOf(topValley, leftCrown, leftShoulder, leftCheek, bottomTip, rightCheek, rightShoulder, rightCrown)
    )
    drawPath(
        outerHeart,
        color = Color(0xFFFFE4E6).copy(alpha = if (p.isFocused) 0.84f else 0.56f),
        style = Stroke(width = p.strokePx * 1.15f, join = StrokeJoin.Round)
    )

    // Golden 4-point sparkles orbiting the ruby heart
    drawGoldSparkle4Pt(ox + u * 0.81f, oy + u * 0.20f, u * 0.105f, p.isFocused)
    drawGoldSparkle4Pt(ox + u * 0.16f, oy + u * 0.67f, u * 0.082f, p.isFocused)
    drawGoldSparkle4Pt(ox + u * 0.80f, oy + u * 0.72f, u * 0.062f, p.isFocused)
}

private fun DrawScope.drawGoldSparkle4Pt(cx: Float, cy: Float, r: Float, isFocused: Boolean) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFACC15).copy(alpha = if (isFocused) 0.45f else 0.25f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = r * 1.35f
        ),
        radius = r * 1.35f,
        center = Offset(cx, cy)
    )
    val waist = r * 0.26f
    val star = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx + waist * 0.45f, cy - waist * 0.45f, cx + r, cy)
        quadraticTo(cx + waist * 0.45f, cy + waist * 0.45f, cx, cy + r)
        quadraticTo(cx - waist * 0.45f, cy + waist * 0.45f, cx - r, cy)
        quadraticTo(cx - waist * 0.45f, cy - waist * 0.45f, cx, cy - r)
        close()
    }
    drawPath(
        star,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFEF9C3), Color(0xFFFACC15), Color(0xFFD97706)),
            startY = cy - r,
            endY = cy + r
        )
    )
    drawCircle(color = Color.White.copy(alpha = 0.82f), radius = r * 0.15f, center = Offset(cx, cy))
}

/**
 * Recent Card: 3D precision chronometer with brushed-titanium bezel, recessed obsidian dial,
 * glowing cyan-emerald rewind sweep arc + arrowhead, 12 hour ticks, and raised 3D hands.
 */
private fun DrawScope.drawRecentEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.52f
    val r = u * 0.33f
    drawStudioFloorShadow(cx, oy + u * 0.90f, u * 0.29f, u * 0.05f, alpha = 0.48f)

    // Top chronometer crown pusher + side lug button
    drawRoundRect(
        color = Color(0xFF64748B),
        topLeft = Offset(cx - u * 0.045f, cy - r - u * 0.075f),
        size = Size(u * 0.09f, u * 0.055f),
        cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7))),
        topLeft = Offset(cx - u * 0.068f, cy - r - u * 0.105f),
        size = Size(u * 0.136f, u * 0.042f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )

    // 3D lower chassis extrusion shadow
    drawCircle(
        color = Color(0xFF082F49),
        radius = r,
        center = Offset(cx, cy + u * 0.024f)
    )

    // Brushed metallic sapphire-titanium outer bezel
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFF082F49)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = if (p.isFocused) 0.65f else 0.40f),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = p.strokePx * 1.1f)
    )

    // Recessed deep obsidian chronometer dial
    val dialR = r * 0.82f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF102033), Color(0xFF070C16), Color(0xFF04070D)),
            center = Offset(cx - dialR * 0.15f, cy - dialR * 0.18f),
            radius = dialR * 1.15f
        ),
        radius = dialR,
        center = Offset(cx, cy)
    )

    // 12 precision hour tick marks around inner dial
    for (h in 0 until 12) {
        val ang = (-90.0 + h * 30.0) * PI / 180.0
        val major = h % 3 == 0
        val rOuter = dialR * 0.90f
        val rInner = dialR * (if (major) 0.74f else 0.81f)
        drawLine(
            color = if (major) Color(0xFFBAE6FD) else Color(0xFF64748B),
            start = Offset(cx + (rInner * cos(ang)).toFloat(), cy + (rInner * sin(ang)).toFloat()),
            end = Offset(cx + (rOuter * cos(ang)).toFloat(), cy + (rOuter * sin(ang)).toFloat()),
            strokeWidth = if (major) p.strokePx * 1.25f else p.strokePx * 0.75f,
            cap = StrokeCap.Round
        )
    }

    // Glowing cyan -> emerald rewind sweep arc + crisp arrowhead
    val arcR = dialR * 0.62f
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(Color(0xFF10F29A), Color(0xFF22D3EE), Color(0xFF38BDF8), Color(0xFF10F29A)),
            center = Offset(cx, cy)
        ),
        startAngle = -55f,
        sweepAngle = -230f,
        useCenter = false,
        topLeft = Offset(cx - arcR, cy - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = p.strokePx * 2.2f, cap = StrokeCap.Round)
    )
    // Rewind arrowhead at counter-clockwise tip (-285 deg = 75 deg)
    val tipAngle = (-285.0) * PI / 180.0
    val tipX = cx + (arcR * cos(tipAngle)).toFloat()
    val tipY = cy + (arcR * sin(tipAngle)).toFloat()
    val arrowSize = u * 0.044f
    val arrow = Path().apply {
        moveTo(tipX + arrowSize * 0.75f, tipY - arrowSize * 0.15f)
        lineTo(tipX - arrowSize * 0.55f, tipY - arrowSize * 0.70f)
        lineTo(tipX - arrowSize * 0.35f, tipY + arrowSize * 0.65f)
        close()
    }
    drawPath(arrow, color = Color(0xFF22D3EE))

    // Raised 3D luminous chronometer hands + glowing jewel pivot
    drawLine(
        color = Color(0xFF10F29A),
        start = Offset(cx, cy),
        end = Offset(cx, cy - dialR * 0.54f),
        strokeWidth = p.strokePx * 2.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(cx, cy),
        end = Offset(cx + dialR * 0.40f, cy + dialR * 0.20f),
        strokeWidth = p.strokePx * 1.8f,
        cap = StrokeCap.Round
    )
    drawGlowingLed(cx, cy, u * 0.026f, Color(0xFF22D3EE), p.isFocused)
}

/**
 * Collections Card: Fanned trio of 3D collector game cases with distinct color-coded 3D spines
 * (Electric Cyan, Royal Violet, Trophy Gold) and glossy cover windows.
 */
private fun DrawScope.drawCollectionsEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.89f, u * 0.37f, u * 0.055f, alpha = 0.50f)

    fun drawCollectorCase3D(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        spineW: Float,
        tiltX: Float,
        spineTop: Color,
        spineBottom: Color,
        coverTop: Color,
        coverBottom: Color,
        badgeAccent: Color
    ) {
        // Left 3D extruded collector spine
        val spine = Path().apply {
            moveTo(x + tiltX, y)
            lineTo(x + spineW + tiltX, y - u * 0.012f)
            lineTo(x + spineW, y + h - u * 0.012f)
            lineTo(x, y + h)
            close()
        }
        // Front 3D cover box face
        val cover = Path().apply {
            moveTo(x + spineW + tiltX, y - u * 0.012f)
            lineTo(x + spineW + w + tiltX, y + u * 0.016f)
            lineTo(x + spineW + w, y + h + u * 0.016f)
            lineTo(x + spineW, y + h - u * 0.012f)
            close()
        }

        drawPath(
            spine,
            brush = Brush.verticalGradient(
                colors = listOf(spineTop, spineBottom),
                startY = y,
                endY = y + h
            )
        )
        drawPath(
            cover,
            brush = Brush.verticalGradient(
                colors = listOf(coverTop, coverBottom),
                startY = y,
                endY = y + h
            )
        )

        // Spine collector header band & bottom number pill
        drawLine(
            color = Color.White.copy(alpha = 0.72f),
            start = Offset(x + spineW * 0.50f + tiltX * 0.86f, y + h * 0.12f),
            end = Offset(x + spineW * 0.50f + tiltX * 0.52f, y + h * 0.44f),
            strokeWidth = (spineW * 0.30f).coerceAtLeast(1.4f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF090C14).copy(alpha = 0.75f),
            radius = spineW * 0.24f,
            center = Offset(x + spineW * 0.50f + tiltX * 0.16f, y + h * 0.84f)
        )

        // Cover header banner + framed artwork window + foil emblem
        val winX = x + spineW + w * 0.13f + tiltX * 0.65f
        val winY = y + h * 0.15f
        val winW = w * 0.74f
        val winH = h * 0.66f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(badgeAccent.copy(alpha = 0.45f), Color(0xFF0A0F1D).copy(alpha = 0.85f)),
                start = Offset(winX, winY),
                end = Offset(winX + winW, winY + winH)
            ),
            topLeft = Offset(winX, winY),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(u * 0.024f, u * 0.024f)
        )
        drawCircle(
            color = badgeAccent.copy(alpha = 0.85f),
            radius = minOf(winW, winH) * 0.22f,
            center = Offset(winX + winW * 0.50f, winY + winH * 0.48f)
        )

        // Glossy sleeve reflection & crisp case borders
        drawPath(
            spine,
            color = Color.White.copy(alpha = if (p.isFocused) 0.55f else 0.34f),
            style = Stroke(width = p.strokePx * 0.9f, join = StrokeJoin.Round)
        )
        drawPath(
            cover,
            color = Color.White.copy(alpha = if (p.isFocused) 0.45f else 0.26f),
            style = Stroke(width = p.strokePx * 0.9f, join = StrokeJoin.Round)
        )
    }

    // 1. Back-left fanned case (Electric Cyan Spine + Deep Sapphire Cover)
    drawCollectorCase3D(
        x = ox + u * 0.11f,
        y = oy + u * 0.21f,
        w = u * 0.34f,
        h = u * 0.58f,
        spineW = u * 0.082f,
        tiltX = -u * 0.032f,
        spineTop = Color(0xFF67E8F9),
        spineBottom = Color(0xFF0284C7),
        coverTop = Color(0xFF1E3A8A),
        coverBottom = Color(0xFF0B132B),
        badgeAccent = Color(0xFF22D3EE)
    )

    // 2. Center-mid fanned case (Royal Violet Spine + Indigo Cover)
    drawCollectorCase3D(
        x = ox + u * 0.28f,
        y = oy + u * 0.15f,
        w = u * 0.36f,
        h = u * 0.62f,
        spineW = u * 0.086f,
        tiltX = u * 0.004f,
        spineTop = Color(0xFFE879F9),
        spineBottom = Color(0xFF7E22CE),
        coverTop = Color(0xFF4C1D95),
        coverBottom = Color(0xFF160B30),
        badgeAccent = Color(0xFFA855F7)
    )

    // 3. Front-right hero collector case (Trophy Gold Spine + Warm Crimson-Amber Cover)
    drawCollectorCase3D(
        x = ox + u * 0.45f,
        y = oy + u * 0.23f,
        w = u * 0.37f,
        h = u * 0.61f,
        spineW = u * 0.090f,
        tiltX = u * 0.026f,
        spineTop = Color(0xFFFEF08A),
        spineBottom = Color(0xFFD97706),
        coverTop = Color(0xFF9A3412),
        coverBottom = Color(0xFF270E07),
        badgeAccent = Color(0xFFFACC15)
    )
}

/**
 * All Games Card: Glowing 3D Infinity (`∞`) emblem interwoven with game media
 * (iridescent 3D optical game disc, grooved 3D ROM cartridge, and 4 floating 3D ABXY jewels).
 */
private fun DrawScope.drawConsolesFolderEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    val cx = ox + u * 0.50f
    val cy = oy + u * 0.53f
    drawStudioFloorShadow(cx, oy + u * 0.89f, u * 0.38f, u * 0.055f, alpha = 0.48f)

    // 1. Background Right: Iridescent 3D Optical Game Disc
    val discCx = ox + u * 0.67f
    val discCy = oy + u * 0.33f
    val discR = u * 0.21f
    drawCircle(
        color = Color(0xFF0A0F1D),
        radius = discR,
        center = Offset(discCx, discCy + u * 0.015f)
    )
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFF38BDF8),
                Color(0xFFE0F2FE),
                Color(0xFFA855F7),
                Color(0xFF67E8F9),
                Color(0xFFF472B6),
                Color(0xFFCBD5E1),
                Color(0xFF38BDF8)
            ),
            center = Offset(discCx, discCy)
        ),
        radius = discR,
        center = Offset(discCx, discCy)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.58f),
        radius = discR,
        center = Offset(discCx, discCy),
        style = Stroke(width = p.strokePx * 0.9f)
    )
    // Polycarbonate inner clamping ring & spindle hole
    drawCircle(color = Color(0xFF1E293B), radius = discR * 0.36f, center = Offset(discCx, discCy))
    drawCircle(color = Color(0xFF94A3B8), radius = discR * 0.36f, center = Offset(discCx, discCy), style = Stroke(width = p.strokePx * 0.7f))
    drawCircle(color = Color(0xFF07090F), radius = discR * 0.16f, center = Offset(discCx, discCy))

    // 2. Background Left-Center: Grooved 3D ROM Cartridge with Holographic Label & Gold Pins
    val cartX = ox + u * 0.21f
    val cartY = oy + u * 0.15f
    val cartW = u * 0.33f
    val cartH = u * 0.39f
    val cartCr = CornerRadius(u * 0.032f, u * 0.032f)
    drawRoundRect(
        color = Color(0xFF0D1322),
        topLeft = Offset(cartX + u * 0.018f, cartY + u * 0.018f),
        size = Size(cartW, cartH),
        cornerRadius = cartCr
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A)),
            startY = cartY,
            endY = cartY + cartH
        ),
        topLeft = Offset(cartX, cartY),
        size = Size(cartW, cartH),
        cornerRadius = cartCr
    )
    drawRoundRect(
        color = Color(0xFF94A3B8).copy(alpha = 0.65f),
        topLeft = Offset(cartX, cartY),
        size = Size(cartW, cartH),
        cornerRadius = cartCr,
        style = Stroke(width = p.strokePx * 0.9f)
    )
    // Cartridge top grip grooves
    for (g in 0..2) {
        val gy = cartY + u * (0.035f + g * 0.022f)
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(cartX + cartW * 0.18f, gy),
            end = Offset(cartX + cartW * 0.82f, gy),
            strokeWidth = p.strokePx * 0.8f,
            cap = StrokeCap.Round
        )
    }
    // Glowing holographic cartridge artwork label
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF22D3EE), Color(0xFF6366F1), Color(0xFFA855F7)),
            start = Offset(cartX, cartY + cartH * 0.26f),
            end = Offset(cartX + cartW, cartY + cartH * 0.76f)
        ),
        topLeft = Offset(cartX + cartW * 0.14f, cartY + cartH * 0.26f),
        size = Size(cartW * 0.72f, cartH * 0.46f),
        cornerRadius = CornerRadius(u * 0.018f, u * 0.018f)
    )
    // Gold edge-connector pins peeking at bottom of cartridge
    for (pin in 0..4) {
        val px = cartX + cartW * (0.22f + pin * 0.14f)
        drawLine(
            color = Color(0xFFFACC15),
            start = Offset(px, cartY + cartH * 0.82f),
            end = Offset(px, cartY + cartH * 0.94f),
            strokeWidth = p.strokePx * 1.1f,
            cap = StrokeCap.Round
        )
    }

    // 3. Foreground Hero: Volumetric 3D Prismatic Cyan -> Violet Infinity (`∞`) Emblem
    fun buildInfinityPath(dy: Float): Path {
        val lobeX = u * 0.255f
        val lobeY = u * 0.205f
        val yMid = cy + dy
        return Path().apply {
            moveTo(cx, yMid)
            cubicTo(
                cx + lobeX * 0.52f, yMid - lobeY,
                cx + lobeX * 1.48f, yMid - lobeY,
                cx + lobeX * 1.48f, yMid
            )
            cubicTo(
                cx + lobeX * 1.48f, yMid + lobeY,
                cx + lobeX * 0.52f, yMid + lobeY,
                cx, yMid
            )
            cubicTo(
                cx - lobeX * 0.52f, yMid - lobeY,
                cx - lobeX * 1.48f, yMid - lobeY,
                cx - lobeX * 1.48f, yMid
            )
            cubicTo(
                cx - lobeX * 1.48f, yMid + lobeY,
                cx - lobeX * 0.52f, yMid + lobeY,
                cx, yMid
            )
            close()
        }
    }

    val ribbonW = u * 0.092f
    // Soft ambient neon halo
    drawPath(
        path = buildInfinityPath(0f),
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF22D3EE).copy(alpha = if (p.isFocused) 0.34f else 0.18f),
                Color(0xFFA855F7).copy(alpha = if (p.isFocused) 0.34f else 0.18f)
            ),
            startX = ox + u * 0.10f,
            endX = ox + u * 0.90f
        ),
        style = Stroke(width = ribbonW * 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // 3D extruded dark-indigo underside thickness
    drawPath(
        path = buildInfinityPath(u * 0.026f),
        color = Color(0xFF0B132B).copy(alpha = 0.95f),
        style = Stroke(width = ribbonW * 1.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Main 3D Cyan -> Sapphire -> Violet -> Magenta prismatic ribbon body
    val mainInfinity = buildInfinityPath(0f)
    drawPath(
        path = mainInfinity,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF22D3EE),
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFA855F7),
                Color(0xFFE879F9)
            ),
            startX = ox + u * 0.12f,
            endX = ox + u * 0.88f
        ),
        style = Stroke(width = ribbonW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Specular inner glass core highlight along the 3D ribbon
    drawPath(
        path = buildInfinityPath(-u * 0.008f),
        color = Color.White.copy(alpha = if (p.isFocused) 0.62f else 0.42f),
        style = Stroke(width = ribbonW * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 4. Four Floating 3D ABXY Colored Jewel Buttons Accenting Foreground
    draw3DButtonCap(ox + u * 0.77f, oy + u * 0.72f, u * 0.026f, Color(0xFFFACC15))
    draw3DButtonCap(ox + u * 0.84f, oy + u * 0.78f, u * 0.026f, Color(0xFFEF4444))
    draw3DButtonCap(ox + u * 0.77f, oy + u * 0.84f, u * 0.026f, Color(0xFF22C55E))
    draw3DButtonCap(ox + u * 0.70f, oy + u * 0.78f, u * 0.026f, Color(0xFF38BDF8))
}

/**
 * Custom Folder Card: Open 3D frosted-glass app vault folder with glowing miniature 3D app tiles inside.
 */
private fun DrawScope.drawCustomFolderEmblem(ox: Float, oy: Float, u: Float, p: Hardware3DPalette) {
    drawStudioFloorShadow(ox + u * 0.50f, oy + u * 0.89f, u * 0.36f, u * 0.052f, alpha = 0.46f)

    val x = ox + u * 0.12f
    val backY = oy + u * 0.24f
    val w = u * 0.76f
    val h = u * 0.56f
    val cr = CornerRadius(u * 0.06f, u * 0.06f)

    // 1. Rear anodized folder backplate + top left tab
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.primaryAccent, lerp(p.primaryAccent, Color(0xFF1E1B4B), 0.55f)),
            startY = backY - u * 0.09f,
            endY = backY + u * 0.08f
        ),
        topLeft = Offset(x + u * 0.02f, backY - u * 0.085f),
        size = Size(w * 0.40f, u * 0.16f),
        cornerRadius = CornerRadius(u * 0.042f, u * 0.042f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(lerp(p.shellFront, p.primaryAccent, 0.35f), Color(0xFF0E1322)),
            startY = backY,
            endY = backY + h
        ),
        topLeft = Offset(x + u * 0.02f, backY),
        size = Size(w - u * 0.04f, h * 0.92f),
        cornerRadius = cr
    )

    // 2. Three glowing 3D miniature app tiles emerging from inside the vault pocket
    data class MiniTile(val tx: Float, val ty: Float, val topC: Color, val botC: Color)
    val tiles = listOf(
        MiniTile(x + w * 0.12f, backY + u * 0.06f, Color(0xFF38BDF8), Color(0xFF1D4ED8)),
        MiniTile(x + w * 0.38f, backY + u * 0.01f, Color(0xFFE879F9), Color(0xFF7E22CE)),
        MiniTile(x + w * 0.63f, backY + u * 0.07f, Color(0xFF34D399), Color(0xFF047857))
    )
    val tileSize = u * 0.19f
    val tileCr = CornerRadius(u * 0.042f, u * 0.042f)
    tiles.forEach { t ->
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(t.tx + u * 0.01f, t.ty + u * 0.015f),
            size = Size(tileSize, tileSize),
            cornerRadius = tileCr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(t.topC, t.botC), startY = t.ty, endY = t.ty + tileSize),
            topLeft = Offset(t.tx, t.ty),
            size = Size(tileSize, tileSize),
            cornerRadius = tileCr
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(t.tx, t.ty),
            size = Size(tileSize, tileSize),
            cornerRadius = tileCr,
            style = Stroke(width = p.strokePx * 0.8f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = tileSize * 0.20f,
            center = Offset(t.tx + tileSize * 0.50f, t.ty + tileSize * 0.44f)
        )
    }

    // 3. Forward-tilted 3D translucent frosted-glass front folder pocket
    val flapTopY = backY + h * 0.30f
    val flapBotY = backY + h
    val flap = Path().apply {
        moveTo(x - u * 0.015f, flapTopY)
        lineTo(x + w + u * 0.015f, flapTopY)
        lineTo(x + w - u * 0.02f, flapBotY)
        lineTo(x + u * 0.02f, flapBotY)
        close()
    }
    drawPath(
        flap,
        brush = Brush.verticalGradient(
            colors = listOf(
                lerp(p.shellTop, Color.White, 0.24f).copy(alpha = 0.90f),
                lerp(p.shellFront, p.primaryAccent, 0.28f).copy(alpha = 0.94f),
                Color(0xFF0D1220).copy(alpha = 0.96f)
            ),
            startY = flapTopY,
            endY = flapBotY
        )
    )
    drawPath(
        flap,
        color = Color.White.copy(alpha = if (p.isFocused) 0.62f else 0.38f),
        style = Stroke(width = p.strokePx * 1.1f, join = StrokeJoin.Round)
    )
    // Luminous specular rim across top bevel of frosted front pocket
    drawLine(
        color = Color.White.copy(alpha = if (p.isFocused) 0.78f else 0.50f),
        start = Offset(x + u * 0.04f, flapTopY + p.strokePx),
        end = Offset(x + w - u * 0.04f, flapTopY + p.strokePx),
        strokeWidth = p.strokePx * 1.25f,
        cap = StrokeCap.Round
    )
}
