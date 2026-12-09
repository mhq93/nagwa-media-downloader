package com.nagwa.mediadownloader.domain.repository

import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    suspend fun getMediaItems(): Result<List<MediaItem>>

    /**
     * Re-checks storage for every item that is not currently downloading: files that
     * disappeared become downloadable again and files that appeared are marked downloaded.
     */
    suspend fun refreshDownloadStates(items: List<MediaItem>): List<MediaItem>

    fun downloadMediaItem(item: MediaItem): Flow<DownloadProgress>
}