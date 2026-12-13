package com.nagwa.mediadownloader.datasource.remote

import java.io.IOException

class HttpStatusException(val httpCode: Int) : IOException("Server returned HTTP $httpCode")

class IncompleteDownloadException(
    val receivedBytes: Long,
    val expectedBytes: Long
) : IOException("Incomplete download: received $receivedBytes of $expectedBytes bytes")