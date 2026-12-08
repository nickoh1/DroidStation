package io.github.nickoh1.droidstation.data.artwork

import android.util.Log
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.Platform
import io.github.nickoh1.droidstation.data.db.GameDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.coroutineContext

/** Something that went wrong during a download, for the UI to explain. */
enum class ArtworkProblem {
    /** No internet, or GitHub didn't answer. The download stopped. */
    NO_CONNECTION,
    /**
     * GitHub's hourly limit for file lists was reached, so only exact file
     * names were tried. Games that weren't found can be tried again later.
     */
    LISTING_LIMIT,
    /** The Switch game list (titledb) couldn't be downloaded. Other systems still worked. */
    SWITCH_LIST,
}

/** How the current (or last) download is going. */
data class ArtworkProgress(
    val isRunning: Boolean = false,
    /** Games done so far, out of [total]. */
    val done: Int = 0,
    val total: Int = 0,
    /** Games box art was found for. */
    val found: Int = 0,
    /** The game being looked up, or null while reading the Switch list (or when idle). */
    val currentTitle: String? = null,
    /** True while the big Switch game list is downloading. */
    val isReadingSwitchList: Boolean = false,
    /** True once a download has ended (finished, stopped or failed). */
    val hasFinished: Boolean = false,
    val problems: Set<ArtworkProblem> = emptySet(),
)

/**
 * Downloads box art and a background picture for every game without box
 * art: from libretro-thumbnails for most systems (see [LibretroThumbnails]),
 * and from titledb for Switch (see [SwitchTitleDb]).
 *
 * Games are done one at a time, to be gentle on a free service. The home
 * screen updates by itself as each game is saved, since it watches the
 * games table.
 *
 * It runs in the app-wide [scope], not the screen's, so it keeps going if
 * the screen is rebuilt (e.g. after rotating).
 */
class ArtworkDownloader(
    private val gameDao: GameDao,
    private val store: ArtworkStore,
    private val thumbnails: LibretroThumbnails,
    private val switchTitleDb: SwitchTitleDb,
    private val scope: CoroutineScope,
) {
    private val _progress = MutableStateFlow(ArtworkProgress())
    /** Read-only view of the progress: only this class changes it. */
    val progress: StateFlow<ArtworkProgress> = _progress.asStateFlow()

    private var job: Job? = null

    /** Starts downloading, unless a download is already running. */
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch(Dispatchers.IO) { run() }
    }

    /** Stops after the current game. Artwork saved so far is kept. */
    fun stop() {
        job?.cancel()
    }

    private suspend fun run() {
        val games = gameDao.gamesWithoutCover()
        _progress.value = ArtworkProgress(isRunning = true, total = games.size)

        // Box art names per system, downloaded once per run. null = GitHub refused.
        val namesByRepo = mutableMapOf<String, Set<String>?>()
        val problems = mutableSetOf<ArtworkProblem>()
        var found = 0

        try {
            // Switch pictures come from one big list, so look up all Switch
            // games at once, before the loop. Only if there are any: it's a big download.
            val switchGames = games.filter { it.platform == Platform.SWITCH }
            val switchArt = if (switchGames.isEmpty()) emptyMap() else {
                _progress.update { it.copy(isReadingSwitchList = true) }
                // The list takes a while, so check between entries whether stop() was called.
                val job = coroutineContext[Job]
                val result = switchTitleDb.findArt(switchGames.map { SwitchGame(it.id, it.fileName) }) {
                    job?.isActive != false
                }
                coroutineContext.ensureActive() // stopped while reading: end here
                _progress.update { it.copy(isReadingSwitchList = false) }
                result ?: emptyMap<Long, SwitchArt>().also { problems += ArtworkProblem.SWITCH_LIST }
            }

            for ((index, game) in games.withIndex()) {
                // Throws if stop() was called, which ends the loop (see `finally`).
                coroutineContext.ensureActive()
                _progress.update { it.copy(done = index, currentTitle = game.title) }

                val repo = game.platform.thumbnailRepo
                if (game.platform == Platform.SWITCH) {
                    val art = switchArt[game.id]
                    if (art != null && downloadSwitchArt(game, art)) found++
                } else if (repo != null) {
                    val names = namesByRepo.getOrPut(repo) {
                        try {
                            thumbnails.boxArtNames(repo).toSet()
                        } catch (e: LibretroThumbnails.ListingUnavailable) {
                            problems += ArtworkProblem.LISTING_LIMIT
                            null
                        }
                    }
                    // Without the list, all we can try is the exact file name.
                    val name = if (names != null) {
                        ThumbnailMatcher.bestName(game.fileName, names)
                    } else {
                        ThumbnailMatcher.safeName(game.fileName.substringBeforeLast('.'))
                    }
                    if (name != null && downloadFor(game, repo, name)) found++
                }
                _progress.update { it.copy(done = index + 1, found = found, problems = problems.toSet()) }
            }
        } catch (e: IOException) {
            Log.w(TAG, "Artwork download stopped", e)
            problems += ArtworkProblem.NO_CONNECTION
        } finally {
            // NonCancellable: this cleanup must run even when stop() cancelled us.
            withContext(NonCancellable) {
                // Remove pictures of games that are no longer in the library.
                runCatching { store.deleteAllExcept(gameDao.artworkPaths().toSet()) }
                    .onFailure { Log.w(TAG, "Artwork cleanup failed", it) }
                _progress.update {
                    it.copy(
                        isRunning = false,
                        currentTitle = null,
                        isReadingSwitchList = false,
                        hasFinished = true,
                        problems = problems.toSet(),
                    )
                }
            }
        }
    }

    /**
     * Downloads and saves the pictures for [game] under libretro's [name].
     * Returns true if box art was found.
     */
    private suspend fun downloadFor(game: Game, repo: String, name: String): Boolean {
        val coverBytes = thumbnails.download(repo, LibretroThumbnails.BOX_ARTS, name) ?: return false
        val cover = store.save(game.uri, ArtworkKind.COVER, coverBytes) ?: return false

        // A screenshot for the background, or else the title screen.
        val backgroundBytes = thumbnails.download(repo, LibretroThumbnails.SNAPS, name)
            ?: thumbnails.download(repo, LibretroThumbnails.TITLES, name)
        val background = backgroundBytes?.let { store.save(game.uri, ArtworkKind.BACKGROUND, it) }

        gameDao.setArtwork(game.id, cover, background)
        return true
    }

    /** Downloads and saves a Switch game's eShop icon and background. Returns true if the icon worked. */
    private suspend fun downloadSwitchArt(game: Game, art: SwitchArt): Boolean {
        val iconBytes = downloadImage(art.iconUrl) ?: return false
        val cover = store.save(game.uri, ArtworkKind.COVER, iconBytes) ?: return false
        val background = art.backgroundUrl
            ?.let(::downloadImage)
            ?.let { store.save(game.uri, ArtworkKind.BACKGROUND, it) }
        gameDao.setArtwork(game.id, cover, background)
        return true
    }

    private companion object {
        const val TAG = "ArtworkDownloader"
    }
}
