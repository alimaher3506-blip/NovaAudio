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
    val sizeBytes: Long = 0L,
    val dateAddedSeconds: Long = 0L,
    val folderPath: String = "",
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

    /** Last segment of [folderPath], used as the folder grouping label. */
    val folderName: String
        get() = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { folderPath.trimEnd('/') }
}
