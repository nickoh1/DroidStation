package io.github.nickoh1.droidstation.data

/**
 * Made-up games so we can build the home screen before the real library
 * (ROM scanning + database) exists. All titles are invented.
 *
 * `object` makes a singleton: there is exactly one SampleGames, and you use
 * it directly as `SampleGames.games`.
 */
object SampleGames {
    val games: List<Game> = listOf(
        Game(
            id = 1,
            title = "Neon Drift",
            platform = "PS1",
            year = 1998,
            description = "Race hover-cars through a city that never sleeps.",
            artStart = 0xFF6A11CB,
            artEnd = 0xFF2575FC,
        ),
        Game(
            id = 2,
            title = "Moss Knight",
            platform = "SNES",
            year = 1994,
            description = "A tiny knight explores a forest kingdom full of secrets.",
            artStart = 0xFF134E5E,
            artEnd = 0xFF71B280,
        ),
        Game(
            id = 3,
            title = "Ember Crown",
            platform = "GBA",
            year = 2003,
            description = "Turn-based tactics in a kingdom split by a burning war.",
            artStart = 0xFFCB2D3E,
            artEnd = 0xFFEF473A,
        ),
        Game(
            id = 4,
            title = "Deep Signal",
            platform = "N64",
            year = 1999,
            description = "Pilot a lone submarine toward a strange sound on the ocean floor.",
            artStart = 0xFF0F2027,
            artEnd = 0xFF2C5364,
        ),
        Game(
            id = 5,
            title = "Sunset Rally",
            platform = "Dreamcast",
            year = 2000,
            description = "Arcade rally racing along the coast at golden hour.",
            artStart = 0xFFF7971E,
            artEnd = 0xFFFFD200,
        ),
        Game(
            id = 6,
            title = "Pixel Pilgrim",
            platform = "NES",
            year = 1988,
            description = "A classic platformer about a long walk to a faraway temple.",
            artStart = 0xFF8E2DE2,
            artEnd = 0xFF4A00E0,
        ),
        Game(
            id = 7,
            title = "Frostline",
            platform = "PS2",
            year = 2005,
            description = "Survive a winter expedition across a frozen mountain range.",
            artStart = 0xFF83A4D4,
            artEnd = 0xFFB6FBFF,
        ),
        Game(
            id = 8,
            title = "Clockwork Heist",
            platform = "PSP",
            year = 2007,
            description = "Plan the perfect robbery in a city run on gears and steam.",
            artStart = 0xFF603813,
            artEnd = 0xFFB29F94,
        ),
    )
}
