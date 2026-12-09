package com.nagwa.mediadownloader.datasource.remote

/** Raw transfer state. [totalBytes] is -1 when the server did not send a Content-Length. */
data class TransferProgress(
    val bytesTransferred: Long,
    val totalBytes: Long
) {
    val percentage: Int?
        get() = if (totalBytes > 0L) {
            ((bytesTransferred * 100L) / totalBytes).toInt().coerceIn(0, 100)
        } else {
            null
        }
}