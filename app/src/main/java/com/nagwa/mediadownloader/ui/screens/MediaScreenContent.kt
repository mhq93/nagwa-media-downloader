package com.nagwa.mediadownloader.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nagwa.mediadownloader.R
import com.nagwa.mediadownloader.presentation.contract.MediaContentState
import com.nagwa.mediadownloader.presentation.contract.MediaFilter
import com.nagwa.mediadownloader.presentation.contract.MediaIntent
import com.nagwa.mediadownloader.presentation.contract.MediaUiState
import com.nagwa.mediadownloader.ui.components.MediaFilterChips
import com.nagwa.mediadownloader.ui.components.MediaHeader
import com.nagwa.mediadownloader.ui.components.MediaSnackbarVisuals
import com.nagwa.mediadownloader.ui.util.labelRes

@Composable
fun MediaScreenContent(
    uiState: MediaUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (MediaIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                val isErrorSnackbar = (data.visuals as? MediaSnackbarVisuals)?.isError == true
                Snackbar(
                    snackbarData = data,
                    containerColor = if (isErrorSnackbar) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.inverseSurface
                    },
                    contentColor = if (isErrorSnackbar) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.inverseOnSurface
                    }
                )
            }
        },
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
                        onOpenClick = { onIntent(MediaIntent.OpenItem(it)) },
                        onCancelClick = { onIntent(MediaIntent.CancelActiveDownload) },
                        modifier = Modifier.weight(1f)
                    )
                }

                is MediaContentState.Empty -> {
                    MediaEmptyContent(
                        message = content.filter
                            ?.let { stringResource(R.string.empty_no_items_for_filter, stringResource(it.labelRes())) }
                            ?: stringResource(R.string.empty_no_resources),
                        onResetFilter = { onIntent(MediaIntent.SelectFilter(MediaFilter.ALL)) }
                    )
                }

                is MediaContentState.Error -> {
                    MediaErrorContent(
                        message = stringResource(R.string.load_error_message),
                        onRetry = { onIntent(MediaIntent.LoadMedia) }
                    )
                }
            }
        }
    }
}