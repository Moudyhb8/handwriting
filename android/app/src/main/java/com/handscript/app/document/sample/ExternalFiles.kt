package com.handscript.app.document.sample

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/** Entry boundary for shares and system pickers. Internal worksheet URIs never enter here. */
internal fun Context.isExternalDocument(uri: Uri): Boolean {
    val provider = uri.authority?.substringAfterLast('@') ?: return false
    return uri.scheme == "content" && provider.isNotBlank() &&
        !provider.equals("$packageName.fileprovider", ignoreCase = true)
}

internal fun Context.sharedDocuments(intent: Intent, max: Int): List<Uri> = try {
    // On older Android versions a typed parcelable list may still contain unrelated items.
    val extras: List<*> = when (intent.action) {
        Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent,Intent.EXTRA_STREAM,Uri::class.java))
        Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(
            intent,Intent.EXTRA_STREAM,Uri::class.java
        ).orEmpty()
        else -> emptyList<Uri>()
    }
    val sources = extras.ifEmpty {
        intent.clipData?.let { clip ->
            require(clip.itemCount in 1..max)
            List(clip.itemCount) { clip.getItemAt(it).uri }
        }.orEmpty()
    }
    require(sources.size in 1..max)
    sources.map {
        require(it is Uri && isExternalDocument(it))
        it
    }
} catch (_: RuntimeException) {
    // A malformed parcel or one invalid page must not silently change a worksheet.
    emptyList()
}
