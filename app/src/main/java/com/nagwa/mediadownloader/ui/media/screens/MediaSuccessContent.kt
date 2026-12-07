package com.nagwa.mediadownloader.ui.media.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.ui.media.components.MediaItemCard

@Composable
fun MediaSuccessContent(
    items: List<MediaItem>,
    activeDownloadingItemId: Int?,
    onDownloadClick: (MediaItem) -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = items,
            key = { it.id }
        ) { item ->
            MediaItemCard(
                item = item,
                isAnotherItemDownloading = activeDownloadingItemId != null && activeDownloadingItemId != item.id,
                onDownloadClick = onDownloadClick,
                onCancelClick = onCancelClick
            )
        }
    }
}