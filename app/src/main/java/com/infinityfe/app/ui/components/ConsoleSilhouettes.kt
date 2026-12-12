package com.infinityfe.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.CONSOLES_FOLDER_ID
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind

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
)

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
            // Nintendo Home Consoles (Flat 2D Straight-On)
            "nes" -> drawNes2D(ox, oy, unit, palette)
            "fds" -> drawFds2D(ox, oy, unit, palette)
            "snes" -> drawSnes2D(ox, oy, unit, palette)
            "n64" -> drawN642D(ox, oy, unit, palette, withDd = false)
            "n64dd" -> drawN642D(ox, oy, unit, palette, withDd = true)
            "gc" -> drawGameCube2D(ox, oy, unit, palette)
            "wii" -> drawWii2D(ox, oy, unit, palette)
            "wiiu" -> drawWiiU2D(ox, oy, unit, palette)
            "switch" -> drawSwitch2D(ox, oy, unit, palette)

            // Nintendo Handhelds (Flat 2D Straight-On)
            "gb" -> drawGameBoy2D(ox, oy, unit, palette)
            "gbc" -> drawGameBoyColor2D(ox, oy, unit, palette)
            "gba" -> drawGba2D(ox, oy, unit, palette)
            "nds" -> drawNds2D(ox, oy, unit, palette, is3ds = false)
            "n3ds" -> drawNds2D(ox, oy, unit, palette, is3ds = true)
            "virtualboy" -> drawVirtualBoy2D(ox, oy, unit, palette)
            "pokemini" -> drawPokeMini2D(ox, oy, unit, palette)

            // Sony PlayStation Consoles & Handhelds (Flat 2D Straight-On)
            "psx" -> drawPs12D(ox, oy, unit, palette)
            "ps2" -> drawPs22D(ox, oy, unit, palette)
            "ps3" -> drawPs32D(ox, oy, unit, palette)
            "ps4" -> drawPs42D(ox, oy, unit, palette)
            "ps5" -> drawPs52D(ox, oy, unit, palette)
            "psp" -> drawPsp2D(ox, oy, unit, palette, isVita = false)
            "psvita" -> drawPsp2D(ox, oy, unit, palette, isVita = true)

            // Sega Home Consoles, Handhelds & Candy Cab (Flat 2D Straight-On)
            "sg1000" -> drawMasterSystem2D(ox, oy, unit, palette)
            "mastersystem" -> drawMasterSystem2D(ox, oy, unit, palette)
            "gamegear" -> drawGameGear2D(ox, oy, unit, palette)
            "megadrive" -> drawGenesis2D(ox, oy, unit, palette)
            "segacd" -> drawSegaCd2D(ox, oy, unit, palette)
            "sega32x" -> drawSega32x2D(ox, oy, unit, palette)
            "saturn" -> drawSaturn2D(ox, oy, unit, palette)
            "dreamcast" -> drawDreamcast2D(ox, oy, unit, palette)
            "candycab" -> drawArcade2D(ox, oy, unit, palette, isCandyCab = true)

            // Microsoft Xbox (Flat 2D Straight-On)
            "xbox" -> drawXbox2D(ox, oy, unit, palette)
            "xbox360" -> drawXbox3602D(ox, oy, unit, palette)

            // Atari (Flat 2D Straight-On)
            "atari2600" -> drawAtari26002D(ox, oy, unit, palette)
            "atari5200" -> drawAtariModern2D(ox, oy, unit, palette, isJaguar = false)
            "atari7800" -> drawAtariModern2D(ox, oy, unit, palette, isJaguar = false)
            "atarilynx" -> drawAtariLynx2D(ox, oy, unit, palette)
            "atarijaguar" -> drawAtariModern2D(ox, oy, unit, palette, isJaguar = true, withCd = false)
            "atarijaguarcd" -> drawAtariModern2D(ox, oy, unit, palette, isJaguar = true, withCd = true)

            // SNK, Bandai & NEC (Flat 2D Straight-On)
            "neogeo" -> drawNeoGeo2D(ox, oy, unit, palette, isCd = false)
            "neogeocd" -> drawNeoGeo2D(ox, oy, unit, palette, isCd = true)
            "ngp" -> drawNeoGeoPocket2D(ox, oy, unit, palette)
            "wonderswan" -> drawWonderSwan2D(ox, oy, unit, palette)
            "pcengine" -> drawPcEngine2D(ox, oy, unit, palette, isCd = false)
            "tgcd" -> drawPcEngine2D(ox, oy, unit, palette, isCd = true)
            "pcfx" -> drawPcEngine2D(ox, oy, unit, palette, isCd = true)

            // Arcade, Classics & Computers (Flat 2D Straight-On)
            "arcade" -> drawArcade2D(ox, oy, unit, palette, isCandyCab = false)
            "3do" -> drawClassicConsole2D(ox, oy, unit, palette)
            "classic" -> drawClassicConsole2D(ox, oy, unit, palette)
            "vectrex" -> drawVectrex2D(ox, oy, unit, palette)
            "ngage" -> drawGba2D(ox, oy, unit, palette)
            "desktop" -> drawDesktopPc2D(ox, oy, unit, palette)
            "computer" -> drawHomeComputer2D(ox, oy, unit, palette)
            "x68000" -> drawDesktopPc2D(ox, oy, unit, palette)
            "fantasy" -> drawFantasyConsole2D(ox, oy, unit, palette)

            // Straight-On Matte-Black AYN Thor (Dual-Screen) / AYN Odin 3 (Single-Screen) & Minimal Glowing Smart Folders
            "android" -> drawAynThorStraightOn(ox, oy, unit, palette, showAndroidLogo = true)
            "android_odin3" -> drawAynOdin3StraightOn(ox, oy, unit, palette, showAndroidLogo = true)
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
