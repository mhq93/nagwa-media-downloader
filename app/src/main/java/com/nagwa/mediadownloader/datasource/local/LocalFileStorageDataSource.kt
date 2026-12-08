package com.nagwa.mediadownloader.datasource.local

import java.io.File

interface LocalFileStorageDataSource {
    fun getTargetFile(fileName: String): File
    suspend fun isFileDownloaded(fileName: String): Boolean
    suspend fun getDownloadedFilePath(fileName: String): String?
}