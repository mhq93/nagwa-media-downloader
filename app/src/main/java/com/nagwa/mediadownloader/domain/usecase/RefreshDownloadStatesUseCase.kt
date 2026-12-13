package com.nagwa.mediadownloader.domain.usecase

import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.repository.MediaRepository

class RefreshDownloadStatesUseCase(
    private val mediaRepository: MediaRepository
) {
    suspend operator fun invoke(items: List<MediaItem>): List<MediaItem> {
        return mediaRepository.refreshDownloadStates(items)
    }
}