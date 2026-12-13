package com.nagwa.mediadownloader.presentation.contract

import androidx.compose.runtime.Immutable
import com.nagwa.mediadownloader.domain.model.DownloadError
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType

enum class MediaFilter { ALL, VIDEO, PDF }

enum class MediaLoadStatus { LOADING, LOADED, FAILED }

/**
 * Single source of truth: the catalog (with each item's download state), the active filter and
 * the load status. Everything else the UI needs is derived from those three, so it can never
 * disagree with them.
 */
@Immutable
data class MediaUiState(
    val loadStatus: MediaLoadStatus = MediaLoadStatus.LOADING,
    val catalog: List<MediaItem> = emptyList(),
    val selectedFilter: MediaFilter = MediaFilter.ALL
) {
    val totalCount: Int
        get() = catalog.size

    val downloadedCount: Int
        get() = catalog.count { it.isDownloaded }

    val activeDownloadingItemId: Int?
        get() = catalog.firstOrNull { it.isDownloading }?.id

    val contentState: MediaContentState
        get() {
            if (loadStatus == MediaLoadStatus.LOADING) return MediaContentState.Loading
            if (loadStatus == MediaLoadStatus.FAILED) return MediaContentState.Error
            if (catalog.isEmpty()) return MediaContentState.Empty(filter = null)

            val visible = when (selectedFilter) {
                MediaFilter.ALL -> catalog
                MediaFilter.VIDEO -> catalog.filter { it.type == MediaType.VIDEO }
                MediaFilter.PDF -> catalog.filter { it.type == MediaType.PDF }
            }
            return if (visible.isEmpty()) {
                MediaContentState.Empty(filter = selectedFilter)
            } else {
                MediaContentState.Success(visible)
            }
        }
}

@Immutable
sealed interface MediaContentState {
    data object Loading : MediaContentState
    data class Success(val items: List<MediaItem>) : MediaContentState

    /** [filter] is null when the whole catalog is empty, otherwise the filter that matched nothing. */
    data class Empty(val filter: MediaFilter?) : MediaContentState
    data object Error : MediaContentState
}

sealed interface MediaIntent {
    data object LoadMedia : MediaIntent
    data object RefreshDownloads : MediaIntent
    data class SelectFilter(val filter: MediaFilter) : MediaIntent
    data class DownloadItem(val item: MediaItem) : MediaIntent
    data class OpenItem(val item: MediaItem) : MediaIntent
    data object CancelActiveDownload : MediaIntent
}

/** What happened, not how to word it: the UI layer turns these into text. */
sealed interface MediaMessage {
    val isError: Boolean get() = false

    data class Downloaded(val itemName: String) : MediaMessage
    data class DownloadFailed(val itemName: String, val error: DownloadError) : MediaMessage {
        override val isError: Boolean get() = true
    }

    data class AlreadyDownloaded(val itemName: String) : MediaMessage
    data object AnotherDownloadActive : MediaMessage
    data object DownloadCancelled : MediaMessage
}

sealed interface MediaEffect {
    data class ShowMessage(val message: MediaMessage) : MediaEffect

    /** Ask the UI to open a finished download; [location] is the stored content URI. */
    data class OpenFile(val location: String) : MediaEffect
}