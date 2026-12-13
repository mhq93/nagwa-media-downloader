package com.nagwa.mediadownloader.datasource.local

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Runs against the real MediaStore, so run it on an emulator or device. Running it on both an
 * Android 10/11 image and an Android 12+ image exercises both branches of the pending-entry query.
 */
@RunWith(AndroidJUnit4::class)
class LocalFileStorageDataSourceImplTest {

    private lateinit var context: Context
    private lateinit var storage: LocalFileStorageDataSourceImpl
    private val createdNames = mutableListOf<String>()

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        storage = LocalFileStorageDataSourceImpl(context, Dispatchers.IO)
    }

    @After
    fun tearDown() = runBlocking {
        // Opening a destination removes every entry with that name (published or pending);
        // aborting then removes the new one, so nothing from the tests is left in Downloads.
        createdNames.forEach { storage.openDestination(it, MIME_TYPE).abort() }
    }

    @Test
    fun committedFileIsFoundAndReadable() = runBlocking {
        val name = newFileName()

        val destination = storage.openDestination(name, MIME_TYPE)
        destination.output.write(CONTENT_A)
        val location = destination.commit()

        val found = storage.findDownloadedFile(name)
        assertNotNull(found)
        assertEquals(idOf(location), idOf(found!!))
        assertEquals(CONTENT_A.toList(), readBytes(found).toList())
    }

    @Test
    fun abortedDownloadLeavesNothingBehind() = runBlocking {
        val name = newFileName()

        val destination = storage.openDestination(name, MIME_TYPE)
        destination.output.write(CONTENT_A)
        destination.abort()

        assertNull(storage.findDownloadedFile(name))
    }

    @Test
    fun unfinishedDownloadIsNotReportedAsDownloaded() = runBlocking {
        val name = newFileName()

        val destination = storage.openDestination(name, MIME_TYPE)
        destination.output.write(CONTENT_A)

        assertNull(storage.findDownloadedFile(name))
    }

    @Test
    fun downloadingAgainReplacesThePreviousCopy() = runBlocking {
        val name = newFileName()
        val first = storage.openDestination(name, MIME_TYPE)
        first.output.write(CONTENT_A)
        first.commit()

        val second = storage.openDestination(name, MIME_TYPE)
        assertNull(storage.findDownloadedFile(name)) // the old copy is gone while the new one downloads
        second.output.write(CONTENT_B)
        second.commit()

        val found = storage.findDownloadedFile(name)
        assertNotNull(found)
        assertEquals(CONTENT_B.toList(), readBytes(found!!).toList())
    }

    @Test
    fun leftoverPendingEntryDoesNotCauseARenamedDuplicate() = runBlocking {
        val name = newFileName()
        // Simulates a process that was killed mid-download: a pending entry is left behind.
        storage.openDestination(name, MIME_TYPE).output.write(CONTENT_A)

        val destination = storage.openDestination(name, MIME_TYPE)
        destination.output.write(CONTENT_B)
        val location = destination.commit()

        assertEquals(name, displayNameOf(location)) // not "name (1).pdf"
        assertNotNull(storage.findDownloadedFile(name))
    }

    @Test
    fun fileDeletedFromMediaStoreIsNoLongerReported() = runBlocking {
        val name = newFileName()
        val destination = storage.openDestination(name, MIME_TYPE)
        destination.output.write(CONTENT_A)
        val location = destination.commit()

        context.contentResolver.delete(Uri.parse(location), null, null)

        assertNull(storage.findDownloadedFile(name))
    }

    private fun newFileName(): String =
        "instrumented_${UUID.randomUUID()}.pdf".also { createdNames += it }

    private fun idOf(location: String): Long = ContentUris.parseId(Uri.parse(location))

    private fun readBytes(location: String): ByteArray =
        context.contentResolver.openInputStream(Uri.parse(location))!!.use { it.readBytes() }

    private fun displayNameOf(location: String): String? =
        context.contentResolver
            .query(Uri.parse(location), arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    private companion object {
        const val MIME_TYPE = "application/pdf"
        val CONTENT_A = byteArrayOf(1, 2, 3, 4, 5)
        val CONTENT_B = byteArrayOf(9, 8, 7)
    }
}