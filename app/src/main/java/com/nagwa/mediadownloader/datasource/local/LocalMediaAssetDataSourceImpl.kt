package com.nagwa.mediadownloader.datasource.local

import android.content.Context
import com.nagwa.mediadownloader.data.model.MediaItemDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class LocalMediaAssetDataSourceImpl(
    private val context: Context,
    private val json: Json
) : LocalMediaAssetDataSource {

    override suspend fun getMediaItems(): List<MediaItemDto> = withContext(Dispatchers.IO) {
        val rawJson = context.assets.open("media_response.json")
            .bufferedReader()
            .use { it.readText() }
        json.decodeFromString(rawJson)
    }
}