package com.nagwa.mediadownloader.datasource.remote

import kotlinx.coroutines.flow.Flow
import java.io.OutputStream

interface RemoteMediaDownloadDataSource {
    /**
     * Streams [url] into [output] and reports progress. The caller owns [output] (opening,
     * closing, committing or discarding it). Failures are thrown, never emitted.
     */
    fun download(url: String, output: OutputStream): Flow<TransferProgress>
}