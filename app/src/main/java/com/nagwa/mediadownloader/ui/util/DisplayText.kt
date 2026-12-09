package com.nagwa.mediadownloader.ui.util

import com.nagwa.mediadownloader.domain.model.DownloadError
import com.nagwa.mediadownloader.presentation.contract.MediaMessage

// All user-facing wording for domain/presentation events lives here, so moving to
// string resources later means touching this file (plus the composables), not the logic layers.

fun DownloadError.toDisplayText(): String = when (this) {
    DownloadError.NoConnection -> "No internet connection"
    DownloadError.Timeout -> "The connection timed out"
    is DownloadError.Server -> "Server error (HTTP $httpCode)"
    DownloadError.Incomplete -> "The download was interrupted"
    DownloadError.StorageFull -> "Not enough storage space"
    DownloadError.Unknown -> "Something went wrong"
}

fun MediaMessage.toDisplayText(): String = when (this) {
    is MediaMessage.Downloaded -> "$itemName downloaded successfully!"
    is MediaMessage.DownloadFailed -> "Failed to download $itemName: ${error.toDisplayText()}"
    is MediaMessage.AlreadyDownloaded -> "$itemName is already downloaded."
    MediaMessage.AnotherDownloadActive ->
        "Another file is currently downloading. Please wait or cancel it first."
    MediaMessage.DownloadCancelled -> "Download cancelled."
}