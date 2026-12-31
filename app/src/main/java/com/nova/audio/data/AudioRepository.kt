package com.nova.audio.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.media.MediaScannerConnection
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

class AudioRepository(private val context: Context) {

    suspend fun loadAudioFiles(): List<AudioFile> = withContext(Dispatchers.IO) { queryTracks() }

    /**
     * Asks the platform media scanner to re-index every known file, then re-reads MediaStore so
     * files copied onto the device show up without restarting the app.
     */
    suspend fun rescanLibrary(): List<AudioFile> = withContext(Dispatchers.IO) {
        val paths = knownPaths()
        if (paths.isNotEmpty()) scanPaths(paths)
        queryTracks()
    }

    private fun queryTracks(): List<AudioFile> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val tracks = mutableListOf<AudioFile>()
        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val dateAddedColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val albumIdColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relativePathColumn = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val title = cursor.getString(titleColumn)
                    ?: cursor.getString(nameColumn)
                    ?: UNKNOWN_TITLE
                val artist = cursor.getString(artistColumn)
                    ?.takeUnless { it == MediaStore.UNKNOWN_STRING }
                    ?: UNKNOWN_ARTIST
                tracks += AudioFile(
                    id = id,
                    title = title,
                    artist = artist,
                    album = cursor.getString(albumColumn).orEmpty(),
                    durationMs = cursor.getLong(durationColumn),
                    uri = ContentUris.withAppendedId(collection, id),
                    dateAddedMs = cursor.longOrZero(dateAddedColumn) * 1_000L,
                    folder = cursor.folderName(relativePathColumn, dataColumn),
                    albumId = cursor.longOrZero(albumIdColumn),
                )
            }
        }
        return tracks
    }

    private fun knownPaths(): List<String> = runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Media.DATA),
            null,
            null,
            null,
        )?.use { cursor ->
            val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            if (dataColumn < 0) return@use emptyList()
            buildList {
                while (cursor.moveToNext()) {
                    if (!cursor.isNull(dataColumn)) {
                        cursor.getString(dataColumn)?.takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    private suspend fun scanPaths(paths: List<String>) {
        withTimeoutOrNull(SCAN_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val remaining = AtomicInteger(paths.size)
                MediaScannerConnection.scanFile(context, paths.toTypedArray(), null) { _, _ ->
                    if (remaining.decrementAndGet() <= 0 && continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
            }
        }
    }

    private fun Cursor.longOrZero(column: Int): Long =
        if (column >= 0 && !isNull(column)) getLong(column) else 0L

    private fun Cursor.folderName(relativePathColumn: Int, dataColumn: Int): String {
        val relativePath = if (relativePathColumn >= 0 && !isNull(relativePathColumn)) {
            getString(relativePathColumn)
        } else {
            null
        }
        val folder = relativePath
            ?.trimEnd('/')
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
        if (folder != null) return folder
        val path = if (dataColumn >= 0 && !isNull(dataColumn)) getString(dataColumn) else null
        return path?.substringBeforeLast('/', "")
            ?.substringAfterLast('/')
            .orEmpty()
    }

    private companion object {
        const val UNKNOWN_TITLE = "عنوان غير معروف"
        const val UNKNOWN_ARTIST = "فنان غير معروف"
        const val SCAN_TIMEOUT_MS = 8_000L
    }
}
