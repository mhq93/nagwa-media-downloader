package com.nagwa.mediadownloader.domain.model

sealed interface DownloadProgress {
    data object Idle : DownloadProgress
    data class InProgress(val percentage: Int) : DownloadProgress
    data class Completed(val localFilePath: String) : DownloadProgress
    data class Failed(val reason: String) : DownloadProgress
}