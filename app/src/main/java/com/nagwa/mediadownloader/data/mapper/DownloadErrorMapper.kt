package com.nagwa.mediadownloader.data.mapper

import com.nagwa.mediadownloader.datasource.remote.HttpStatusException
import com.nagwa.mediadownloader.datasource.remote.IncompleteDownloadException
import com.nagwa.mediadownloader.domain.model.DownloadError
import java.io.IOException
import java.io.EOFException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val MAX_CAUSE_DEPTH = 8

/** Translates whatever the data sources threw into a platform-neutral [DownloadError]. */
fun Throwable.toDownloadError(): DownloadError {
    val chain = generateSequence(this) { it.cause }.take(MAX_CAUSE_DEPTH).toList()

    chain.filterIsInstance<HttpStatusException>().firstOrNull()?.let {
        return DownloadError.Server(it.httpCode)
    }

    return when {
        chain.any { it is IncompleteDownloadException } -> DownloadError.Incomplete
        // SocketException also covers connect failures and "connection abort/reset" when the
        // network disappears mid-stream; EOFException is a stream that ended abruptly.
        chain.any { it is UnknownHostException || it is SocketException || it is EOFException } ->
            DownloadError.NoConnection
        // Ktor has its own timeout types (request / connect / socket); matching on the name keeps
        // this mapper free of Ktor imports.
        chain.any {
            it is SocketTimeoutException || it.javaClass.simpleName.contains(
                "Timeout",
                ignoreCase = true
            )
        } ->
            DownloadError.Timeout

        chain.any { it is IOException && it.isOutOfSpace() } -> DownloadError.StorageFull
        else -> DownloadError.Unknown
    }
}

private fun Throwable.isOutOfSpace(): Boolean {
    val text = message.orEmpty()
    return text.contains("ENOSPC") || text.contains("No space left", ignoreCase = true)
}