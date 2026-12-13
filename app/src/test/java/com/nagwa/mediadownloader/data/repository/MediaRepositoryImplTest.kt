package com.nagwa.mediadownloader.data.repository

import com.nagwa.mediadownloader.data.mapper.MediaMapper
import com.nagwa.mediadownloader.data.model.MediaItemDto
import com.nagwa.mediadownloader.datasource.local.DownloadDestination
import com.nagwa.mediadownloader.datasource.local.LocalFileStorageDataSource
import com.nagwa.mediadownloader.datasource.local.LocalMediaAssetDataSource
import com.nagwa.mediadownloader.datasource.remote.RemoteMediaDownloadDataSource
import com.nagwa.mediadownloader.datasource.remote.TransferProgress
import com.nagwa.mediadownloader.domain.model.DownloadError
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class MediaRepositoryImplTest {

    private val item = MediaItem(1, "Intro", MediaType.VIDEO, "https://example.com/a.mp4")
    private val storage = FakeStorage()

    private fun repository(
        remote: RemoteMediaDownloadDataSource = FakeRemote {},
        assets: List<MediaItemDto> = emptyList()
    ) = MediaRepositoryImpl(FakeAssets(assets), storage, remote)

    @Test
    fun `successful download reports progress then commits the file`() = runTest {
        val remote = FakeRemote {
            emit(TransferProgress(0, 100))
            emit(TransferProgress(50, 100))
            emit(TransferProgress(100, 100))
        }

        val events = repository(remote).downloadMediaItem(item).toList()

        assertEquals(
            listOf(
                DownloadProgress.InProgress(0),
                DownloadProgress.InProgress(50),
                DownloadProgress.InProgress(100),
                DownloadProgress.Completed(FakeDestination.LOCATION)
            ),
            events
        )
        assertTrue(storage.destination.committed)
        assertFalse(storage.destination.aborted)
    }

    @Test
    fun `unknown size is reported as indeterminate progress`() = runTest {
        val remote = FakeRemote { emit(TransferProgress(4_096, -1)) }

        val events = repository(remote).downloadMediaItem(item).toList()

        assertEquals(DownloadProgress.InProgress(null), events.first())
    }

    @Test
    fun `a failing download emits Failed and discards the partial file`() = runTest {
        val remote = FakeRemote {
            emit(TransferProgress(10, 100))
            throw UnknownHostException("offline")
        }

        val events = repository(remote).downloadMediaItem(item).toList()

        assertEquals(DownloadProgress.Failed(DownloadError.NoConnection), events.last())
        assertTrue(storage.destination.aborted)
        assertFalse(storage.destination.committed)
    }

    @Test
    fun `cancelling a download discards the partial file`() = runTest {
        val remote = FakeRemote {
            emit(TransferProgress(10, 100))
            awaitCancellation()
        }

        val job = launch { repository(remote).downloadMediaItem(item).collect { } }
        runCurrent()
        job.cancelAndJoin()

        assertTrue(storage.destination.aborted)
        assertFalse(storage.destination.committed)
    }

    @Test
    fun `refresh marks vanished files downloadable again and found files downloaded`() = runTest {
        val vanished = item.copy(downloadProgress = DownloadProgress.Completed("content://old"))
        val found = MediaItem(2, "Book", MediaType.PDF, "https://example.com/b.pdf")
        storage.existing[MediaMapper.buildSafeFileName(found)] = "content://downloads/2"

        val result = repository().refreshDownloadStates(listOf(vanished, found))

        assertEquals(DownloadProgress.Idle, result[0].downloadProgress)
        assertEquals(DownloadProgress.Completed("content://downloads/2"), result[1].downloadProgress)
    }

    @Test
    fun `refresh never touches an item that is downloading`() = runTest {
        val downloading = item.copy(downloadProgress = DownloadProgress.InProgress(30))
        storage.existing[MediaMapper.buildSafeFileName(item)] = "content://downloads/1"

        val result = repository().refreshDownloadStates(listOf(downloading))

        assertEquals(DownloadProgress.InProgress(30), result.single().downloadProgress)
    }

    @Test
    fun `refresh keeps a failed item failed when no file exists`() = runTest {
        val failed = item.copy(downloadProgress = DownloadProgress.Failed(DownloadError.Timeout))

        val result = repository().refreshDownloadStates(listOf(failed))

        assertEquals(failed, result.single())
    }

    @Test
    fun `catalog items already on disk start as completed`() = runTest {
        val dto = MediaItemDto(1, "VIDEO", "(https://example.com/a.mp4", "Intro")
        storage.existing[MediaMapper.buildSafeFileName(item)] = "content://downloads/1"

        val result = repository(assets = listOf(dto)).getMediaItems().getOrThrow()

        assertEquals(DownloadProgress.Completed("content://downloads/1"), result.single().downloadProgress)
        assertEquals("https://example.com/a.mp4", result.single().url)
    }

    // ---- fakes ----

    private class FakeAssets(private val dtos: List<MediaItemDto>) : LocalMediaAssetDataSource {
        override suspend fun getMediaItems() = dtos
    }

    private class FakeDestination : DownloadDestination {
        override val output: OutputStream = ByteArrayOutputStream()
        var committed = false
        var aborted = false

        override suspend fun commit(): String {
            committed = true
            return LOCATION
        }

        override suspend fun abort() {
            aborted = true
        }

        companion object {
            const val LOCATION = "content://downloads/published"
        }
    }

    private class FakeStorage : LocalFileStorageDataSource {
        val destination = FakeDestination()
        val existing = mutableMapOf<String, String>()

        override suspend fun openDestination(fileName: String, mimeType: String): DownloadDestination = destination
        override suspend fun findDownloadedFile(fileName: String): String? = existing[fileName]
    }

    private class FakeRemote(
        private val script: suspend FlowCollector<TransferProgress>.() -> Unit
    ) : RemoteMediaDownloadDataSource {
        override fun download(url: String, output: OutputStream): Flow<TransferProgress> = flow { script() }
    }
}