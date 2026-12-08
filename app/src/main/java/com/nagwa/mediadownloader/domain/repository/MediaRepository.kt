package com.nagwa.mediadownloader.domain.repository

import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    suspend fun isDownloaded(item: MediaItem): Boolean
    suspend fun getMediaItems(): Result<List<MediaItem>>
    fun downloadMediaItem(item: MediaItem): Flow<DownloadProgress>
}