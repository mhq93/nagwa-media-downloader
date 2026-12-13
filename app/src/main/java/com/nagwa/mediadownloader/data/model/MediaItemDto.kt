package com.nagwa.mediadownloader.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MediaItemDto(
    @SerialName("id") val id: Int,
    @SerialName("type") val type: String,
    @SerialName("url") val url: String,
    @SerialName("name") val name: String
)