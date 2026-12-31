package com.nova.audio.data

import android.net.Uri
import java.util.Locale

data class AudioFile(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val dateAddedMs: Long = 0L,
    val folder: String = "",
    val albumId: Long = 0L,
) {
    val formattedDuration: String
        get() {
            val totalSeconds = (durationMs / 1000).coerceAtLeast(0L)
            return String.format(
                Locale.getDefault(),
                "%d:%02d",
                totalSeconds / 60,
                totalSeconds % 60,
            )
        }
}
