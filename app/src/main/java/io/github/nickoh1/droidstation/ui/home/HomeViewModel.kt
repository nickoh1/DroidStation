package io.github.nickoh1.droidstation.ui.home

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.nickoh1.droidstation.DroidStationApp
import io.github.nickoh1.droidstation.data.EmulatorSettings
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.Platform
import io.github.nickoh1.droidstation.data.RomFolder
import io.github.nickoh1.droidstation.data.artwork.ArtworkDownloader
import io.github.nickoh1.droidstation.data.artwork.ArtworkProgress
import io.github.nickoh1.droidstation.launch.EmulatorChoice
import io.github.nickoh1.droidstation.data.LibraryRepository
import io.github.nickoh1.droidstation.launch.GameLauncher
import io.github.nickoh1.droidstation.launch.LaunchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Everything the home screen needs to draw itself. */
data class HomeUiState(
    val games: List<Game> = emptyList(),
    /** True until the database has answered once, so we don't flash "empty library". */
    val isLoading: Boolean = true,
    val isScanning: Boolean = false,
    /** Why the last game didn't start, shown for a few seconds. Null = nothing to show. */
    val launchProblem: LaunchResult? = null,
    /** The open emulator picker, or null when it's closed. */
    val emulatorPicker: EmulatorPickerState? = null,
    /** The open settings panel, or null when it's closed. */
    val settingsPanel: SettingsPanelState? = null,
)

/** What the settings panel shows. */
data class SettingsPanelState(
    val folders: List<RomFolder>,
    val gamesWithoutCover: Int,
    val totalGames: Int,
    val progress: ArtworkProgress,
)

/** Which games a choice in the emulator picker applies to. */
enum class PickerScope {
    /** Only the game the picker was opened on. */
    GAME,
    /** Every game of that system that has no choice of its own. */
    SYSTEM,
}

/** What the emulator picker shows, for one game and its system. */
data class EmulatorPickerState(
    val game: Game,
    val choices: List<EmulatorChoice>,
    /** The game's own saved choice, or null to use the system's. */
    val gameChoiceId: String?,
    /** The system's saved choice, or null for Automatic. */
    val systemChoiceId: String?,
    /** What Automatic would pick right now, or null if nothing is installed. */
    val automaticName: String?,
    /** What the game uses without a choice of its own (the system's choice, or Automatic). */
    val systemEmulatorName: String?,
) {
    val platform: Platform get() = game.platform
}

/**
 * The home screen's "brain" (the VM in MVVM).
 *
 * A ViewModel survives screen rotation, unlike composables, and its
 * viewModelScope cancels any running work when the screen is gone for good.
 * The UI reads [uiState] and calls functions like [onFolderPicked]; it never
 * touches the database itself.
 */
class HomeViewModel(
    private val repository: LibraryRepository,
    private val launcher: GameLauncher,
    private val settings: EmulatorSettings,
    private val artworkDownloader: ArtworkDownloader,
) : ViewModel() {

    /** How many scans are running. A counter, because two can overlap. */
    private val runningScans = MutableStateFlow(0)

    private val launchProblem = MutableStateFlow<LaunchResult?>(null)
    /** The timer that hides [launchProblem] again, so a new problem can restart it. */
    private var hideProblemJob: Job? = null

    private val emulatorPicker = MutableStateFlow<EmulatorPickerState?>(null)

    private val settingsPanelOpen = MutableStateFlow(false)

    /** The settings panel's state while it's open (folders, game counts and download progress), else null. */
    private val settingsPanel =
        combine(
            settingsPanelOpen,
            repository.folders,
            repository.games,
            repository.gamesWithoutCoverCount,
            artworkDownloader.progress,
        ) { open, folders, games, missing, progress ->
            if (open) {
                SettingsPanelState(folders = folders, gamesWithoutCover = missing, totalGames = games.size, progress = progress)
            } else {
                null
            }
        }

    /**
     * combine() merges flows: whenever any of them changes (games, scan
     * count, launch problem, picker, settings panel), it builds a new HomeUiState. stateIn() turns that into a
     * StateFlow, which always has a current value for the UI to show.
     * WhileSubscribed(5_000) stops listening to the database 5 seconds after
     * the UI goes away (e.g. app in background), but not during a quick rotation.
     */
    val uiState: StateFlow<HomeUiState> =
        combine(repository.games, runningScans, launchProblem, emulatorPicker, settingsPanel) { games, scans, problem, picker, panel ->
            HomeUiState(
                games = games,
                isLoading = false,
                isScanning = scans > 0,
                launchProblem = problem,
                emulatorPicker = picker,
                settingsPanel = panel,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        // Pick up games added or deleted since last time.
        scan { repository.rescanAll() }
    }

    /** Called with the folder from the system picker, or null if the player backed out. */
    fun onFolderPicked(uri: Uri?) {
        if (uri != null) scan { repository.addFolder(uri) }
    }

    /**
     * Starts [game] in the emulator picked for it, or else the one picked
     * for its system, or else the best installed one.
     */
    fun onLaunchGame(game: Game) {
        viewModelScope.launch {
            val choices = listOf(settings.choiceFor(game), settings.choiceFor(game.platform))
            // Checking installed apps asks the system, so do it off the main thread.
            val result = withContext(Dispatchers.IO) { launcher.launch(game, choices) }
            // Only a game that really started counts as played.
            if (result is LaunchResult.Launched) repository.markPlayed(game)
            showLaunchProblem(result.takeUnless { it is LaunchResult.Launched })
        }
    }

    /** Adds [game] to the favorites, or takes it out if it's already there. */
    fun onToggleFavorite(game: Game) {
        viewModelScope.launch { repository.setFavorite(game, !game.isFavorite) }
    }

    /** Opens the emulator picker for [game] and its system. */
    fun onOpenEmulatorPicker(game: Game) {
        viewModelScope.launch {
            val systemChoiceId = settings.choiceFor(game.platform)
            val picker = withContext(Dispatchers.IO) {
                EmulatorPickerState(
                    game = game,
                    choices = launcher.choicesFor(game),
                    gameChoiceId = settings.choiceFor(game),
                    systemChoiceId = systemChoiceId,
                    automaticName = launcher.automaticEmulator(game)?.name,
                    systemEmulatorName = launcher.emulatorNameFor(game, listOf(systemChoiceId)),
                )
            }
            emulatorPicker.value = picker
        }
    }

    /**
     * Saves the picked emulator for the game or its whole system ([scope]),
     * and closes the picker. [choiceId] null clears the choice: the game
     * goes back to its system's, the system back to Automatic.
     */
    fun onEmulatorChosen(scope: PickerScope, choiceId: String?) {
        val picker = emulatorPicker.value ?: return
        emulatorPicker.value = null
        viewModelScope.launch {
            when (scope) {
                PickerScope.GAME -> settings.setChoice(picker.game, choiceId)
                PickerScope.SYSTEM -> settings.setChoice(picker.platform, choiceId)
            }
        }
    }

    fun onCloseEmulatorPicker() {
        emulatorPicker.value = null
    }

    fun onOpenSettings() {
        settingsPanelOpen.value = true
    }

    /** Closes the panel. A running download keeps going in the background. */
    fun onCloseSettings() {
        settingsPanelOpen.value = false
    }

    /** Scans every folder again, e.g. after copying games over while the app was open. */
    fun onRescan() = scan { repository.rescanAll() }

    /** Forgets [folder] and its games. The files themselves stay. */
    fun onRemoveFolder(folder: RomFolder) = scan { repository.removeFolder(folder) }

    fun onStartArtworkDownload() = artworkDownloader.start()

    fun onStopArtworkDownload() = artworkDownloader.stop()

    /** Shows [problem] for a few seconds; null hides the current one. */
    private fun showLaunchProblem(problem: LaunchResult?) {
        hideProblemJob?.cancel()
        launchProblem.value = problem
        if (problem != null) {
            hideProblemJob = viewModelScope.launch {
                delay(5_000)
                launchProblem.value = null
            }
        }
    }

    private fun scan(block: suspend () -> Unit) {
        viewModelScope.launch {
            runningScans.update { it + 1 }
            try {
                block()
            } catch (e: CancellationException) {
                throw e // the screen is closing: let the coroutine stop normally
            } catch (e: Exception) {
                // A failed scan shouldn't crash the app; the library just
                // stays as it was. (Error messages on screen come later.)
                Log.e("HomeViewModel", "Library scan failed", e)
            } finally {
                // `finally` runs even if the scan fails or is cancelled.
                runningScans.update { it - 1 }
            }
        }
    }

    companion object {
        /**
         * Android creates ViewModels for us, so it needs a "factory" that
         * knows how to build one with its repository.
         */
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as DroidStationApp
                HomeViewModel(
                    app.libraryRepository,
                    app.gameLauncher,
                    app.emulatorSettings,
                    app.artworkDownloader,
                )
            }
        }
    }
}
