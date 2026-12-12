package com.nagwa.mediadownloader.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.ui.components.MediaItemCard

@Composable
fun MediaSuccessContent(
    items: List<MediaItem>,
    activeDownloadingItemId: Int?,
    onDownloadClick: (MediaItem) -> Unit,
    onOpenClick: (MediaItem) -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val fadeHeightPx = 44.dp.toPx().coerceAtMost(size.height * 0.25f)
                val fadeStartY = (size.height - fadeHeightPx).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black, Color.Transparent),
                        startY = fadeStartY,
                        endY = size.height
                    ),
                    blendMode = BlendMode.DstIn
                )
            },
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 76.dp
        ),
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
                onOpenClick = onOpenClick,
                onCancelClick = onCancelClick
            )
        }
    }
}