package com.nagwa.mediadownloader.domain.usecase

import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.repository.MediaRepository

class GetMediaItemsUseCase(
    private val mediaRepository: MediaRepository
) {
    suspend operator fun invoke(): Result<List<MediaItem>> {
        return mediaRepository.getMediaItems()
    }
}