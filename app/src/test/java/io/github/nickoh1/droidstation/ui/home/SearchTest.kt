package io.github.nickoh1.droidstation.ui.home

import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.Platform
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {

    private fun game(title: String) = Game(
        title = title,
        platform = Platform.SWITCH,
        uri = "test://$title",
        fileName = title,
        folderUri = "test://",
    )

    private val mario = game("Mario Kart 8 Deluxe")
    private val pokemon = game("Pokémon: Let's Go, Pikachu!")
    private val zelda = game("The Legend of Zelda: Link's Awakening")
    private val library = listOf(mario, pokemon, zelda)

    private fun search(query: String) = searchGames(library, query)

    @Test
    fun emptyQueryFindsEverything() {
        assertEquals(library, search(""))
        assertEquals(library, search("   "))
    }

    @Test
    fun wordsMatchInAnyOrderAndWhileTyping() {
        assertEquals(listOf(mario), search("kart mario"))
        assertEquals(listOf(mario), search("mar ka"))
    }

    @Test
    fun caseAccentsAndPunctuationDontMatter() {
        assertEquals(listOf(pokemon), search("POKEMON lets go"))
        assertEquals(listOf(zelda), search("zelda links"))
        assertEquals(listOf(zelda), search("zelda: link's"))
    }

    @Test
    fun wordsMustStartATitleWord() {
        // "art" is inside "Kart" but doesn't start any word.
        assertEquals(emptyList<Game>(), search("art"))
        assertEquals(emptyList<Game>(), search("mario zelda"))
    }

    @Test
    fun splitsIntoPlainWords() {
        assertEquals(listOf("pokemon", "lets", "go", "pikachu"), searchWords("Pokémon: Let's Go, Pikachu!"))
    }
}
