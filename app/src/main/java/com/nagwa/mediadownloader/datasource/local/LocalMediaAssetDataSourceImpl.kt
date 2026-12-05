package com.nagwa.mediadownloader.datasource.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMediaAssetDataSourceImpl(
    private val context: Context
) : LocalMediaAssetDataSource {
    override suspend fun readMediaJsonAsset(): String = withContext(Dispatchers.IO) {
        context.assets.open("media_response.json")
            .bufferedReader()
            .use { it.readText() }
    }
}