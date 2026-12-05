package com.nagwa.mediadownloader.datasource.remote

import com.nagwa.mediadownloader.domain.model.DownloadProgress
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream

class RemoteMediaDownloadDataSourceImpl(
    private val httpClient: HttpClient
) : RemoteMediaDownloadDataSource {

    override fun downloadFile(url: String, destinationFile: File): Flow<DownloadProgress> = flow {
        emit(DownloadProgress.InProgress(0))

        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.tmp")
        if (tempFile.exists()) tempFile.delete()

        try {
            httpClient.prepareGet(url).execute { httpResponse ->
                if (!httpResponse.status.isSuccess()) {
                    throw IllegalStateException("Server returned HTTP ${httpResponse.status.value}")
                }

                val totalBytes = httpResponse.contentLength() ?: -1L
                val channel = httpResponse.bodyAsChannel()
                var downloadedBytes = 0L
                var lastEmittedPercentage = 0

                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (!channel.isClosedForRead) {
                        val bytesRead = channel.readAvailable(buffer)
                        if (bytesRead <= 0) break

                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        val currentPercentage = if (totalBytes > 0L) {
                            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(1, 99)
                        } else {
                            // Fallback smooth progression when server omits Content-Length header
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

            if (destinationFile.exists()) destinationFile.delete()
            if (!tempFile.renameTo(destinationFile)) {
                tempFile.copyTo(destinationFile, overwrite = true)
                tempFile.delete()
            }

            emit(DownloadProgress.InProgress(100))
            emit(DownloadProgress.Completed(destinationFile.absolutePath))
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            emit(DownloadProgress.Failed(e.localizedMessage ?: "Download failed"))
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        private const val DEFAULT_BUFFER_SIZE = 8192
    }
}