package pt.nesthub.tablet.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri

fun persistGalleryUri(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }
}