package com.nagwa.mediadownloader.datasource.local

import android.content.Context
import com.nagwa.mediadownloader.data.model.MediaItemDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class LocalMediaAssetDataSourceImpl(
    private val context: Context,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher
) : LocalMediaAssetDataSource {

    override suspend fun getMediaItems(): List<MediaItemDto> = withContext(ioDispatcher) {
        val rawJson = context.assets.open("media_response.json")
            .bufferedReader()
            .use { it.readText() }
        json.decodeFromString(rawJson)
    }
}