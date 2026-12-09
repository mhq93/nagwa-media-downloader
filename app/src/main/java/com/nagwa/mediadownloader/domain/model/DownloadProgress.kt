package com.nagwa.mediadownloader.domain.model

sealed interface DownloadProgress {
    data object Idle : DownloadProgress

    /** [percentage] is null while the total size is not known yet (connecting, or no Content-Length). */
    data class InProgress(val percentage: Int? = null) : DownloadProgress

    /** [location] identifies where the finished file lives (a content URI string on Android). */
    data class Completed(val location: String) : DownloadProgress

    data class Failed(val error: DownloadError) : DownloadProgress
}