package com.kitalonlabs.neogold

import android.net.Uri

/**
 * The one open "choose a photo from the phone" request.
 *
 * Like the export picker it belongs to the activity, not to a screen: the system picker stays open while the screening
 * screen may come and go (rotation, the app lock). A result goes to the screen's handler only while that screen is still
 * waiting for it; otherwise it is ignored and nothing of the photo is kept.
 */
class GalleryPhotoPicker(private val launch: () -> Unit) {

    @Volatile
    private var handler: ((Uri) -> Unit)? = null

    /** A screen asks for a photo; the answer goes to [onPicked]. A newer request replaces an older one. */
    fun pick(onPicked: (Uri) -> Unit) {
        handler = onPicked
        launch()
    }

    /** The picker answered; [uri] is null when the worker backed out. */
    fun deliver(uri: Uri?) {
        val waiting = handler
        handler = null
        if (uri != null) waiting?.invoke(uri)
    }
}
