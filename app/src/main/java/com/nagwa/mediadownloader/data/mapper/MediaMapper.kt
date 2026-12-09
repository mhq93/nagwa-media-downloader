package com.nagwa.mediadownloader.data.mapper

import com.nagwa.mediadownloader.data.model.MediaItemDto
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType

object MediaMapper {

    fun MediaItemDto.toDomain(): MediaItem {
        val parsedType = when (type.uppercase().trim()) {
            "VIDEO" -> MediaType.VIDEO
            "PDF" -> MediaType.PDF
            else -> MediaType.UNKNOWN
        }

        // Sanitize malformed URLs such as "(https://kotlinlang.org/docs/kotlin-reference.pdf"
        val sanitizedUrl = url.trim().removePrefix("(").removeSuffix(")")

        return MediaItem(
            id = id,
            name = name.trim(),
            type = parsedType,
            url = sanitizedUrl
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

    fun mimeTypeFor(type: MediaType): String = when (type) {
        MediaType.VIDEO -> "video/mp4"
        MediaType.PDF -> "application/pdf"
        MediaType.UNKNOWN -> "application/octet-stream"
    }
}