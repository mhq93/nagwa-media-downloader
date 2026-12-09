package com.nagwa.mediadownloader.data.repository

import com.nagwa.mediadownloader.data.mapper.MediaMapper
import com.nagwa.mediadownloader.data.mapper.MediaMapper.toDomain
import com.nagwa.mediadownloader.data.mapper.toDownloadError
import com.nagwa.mediadownloader.datasource.local.LocalFileStorageDataSource
import com.nagwa.mediadownloader.datasource.local.LocalMediaAssetDataSource
import com.nagwa.mediadownloader.datasource.remote.RemoteMediaDownloadDataSource
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MediaRepositoryImpl(
    private val localAssetDataSource: LocalMediaAssetDataSource,
    private val localFileStorageDataSource: LocalFileStorageDataSource,
    private val remoteDownloadDataSource: RemoteMediaDownloadDataSource
) : MediaRepository {

    override suspend fun getMediaItems(): Result<List<MediaItem>> {
        return try {
            val catalog = localAssetDataSource.getMediaItems().map { it.toDomain() }
            Result.success(refreshDownloadStates(catalog))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun refreshDownloadStates(items: List<MediaItem>): List<MediaItem> {
        return items.map { item ->
            if (item.isDownloading) return@map item

            val location = localFileStorageDataSource
                .findDownloadedFile(MediaMapper.buildSafeFileName(item))

            when {
                location != null -> item.copy(downloadProgress = DownloadProgress.Completed(location))
                item.isDownloaded -> item.copy(downloadProgress = DownloadProgress.Idle) // file vanished
                else -> item // Idle or Failed stay as they are
            }
        }
    }

    override fun downloadMediaItem(item: MediaItem): Flow<DownloadProgress> = flow {
        val destination = localFileStorageDataSource.openDestination(
            fileName = MediaMapper.buildSafeFileName(item),
            mimeType = MediaMapper.mimeTypeFor(item.type)
        )

        var published = false
        try {
            remoteDownloadDataSource.download(item.url, destination.output)
                .map { it.percentage }
                .distinctUntilChanged()
                .collect { percentage -> emit(DownloadProgress.InProgress(percentage)) }

            val location = destination.commit()
            published = true
            emit(DownloadProgress.Completed(location))
        } finally {
            // Failure, cancellation or a crash while committing: never leave a partial file behind.
            if (!published) withContext(NonCancellable) { destination.abort() }
        }
    }.catch { throwable ->
        // `catch` only sees upstream failures (never the collector's) and rethrows cancellation.
        emit(DownloadProgress.Failed(throwable.toDownloadError()))
    }
}