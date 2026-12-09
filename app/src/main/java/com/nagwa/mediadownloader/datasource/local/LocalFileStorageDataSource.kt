package com.nagwa.mediadownloader.datasource.local

import com.nagwa.mediadownloader.domain.model.MediaType
import java.io.File

interface LocalFileStorageDataSource {
    fun getStagingTempFile(fileName: String): File
    suspend fun publishToPublicDownloads(file: File, fileName: String, mediaType: MediaType): String
    suspend fun isFileDownloaded(fileName: String): Boolean
    suspend fun getDownloadedFileLocation(fileName: String): String?
}