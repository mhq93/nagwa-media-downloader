package com.nagwa.mediadownloader.ui.media.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nagwa.mediadownloader.presentation.media.MediaContentState
import com.nagwa.mediadownloader.presentation.media.MediaFilter
import com.nagwa.mediadownloader.presentation.media.MediaIntent
import com.nagwa.mediadownloader.presentation.media.MediaUiState
import com.nagwa.mediadownloader.ui.media.components.MediaFilterChips
import com.nagwa.mediadownloader.ui.media.components.MediaHeader

@Composable
fun MediaScreenContent(
    uiState: MediaUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (MediaIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            MediaHeader(
                totalCount = uiState.totalCount,
                downloadedCount = uiState.downloadedCount,
                isAnyDownloading = uiState.activeDownloadingItemId != null
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            MediaFilterChips(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = { onIntent(MediaIntent.SelectFilter(it)) }
            )

            when (val content = uiState.contentState) {
                is MediaContentState.Loading -> {
                    MediaLoadingContent()
                }

                is MediaContentState.Success -> {
                    MediaSuccessContent(
                        items = content.items,
                        activeDownloadingItemId = uiState.activeDownloadingItemId,
                        onDownloadClick = { onIntent(MediaIntent.DownloadItem(it)) },
                        onCancelClick = { onIntent(MediaIntent.CancelActiveDownload) }
                    )
                }

                is MediaContentState.Empty -> {
                    MediaEmptyContent(
                        message = content.message,
                        onResetFilter = { onIntent(MediaIntent.SelectFilter(MediaFilter.ALL)) }
                    )
                }

                is MediaContentState.Error -> {
                    MediaErrorContent(
                        message = content.message,
                        onRetry = { onIntent(MediaIntent.LoadMedia) }
                    )
                }
            }
        }
    }
}