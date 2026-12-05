package com.nagwa.mediadownloader.domain.usecase

import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow

class DownloadMediaFileUseCase(
    private val mediaRepository: MediaRepository
) {
    operator fun invoke(item: MediaItem): Flow<DownloadProgress> {
        return mediaRepository.downloadMediaItem(item)
    }
}