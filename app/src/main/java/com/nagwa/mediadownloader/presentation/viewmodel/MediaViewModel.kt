package com.nagwa.mediadownloader.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.usecase.DownloadMediaFileUseCase
import com.nagwa.mediadownloader.domain.usecase.GetMediaItemsUseCase
import com.nagwa.mediadownloader.domain.usecase.RefreshDownloadStatesUseCase
import com.nagwa.mediadownloader.presentation.contract.MediaEffect
import com.nagwa.mediadownloader.presentation.contract.MediaFilter
import com.nagwa.mediadownloader.presentation.contract.MediaIntent
import com.nagwa.mediadownloader.presentation.contract.MediaLoadStatus
import com.nagwa.mediadownloader.presentation.contract.MediaMessage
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
    private val refreshDownloadStatesUseCase: RefreshDownloadStatesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MediaUiState())
    val uiState: StateFlow<MediaUiState> = _uiState.asStateFlow()

    private val _effect = Channel<MediaEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    // Never nulled: a cancelled job may still be cleaning up its partial file, and the next
    // download must wait for that before it starts.
    private var downloadJob: Job? = null

    init {
        onIntent(MediaIntent.LoadMedia)
    }

    fun onIntent(intent: MediaIntent) {
        when (intent) {
            is MediaIntent.LoadMedia -> loadMedia()
            is MediaIntent.RefreshDownloads -> refreshDownloads()
            is MediaIntent.SelectFilter -> selectFilter(intent.filter)
            is MediaIntent.DownloadItem -> startDownload(intent.item)
            is MediaIntent.OpenItem -> openItem(intent.item)
            is MediaIntent.CancelActiveDownload -> cancelDownload()
        }
    }

    private fun loadMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(loadStatus = MediaLoadStatus.LOADING) }
            getMediaItemsUseCase().fold(
                onSuccess = { items ->
                    _uiState.update { it.copy(loadStatus = MediaLoadStatus.LOADED, catalog = items) }
                },
                onFailure = {
                    _uiState.update { it.copy(loadStatus = MediaLoadStatus.FAILED) }
                }
            )
        }
    }

    private fun refreshDownloads() {
        viewModelScope.launch {
            val snapshot = _uiState.value.catalog
            if (snapshot.isEmpty()) return@launch

            val refreshed = refreshDownloadStatesUseCase(snapshot).associateBy { it.id }
            val before = snapshot.associateBy { it.id }

            _uiState.update { state ->
                state.copy(
                    catalog = state.catalog.map { current ->
                        val updated = refreshed[current.id]
                        // Skip items whose state changed while we were checking storage
                        // (e.g. a download started or finished in the meantime).
                        val unchanged = current.downloadProgress == before[current.id]?.downloadProgress
                        if (updated != null && unchanged) updated else current
                    }
                )
            }
        }
    }

    private fun selectFilter(filter: MediaFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    private fun startDownload(requested: MediaItem) {
        val state = _uiState.value
        // Use our own copy of the item, not the (possibly stale) one the UI sent.
        val item = state.catalog.firstOrNull { it.id == requested.id } ?: return

        if (state.activeDownloadingItemId != null) {
            sendMessage(MediaMessage.AnotherDownloadActive)
            return
        }
        if (item.isDownloaded) {
            sendMessage(MediaMessage.AlreadyDownloaded(item.name))
            return
        }

        // Mark the item busy synchronously so a second tap can never slip through.
        _uiState.update { it.withProgress(item.id, DownloadProgress.InProgress()) }

        val previousJob = downloadJob
        downloadJob = viewModelScope.launch {
            previousJob?.cancelAndJoin()

            downloadMediaFileUseCase(item).collect { progress ->
                _uiState.update { it.withProgress(item.id, progress) }

                when (progress) {
                    is DownloadProgress.Completed -> sendMessage(MediaMessage.Downloaded(item.name))
                    is DownloadProgress.Failed -> sendMessage(MediaMessage.DownloadFailed(item.name, progress.error))
                    else -> Unit
                }
            }
        }
    }

    private fun openItem(requested: MediaItem) {
        val item = _uiState.value.catalog.firstOrNull { it.id == requested.id } ?: return
        val completed = item.downloadProgress as? DownloadProgress.Completed ?: return
        _effect.trySend(MediaEffect.OpenFile(completed.location))
    }

    private fun cancelDownload() {
        val activeId = _uiState.value.activeDownloadingItemId ?: return
        downloadJob?.cancel()
        _uiState.update { it.withProgress(activeId, DownloadProgress.Idle) }
        sendMessage(MediaMessage.DownloadCancelled)
    }

    private fun sendMessage(message: MediaMessage) {
        _effect.trySend(MediaEffect.ShowMessage(message))
    }

    private fun MediaUiState.withProgress(itemId: Int, progress: DownloadProgress): MediaUiState =
        copy(
            catalog = catalog.map { item ->
                if (item.id == itemId) item.copy(downloadProgress = progress) else item
            }
        )
}