package com.nagwa.mediadownloader.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Opens a finished download with whichever app handles its type.
 * Returns false when no installed app can open it.
 */
fun openDownloadedFile(context: Context, location: String): Boolean {
    val uri = location.toUri()
    val intent = Intent(Intent.ACTION_VIEW).apply {
        // MediaStore knows the file's MIME type, so the UI layer needs no type table of its own.
        setDataAndType(uri, context.contentResolver.getType(uri))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}