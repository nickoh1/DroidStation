package io.github.nickoh1.droidstation.data

/**
 * Made-up games for Android Studio's @Preview, so we can see the home
 * screen without a device or a real library. All titles are invented.
 *
 * `object` makes a singleton: there is exactly one SampleGames, and you use
 * it directly as `SampleGames.games`.
 */
object SampleGames {
    private fun sample(id: Long, title: String, platform: Platform, year: Int, description: String) =
        Game(
            id = id,
            title = title,
            platform = platform,
            uri = "sample://$id",
            fileName = "$title.rom",
            folderUri = "sample://",
            year = year,
            description = description,
        )

    val games: List<Game> = listOf(
        sample(1, "Neon Drift", Platform.PS1, 1998, "Race hover-cars through a city that never sleeps.").copy(lastPlayedAt = 1_765_000_000_000),
        sample(2, "Moss Knight", Platform.SNES, 1994, "A tiny knight explores a forest kingdom full of secrets.").copy(isFavorite = true),
        sample(3, "Ember Crown", Platform.GBA, 2003, "Turn-based tactics in a kingdom split by a burning war."),
        sample(4, "Deep Signal", Platform.N64, 1999, "Pilot a lone submarine toward a strange sound on the ocean floor."),
        sample(5, "Sunset Rally", Platform.DREAMCAST, 2000, "Arcade rally racing along the coast at golden hour."),
        sample(6, "Pixel Pilgrim", Platform.NES, 1988, "A classic platformer about a long walk to a faraway temple."),
        sample(7, "Frostline", Platform.PS2, 2005, "Survive a winter expedition across a frozen mountain range."),
        sample(8, "Clockwork Heist", Platform.PSP, 2007, "Plan the perfect robbery in a city run on gears and steam."),
    )
}
