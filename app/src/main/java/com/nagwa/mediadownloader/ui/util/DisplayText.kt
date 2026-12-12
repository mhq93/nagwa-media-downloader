package com.nagwa.mediadownloader.ui.util

import android.content.res.Resources
import androidx.annotation.StringRes
import com.nagwa.mediadownloader.R
import com.nagwa.mediadownloader.domain.model.DownloadError
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.presentation.contract.MediaFilter
import com.nagwa.mediadownloader.presentation.contract.MediaMessage

// All user-facing wording for domain/presentation values lives here, backed by string resources.
// The logic layers never see text, so they stay free of Android resources.

fun DownloadError.toDisplayText(resources: Resources): String = when (this) {
    DownloadError.NoConnection -> resources.getString(R.string.error_no_connection)
    DownloadError.Timeout -> resources.getString(R.string.error_timeout)
    is DownloadError.Server -> resources.getString(R.string.error_server, httpCode)
    DownloadError.Incomplete -> resources.getString(R.string.error_incomplete)
    DownloadError.StorageFull -> resources.getString(R.string.error_storage_full)
    DownloadError.Unknown -> resources.getString(R.string.error_unknown)
}

fun MediaMessage.toDisplayText(resources: Resources): String = when (this) {
    is MediaMessage.Downloaded -> resources.getString(R.string.message_downloaded, itemName)
    is MediaMessage.DownloadFailed ->
        resources.getString(R.string.message_download_failed, itemName, error.toDisplayText(resources))
    is MediaMessage.AlreadyDownloaded -> resources.getString(R.string.message_already_downloaded, itemName)
    MediaMessage.AnotherDownloadActive -> resources.getString(R.string.message_another_download_active)
    MediaMessage.DownloadCancelled -> resources.getString(R.string.message_download_cancelled)
}

@StringRes
fun MediaFilter.labelRes(): Int = when (this) {
    MediaFilter.ALL -> R.string.filter_all
    MediaFilter.VIDEO -> R.string.filter_videos
    MediaFilter.PDF -> R.string.filter_pdfs
}

@StringRes
fun MediaType.labelRes(): Int = when (this) {
    MediaType.VIDEO -> R.string.type_video
    MediaType.PDF -> R.string.type_pdf
    MediaType.UNKNOWN -> R.string.type_file
}