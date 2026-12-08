package com.nagwa.mediadownloader.data.repository

import com.nagwa.mediadownloader.data.mapper.MediaMapper
import com.nagwa.mediadownloader.data.mapper.MediaMapper.toDomain
import com.nagwa.mediadownloader.datasource.local.LocalFileStorageDataSource
import com.nagwa.mediadownloader.datasource.local.LocalMediaAssetDataSource
import com.nagwa.mediadownloader.datasource.remote.RemoteMediaDownloadDataSource
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow

class MediaRepositoryImpl(
    private val localAssetDataSource: LocalMediaAssetDataSource,
    private val localFileStorageDataSource: LocalFileStorageDataSource,
    private val remoteDownloadDataSource: RemoteMediaDownloadDataSource
) : MediaRepository {

    override suspend fun isDownloaded(item: MediaItem): Boolean {
        val fileName = MediaMapper.buildSafeFileName(item)
        return localFileStorageDataSource.isFileDownloaded(fileName)
    }

    override suspend fun getMediaItems(): Result<List<MediaItem>> {
        return runCatching {
            localAssetDataSource.getMediaItems().map { dto ->
                val prelimDomain = dto.toDomain(existingFilePath = null)
                val fileName = MediaMapper.buildSafeFileName(prelimDomain)
                val savedPath = localFileStorageDataSource.getDownloadedFilePath(fileName)
                dto.toDomain(existingFilePath = savedPath)
            }
        }
    }

    override fun downloadMediaItem(item: MediaItem): Flow<DownloadProgress> {
        val fileName = MediaMapper.buildSafeFileName(item)
        val destinationFile = localFileStorageDataSource.getTargetFile(fileName)
        return remoteDownloadDataSource.downloadFile(
            url = item.url,
            destinationFile = destinationFile
        )
    }
}