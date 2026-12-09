package com.nagwa.mediadownloader.datasource.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.OutputStream

class RemoteMediaDownloadDataSourceImpl(
    private val httpClient: HttpClient,
    private val ioDispatcher: CoroutineDispatcher
) : RemoteMediaDownloadDataSource {

    override fun download(url: String, output: OutputStream): Flow<TransferProgress> = flow {
        httpClient.prepareGet(url).execute { httpResponse ->
            if (!httpResponse.status.isSuccess()) {
                throw HttpStatusException(httpResponse.status.value)
            }

            val totalBytes = httpResponse.contentLength() ?: UNKNOWN_SIZE
            val channel = httpResponse.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            var transferred = 0L

            emit(TransferProgress(transferred, totalBytes))

            while (!channel.isClosedForRead) {
                val bytesRead = channel.readAvailable(buffer)
                if (bytesRead <= 0) break

                output.write(buffer, 0, bytesRead)
                transferred += bytesRead
                emit(TransferProgress(transferred, totalBytes))
            }
            output.flush()

            if (transferred == 0L || (totalBytes > 0L && transferred < totalBytes)) {
                throw IncompleteDownloadException(transferred, totalBytes)
            }
        }
    }.flowOn(ioDispatcher)

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
        const val UNKNOWN_SIZE = -1L
    }
}