package com.nagwa.mediadownloader.data.mapper

import com.nagwa.mediadownloader.data.mapper.MediaMapper.toDomain
import com.nagwa.mediadownloader.data.model.MediaItemDto
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaMapperTest {

    @Test
    fun `strips stray parentheses from malformed urls`() {
        val dto = MediaItemDto(5, "PDF", "(https://kotlinlang.org/docs/kotlin-reference.pdf", "Kotlin Reference")

        assertEquals("https://kotlinlang.org/docs/kotlin-reference.pdf", dto.toDomain().url)
    }

    @Test
    fun `parses type case-insensitively and falls back to unknown`() {
        assertEquals(MediaType.VIDEO, MediaItemDto(1, " video ", "u", "n").toDomain().type)
        assertEquals(MediaType.PDF, MediaItemDto(2, "PDF", "u", "n").toDomain().type)
        assertEquals(MediaType.UNKNOWN, MediaItemDto(3, "audio", "u", "n").toDomain().type)
    }

    @Test
    fun `new items start idle`() {
        assertEquals(DownloadProgress.Idle, MediaItemDto(1, "VIDEO", "u", "n").toDomain().downloadProgress)
    }

    @Test
    fun `file name is filesystem safe and carries the right extension`() {
        val video = MediaItem(7, "Intro: Part 1/2!", MediaType.VIDEO, "u")
        val pdf = MediaItem(8, "Book", MediaType.PDF, "u")

        assertEquals("media_7_intro__part_1_2_.mp4", MediaMapper.buildSafeFileName(video))
        assertEquals("media_8_book.pdf", MediaMapper.buildSafeFileName(pdf))
    }

    @Test
    fun `maps media types to mime types`() {
        assertEquals("video/mp4", MediaMapper.mimeTypeFor(MediaType.VIDEO))
        assertEquals("application/pdf", MediaMapper.mimeTypeFor(MediaType.PDF))
        assertEquals("application/octet-stream", MediaMapper.mimeTypeFor(MediaType.UNKNOWN))
    }
}