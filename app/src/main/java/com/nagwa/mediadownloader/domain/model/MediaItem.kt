package com.nagwa.mediadownloader.domain.model

data class MediaItem(
    val id: Int,
    val name: String,
    val type: MediaType,
    val url: String,
    val downloadProgress: DownloadProgress = DownloadProgress.Idle
) {
    val isDownloading: Boolean
        get() = downloadProgress is DownloadProgress.InProgress

    val isDownloaded: Boolean
        get() = downloadProgress is DownloadProgress.Completed
}