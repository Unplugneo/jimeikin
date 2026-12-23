package com.wanderwildwood.jimeikin.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class CoverIndex(val files: Map<String, List<FolderCover>>) {
    companion object {
        val current = MutableStateFlow(CoverIndex(emptyMap()))
        fun publish(files: Map<String, List<FolderCover>>) {
            current.value = CoverIndex(files)
        }
    }
}

internal class AlbumArtworkRepository(private val context: Context) {
    private class Entry(val bitmap: Bitmap?)
    private val cache = object : LruCache<String, Entry>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Entry) =
            maxOf(32768, value.bitmap?.allocationByteCount ?: 0)
    }
    // Let Compose retain the same bitmap across tracks without a blank frame.
    @Volatile private var lastAlbum: Pair<Set<String>, Bitmap?>? = null

    fun peek(songId: String?): Bitmap? {
        if (snapshot !== CoverIndex.current.value) return null
        val last = lastAlbum ?: return null
        return if (songId != null && songId in last.first) last.second else null
    }

    @Volatile private var snapshot: CoverIndex? = null
    private val lock = Mutex()
    private val fallback by lazy {
        tryCover { context.assets.open("fallbackAlbum.jpg").use { decodeFile(it) } }
    }

    private fun open(path: String): InputStream? {
        val uri = Uri.parse(path)
        // Only local storage. A general document provider may download on open.
        if (uri.scheme != "content" || uri.authority != "com.android.externalstorage.documents") return null
        return context.contentResolver.openInputStream(uri)
    }

    suspend fun load(
        index: CoverIndex,
        track: SongEntity?,
        album: suspend (String) -> List<SongEntity>,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (track == null) return@withContext fallback
        val job = currentCoroutineContext()
        lock.withLock {
            if (index !== snapshot) {
                cache.evictAll()
                snapshot = index
            }
            val key = artworkKey(track.albumId, track.audioUri)
            cache.get(key)?.let { return@withLock it.bitmap ?: fallback }
            val tracks = (track.albumId?.let { album(it) }.orEmpty() + track)
                .filter { it.sourceType == "LOCAL_FILE" }.distinctBy { it.audioUri }
                .sortedWith(compareBy({ it.discNumber ?: 1 }, { it.trackNumber ?: Int.MAX_VALUE }, { it.audioUri }))
                .map { it.audioUri }
            val result = selectCover(tracks, tracks.flatMap { index.files[it].orEmpty() },
                embedded = { path, front ->
                    job.ensureActive()
                    open(path)?.use { readFlacCover(it.buffered(), front, ::decode) }
                },
                folder = { path ->
                    job.ensureActive()
                    open(path)?.use { decodeFile(it) }
                },
            )
            job.ensureActive()
            cache.put(key, Entry(result))
            (result ?: fallback).also { lastAlbum = tracks.toSet() to it }
        }
    }

    private fun decodeFile(input: InputStream): Bitmap? {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16384)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0 || output.size() + count > MAX_IMAGE) return null
            output.write(buffer, 0, count)
        }
        return decode(output.toByteArray())
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outMimeType !in listOf("image/jpeg", "image/png", "image/webp")) return null
        if (options.outWidth !in 1..16384 || options.outHeight !in 1..16384) return null
        options.inJustDecodeBounds = false
        while (maxOf(options.outWidth, options.outHeight) > 512 * options.inSampleSize.coerceAtLeast(1)) {
            options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}
