package io.github.nickoh1.droidstation.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.nickoh1.droidstation.R
import io.github.nickoh1.droidstation.launch.LaunchResult

/**
 * Connects [HomeScreen] to the real library: it gets the HomeViewModel,
 * turns its state into Compose state, and opens the system folder picker.
 */
@Composable
fun HomeRoute(viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)) {
    // collectAsStateWithLifecycle reads the StateFlow and redraws on every
    // new value, but stops listening while the app is in the background.
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // OpenDocumentTree opens Android's own folder picker (the Storage Access
    // Framework). The player picks a folder and we get a URI that lets us
    // read it, without needing any storage permission in the manifest.
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = viewModel::onFolderPicked,
    )

    HomeScreen(
        games = state.games,
        isLoading = state.isLoading,
        isScanning = state.isScanning,
        onAddFolder = { folderPicker.launch(null) }, // null = start wherever the picker likes
        onLaunchGame = viewModel::onLaunchGame,
        onOpenEmulatorPicker = viewModel::onOpenEmulatorPicker,
        notice = state.launchProblem?.let { launchProblemText(it) },
        // `?.let` turns "picker state or null" into "picker UI or null".
        emulatorPicker = state.emulatorPicker?.let { picker ->
            {
                EmulatorPicker(
                    state = picker,
                    onChoose = viewModel::onEmulatorChosen,
                    onDismiss = viewModel::onCloseEmulatorPicker,
                )
            }
        },
    )
}

/** Turns a failed launch into a message for the player. */
@Composable
private fun launchProblemText(problem: LaunchResult): String? = when (problem) {
    is LaunchResult.NoEmulator -> stringResource(
        R.string.launch_no_emulator,
        problem.platform.shortName,
        problem.suggestions.joinToString(stringResource(R.string.launch_or)),
    )
    is LaunchResult.Failed -> stringResource(R.string.launch_failed, problem.emulatorName)
    is LaunchResult.Launched -> null
}
