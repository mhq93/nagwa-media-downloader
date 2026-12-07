package com.nagwa.mediadownloader.datasource.local

import com.nagwa.mediadownloader.data.model.MediaItemDto

interface LocalMediaAssetDataSource {
    suspend fun getMediaItems(): List<MediaItemDto>
}