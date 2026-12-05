package com.nagwa.mediadownloader.datasource.local

import java.io.File

interface LocalFileStorageDataSource {
    fun getTargetFile(fileName: String): File
    fun isFileDownloaded(fileName: String): Boolean
    fun getDownloadedFilePath(fileName: String): String?
}