package io.github.nickoh1.droidstation.launch

/**
 * One app the player can pick to run a system's games: either an emulator
 * from our catalog, or any other installed app that opens files.
 *
 * [id] is what gets saved in EmulatorSettings.
 */
sealed interface EmulatorChoice {
    val id: String
    val name: String

    /** An emulator from [EmulatorCatalog]: we know exactly how to start a game in it. */
    data class Known(val emulator: Emulator) : EmulatorChoice {
        override val id: String get() = emulator.id
        override val name: String get() = emulator.name
    }

    /**
     * Any other app that says it can open files. We hand it the game the way
     * a file manager's "Open with" does. Many emulators boot the game from
     * that, but some only open their own menu.
     */
    data class OtherApp(val app: EmulatorApp, override val name: String) : EmulatorChoice {
        override val id: String get() = "$OTHER_APP_PREFIX${app.packageName}/${app.activity}"
    }

    companion object {
        private const val OTHER_APP_PREFIX = "app:"

        /** Reads back an [OtherApp.id], or returns null if [id] isn't one. */
        fun otherAppFromId(id: String): EmulatorApp? {
            if (!id.startsWith(OTHER_APP_PREFIX)) return null
            val packageName = id.removePrefix(OTHER_APP_PREFIX).substringBefore('/', "")
            val activity = id.substringAfter('/', "")
            return if (packageName.isEmpty() || activity.isEmpty()) null else EmulatorApp(packageName, activity)
        }
    }
}
