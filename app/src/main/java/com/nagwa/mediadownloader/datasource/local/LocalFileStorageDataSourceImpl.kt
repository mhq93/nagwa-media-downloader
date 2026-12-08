package com.nagwa.mediadownloader.datasource.local

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalFileStorageDataSourceImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : LocalFileStorageDataSource {

    private val downloadsDir: File
        get() = File(context.filesDir, "nagwa_downloads").apply {
            if (!exists()) mkdirs()
        }

    override fun getTargetFile(fileName: String): File {
        return File(downloadsDir, fileName)
    }

    override suspend fun isFileDownloaded(fileName: String): Boolean = withContext(ioDispatcher) {
        val file = getTargetFile(fileName)
        file.exists() && file.length() > 0L
    }

    override suspend fun getDownloadedFilePath(fileName: String): String? = withContext(ioDispatcher) {
        val file = getTargetFile(fileName)
        if (file.exists() && file.length() > 0L) file.absolutePath else null
    }
}