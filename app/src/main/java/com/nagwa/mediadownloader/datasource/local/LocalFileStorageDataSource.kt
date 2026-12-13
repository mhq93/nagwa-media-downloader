package com.nagwa.mediadownloader.datasource.local

interface LocalFileStorageDataSource {
    /** Opens a fresh destination for [fileName], replacing any previous copy or stale partial. */
    suspend fun openDestination(fileName: String, mimeType: String): DownloadDestination

    /** Returns the location of a fully downloaded [fileName], or null if it is not there. */
    suspend fun findDownloadedFile(fileName: String): String?
}