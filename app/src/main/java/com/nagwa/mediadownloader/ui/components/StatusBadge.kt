package com.nagwa.mediadownloader.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nagwa.mediadownloader.R
import com.nagwa.mediadownloader.domain.model.DownloadProgress
import com.nagwa.mediadownloader.domain.model.MediaType
import com.nagwa.mediadownloader.ui.theme.NagwaBlueContainer
import com.nagwa.mediadownloader.ui.theme.NagwaBluePrimary
import com.nagwa.mediadownloader.ui.theme.NagwaGreenContainer
import com.nagwa.mediadownloader.ui.theme.NagwaGreenSuccess
import com.nagwa.mediadownloader.ui.util.labelRes

@Composable
fun StatusBadge(
    progress: DownloadProgress,
    type: MediaType
) {
    val (label, bgColor, textColor) = when (progress) {
        is DownloadProgress.InProgress ->
            Triple(stringResource(R.string.badge_downloading), NagwaBlueContainer, NagwaBluePrimary)
        is DownloadProgress.Completed ->
            Triple(stringResource(R.string.badge_downloaded), NagwaGreenContainer, NagwaGreenSuccess)
        else -> Triple(stringResource(type.labelRes()).uppercase(), Color(0xFFF1F5F9), Color(0xFF475569))
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}