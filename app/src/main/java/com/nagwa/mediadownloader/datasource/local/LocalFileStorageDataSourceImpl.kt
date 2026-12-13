package com.nagwa.mediadownloader.datasource.local

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream

class LocalFileStorageDataSourceImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher
) : LocalFileStorageDataSource {

    private val resolver: ContentResolver
        get() = context.contentResolver

    private val collection: Uri
        get() = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    override suspend fun openDestination(
        fileName: String,
        mimeType: String
    ): DownloadDestination = withContext(ioDispatcher) {
        // Remove a previous copy AND any pending leftover from a killed process. A pending row
        // that keeps the name would make MediaStore rename our new file ("name (1).mp4").
        deleteEntries(fileName)

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, PUBLIC_RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(collection, values)
            ?: throw IOException("Failed to create MediaStore entry in $PUBLIC_RELATIVE_PATH")

        val stream = try {
            resolver.openOutputStream(uri)
                ?: throw IOException("Unable to open MediaStore output stream")
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }

        MediaStoreDownloadDestination(resolver, uri, stream, ioDispatcher)
    }

    override suspend fun findDownloadedFile(fileName: String): String? = withContext(ioDispatcher) {
        queryEntries(fileName, includePending = false)
            .firstOrNull { it.size > 0L }
            ?.let { entry ->
                val uri = ContentUris.withAppendedId(collection, entry.id)
                val readable = try {
                    resolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                } catch (e: IOException) {
                    false
                } catch (e: SecurityException) {
                    false
                }
                if (readable) uri.toString() else null
            }
    }

    private fun deleteEntries(fileName: String) {
        queryEntries(fileName, includePending = true).forEach { entry ->
            resolver.delete(ContentUris.withAppendedId(collection, entry.id), null, null)
        }
    }

    private fun queryEntries(fileName: String, includePending: Boolean): List<Entry> {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.SIZE)
        val selectionArgs = arrayOf(fileName, PUBLIC_RELATIVE_PATH)

        val cursor = if (includePending) {
            queryIncludingPending(projection, selectionArgs)
        } else {
            resolver.query(collection, projection, SELECTION, selectionArgs, null)
        }

        return cursor?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            buildList {
                while (c.moveToNext()) add(Entry(id = c.getLong(idCol), size = c.getLong(sizeCol)))
            }
        }.orEmpty()
    }

    private fun queryIncludingPending(
        projection: Array<String>,
        selectionArgs: Array<String>
    ): Cursor? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val queryArgs = Bundle().apply {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, SELECTION)
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs)
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
            }
            resolver.query(collection, projection, queryArgs, null)
        } else {
            @Suppress("DEPRECATION")
            resolver.query(
                MediaStore.setIncludePending(collection),
                projection,
                SELECTION,
                selectionArgs,
                null
            )
        }
    }

    private data class Entry(val id: Long, val size: Long)

    private companion object {
        const val SUBFOLDER_NAME = "Nagwa"
        val PUBLIC_RELATIVE_PATH = "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER_NAME/"
        const val SELECTION = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
    }
}

private class MediaStoreDownloadDestination(
    private val resolver: ContentResolver,
    private val uri: Uri,
    override val output: OutputStream,
    private val ioDispatcher: CoroutineDispatcher
) : DownloadDestination {

    override suspend fun commit(): String = withContext(ioDispatcher) {
        output.flush()
        output.close()

        val publishValues = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        if (resolver.update(uri, publishValues, null, null) == 0) {
            throw IOException("Failed to publish the downloaded file")
        }
        uri.toString()
    }

    override suspend fun abort() {
        withContext(ioDispatcher) {
            runCatching { output.close() }
            runCatching { resolver.delete(uri, null, null) }
        }
    }
}