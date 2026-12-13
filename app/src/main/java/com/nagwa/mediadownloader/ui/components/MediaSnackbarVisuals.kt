package com.nagwa.mediadownloader.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals

/** Carries the error flag with the snackbar itself, so styling can never lag behind the message. */
class MediaSnackbarVisuals(
    override val message: String,
    val isError: Boolean
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}