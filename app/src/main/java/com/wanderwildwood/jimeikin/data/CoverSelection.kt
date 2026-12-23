package com.wanderwildwood.jimeikin.data

import java.io.DataInputStream
import java.io.InputStream
import java.util.concurrent.CancellationException

internal data class FolderCover(val name: String, val uri: String)

internal fun coverRank(name: String): Int? {
    val base = listOf("cover", "folder", "front", "album", "albumart")
        .indexOf(name.substringBeforeLast('.').lowercase())
    val format = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> 0
        "png" -> 1
        "webp" -> 2
        else -> return null
    }
    return if (base < 0) null else base * 3 + format
}

internal fun artworkKey(albumId: String?, uri: String): String =
    albumId?.takeIf { it.isNotBlank() } ?: "track:$uri"

internal inline fun <T> tryCover(read: () -> T?): T? = try {
    read()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

internal fun <T> selectCover(
    tracks: List<String>,
    files: List<FolderCover>,
    embedded: (String, Boolean) -> T?,
    folder: (String) -> T?,
): T? {
    for (track in tracks) tryCover { embedded(track, true) }?.let { return it }
    val ordered = files.distinctBy { it.uri }.filter { coverRank(it.name) != null }
        .sortedBy { coverRank(it.name) }
    for (file in ordered) tryCover { folder(file.uri) }?.let { return it }
    for (track in tracks) tryCover { embedded(track, false) }?.let { return it }
    return null
}

internal const val MAX_IMAGE = 8 * 1024 * 1024

// Native FLAC metadata only. Stop at the last block, before any audio frames.
internal fun <T> readFlacCover(input: InputStream, front: Boolean, decode: (ByteArray) -> T?): T? {
    val stream = DataInputStream(input)
    if (stream.readInt() != 0x664c6143) return null
    var budget = 32 * 1024 * 1024
    var pictures = 0
    var other: T? = null
    repeat(256) {
        val header = stream.readInt()
        val length = header and 0xffffff
        budget -= length
        if (budget < 0) return null
        val picture = (header ushr 24 and 127) == 6
        if (picture) pictures++
        if (picture && length in 32..(MAX_IMAGE + 65536)) {
            val block = ByteArray(length)
            stream.readFully(block)
            val image = tryCover {
                val data = DataInputStream(block.inputStream())
                val type = data.readInt()
                if (type != (if (front) 3 else 0)) return@tryCover null
                val mime = data.readInt()
                require(mime in 0..128 && data.skipBytes(mime) == mime)
                val size = data.readInt()
                require(size in 0..4096)
                val description = ByteArray(size).also { data.readFully(it) }.decodeToString().trim().lowercase()
                if (description !in listOf("", "front", "cover", "front cover", "album cover", "cover (front)")) {
                    return@tryCover null
                }
                data.skipBytes(16)
                val bytes = data.readInt()
                require(bytes in 1..MAX_IMAGE && bytes == data.available())
                decode(ByteArray(bytes).also { data.readFully(it) })
            }
            if (front && image != null) return image
            other = image
        } else if (stream.skipBytes(length) != length) return null
        if (header < 0) return other.takeIf { pictures == 1 }
    }
    return null
}
