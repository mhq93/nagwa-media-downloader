package com.nagwa.mediadownloader.datasource.remote

import com.nagwa.mediadownloader.domain.model.DownloadProgress
import kotlinx.coroutines.flow.Flow
import java.io.File

interface RemoteMediaDownloadDataSource {
    fun downloadFile(
        url: String,
        file: File,
        onCommitFile: suspend (File) -> String
    ): Flow<DownloadProgress>
}