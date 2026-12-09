package com.nagwa.mediadownloader.datasource.local

import java.io.OutputStream

/**
 * A place a download is streamed into. Nothing is visible to the user until [commit];
 * [abort] discards everything written so far.
 */
interface DownloadDestination {
    val output: OutputStream

    /** Publishes the file and returns its location. */
    suspend fun commit(): String

    /** Discards the partial file. Safe to call after a failed [commit]. */
    suspend fun abort()
}