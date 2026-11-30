package io.github.nickoh1.droidstation.ui.home

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.nickoh1.droidstation.DroidStationApp
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.LibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the home screen needs to draw itself. */
data class HomeUiState(
    val games: List<Game> = emptyList(),
    /** True until the database has answered once, so we don't flash "empty library". */
    val isLoading: Boolean = true,
    val isScanning: Boolean = false,
)

/**
 * The home screen's "brain" (the VM in MVVM).
 *
 * A ViewModel survives screen rotation, unlike composables, and its
 * viewModelScope cancels any running work when the screen is gone for good.
 * The UI reads [uiState] and calls functions like [onFolderPicked]; it never
 * touches the database itself.
 */
class HomeViewModel(private val repository: LibraryRepository) : ViewModel() {

    /** How many scans are running. A counter, because two can overlap. */
    private val runningScans = MutableStateFlow(0)

    /**
     * combine() merges two flows: whenever the games OR the scan count
     * changes, it builds a new HomeUiState. stateIn() turns that into a
     * StateFlow, which always has a current value for the UI to show.
     * WhileSubscribed(5_000) stops listening to the database 5 seconds after
     * the UI goes away (e.g. app in background), but not during a quick rotation.
     */
    val uiState: StateFlow<HomeUiState> =
        combine(repository.games, runningScans) { games, scans ->
            HomeUiState(games = games, isLoading = false, isScanning = scans > 0)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        // Pick up games added or deleted since last time.
        scan { repository.rescanAll() }
    }

    /** Called with the folder from the system picker, or null if the player backed out. */
    fun onFolderPicked(uri: Uri?) {
        if (uri != null) scan { repository.addFolder(uri) }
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
                HomeViewModel(app.libraryRepository)
            }
        }
    }
}
