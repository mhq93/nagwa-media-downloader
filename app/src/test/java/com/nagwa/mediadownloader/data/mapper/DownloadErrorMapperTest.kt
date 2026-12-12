package com.nagwa.mediadownloader.data.mapper

import com.nagwa.mediadownloader.datasource.remote.HttpStatusException
import com.nagwa.mediadownloader.datasource.remote.IncompleteDownloadException
import com.nagwa.mediadownloader.domain.model.DownloadError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.EOFException
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class DownloadErrorMapperTest {

    @Test
    fun `unknown host means no connection`() {
        assertEquals(
            DownloadError.NoConnection,
            UnknownHostException("host").toDownloadError()
        )
    }

    @Test
    fun `timeouts are detected even when wrapped`() {
        val wrapped = RuntimeException("outer", SocketTimeoutException("read timed out"))

        assertEquals(
            DownloadError.Timeout,
            wrapped.toDownloadError()
        )
    }

    @Test
    fun `http failures keep their status code`() {
        assertEquals(
            DownloadError.Server(404),
            HttpStatusException(404).toDownloadError()
        )
    }

    @Test
    fun `truncated downloads are reported as incomplete`() {
        assertEquals(
            DownloadError.Incomplete,
            IncompleteDownloadException(10, 100).toDownloadError()
        )
    }

    @Test
    fun `a connection dropped mid-download means no connection`() {
        assertEquals(
            DownloadError.NoConnection,
            SocketException("Software caused connection abort").toDownloadError()
        )
        assertEquals(
            DownloadError.NoConnection,
            EOFException().toDownloadError()
        )
    }

    @Test
    fun `out of space is reported as storage full`() {
        val error = IOException("write failed: ENOSPC (No space left on device)")

        assertEquals(
            DownloadError.StorageFull,
            error.toDownloadError()
        )
    }

    @Test
    fun `anything else is unknown`() {
        assertEquals(
            DownloadError.Unknown,
            IllegalStateException("boom").toDownloadError()
        )
    }
}