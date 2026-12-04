package io.github.nickoh1.droidstation.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/**
 * `by preferencesDataStore` gives every Context a `settingsStore` property,
 * backed by one file (settings.preferences_pb in the app's private folder).
 * It must be a top-level property: two DataStores on the same file crash.
 */
private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Remembers which emulator the player picked for each system, and for
 * single games that should use something else (a per-game override).
 *
 * This is a few key -> value pairs, not a list of things to search through,
 * so it lives in DataStore instead of the Room database. DataStore reads and
 * writes on a background thread and never blocks the UI.
 *
 * The saved value is a "choice id" (see launch/EmulatorChoice): a known
 * emulator's id like "duckstation", or "app:<package>/<screen>" for any
 * other app. No value means "Automatic": the best installed emulator.
 */
class EmulatorSettings(private val context: Context) {

    /** The player's choice for [platform], or null for Automatic. */
    suspend fun choiceFor(platform: Platform): String? =
        // `data` is a Flow of all settings; first() reads the current values once.
        context.settingsStore.data.first()[keyFor(platform)]

    /** Saves the choice for [platform]; null goes back to Automatic. */
    suspend fun setChoice(platform: Platform, choiceId: String?) {
        context.settingsStore.edit { settings ->
            if (choiceId == null) settings.remove(keyFor(platform)) else settings[keyFor(platform)] = choiceId
        }
    }

    /** The player's choice for this one [game], or null to use its system's choice. */
    suspend fun choiceFor(game: Game): String? =
        context.settingsStore.data.first()[keyFor(game)]

    /** Saves the choice for [game]; null goes back to its system's choice. */
    suspend fun setChoice(game: Game, choiceId: String?) {
        context.settingsStore.edit { settings ->
            if (choiceId == null) settings.remove(keyFor(game)) else settings[keyFor(game)] = choiceId
        }
    }

    // Keyed by the enum's name ("PS1"), which never changes, unlike shortName.
    private fun keyFor(platform: Platform) = stringPreferencesKey("emulator.${platform.name}")

    // Keyed by the game's file URI, not its database id: the URI stays the
    // same across rescans, and even if the game is removed and added back.
    private fun keyFor(game: Game) = stringPreferencesKey("emulator.game.${game.uri}")
}
