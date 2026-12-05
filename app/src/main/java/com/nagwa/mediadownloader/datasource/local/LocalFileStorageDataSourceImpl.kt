package com.nagwa.mediadownloader.datasource.local

import android.content.Context
import java.io.File

class LocalFileStorageDataSourceImpl(
    private val context: Context
) : LocalFileStorageDataSource {

    private val downloadsDir: File
        get() = File(context.filesDir, "nagwa_downloads").apply {
            if (!exists()) mkdirs()
        }

    override fun getTargetFile(fileName: String): File {
        return File(downloadsDir, fileName)
    }

    override fun isFileDownloaded(fileName: String): Boolean {
        val file = getTargetFile(fileName)
        return file.exists() && file.length() > 0L
    }

    override fun getDownloadedFilePath(fileName: String): String? {
        val file = getTargetFile(fileName)
        return if (file.exists() && file.length() > 0L) file.absolutePath else null
    }
}