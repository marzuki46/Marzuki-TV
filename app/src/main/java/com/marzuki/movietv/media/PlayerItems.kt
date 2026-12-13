package com.marzuki.movietv.media

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import com.marzuki.movietv.data.Playable

@UnstableApi
fun Playable.toMedia3Item(): MediaItem {
    val builder = MediaItem.Builder()
        .setUri(videoUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .build(),
        )

    if (subtitles.isNotEmpty()) {
        builder.setSubtitleConfigurations(
            subtitles.map { track ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(track.uri))
                    .setMimeType(track.mimeType)
                    .setLanguage(track.language)
                    .setLabel(track.label)
                    .build()
            },
        )
    }
    return builder.build()
}
