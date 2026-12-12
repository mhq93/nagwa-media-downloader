package com.nagwa.mediadownloader.ui.util

import android.content.Context
import androidx.annotation.StringRes
import com.nagwa.mediadownloader.R
import com.nagwa.mediadownloader.domain.model.DownloadError
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.presentation.contract.MediaFilter
import com.nagwa.mediadownloader.presentation.contract.MediaMessage

// All user-facing wording for domain/presentation values lives here, backed by string resources.
// The logic layers never see text, so they stay free of Android resources.

fun DownloadError.toDisplayText(context: Context): String = when (this) {
    DownloadError.NoConnection -> context.getString(R.string.error_no_connection)
    DownloadError.Timeout -> context.getString(R.string.error_timeout)
    is DownloadError.Server -> context.getString(R.string.error_server, httpCode)
    DownloadError.Incomplete -> context.getString(R.string.error_incomplete)
    DownloadError.StorageFull -> context.getString(R.string.error_storage_full)
    DownloadError.Unknown -> context.getString(R.string.error_unknown)
}

fun MediaMessage.toDisplayText(context: Context): String = when (this) {
    is MediaMessage.Downloaded -> context.getString(R.string.message_downloaded, itemName)
    is MediaMessage.DownloadFailed ->
        context.getString(R.string.message_download_failed, itemName, error.toDisplayText(context))
    is MediaMessage.AlreadyDownloaded -> context.getString(R.string.message_already_downloaded, itemName)
    MediaMessage.AnotherDownloadActive -> context.getString(R.string.message_another_download_active)
    MediaMessage.DownloadCancelled -> context.getString(R.string.message_download_cancelled)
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