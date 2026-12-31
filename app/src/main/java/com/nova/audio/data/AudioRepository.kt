package com.nova.audio.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AudioRepository(private val context: Context) {

    suspend fun loadAudioFiles(ignoreShortAudio: Boolean = false): List<AudioFile> =
        withContext(Dispatchers.IO) {
            val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DISPLAY_NAME,
            )
            val locationColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.RELATIVE_PATH
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Audio.Media.DATA
            }
            val conditions = mutableListOf(
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                "${MediaStore.Audio.Media.DURATION} > 0",
            )
            if (ignoreShortAudio) {
                conditions += "${MediaStore.Audio.Media.DURATION} >= $SHORT_AUDIO_THRESHOLD_MS"
            }
            val selection = conditions.joinToString(" AND ")
            val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

            val tracks = mutableListOf<AudioFile>()
            context.contentResolver.query(
                collection,
                projection + locationColumn,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val locationColumnIndex = cursor.getColumnIndex(locationColumn)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn)
                        ?: cursor.getString(nameColumn)
                        ?: UNKNOWN_TITLE
                    val artist = cursor.getString(artistColumn)
                        ?.takeUnless { it == MediaStore.UNKNOWN_STRING }
                        ?: UNKNOWN_ARTIST
                    val location = if (locationColumnIndex >= 0 && !cursor.isNull(locationColumnIndex)) {
                        cursor.getString(locationColumnIndex)
                    } else {
                        null
                    }
                    tracks += AudioFile(
                        id = id,
                        title = title,
                        artist = artist,
                        album = cursor.getString(albumColumn).orEmpty(),
                        durationMs = cursor.getLong(durationColumn),
                        uri = ContentUris.withAppendedId(collection, id),
                        folder = location.toFolderPath(),
                    )
                }
            }
            tracks
        }

    private companion object {
        const val UNKNOWN_TITLE = "Unknown title"
        const val UNKNOWN_ARTIST = "Unknown artist"
        const val SHORT_AUDIO_THRESHOLD_MS = 30_000L
    }
}

/** Relative paths arrive as "Folder/Sub/", absolute DATA paths as "/storage/.../file.ext". */
private fun String?.toFolderPath(): String {
    if (this.isNullOrBlank()) return "التخزين"
    val isRelativePath = endsWith("/")
    val normalized = trimEnd('/')
    val folder = if (isRelativePath) normalized else normalized.substringBeforeLast('/', "")
    return folder.trimEnd('/').ifBlank { "التخزين" }
}
