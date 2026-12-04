package io.github.nickoh1.droidstation.launch

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.util.Log
import io.github.nickoh1.droidstation.data.Game
import io.github.nickoh1.droidstation.data.Platform

/** What happened when the player tried to start a game. */
sealed interface LaunchResult {
    data class Launched(val emulatorName: String) : LaunchResult

    /** None of the emulators for this system is installed. [suggestions] are their names. */
    data class NoEmulator(val platform: Platform, val suggestions: List<String>) : LaunchResult

    /** An emulator is installed, but Android wouldn't start it. */
    data class Failed(val emulatorName: String) : LaunchResult
}

/**
 * Starts games in emulator apps.
 *
 * Android apps start each other with an Intent: a message that says "open
 * this screen of that app, with these details". Here the details are which
 * game to run (and for RetroArch, which core).
 *
 * @param context the Application context. It lives as long as the app, so
 *   this class can be shared app-wide (see DroidStationApp).
 */
class GameLauncher(private val context: Context) {

    private val packageManager = context.packageManager

    /**
     * Starts [game] with the first of the player's [choiceIds] that still
     * works (see EmulatorSettings), or with the best installed emulator if
     * there are none, or all of them have been uninstalled since.
     *
     * The list is in order of priority: the game's own choice first, then
     * its system's. A null entry means "no choice made" and is skipped.
     */
    fun launch(game: Game, choiceIds: List<String?>): LaunchResult {
        val chosen = firstChosenTarget(game, choiceIds)
        if (chosen != null) {
            return if (start(chosen.second)) LaunchResult.Launched(chosen.first) else LaunchResult.Failed(chosen.first)
        }

        // Automatic: go down the system's list and use the first emulator
        // that's installed and that Android agrees to start.
        var failedName: String? = null
        for (emulator in usableEmulators(game)) {
            if (start(knownIntent(emulator, game))) return LaunchResult.Launched(emulator.name)
            failedName = emulator.name
        }
        return failedName?.let { LaunchResult.Failed(it) }
            ?: LaunchResult.NoEmulator(
                game.platform,
                EmulatorCatalog.forPlatform(game.platform).map { it.name.substringBefore(" (") }.distinct(),
            )
    }

    /** The emulator Automatic would use for [game] right now, or null if none is installed. */
    fun automaticEmulator(game: Game): Emulator? = usableEmulators(game).firstOrNull()

    /**
     * The name of the app [launch] would use with these [choiceIds], or null
     * if nothing is installed. Lets the picker say what "Automatic" or "same
     * as the system" actually means right now.
     */
    fun emulatorNameFor(game: Game, choiceIds: List<String?>): String? =
        firstChosenTarget(game, choiceIds)?.first ?: automaticEmulator(game)?.name

    /**
     * Everything the player could pick for [game]'s system: the installed
     * emulators from our catalog first, then any other app that opens files.
     */
    fun choicesFor(game: Game): List<EmulatorChoice> {
        val known = usableEmulators(game).map { EmulatorChoice.Known(it) }

        // Ask Android which apps can "view" this file, like the "Open with"
        // menu in a file manager. "*/*" matches apps that open any file type.
        val query = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(game.uri), "*/*")
        val ownApps = EmulatorCatalog.allPackages + context.packageName
        val others = queryActivities(query)
            .map { it.activityInfo }
            // Catalog emulators are already listed above, started the right way.
            .filter { it.packageName !in ownApps }
            .map { EmulatorChoice.OtherApp(EmulatorApp(it.packageName, it.name), it.loadLabel(packageManager).toString()) }
            .distinctBy { it.id }
            .sortedBy { it.name.lowercase() }

        return known + others
    }

    /** The first choice that can still run [game], as its name and intent. */
    private fun firstChosenTarget(game: Game, choiceIds: List<String?>): Pair<String, Intent>? =
        // firstNotNullOfOrNull: try each id in turn, keep the first non-null answer.
        choiceIds.filterNotNull().firstNotNullOfOrNull { chosenTarget(game, it) }

    /** The chosen app's name and intent, or null if it's gone or can't run this game. */
    private fun chosenTarget(game: Game, choiceId: String): Pair<String, Intent>? {
        EmulatorChoice.otherAppFromId(choiceId)?.let { app ->
            if (!isInstalled(app.packageName)) return null
            return appLabel(app.packageName) to otherAppIntent(app, game)
        }
        val emulator = EmulatorCatalog.byId(game.platform, choiceId) ?: return null
        return if (isUsable(emulator, game)) emulator.name to knownIntent(emulator, game) else null
    }

    /** The system's catalog emulators that are installed and can open this game. */
    private fun usableEmulators(game: Game): List<Emulator> =
        EmulatorCatalog.forPlatform(game.platform).filter { isUsable(it, game) }

    private fun isUsable(emulator: Emulator, game: Game): Boolean {
        // RetroArch needs a real file path; skip it if we can't work one out.
        if (emulator.handoff is RomHandoff.RetroArchCore && filePathOf(game) == null) return false
        return installedApp(emulator) != null
    }

    private fun installedApp(emulator: Emulator): EmulatorApp? =
        emulator.apps.firstOrNull { isInstalled(it.packageName) }

    /** Starts [intent]; false if Android refused (the screen is gone or not open to us). */
    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        // The app is installed but this screen isn't there (e.g. an update renamed it).
        Log.w(TAG, "Screen not found: ${intent.component}", e)
        false
    } catch (e: SecurityException) {
        Log.w(TAG, "Not allowed to start ${intent.component}", e)
        false
    }

    private fun knownIntent(emulator: Emulator, game: Game): Intent {
        val app = checkNotNull(installedApp(emulator)) // callers check isUsable() first
        val romUri = Uri.parse(game.uri)
        val intent = Intent()
        // An "explicit" intent: we name the exact app and screen to open.
        intent.component = ComponentName(app.packageName, app.activity)

        // `when` on a sealed type: Kotlin makes sure every kind is handled.
        when (val handoff = emulator.handoff) {
            is RomHandoff.RetroArchCore -> {
                intent.action = Intent.ACTION_MAIN
                // RetroArch reads these exact extra names. Its cores live in
                // its private app folder; the config sits in its public one.
                intent.putExtra("ROM", filePathOf(game))
                intent.putExtra("LIBRETRO", "/data/data/${app.packageName}/cores/${handoff.core}_libretro_android.so")
                intent.putExtra("CONFIGFILE", "/storage/emulated/0/Android/data/${app.packageName}/files/retroarch.cfg")
            }
            is RomHandoff.UriExtra -> {
                intent.action = handoff.action
                handoff.category?.let(intent::addCategory)
                intent.putExtra(handoff.key, romUri.toString())
                handoff.booleans.forEach { (key, value) -> intent.putExtra(key, value) }
                // Read access (see below) only covers URIs in the intent's
                // data or "clip data", not ones hidden inside extras. Putting
                // the URI in the clip data too makes the grant include it.
                intent.clipData = ClipData.newRawUri(null, romUri)
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            is RomHandoff.UriData -> {
                intent.action = handoff.action
                handoff.category?.let(intent::addCategory)
                intent.data = romUri
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        // FLAG_GRANT_READ_URI_PERMISSION (added above) lends the emulator our
        // own access to the ROM file. Without it, the emulator isn't allowed
        // to open a content:// URI from our ROM folder.

        // NEW_TASK: the emulator runs as its own "task" (its own entry in the
        // recent apps), not stacked on top of DroidStation. It's also required
        // because we start it from the Application context, not an Activity.
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (emulator.clearTask) {
            // Close whatever the emulator was showing, so the new game boots
            // instead of the old one coming back.
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return intent
    }

    /** Opens the game in any app, the way a file manager's "Open with" does. */
    private fun otherAppIntent(app: EmulatorApp, game: Game): Intent {
        val romUri = Uri.parse(game.uri)
        // The provider knows the file's type (e.g. "application/x-iso9660-image");
        // if it doesn't, "a file of some kind" is the safe answer.
        val type = runCatching { context.contentResolver.getType(romUri) }.getOrNull() ?: "application/octet-stream"
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(romUri, type)
            .setComponent(ComponentName(app.packageName, app.activity))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun filePathOf(game: Game): String? {
        val romUri = Uri.parse(game.uri)
        val documentId = runCatching { DocumentsContract.getDocumentId(romUri) }.getOrNull() ?: return null
        return RomPaths.filePath(romUri.authority, documentId)
    }

    /**
     * True if an app is installed. Since Android 11 apps can only see other
     * apps they list in the manifest's <queries>, so every emulator package
     * must be listed there.
     */
    private fun isInstalled(packageName: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") // the replacement above only exists on Android 13+
            packageManager.getPackageInfo(packageName, 0)
        }
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    /** The app's name as the launcher shows it, e.g. "PPSSPP". */
    @Suppress("DEPRECATION") // getApplicationInfo(String, Int) works on every version we support
    private fun appLabel(packageName: String): String =
        runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString() }
            .getOrDefault(packageName)

    private fun queryActivities(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

    private companion object {
        const val TAG = "GameLauncher"
    }
}
