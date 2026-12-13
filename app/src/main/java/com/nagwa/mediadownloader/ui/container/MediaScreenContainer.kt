package com.nagwa.mediadownloader.ui.container

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.nagwa.mediadownloader.R
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.presentation.contract.MediaEffect
import com.nagwa.mediadownloader.presentation.contract.MediaIntent
import com.nagwa.mediadownloader.presentation.contract.MediaLoadStatus
import com.nagwa.mediadownloader.presentation.contract.MediaUiState
import com.nagwa.mediadownloader.presentation.viewmodel.MediaViewModel
import com.nagwa.mediadownloader.ui.components.MediaSnackbarVisuals
import com.nagwa.mediadownloader.ui.screens.MediaScreenContent
import com.nagwa.mediadownloader.ui.theme.NagwaMediaDownloaderTheme
import com.nagwa.mediadownloader.ui.util.openDownloadedFile
import com.nagwa.mediadownloader.ui.util.toDisplayText
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun MediaScreenContainer(
    modifier: Modifier = Modifier,
    viewModel: MediaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(viewModel, lifecycleOwner, context, resources) {
        // Collect only while the screen is visible; undelivered effects wait in the channel.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val scope = this // explicit receiver for the launches below
            viewModel.effect.collect { effect ->
                when (effect) {
                    is MediaEffect.ShowMessage -> {
                        // Own coroutine: showSnackbar suspends until dismissed and must not
                        // hold up the next effect.
                        scope.launch {
                            snackbarHostState.showMessage(
                                text = effect.message.toDisplayText(resources),
                                isError = effect.message.isError
                            )
                        }
                    }

                    is MediaEffect.OpenFile -> {
                        if (!openDownloadedFile(context, effect.location)) {
                            scope.launch {
                                snackbarHostState.showMessage(
                                    text = resources.getString(R.string.message_no_app_to_open),
                                    isError = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onIntent(MediaIntent.RefreshDownloads)
    }

    MediaScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        modifier = modifier
    )
}

private suspend fun SnackbarHostState.showMessage(text: String, isError: Boolean) {
    currentSnackbarData?.dismiss()
    showSnackbar(MediaSnackbarVisuals(message = text, isError = isError))
}

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", widthDp = 840, heightDp = 412, showBackground = true)
@Composable
private fun MediaScreenPreview() {
    NagwaMediaDownloaderTheme {
        MediaScreenContent(
            uiState = MediaUiState(
                loadStatus = MediaLoadStatus.LOADED,
                catalog = listOf(
                    MediaItem(1, "Video 1", MediaType.VIDEO, "", DownloadProgress.Completed("content://preview/1")),
                    MediaItem(2, "Video 2", MediaType.VIDEO, "", DownloadProgress.InProgress(64)),
                    MediaItem(3, "PDF 3", MediaType.PDF, "", DownloadProgress.Idle)
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onIntent = {}
        )
    }
}