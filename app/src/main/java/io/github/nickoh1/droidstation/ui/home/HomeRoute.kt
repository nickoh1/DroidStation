package io.github.nickoh1.droidstation.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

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
    )
}
