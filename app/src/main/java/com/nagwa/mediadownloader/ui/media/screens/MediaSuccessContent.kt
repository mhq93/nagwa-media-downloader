package com.nagwa.mediadownloader.ui.media.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
    val gridState = rememberLazyGridState()

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = items,
            key = { it.id }
        ) { item ->
            MediaItemCard(
                item = item,
                activeDownloadingItemId = activeDownloadingItemId,
                onDownloadClick = onDownloadClick,
                onCancelClick = onCancelClick
            )
        }
    }
}