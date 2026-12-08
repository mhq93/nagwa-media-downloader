package com.nagwa.mediadownloader.ui.container

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.presentation.contract.MediaContentState
import com.nagwa.mediadownloader.presentation.contract.MediaEffect
import com.nagwa.mediadownloader.presentation.contract.MediaIntent
import com.nagwa.mediadownloader.presentation.contract.MediaUiState
import com.nagwa.mediadownloader.presentation.viewmodel.MediaViewModel
import com.nagwa.mediadownloader.ui.screens.MediaScreenContent
import com.nagwa.mediadownloader.ui.theme.NagwaMediaDownloaderTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun MediaScreenContainer(
    viewModel: MediaViewModel = koinViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var isErrorSnackbar by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is MediaEffect.ShowSnackbar -> {
                    isErrorSnackbar = effect.isError
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = effect.message,
                        duration = SnackbarDuration.Short
                    )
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
        isErrorSnackbar = isErrorSnackbar,
        onIntent = viewModel::onIntent,
        modifier = modifier
    )
}

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", widthDp = 840, heightDp = 412, showBackground = true)
@Composable
private fun MediaScreenPreview() {
    NagwaMediaDownloaderTheme {
        MediaScreenContent(
            uiState = MediaUiState(
                contentState = MediaContentState.Success(
                    items = listOf(
                        MediaItem(
                            1,
                            "Video 1",
                            MediaType.VIDEO,
                            "",
                            DownloadProgress.Completed("/path")
                        ),
                        MediaItem(
                            2,
                            "Video 2",
                            MediaType.VIDEO,
                            "",
                            DownloadProgress.InProgress(64)
                        ),
                        MediaItem(
                            3,
                            "PDF 3",
                            MediaType.PDF,
                            "",
                            DownloadProgress.Idle
                        )
                    )
                ),
                totalCount = 12,
                downloadedCount = 1,
                activeDownloadingItemId = 2
            ),
            snackbarHostState = remember { SnackbarHostState() },
            isErrorSnackbar = false,
            onIntent = {}
        )
    }
}