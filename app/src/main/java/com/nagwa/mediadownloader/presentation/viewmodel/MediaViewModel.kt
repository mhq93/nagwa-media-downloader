package com.nagwa.mediadownloader.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.domain.usecase.DownloadMediaFileUseCase
import com.nagwa.mediadownloader.domain.usecase.GetMediaItemsUseCase
import com.nagwa.mediadownloader.domain.usecase.IsMediaItemDownloadedUseCase
import com.nagwa.mediadownloader.presentation.contract.MediaContentState
import com.nagwa.mediadownloader.presentation.contract.MediaEffect
import com.nagwa.mediadownloader.presentation.contract.MediaFilter
import com.nagwa.mediadownloader.presentation.contract.MediaIntent
import com.nagwa.mediadownloader.presentation.contract.MediaUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MediaViewModel(
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
    private val downloadMediaFileUseCase: DownloadMediaFileUseCase,
    private val isMediaItemDownloadedUseCase: IsMediaItemDownloadedUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MediaUiState())
    val uiState: StateFlow<MediaUiState> = _uiState.asStateFlow()

    private val _effect = Channel<MediaEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var allItemsCache: List<MediaItem> = emptyList()
    private var activeDownloadJob: Job? = null

    init {
        onIntent(MediaIntent.LoadMedia)
    }

    fun onIntent(intent: MediaIntent) {
        when (intent) {
            is MediaIntent.LoadMedia -> loadMediaItems()
            is MediaIntent.RefreshDownloads -> refreshDownloads()
            is MediaIntent.SelectFilter -> applyFilter(intent.filter)
            is MediaIntent.DownloadItem -> startDownload(intent.item)
            is MediaIntent.CancelActiveDownload -> cancelDownload()
        }
    }

    private fun loadMediaItems() {
        viewModelScope.launch {
            _uiState.update { it.copy(contentState = MediaContentState.Loading) }

            getMediaItemsUseCase()
                .onSuccess { items ->
                    allItemsCache = items
                    recomputeUiState(recomputeDownloadedCount = true)
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            contentState = MediaContentState.Error(
                                throwable.localizedMessage ?: "Unable to load media catalog."
                            )
                        )
                    }
                }
        }
    }

    private fun refreshDownloads() {
        viewModelScope.launch {
            val missingIds = allItemsCache
                .filter { it.isDownloaded && !isMediaItemDownloadedUseCase(it) }
                .map { it.id }

            if (missingIds.isNotEmpty()) {
                missingIds.forEach { id ->
                    updateItemProgress(
                        itemId = id,
                        progress = DownloadProgress.Idle,
                        clearActiveDownload = false,
                        recomputeDownloadedCount = false
                    )
                }
                recomputeUiState(recomputeDownloadedCount = true)
            }
        }
    }

    private fun applyFilter(filter: MediaFilter) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        recomputeUiState(recomputeDownloadedCount = false)
    }

    private fun startDownload(item: MediaItem) {
        val currentActiveId = _uiState.value.activeDownloadingItemId
        if (currentActiveId != null) {
            viewModelScope.launch {
                val msg = if (currentActiveId == item.id) {
                    "${item.name} is already downloading."
                } else {
                    "Another file is currently downloading. Please wait or cancel it first."
                }
                _effect.send(MediaEffect.ShowSnackbar(msg, isError = false))
            }
            return
        }

        if (item.isDownloaded) {
            viewModelScope.launch {
                _effect.send(MediaEffect.ShowSnackbar("${item.name} is already downloaded."))
            }
            return
        }

        val previousJob = activeDownloadJob
        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            previousJob?.cancelAndJoin()
            _uiState.update { it.copy(activeDownloadingItemId = item.id) }

            downloadMediaFileUseCase(item).collect { progress ->
                val isCompleted = progress is DownloadProgress.Completed
                val isFailed = progress is DownloadProgress.Failed
                val isTerminal = isCompleted || isFailed

                updateItemProgress(
                    itemId = item.id,
                    progress = progress,
                    clearActiveDownload = isTerminal,
                    recomputeDownloadedCount = isCompleted
                )

                when (progress) {
                    is DownloadProgress.Completed -> {
                        _effect.send(
                            MediaEffect.ShowSnackbar("${item.name} downloaded successfully!")
                        )
                    }

                    is DownloadProgress.Failed -> {
                        _effect.send(
                            MediaEffect.ShowSnackbar(
                                "Failed to download ${item.name}: ${progress.reason}",
                                isError = true
                            )
                        )
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun cancelDownload() {
        val activeId = _uiState.value.activeDownloadingItemId ?: return
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        updateItemProgress(
            itemId = activeId,
            progress = DownloadProgress.Idle,
            clearActiveDownload = true,
            recomputeDownloadedCount = false
        )
        viewModelScope.launch {
            _effect.send(MediaEffect.ShowSnackbar("Download cancelled."))
        }
    }

    private fun updateItemProgress(
        itemId: Int,
        progress: DownloadProgress,
        clearActiveDownload: Boolean = false,
        recomputeDownloadedCount: Boolean = false
    ) {
        var changed = false
        allItemsCache = allItemsCache.map { mediaItem ->
            if (mediaItem.id == itemId && mediaItem.downloadProgress != progress) {
                changed = true
                mediaItem.copy(downloadProgress = progress)
            } else {
                mediaItem
            }
        }
        if (changed || clearActiveDownload) {
            recomputeUiState(
                clearActiveDownload = clearActiveDownload,
                recomputeDownloadedCount = recomputeDownloadedCount
            )
        }
    }

    private fun recomputeUiState(
        clearActiveDownload: Boolean = false,
        recomputeDownloadedCount: Boolean = true
    ) {
        val currentState = _uiState.value
        val currentFilter = currentState.selectedFilter
        val filteredList = when (currentFilter) {
            MediaFilter.ALL -> allItemsCache
            MediaFilter.VIDEO -> allItemsCache.filter { it.type == MediaType.VIDEO }
            MediaFilter.PDF -> allItemsCache.filter { it.type == MediaType.PDF }
        }

        val nextDownloadedCount = if (recomputeDownloadedCount) {
            allItemsCache.count { it.isDownloaded }
        } else {
            currentState.downloadedCount
        }

        val nextContentState = when {
            allItemsCache.isEmpty() -> MediaContentState.Empty("No learning resources available.")
            filteredList.isEmpty() -> MediaContentState.Empty("No items found for ${currentFilter.label}.")
            else -> MediaContentState.Success(filteredList)
        }

        _uiState.update {
            it.copy(
                contentState = nextContentState,
                activeDownloadingItemId = if (clearActiveDownload) null else it.activeDownloadingItemId,
                totalCount = allItemsCache.size,
                downloadedCount = nextDownloadedCount
            )
        }
    }
}