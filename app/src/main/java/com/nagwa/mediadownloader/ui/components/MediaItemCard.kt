package com.nagwa.mediadownloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nagwa.mediadownloader.R
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaItem
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.ui.theme.NagwaBlueContainer
import com.nagwa.mediadownloader.ui.theme.NagwaBluePrimary
import com.nagwa.mediadownloader.ui.theme.NagwaGreenContainer
import com.nagwa.mediadownloader.ui.theme.NagwaGreenSuccess
import com.nagwa.mediadownloader.ui.theme.NagwaMagentaAccent
import com.nagwa.mediadownloader.ui.theme.NagwaMagentaContainer
import com.nagwa.mediadownloader.ui.util.labelRes
import com.nagwa.mediadownloader.ui.util.toDisplayText

@Composable
fun MediaItemCard(
    item: MediaItem,
    activeDownloadingItemId: Int?,
    onDownloadClick: (MediaItem) -> Unit,
    onOpenClick: (MediaItem) -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val isAnotherItemDownloading = activeDownloadingItemId != null && activeDownloadingItemId != item.id
    val progressState = item.downloadProgress
    val isDownloading = item.isDownloading
    val isDownloaded = item.isDownloaded
    val isFailed = progressState is DownloadProgress.Failed

    val borderColor by animateColorAsState(
        targetValue = when {
            isDownloading -> NagwaBluePrimary
            isDownloaded -> NagwaGreenSuccess.copy(alpha = 0.55f)
            isFailed -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "cardBorderColor"
    )

    val cardContainerColor by animateColorAsState(
        targetValue = when {
            isDownloading -> NagwaBlueContainer.copy(alpha = 0.25f)
            isDownloaded -> NagwaGreenContainer.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "cardBgColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isAnotherItemDownloading && !isDownloading && !isDownloaded) 0.65f else 1f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        border = BorderStroke(if (isDownloading || isDownloaded) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDownloading) 4.dp else 1.dp)
    ) {
        val openLabel = stringResource(R.string.action_open_item, item.name)
        Column(
            modifier = Modifier
                // Only downloaded cards are clickable. A disabled clickable would still merge its
                // children's accessibility nodes and hide the download button from screen readers.
                .then(
                    if (isDownloaded) {
                        Modifier.clickable(onClickLabel = openLabel) { onOpenClick(item) }
                    } else {
                        Modifier
                    }
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val (typeIcon, iconTint, iconBg) = when (item.type) {
                    MediaType.VIDEO -> Triple(Icons.Rounded.PlayCircleFilled, NagwaBluePrimary, NagwaBlueContainer)
                    MediaType.PDF -> Triple(Icons.Rounded.PictureAsPdf, NagwaMagentaAccent, NagwaMagentaContainer)
                    MediaType.UNKNOWN -> Triple(Icons.Rounded.CloudDownload, NagwaBluePrimary, NagwaBlueContainer)
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = stringResource(item.type.labelRes()),
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(progress = progressState, type = item.type)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = when (progressState) {
                            is DownloadProgress.InProgress -> progressState.percentage
                                ?.let { stringResource(R.string.status_downloading_percent, it) }
                                ?: stringResource(R.string.status_downloading)
                            is DownloadProgress.Completed -> stringResource(R.string.status_downloaded)
                            is DownloadProgress.Failed ->
                                stringResource(R.string.status_failed, progressState.error.toDisplayText(resources))
                            is DownloadProgress.Idle -> stringResource(R.string.status_idle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (progressState) {
                            is DownloadProgress.InProgress -> NagwaBluePrimary
                            is DownloadProgress.Completed -> NagwaGreenSuccess
                            is DownloadProgress.Failed -> MaterialTheme.colorScheme.error
                            is DownloadProgress.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (isDownloading || isDownloaded) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                when (progressState) {
                    is DownloadProgress.InProgress -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(contentAlignment = Alignment.Center) {
                                val percentage = progressState.percentage
                                if (percentage != null) {
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = percentage / 100f,
                                        label = "circularProgress"
                                    )
                                    CircularProgressIndicator(
                                        progress = { animatedProgress },
                                        modifier = Modifier.size(40.dp),
                                        strokeWidth = 3.5.dp,
                                        color = NagwaBluePrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.percent_value, percentage),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NagwaBluePrimary
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(40.dp),
                                        strokeWidth = 3.5.dp,
                                        color = NagwaBluePrimary
                                    )
                                }
                            }
                            IconButton(onClick = onCancelClick) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_cancel_download),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is DownloadProgress.Completed -> {
                        IconButton(
                            onClick = { onOpenClick(item) },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = NagwaGreenContainer,
                                contentColor = NagwaGreenSuccess
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.action_open_item, item.name),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    is DownloadProgress.Failed -> {
                        IconButton(
                            onClick = { onDownloadClick(item) },
                            enabled = !isAnotherItemDownloading
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_retry_download),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    is DownloadProgress.Idle -> {
                        IconButton(
                            onClick = { onDownloadClick(item) },
                            enabled = !isAnotherItemDownloading
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = stringResource(R.string.action_download_item, item.name),
                                tint = if (isAnotherItemDownloading) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                } else {
                                    NagwaBluePrimary
                                }
                            )
                        }
                    }
                }
            }

            if (progressState is DownloadProgress.InProgress) {
                Spacer(modifier = Modifier.height(12.dp))
                val barModifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                val percentage = progressState.percentage
                if (percentage != null) {
                    val animatedBar by animateFloatAsState(
                        targetValue = percentage / 100f,
                        label = "linearBar"
                    )
                    LinearProgressIndicator(
                        progress = { animatedBar },
                        modifier = barModifier,
                        color = NagwaBluePrimary,
                        trackColor = NagwaBlueContainer
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = barModifier,
                        color = NagwaBluePrimary,
                        trackColor = NagwaBlueContainer
                    )
                }
            }
        }
    }
}