package io.github.nickoh1.droidstation.data

/**
 * One game in the library.
 *
 * A `data class` is a class whose job is to hold values. Kotlin writes
 * equals(), hashCode(), toString() and copy() for it automatically.
 *
 * For now the artwork is just two colors that we blend into a gradient.
 * Once metadata scraping lands (see the README roadmap), real cover and
 * background images will replace them.
 */
data class Game(
    val id: Int,
    val title: String,
    val platform: String,
    val year: Int,
    val description: String,
    /** Placeholder art: the gradient goes from [artStart] to [artEnd]. Colors are 0xAARRGGBB. */
    val artStart: Long,
    val artEnd: Long,
)
