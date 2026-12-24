/*
 * SPDX-FileCopyrightText: Osmium
 * SPDX-License-Identifier: GPL-3.0-only
 */
package os.osmium.gallery

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lineageos.glimpse.R
import org.lineageos.glimpse.models.Media
import org.lineageos.glimpse.models.MediaType
import os.osmium.ui.Ask

/** Shares copies without the place and other hidden information. The originals are only read. */
object Sharing {
    private const val TAG = "OsmiumGallery"
    private const val SLOW_BYTES = 60L shl 20
    private var busy = false

    private class Made(val clean: List<Uri>, val all: List<Uri>, val photosLeftOut: Int, val oddVideos: Int, val type: String)

    fun start(a: ComponentActivity, vararg medias: Media) {
        if (busy) return
        busy = true
        if (medias.size > 3 || medias.any { it.mediaType == MediaType.VIDEO && it.sizeBytes > SLOW_BYTES }) {
            Toast.makeText(a, R.string.osmium_share_working, Toast.LENGTH_LONG).show()
        }
        a.lifecycleScope.launch {
            val made = try {
                withContext(Dispatchers.IO) { make(a.applicationContext, medias) }
            } finally {
                busy = false
            }
            // A photo that could not be cleaned is left out, never sent with its location.
            if (made.photosLeftOut > 0) {
                Toast.makeText(
                    a, a.resources.getQuantityString(R.plurals.osmium_share_left_out, made.photosLeftOut, made.photosLeftOut), Toast.LENGTH_LONG
                ).show()
            }
            if (made.oddVideos == 0) {
                if (made.clean.isNotEmpty()) send(a, made.clean, made.type)
                return@launch
            }
            Ask.show(
                a,
                a.resources.getQuantityString(R.plurals.osmium_share_odd_title, made.oddVideos, made.oddVideos),
                a.resources.getQuantityString(R.plurals.osmium_share_odd_message, made.oddVideos, made.oddVideos),
                arrayOf(a.getString(android.R.string.cancel), a.getString(R.string.osmium_share_anyway)),
            ) { if (it == 1) send(a, made.all, made.type) }
        }
    }

    private fun make(c: Context, medias: Array<out Media>): Made {
        Copies.tidy(c)
        val stamp = (System.currentTimeMillis() % 100000000L).toString(36)
        val clean = mutableListOf<Uri>()
        val all = mutableListOf<Uri>() // with the videos that could not be cleaned
        val kinds = mutableSetOf<MediaType>()
        var leftOut = 0
        var odd = 0
        medias.forEachIndexed { n, media ->
            val video = media.mediaType == MediaType.VIDEO
            try {
                val name = "${if (video) "video" else "photo"}_${stamp}_${n + 1}"
                val uri = ShareProvider.uri(c, Copies.clean(c, media.uri, media.mimeType, video, name))
                clean += uri
                all += uri
                kinds += media.mediaType
            } catch (e: Exception) {
                Log.w(TAG, "Could not clean ${media.uri}", e)
                if (video) { odd++; all += media.uri; kinds += media.mediaType } else leftOut++
            } catch (e: OutOfMemoryError) {
                Log.w(TAG, "Too large to clean: ${media.uri}", e)
                if (video) { odd++; all += media.uri; kinds += media.mediaType } else leftOut++
            }
        }
        val type = when (kinds.singleOrNull()) {
            MediaType.IMAGE -> "image/*"
            MediaType.VIDEO -> "video/*"
            else -> "*/*"
        }
        return Made(clean, all, leftOut, odd, type)
    }

    private fun send(a: ComponentActivity, uris: List<Uri>, type: String) {
        val i = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).setType(type)
        if (uris.size == 1) i.putExtra(Intent.EXTRA_STREAM, uris[0])
        else i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        i.clipData = ClipData.newRawUri("", uris[0]).also { clip -> uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) } }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        a.startActivity(Intent.createChooser(i, null))
    }
}
