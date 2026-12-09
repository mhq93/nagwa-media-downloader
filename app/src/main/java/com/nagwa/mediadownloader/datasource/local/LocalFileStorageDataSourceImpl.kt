package com.nagwa.mediadownloader.datasource.local

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.nagwa.mediadownloader.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class LocalFileStorageDataSourceImpl(
    private val context: Context
) : LocalFileStorageDataSource {

    private val stagingDir: File
        get() = File(context.cacheDir, "nagwa_staging").apply {
            if (!exists()) mkdirs()
        }

    override fun getStagingTempFile(fileName: String): File {
        return File(stagingDir, "$fileName.tmp")
    }

    override suspend fun publishToPublicDownloads(
        file: File,
        fileName: String,
        mediaType: MediaType
    ): String = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 0L) {
            throw IOException("Staging file missing or empty")
        }

        val mimeType = when (mediaType) {
            MediaType.VIDEO -> "video/mp4"
            MediaType.PDF -> "application/pdf"
            MediaType.UNKNOWN -> "application/octet-stream"
        }

        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        queryMediaStoreUri(fileName)?.let { existingUri ->
            resolver.delete(existingUri, null, null)
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, PUBLIC_RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collection, values)
            ?: throw IOException("Failed to create MediaStore entry in $PUBLIC_RELATIVE_PATH")

        try {
            resolver.openOutputStream(itemUri)?.use { output ->
                file.inputStream().use { input ->
                    input.copyTo(output)
                }
                output.flush()
            } ?: throw IOException("Unable to open MediaStore output stream")

            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, publishValues, null, null)
            itemUri.toString()
        } catch (e: Exception) {
            resolver.delete(itemUri, null, null)
            throw e
        }
    }

    override suspend fun isFileDownloaded(fileName: String): Boolean = withContext(Dispatchers.IO) {
        getDownloadedFileLocation(fileName) != null
    }

    override suspend fun getDownloadedFileLocation(fileName: String): String? =
        withContext(Dispatchers.IO) {
            queryMediaStoreUri(fileName)?.toString()
        }

    private fun queryMediaStoreUri(fileName: String): Uri? {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.SIZE
        )
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND " +
                "${MediaStore.MediaColumns.IS_PENDING} = 0"
        val selectionArgs = arrayOf(fileName, PUBLIC_RELATIVE_PATH)

        resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            while (cursor.moveToNext()) {
                val size = cursor.getLong(sizeCol)
                if (size > 0L) {
                    val id = cursor.getLong(idCol)
                    return ContentUris.withAppendedId(collection, id)
                }
            }
        }
        return null
    }

    companion object {
        private const val SUBFOLDER_NAME = "Nagwa"
        private val PUBLIC_RELATIVE_PATH =
            "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER_NAME/"
    }
}