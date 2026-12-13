package com.infinityfe.app.display

import androidx.compose.runtime.Immutable

@Immutable
data class ConsoleEncyclopediaEntry(
    val name: String,
    val releaseDate: String,
    val manufacturer: String,
    val description: String,
    val isSystemHardware: Boolean = true
)

/**
 * Curated historical console encyclopedia shown on the 3.92" bottom companion display
 * whenever the user highlights a console on the top-screen root carousel.
 */
fun consoleEncyclopediaFor(
    platformId: String,
    fallbackName: String = platformId.uppercase()
): ConsoleEncyclopediaEntry {
    val key = platformId.trim().lowercase()
    return ENCYCLOPEDIA_BY_ID[key]
        ?: resolveQuickFolderEntry(key, fallbackName)
        ?: ConsoleEncyclopediaEntry(
            name = fallbackName.ifBlank { platformId.uppercase() },
            releaseDate = "Classic System",
            manufacturer = "Game Console",
            description = "Browse your $fallbackName library, cover artwork, and saved games. Open this console on the top screen to view titles and launch directly into your configured player."
        )
}

private fun resolveQuickFolderEntry(key: String, fallbackName: String): ConsoleEncyclopediaEntry? = when {
    key == ALL_GAMES_FOLDER_ID -> ConsoleEncyclopediaEntry(
        name = "All Games",
        releaseDate = "Full Collection",
        manufacturer = "Infinity Library",
        description = "Every retro console ROM and installed Android game in one unified library. Sort by title, recent play, or console to jump straight into anything you own.",
        isSystemHardware = false
    )
    key == FAVORITES_FOLDER_ID -> ConsoleEncyclopediaEntry(
        name = "Favorites",
        releaseDate = "Curated Shelf",
        manufacturer = "Infinity Library",
        description = "Your personally starred classics and daily go-to games across every platform. Mark any title as a favorite to keep it one click away.",
        isSystemHardware = false
    )
    key == RECENT_FOLDER_ID -> ConsoleEncyclopediaEntry(
        name = "Recently Played",
        releaseDate = "Quick Resume",
        manufacturer = "Infinity Library",
        description = "Jump straight back into the games you launched most recently, ordered from your latest session with tracked play time.",
        isSystemHardware = false
    )
    key == ANDROID_APPS_PLATFORM_ID -> ConsoleEncyclopediaEntry(
        name = "Android Games & Apps",
        releaseDate = "2008 – Present",
        manufacturer = "Google / Android",
        description = "Native Android games, cloud streaming clients, and apps installed directly on your handheld, ready to launch alongside your retro consoles.",
        isSystemHardware = false
    )
    key == COLLECTIONS_FOLDER_ID || parseCustomFolderId(key) != null -> ConsoleEncyclopediaEntry(
        name = fallbackName.ifBlank { "Custom Collection" },
        releaseDate = "Custom Folder",
        manufacturer = "User Collection",
        description = "A custom-curated shelf organizing your hand-picked games, franchises, or Android shortcuts into one dedicated space.",
        isSystemHardware = false
    )
    else -> null
}

private val ENCYCLOPEDIA_BY_ID: Map<String, ConsoleEncyclopediaEntry> = mapOf(
    // Nintendo Home & Handheld
    "nes" to ConsoleEncyclopediaEntry(
        name = "Nintendo Entertainment System",
        releaseDate = "July 15, 1983 (JP) / Oct 18, 1985 (NA)",
        manufacturer = "Nintendo",
        description = "The 8-bit home console that revitalized the video game industry worldwide. Home to legendary franchises like Super Mario Bros., The Legend of Zelda, Metroid, and Mega Man."
    ),
    "famicom" to ConsoleEncyclopediaEntry(
        name = "Family Computer (Famicom)",
        releaseDate = "July 15, 1983",
        manufacturer = "Nintendo",
        description = "Nintendo's iconic red-and-white 8-bit Japanese home console with built-in twin controllers and an expansive cartridge and Disk System library."
    ),
    "fds" to ConsoleEncyclopediaEntry(
        name = "Famicom Disk System",
        releaseDate = "February 21, 1986",
        manufacturer = "Nintendo",
        description = "A magnetic floppy-disk peripheral for Japan's Famicom offering save support, extra wavetable audio, and the original releases of Zelda and Metroid."
    ),
    "snes" to ConsoleEncyclopediaEntry(
        name = "Super Nintendo Entertainment System",
        releaseDate = "Nov 21, 1990 (JP) / Aug 23, 1991 (NA)",
        manufacturer = "Nintendo",
        description = "Nintendo's 16-bit powerhouse famous for lush Mode 7 effects, Sony SPC700 audio, and timeless masterpieces like Chrono Trigger, Super Metroid, and A Link to the Past."
    ),
    "sfc" to ConsoleEncyclopediaEntry(
        name = "Super Famicom",
        releaseDate = "November 21, 1990",
        manufacturer = "Nintendo",
        description = "The Japanese 16-bit successor to the Famicom, celebrated for its colorful four-button controller and one of the deepest RPG libraries ever created."
    ),
    "n64" to ConsoleEncyclopediaEntry(
        name = "Nintendo 64",
        releaseDate = "June 23, 1996 (JP) / Sept 29, 1996 (NA)",
        manufacturer = "Nintendo",
        description = "A 64-bit cartridge console that pioneered modern 3D camera controls, analog sticks, and four-player couch multiplayer with Super Mario 64, Ocarina of Time, and GoldenEye."
    ),
    "gc" to ConsoleEncyclopediaEntry(
        name = "Nintendo GameCube",
        releaseDate = "Sept 14, 2001 (JP) / Nov 18, 2001 (NA)",
        manufacturer = "Nintendo",
        description = "Compact sixth-generation mini-DVD console beloved for its ergonomic controller and standout exclusives including Super Smash Bros. Melee, Metroid Prime, and Wind Waker."
    ),
    "gamecube" to ConsoleEncyclopediaEntry(
        name = "Nintendo GameCube",
        releaseDate = "Sept 14, 2001 (JP) / Nov 18, 2001 (NA)",
        manufacturer = "Nintendo",
        description = "Compact sixth-generation mini-DVD console beloved for its ergonomic controller and standout exclusives including Super Smash Bros. Melee, Metroid Prime, and Wind Waker."
    ),
    "wii" to ConsoleEncyclopediaEntry(
        name = "Nintendo Wii",
        releaseDate = "November 19, 2006",
        manufacturer = "Nintendo",
        description = "A cultural phenomenon pairing accessible motion controls with unforgettable Nintendo hits like Super Mario Galaxy, Mario Kart Wii, and Xenoblade Chronicles."
    ),
    "wiiu" to ConsoleEncyclopediaEntry(
        name = "Nintendo Wii U",
        releaseDate = "November 18, 2012",
        manufacturer = "Nintendo",
        description = "Nintendo's first HD home console featuring the dual-screen GamePad and acclaimed titles such as Breath of the Wild, Splatoon, and Mario Kart 8."
    ),
    "switch" to ConsoleEncyclopediaEntry(
        name = "Nintendo Switch",
        releaseDate = "March 3, 2017",
        manufacturer = "Nintendo",
        description = "A hybrid console blending docked living-room gaming with portable play, uniting Nintendo's home and handheld studios on a single platform."
    ),
    "gb" to ConsoleEncyclopediaEntry(
        name = "Game Boy",
        releaseDate = "April 21, 1989 (JP) / July 31, 1989 (NA)",
        manufacturer = "Nintendo",
        description = "Gunpei Yokoi's rugged monochrome handheld that brought Tetris, Pokémon Red & Blue, and Link's Awakening to pockets everywhere."
    ),
    "gbc" to ConsoleEncyclopediaEntry(
        name = "Game Boy Color",
        releaseDate = "Oct 21, 1998 (JP) / Nov 18, 1998 (NA)",
        manufacturer = "Nintendo",
        description = "A vibrant 8-bit color evolution of the Game Boy with full backward compatibility, remembered for Pokémon Gold & Silver and Zelda: Oracle of Ages & Seasons."
    ),
    "gba" to ConsoleEncyclopediaEntry(
        name = "Game Boy Advance",
        releaseDate = "March 21, 2001 (JP) / June 11, 2001 (NA)",
        manufacturer = "Nintendo",
        description = "A 32-bit portable pixel-art paradise that delivered SNES-caliber adventures on the go, from Metroid Fusion and Golden Sun to Advance Wars and Pokémon Emerald."
    ),
    "nds" to ConsoleEncyclopediaEntry(
        name = "Nintendo DS",
        releaseDate = "Nov 21, 2004 (NA) / Dec 2, 2004 (JP)",
        manufacturer = "Nintendo",
        description = "Nintendo's clamshell dual-screen handheld with a resistive touchscreen and microphone—a natural match for dual-screen handheld hardware."
    ),
    "3ds" to ConsoleEncyclopediaEntry(
        name = "Nintendo 3DS",
        releaseDate = "Feb 26, 2011 (JP) / Mar 27, 2011 (NA)",
        manufacturer = "Nintendo",
        description = "An enhanced dual-screen portable featuring glasses-free stereoscopic 3D, analog Circle Pad, and classics like A Link Between Worlds, Fire Emblem Awakening, and Mario 3D Land."
    ),
    "n3ds" to ConsoleEncyclopediaEntry(
        name = "Nintendo 3DS",
        releaseDate = "Feb 26, 2011 (JP) / Mar 27, 2011 (NA)",
        manufacturer = "Nintendo",
        description = "An enhanced dual-screen portable featuring glasses-free stereoscopic 3D, analog Circle Pad, and classics like A Link Between Worlds, Fire Emblem Awakening, and Mario 3D Land."
    ),
    "virtualboy" to ConsoleEncyclopediaEntry(
        name = "Virtual Boy",
        releaseDate = "July 21, 1995 (JP) / Aug 14, 1995 (NA)",
        manufacturer = "Nintendo",
        description = "Nintendo's experimental red-and-black stereoscopic 3D tabletop console featuring cult favorites like Virtual Boy Wario Land."
    ),

    // Sony PlayStation
    "psx" to ConsoleEncyclopediaEntry(
        name = "Sony PlayStation",
        releaseDate = "Dec 3, 1994 (JP) / Sept 9, 1995 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "Sony's landmark CD-ROM 32-bit console that ushered in cinematic 3D gaming with Final Fantasy VII, Metal Gear Solid, Castlevania: Symphony of the Night, and Crash Bandicoot."
    ),
    "ps1" to ConsoleEncyclopediaEntry(
        name = "Sony PlayStation",
        releaseDate = "Dec 3, 1994 (JP) / Sept 9, 1995 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "Sony's landmark CD-ROM 32-bit console that ushered in cinematic 3D gaming with Final Fantasy VII, Metal Gear Solid, Castlevania: Symphony of the Night, and Crash Bandicoot."
    ),
    "ps2" to ConsoleEncyclopediaEntry(
        name = "PlayStation 2",
        releaseDate = "March 4, 2000 (JP) / Oct 26, 2000 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "The best-selling home console in history, powered by the Emotion Engine and backed by an unmatched catalog spanning Shadow of the Colossus, GTA: San Andreas, and Persona 4."
    ),
    "ps3" to ConsoleEncyclopediaEntry(
        name = "PlayStation 3",
        releaseDate = "Nov 11, 2006 (JP) / Nov 17, 2006 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "Sony's HD Blu-ray powerhouse built around the Cell Broadband Engine, hosting acclaimed exclusives like The Last of Us, Demon's Souls, and Uncharted 2."
    ),
    "psp" to ConsoleEncyclopediaEntry(
        name = "PlayStation Portable",
        releaseDate = "Dec 12, 2004 (JP) / Mar 24, 2005 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "Sony's widescreen multimedia handheld that brought near-PS2 3D fidelity on the road with Monster Hunter Freedom Unite, Crisis Core, and Persona 3 Portable."
    ),
    "psvita" to ConsoleEncyclopediaEntry(
        name = "PlayStation Vita",
        releaseDate = "Dec 17, 2011 (JP) / Feb 22, 2012 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "A sleek dual-analog OLED handheld celebrated by collectors for Persona 4 Golden, Gravity Rush, and an extraordinary indie and JRPG library."
    ),
    "vita" to ConsoleEncyclopediaEntry(
        name = "PlayStation Vita",
        releaseDate = "Dec 17, 2011 (JP) / Feb 22, 2012 (NA)",
        manufacturer = "Sony Computer Entertainment",
        description = "A sleek dual-analog OLED handheld celebrated by collectors for Persona 4 Golden, Gravity Rush, and an extraordinary indie and JRPG library."
    ),

    // Sega
    "sms" to ConsoleEncyclopediaEntry(
        name = "Sega Master System",
        releaseDate = "Oct 20, 1985 (JP) / Sept 1986 (NA)",
        manufacturer = "Sega",
        description = "Sega's crisp 8-bit console featuring vivid color palettes, Phantasy Star, Alex Kidd, and enduring popularity across Europe and Brazil."
    ),
    "mastersystem" to ConsoleEncyclopediaEntry(
        name = "Sega Master System",
        releaseDate = "Oct 20, 1985 (JP) / Sept 1986 (NA)",
        manufacturer = "Sega",
        description = "Sega's crisp 8-bit console featuring vivid color palettes, Phantasy Star, Alex Kidd, and enduring popularity across Europe and Brazil."
    ),
    "genesis" to ConsoleEncyclopediaEntry(
        name = "Sega Genesis / Mega Drive",
        releaseDate = "Oct 29, 1988 (JP) / Aug 14, 1989 (NA)",
        manufacturer = "Sega",
        description = "Sega's fast-paced 16-bit arcade-at-home legend powered by a Motorola 68000 and punchy FM synth, home to Sonic the Hedgehog, Streets of Rage 2, and Gunstar Heroes."
    ),
    "megadrive" to ConsoleEncyclopediaEntry(
        name = "Sega Mega Drive",
        releaseDate = "Oct 29, 1988 (JP) / Nov 30, 1990 (EU)",
        manufacturer = "Sega",
        description = "Sega's fast-paced 16-bit arcade-at-home legend powered by a Motorola 68000 and punchy FM synth, home to Sonic the Hedgehog, Streets of Rage 2, and Gunstar Heroes."
    ),
    "segacd" to ConsoleEncyclopediaEntry(
        name = "Sega CD / Mega-CD",
        releaseDate = "Dec 12, 1991 (JP) / Oct 15, 1992 (NA)",
        manufacturer = "Sega",
        description = "A CD-ROM expansion for the Genesis adding sprite scaling, Redbook audio soundtracks, and cult gems like Sonic CD, Lunar, and Snatcher."
    ),
    "sega32x" to ConsoleEncyclopediaEntry(
        name = "Sega 32X",
        releaseDate = "November 21, 1994",
        manufacturer = "Sega",
        description = "Dual-SH2 32-bit mushroom add-on for the Genesis bringing Virtua Racing Deluxe, Knuckles' Chaotix, and early home polygonal visuals."
    ),
    "saturn" to ConsoleEncyclopediaEntry(
        name = "Sega Saturn",
        releaseDate = "Nov 22, 1994 (JP) / May 11, 1995 (NA)",
        manufacturer = "Sega",
        description = "A 32-bit 2D-sprite and arcade-port titan revered for Panzer Dragoon Saga, Nights into Dreams, Radiant Silvergun, and Capcom fighting games."
    ),
    "dreamcast" to ConsoleEncyclopediaEntry(
        name = "Sega Dreamcast",
        releaseDate = "Nov 27, 1998 (JP) / Sept 9, 1999 (NA)",
        manufacturer = "Sega",
        description = "Sega's visionary final home console introducing built-in online play, VMU memory screens, and unforgettable arcade brilliance like Jet Set Radio, Shenmue, and Soulcalibur."
    ),
    "gamegear" to ConsoleEncyclopediaEntry(
        name = "Sega Game Gear",
        releaseDate = "Oct 6, 1990 (JP) / April 26, 1991 (NA)",
        manufacturer = "Sega",
        description = "Sega's backlit full-color 8-bit portable offering bright arcade action on the go with Sonic Triple Trouble, Shinobi, and Streets of Rage."
    ),
    "gg" to ConsoleEncyclopediaEntry(
        name = "Sega Game Gear",
        releaseDate = "Oct 6, 1990 (JP) / April 26, 1991 (NA)",
        manufacturer = "Sega",
        description = "Sega's backlit full-color 8-bit portable offering bright arcade action on the go with Sonic Triple Trouble, Shinobi, and Streets of Rage."
    ),

    // NEC, SNK, Atari, Microsoft & Classic Computers/Arcade
    "pce" to ConsoleEncyclopediaEntry(
        name = "PC Engine / TurboGrafx-16",
        releaseDate = "Oct 30, 1987 (JP) / Aug 29, 1989 (NA)",
        manufacturer = "NEC / Hudson Soft",
        description = "Compact HuCard and CD-ROM powerhouse famous for blazing shoot-'em-ups, Bomberman, Bonk's Adventure, and Castlevania: Rondo of Blood."
    ),
    "tg16" to ConsoleEncyclopediaEntry(
        name = "TurboGrafx-16 / PC Engine",
        releaseDate = "Oct 30, 1987 (JP) / Aug 29, 1989 (NA)",
        manufacturer = "NEC / Hudson Soft",
        description = "Compact HuCard and CD-ROM powerhouse famous for blazing shoot-'em-ups, Bomberman, Bonk's Adventure, and Castlevania: Rondo of Blood."
    ),
    "pcecd" to ConsoleEncyclopediaEntry(
        name = "PC Engine CD / TurboGrafx-CD",
        releaseDate = "December 4, 1988",
        manufacturer = "NEC / Hudson Soft",
        description = "The world's first CD-ROM video game console add-on, delivering animated cutscenes, orchestral audio, and legendary titles like Ys Book I & II and Rondo of Blood."
    ),
    "neogeo" to ConsoleEncyclopediaEntry(
        name = "SNK Neo Geo AES / MVS",
        releaseDate = "April 26, 1990",
        manufacturer = "SNK",
        description = "True 24-bit arcade hardware packaged for the home, famous for colossal pixel sprites and legendary series including Metal Slug, King of Fighters, and Samurai Shodown."
    ),
    "ngp" to ConsoleEncyclopediaEntry(
        name = "Neo Geo Pocket",
        releaseDate = "October 28, 1998",
        manufacturer = "SNK",
        description = "SNK's clicky microswitch-thumbstick handheld celebrated for snappy portable fighting games and crisp pixel art."
    ),
    "ngpc" to ConsoleEncyclopediaEntry(
        name = "Neo Geo Pocket Color",
        releaseDate = "March 16, 1999",
        manufacturer = "SNK",
        description = "A cult-classic 16-bit color handheld prized for its unmatched microswitch stick and gems like SNK vs. Capcom: Match of the Millennium and Metal Slug: 1st Mission."
    ),
    "wonderswan" to ConsoleEncyclopediaEntry(
        name = "WonderSwan",
        releaseDate = "March 4, 1999",
        manufacturer = "Bandai",
        description = "Designed by Game Boy creator Gunpei Yokoi, this clever Japanese handheld could be rotated vertically or horizontally with remarkable battery efficiency."
    ),
    "wsc" to ConsoleEncyclopediaEntry(
        name = "WonderSwan Color",
        releaseDate = "December 9, 2000",
        manufacturer = "Bandai",
        description = "Bandai's 16-bit color portable renowned in Japan for enhanced Final Fantasy remakes, Digimon RPGs, and clever dual-orientation puzzle titles."
    ),
    "atari2600" to ConsoleEncyclopediaEntry(
        name = "Atari 2600",
        releaseDate = "September 11, 1977",
        manufacturer = "Atari",
        description = "The woodgrain pioneer that popularized swappable ROM cartridges in living rooms worldwide with Space Invaders, Pitfall!, and Adventure."
    ),
    "atari5200" to ConsoleEncyclopediaEntry(
        name = "Atari 5200 SuperSystem",
        releaseDate = "November 1982",
        manufacturer = "Atari",
        description = "Built on Atari's 8-bit computer architecture, bringing enhanced arcade conversions like Defender, Joust, and Star Raiders home."
    ),
    "atari7800" to ConsoleEncyclopediaEntry(
        name = "Atari 7800 ProSystem",
        releaseDate = "May 1986",
        manufacturer = "Atari",
        description = "Backward-compatible with the 2600 while capable of dozens of crisp on-screen sprites for faithful arcade hits like Robotron: 2084 and Food Fight."
    ),
    "lynx" to ConsoleEncyclopediaEntry(
        name = "Atari Lynx",
        releaseDate = "September 1, 1989",
        manufacturer = "Atari / Epyx",
        description = "The first handheld with a backlit color LCD and hardware sprite scaling, featuring an ambidextrous flip-screen design."
    ),
    "jaguar" to ConsoleEncyclopediaEntry(
        name = "Atari Jaguar",
        releaseDate = "November 23, 1993",
        manufacturer = "Atari",
        description = "Atari's ambitious multi-chip home console remembered by enthusiasts for Tempest 2000, Alien vs Predator, and Rayman."
    ),
    "xbox" to ConsoleEncyclopediaEntry(
        name = "Microsoft Xbox",
        releaseDate = "November 15, 2001",
        manufacturer = "Microsoft",
        description = "Microsoft's debut home console pairing PC-class GPU power, an internal hard drive, and Xbox Live with Halo, Fable, and Star Wars: KOTOR."
    ),
    "arcade" to ConsoleEncyclopediaEntry(
        name = "Arcade (MAME / FBNeo)",
        releaseDate = "1970s – 2000s",
        manufacturer = "Capcom, Konami, Namco, Sega & More",
        description = "Coin-operated cabinet classics spanning golden-age maze games, 90s beat-'em-ups, bullet-hell shmups, and tournament fighting legends."
    ),
    "mame" to ConsoleEncyclopediaEntry(
        name = "MAME Arcade",
        releaseDate = "1970s – 2000s",
        manufacturer = "Multiple Arcade Manufacturers",
        description = "Multi-Arcade Machine Emulator preserving thousands of original coin-op cabinet boards with authentic timing, visuals, and crisp sound."
    ),
    "fbneo" to ConsoleEncyclopediaEntry(
        name = "FinalBurn Neo Arcade",
        releaseDate = "1980s – 2000s",
        manufacturer = "Capcom CPS, SNK, Cave & More",
        description = "High-speed arcade preservation focusing on CPS-1/2/3 fighters, Neo Geo action classics, and Cave bullet-hell shoot-'em-ups."
    ),
    "dos" to ConsoleEncyclopediaEntry(
        name = "MS-DOS PC Classics",
        releaseDate = "1981 – 1999",
        manufacturer = "IBM / Microsoft Compatible PCs",
        description = "The golden era of PC shareware, point-and-click adventures, immersive sims, and genre-defining pioneers like DOOM, Commander Keen, and Prince of Persia."
    ),
    "scummvm" to ConsoleEncyclopediaEntry(
        name = "ScummVM Adventures",
        releaseDate = "1987 – 2000s",
        manufacturer = "LucasArts, Sierra & Adventure Studios",
        description = "Classic graphical point-and-click adventures including Monkey Island, Day of the Tentacle, Grim Fandango, and Broken Sword."
    ),
    "pico8" to ConsoleEncyclopediaEntry(
        name = "PICO-8 Fantasy Console",
        releaseDate = "April 2015",
        manufacturer = "Lexaloffle Games",
        description = "A beloved 128×128 16-color fantasy console inspiring thousands of inventive bite-sized indie cartridges, including the original Celeste."
    ),
    "3do" to ConsoleEncyclopediaEntry(
        name = "3DO Interactive Multiplayer",
        releaseDate = "October 4, 1993",
        manufacturer = "The 3DO Company / Panasonic",
        description = "An early 32-bit CD-ROM pioneer showcasing Road Rash, Star Control II, and Need for Speed."
    ),
    "colecovision" to ConsoleEncyclopediaEntry(
        name = "ColecoVision",
        releaseDate = "August 1982",
        manufacturer = "Coleco",
        description = "A second-generation home console renowned for remarkably faithful arcade conversions including Donkey Kong and Zaxxon."
    ),
    "intellivision" to ConsoleEncyclopediaEntry(
        name = "Intellivision",
        releaseDate = "December 1979",
        manufacturer = "Mattel Electronics",
        description = "Mattel's 16-bit-CPU home console featuring directional disc controllers, sports simulations, and strategic classics."
    ),
    "c64" to ConsoleEncyclopediaEntry(
        name = "Commodore 64",
        releaseDate = "August 1982",
        manufacturer = "Commodore International",
        description = "The best-selling home computer of all time, legendary for its warm SID synthesizer chip and thousands of creative 8-bit games."
    ),
    "amiga" to ConsoleEncyclopediaEntry(
        name = "Commodore Amiga",
        releaseDate = "July 23, 1985",
        manufacturer = "Commodore International",
        description = "A trailblazing 16/32-bit multimedia home computer celebrated for dazzling pixel art, four-channel Paula stereo audio, and European classics."
    ),
    "msx" to ConsoleEncyclopediaEntry(
        name = "MSX Home Computer",
        releaseDate = "June 16, 1983",
        manufacturer = "Microsoft Japan / ASCII",
        description = "A standardized 8-bit home computer platform famous for launching Metal Gear, Vampire Killer, and Konami's iconic cartridge classics."
    )
)
