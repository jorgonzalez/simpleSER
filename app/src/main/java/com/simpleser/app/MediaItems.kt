package com.simpleser.app

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import java.io.File

/*
 * The URI also goes in RequestMetadata: items sent from a MediaController to the
 * session may lose their localConfiguration, and PlaybackService restores it from there.
 */

fun liveItem(): MediaItem = item(
    id = Shows.LIVE_ID,
    url = Shows.LIVE_URL,
    metadata = MediaMetadata.Builder()
        .setTitle("Cadena SER")
        .setArtist("En directo")
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .build(),
)

/** Plays [localFile] if the episode is downloaded, otherwise streams it. */
fun Episode.toMediaItem(show: Show, showImage: String?, localFile: File? = null): MediaItem = item(
    id = id,
    url = localFile?.let { Uri.fromFile(it).toString() } ?: url,
    metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(show.title)
        .setArtworkUri((imageUrl ?: showImage)?.let(Uri::parse))
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .build(),
)

private fun item(id: String, url: String, metadata: MediaMetadata): MediaItem {
    val uri = Uri.parse(url)
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .setMediaMetadata(metadata)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .build()
}
