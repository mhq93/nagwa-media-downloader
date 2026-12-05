package com.nagwa.mediadownloader.data.mapper

import com.nagwa.mediadownloader.data.model.MediaItemDto
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType

object MediaMapper {

    fun MediaItemDto.toDomain(existingFilePath: String?): MediaItem {
        val parsedType = when (type.uppercase().trim()) {
            "VIDEO" -> MediaType.VIDEO
            "PDF" -> MediaType.PDF
            else -> MediaType.UNKNOWN
        }

        // Sanitize malformed URLs such as "(https://kotlinlang.org/docs/kotlin-reference.pdf"
        val sanitizedUrl = url.trim().removePrefix("(").removeSuffix(")")

        val initialProgress = if (existingFilePath != null) {
            DownloadProgress.Completed(existingFilePath)
        } else {
            DownloadProgress.Idle
        }

        return MediaItem(
            id = id,
            name = name.trim(),
            type = parsedType,
            url = sanitizedUrl,
            downloadProgress = initialProgress
        )
    }

    fun buildSafeFileName(item: MediaItem): String {
        val extension = when (item.type) {
            MediaType.VIDEO -> "mp4"
            MediaType.PDF -> "pdf"
            MediaType.UNKNOWN -> "bin"
        }
        val cleanName = item.name.lowercase().replace(Regex("[^a-z0-9]"), "_")
        return "media_${item.id}_$cleanName.$extension"
    }
}