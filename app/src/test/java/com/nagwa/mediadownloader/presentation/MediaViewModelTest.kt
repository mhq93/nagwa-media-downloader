package com.nagwa.mediadownloader.presentation

import com.nagwa.mediadownloader.domain.model.DownloadError
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.domain.repository.MediaRepository
import com.nagwa.mediadownloader.domain.usecase.DownloadMediaFileUseCase
import com.nagwa.mediadownloader.domain.usecase.GetMediaItemsUseCase
import com.nagwa.mediadownloader.domain.usecase.RefreshDownloadStatesUseCase
import com.nagwa.mediadownloader.presentation.contract.MediaContentState
import com.nagwa.mediadownloader.presentation.contract.MediaEffect
import com.nagwa.mediadownloader.presentation.contract.MediaFilter
import com.nagwa.mediadownloader.presentation.contract.MediaIntent
import com.nagwa.mediadownloader.presentation.contract.MediaLoadStatus
import com.nagwa.mediadownloader.presentation.contract.MediaMessage
import com.nagwa.mediadownloader.presentation.viewmodel.MediaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class MediaViewModelTest {

    private val video = MediaItem(1, "Video", MediaType.VIDEO, "https://example.com/v.mp4")
    private val book = MediaItem(2, "Book", MediaType.PDF, "https://example.com/b.pdf")
    private val repository = FakeMediaRepository(listOf(video, book))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = MediaViewModel(
        GetMediaItemsUseCase(repository),
        DownloadMediaFileUseCase(repository),
        RefreshDownloadStatesUseCase(repository)
    )

    private fun MediaViewModel.progressOf(id: Int) =
        uiState.value.catalog.first { it.id == id }.downloadProgress

    @Test
    fun `loads the catalog on creation`() = runTest {
        val state = viewModel().uiState.value

        assertEquals(MediaLoadStatus.LOADED, state.loadStatus)
        assertEquals(2, state.totalCount)
        assertEquals(MediaContentState.Success(listOf(video, book)), state.contentState)
    }

    @Test
    fun `a filter narrows the visible items`() = runTest {
        val vm = viewModel()

        vm.onIntent(MediaIntent.SelectFilter(MediaFilter.PDF))

        assertEquals(MediaContentState.Success(listOf(book)), vm.uiState.value.contentState)
    }

    @Test
    fun `starting a download marks that item busy and blocks a second one`() = runTest {
        repository.downloads = { MutableSharedFlow() }
        val vm = viewModel()

        vm.onIntent(MediaIntent.DownloadItem(video))
        vm.onIntent(MediaIntent.DownloadItem(book))
        advanceUntilIdle()

        assertEquals(video.id, vm.uiState.value.activeDownloadingItemId)
        assertEquals(DownloadProgress.Idle, vm.progressOf(book.id))
        assertEquals(
            MediaEffect.ShowMessage(MediaMessage.AnotherDownloadActive),
            vm.effect.first()
        )
    }

    @Test
    fun `progress and completion update the item and the saved counter`() = runTest {
        val progress = MutableSharedFlow<DownloadProgress>(extraBufferCapacity = 8)
        repository.downloads = { progress }
        val vm = viewModel()

        vm.onIntent(MediaIntent.DownloadItem(video))
        progress.tryEmit(DownloadProgress.InProgress(40))
        advanceUntilIdle()
        assertEquals(DownloadProgress.InProgress(40), vm.progressOf(video.id))

        progress.tryEmit(DownloadProgress.Completed("content://downloads/1"))
        advanceUntilIdle()

        assertEquals(DownloadProgress.Completed("content://downloads/1"), vm.progressOf(video.id))
        assertEquals(1, vm.uiState.value.downloadedCount)
        assertEquals(null, vm.uiState.value.activeDownloadingItemId)
        assertEquals(MediaEffect.ShowMessage(MediaMessage.Downloaded("Video")), vm.effect.first())
    }

    @Test
    fun `a failure frees the slot and reports the error`() = runTest {
        val progress = MutableSharedFlow<DownloadProgress>(extraBufferCapacity = 8)
        repository.downloads = { progress }
        val vm = viewModel()

        vm.onIntent(MediaIntent.DownloadItem(video))
        progress.tryEmit(DownloadProgress.Failed(DownloadError.NoConnection))
        advanceUntilIdle()

        assertEquals(DownloadProgress.Failed(DownloadError.NoConnection), vm.progressOf(video.id))
        assertEquals(null, vm.uiState.value.activeDownloadingItemId)
        assertEquals(
            MediaEffect.ShowMessage(MediaMessage.DownloadFailed("Video", DownloadError.NoConnection)),
            vm.effect.first()
        )
    }

    @Test
    fun `cancelling returns the item to idle`() = runTest {
        repository.downloads = { MutableSharedFlow() }
        val vm = viewModel()

        vm.onIntent(MediaIntent.DownloadItem(video))
        vm.onIntent(MediaIntent.CancelActiveDownload)
        advanceUntilIdle()

        assertEquals(DownloadProgress.Idle, vm.progressOf(video.id))
        assertEquals(null, vm.uiState.value.activeDownloadingItemId)
        assertEquals(MediaEffect.ShowMessage(MediaMessage.DownloadCancelled), vm.effect.first())
    }

    @Test
    fun `refresh makes a deleted file downloadable again`() = runTest {
        val progress = MutableSharedFlow<DownloadProgress>(extraBufferCapacity = 8)
        repository.downloads = { progress }
        val vm = viewModel()
        vm.onIntent(MediaIntent.DownloadItem(video))
        progress.tryEmit(DownloadProgress.Completed("content://downloads/1"))
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.downloadedCount)

        repository.onRefresh = { items -> items.map { it.copy(downloadProgress = DownloadProgress.Idle) } }
        vm.onIntent(MediaIntent.RefreshDownloads)
        advanceUntilIdle()

        assertEquals(0, vm.uiState.value.downloadedCount)
        assertEquals(DownloadProgress.Idle, vm.progressOf(video.id))
    }

    @Test
    fun `restarting after a cancel waits for the old download to finish cleaning up`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var cleanupFinished = false
        var cleanupFinishedWhenSecondStarted: Boolean? = null
        var calls = 0
        repository.downloads = {
            if (calls++ == 0) {
                flow {
                    try {
                        emit(DownloadProgress.InProgress(5))
                        awaitCancellation()
                    } finally {
                        withContext(NonCancellable) {
                            delay(1_000.milliseconds)
                            cleanupFinished = true
                        }
                    }
                }
            } else {
                flow {
                    cleanupFinishedWhenSecondStarted = cleanupFinished
                    emit(DownloadProgress.Completed("content://downloads/1"))
                }
            }
        }
        val vm = viewModel()
        runCurrent()

        vm.onIntent(MediaIntent.DownloadItem(video))
        runCurrent()
        vm.onIntent(MediaIntent.CancelActiveDownload)
        vm.onIntent(MediaIntent.DownloadItem(video))
        advanceUntilIdle()

        assertTrue(cleanupFinishedWhenSecondStarted == true)
        assertEquals(1, vm.uiState.value.downloadedCount)
    }

    @Test
    fun `opening a downloaded item asks the UI to open its file`() = runTest {
        val progress = MutableSharedFlow<DownloadProgress>(extraBufferCapacity = 8)
        repository.downloads = { progress }
        val vm = viewModel()
        vm.onIntent(MediaIntent.DownloadItem(video))
        progress.tryEmit(DownloadProgress.Completed("content://downloads/1"))
        advanceUntilIdle()
        vm.effect.first() // the "downloaded" message

        vm.onIntent(MediaIntent.OpenItem(video))

        assertEquals(MediaEffect.OpenFile("content://downloads/1"), vm.effect.first())
    }

    @Test
    fun `opening an item that is not downloaded does nothing`() = runTest {
        repository.downloads = { MutableSharedFlow() }
        val vm = viewModel()

        vm.onIntent(MediaIntent.OpenItem(video)) // idle: must be ignored
        vm.onIntent(MediaIntent.DownloadItem(video))
        vm.onIntent(MediaIntent.DownloadItem(book)) // blocked: produces the next effect
        advanceUntilIdle()

        assertEquals(
            MediaEffect.ShowMessage(MediaMessage.AnotherDownloadActive),
            vm.effect.first()
        )
    }

    private class FakeMediaRepository(private val catalog: List<MediaItem>) : MediaRepository {
        var downloads: (MediaItem) -> Flow<DownloadProgress> = { emptyFlow() }
        var onRefresh: (List<MediaItem>) -> List<MediaItem> = { it }

        override suspend fun getMediaItems(): Result<List<MediaItem>> = Result.success(catalog)
        override suspend fun refreshDownloadStates(items: List<MediaItem>) = onRefresh(items)
        override fun downloadMediaItem(item: MediaItem): Flow<DownloadProgress> = downloads(item)
    }
}