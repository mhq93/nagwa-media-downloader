package com.nagwa.mediadownloader.domain.usecase

import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.repository.MediaRepository

class IsMediaItemDownloadedUseCase(
    private val mediaRepository: MediaRepository
) {
    suspend operator fun invoke(item: MediaItem): Boolean {
        return mediaRepository.isDownloaded(item)
    }
}