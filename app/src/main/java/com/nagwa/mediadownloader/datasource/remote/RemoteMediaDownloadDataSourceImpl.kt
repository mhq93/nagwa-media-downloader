package com.nagwa.mediadownloader.datasource.remote

import com.nagwa.mediadownloader.domain.model.DownloadProgress
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class RemoteMediaDownloadDataSourceImpl(
    private val httpClient: HttpClient
) : RemoteMediaDownloadDataSource {

    override fun downloadFile(
        url: String,
        file: File,
        onCommitFile: suspend (File) -> String
    ): Flow<DownloadProgress> = flow {
        emit(DownloadProgress.InProgress(0))

        if (file.exists()) file.delete()

        try {
            var downloadedBytes = 0L
            var totalBytes = -1L

            httpClient.prepareGet(url).execute { httpResponse ->
                if (!httpResponse.status.isSuccess()) {
                    throw IllegalStateException("Server returned HTTP ${httpResponse.status.value}")
                }

                totalBytes = httpResponse.contentLength() ?: -1L
                val channel = httpResponse.bodyAsChannel()
                var lastEmittedPercentage = 0

                FileOutputStream(file).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (!channel.isClosedForRead) {
                        val bytesRead = channel.readAvailable(buffer)
                        if (bytesRead <= 0) break

                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        val currentPercentage = if (totalBytes > 0L) {
                            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(1, 99)
                        } else {
                            ((downloadedBytes / (1024 * 64)).toInt()).coerceIn(1, 95)
                        }

                        if (currentPercentage > lastEmittedPercentage) {
                            lastEmittedPercentage = currentPercentage
                            emit(DownloadProgress.InProgress(currentPercentage))
                        }
                    }
                    output.flush()
                }
            }

            if (totalBytes > 0L && downloadedBytes < totalBytes) {
                throw IOException("Incomplete download: received $downloadedBytes of $totalBytes bytes")
            }

            if (!file.exists() || file.length() <= 0L) {
                throw IOException("Downloaded file is empty or missing")
            }

            val publishedLocation = onCommitFile(file)
            emit(DownloadProgress.InProgress(100))
            emit(DownloadProgress.Completed(publishedLocation))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(DownloadProgress.Failed(e.localizedMessage ?: "Download failed"))
        } finally {
            if (file.exists()) {
                file.delete()
            }
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        private const val DEFAULT_BUFFER_SIZE = 8192
    }
}