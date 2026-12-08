package com.nagwa.mediadownloader.presentation.contract

import androidx.compose.runtime.Immutable
import com.nagwa.mediadownloader.domain.model.MediaItem

enum class MediaFilter(val label: String) {
    ALL("All Resources"),
    VIDEO("Videos"),
    PDF("Books & PDFs")
}

@Immutable
data class MediaUiState(
    val contentState: MediaContentState = MediaContentState.Loading,
    val selectedFilter: MediaFilter = MediaFilter.ALL,
    val activeDownloadingItemId: Int? = null,
    val totalCount: Int = 0,
    val downloadedCount: Int = 0
)

@Immutable
sealed interface MediaContentState {
    data object Loading : MediaContentState
    data class Success(val items: List<MediaItem>) : MediaContentState
    data class Empty(val message: String) : MediaContentState
    data class Error(val message: String) : MediaContentState
}

sealed interface MediaIntent {
    data object LoadMedia : MediaIntent
    data object RefreshDownloads : MediaIntent
    data class SelectFilter(val filter: MediaFilter) : MediaIntent
    data class DownloadItem(val item: MediaItem) : MediaIntent
    data object CancelActiveDownload : MediaIntent
}

sealed interface MediaEffect {
    data class ShowSnackbar(val message: String, val isError: Boolean = false) : MediaEffect
}