package com.nagwa.mediadownloader.domain.model

/** Platform-neutral reasons a download can fail. The UI layer decides how to word them. */
sealed interface DownloadError {
    data object NoConnection : DownloadError
    data object Timeout : DownloadError
    data class Server(val httpCode: Int) : DownloadError
    data object Incomplete : DownloadError
    data object StorageFull : DownloadError
    data object Unknown : DownloadError
}