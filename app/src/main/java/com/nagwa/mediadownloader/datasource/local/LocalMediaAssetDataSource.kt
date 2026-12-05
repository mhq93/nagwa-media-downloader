package com.nagwa.mediadownloader.datasource.local

interface LocalMediaAssetDataSource {
    suspend fun readMediaJsonAsset(): String
}