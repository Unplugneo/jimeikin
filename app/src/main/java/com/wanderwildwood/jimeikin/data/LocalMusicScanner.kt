package com.wanderwildwood.jimeikin.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.core.net.toUri
import android.provider.DocumentsContract
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.TagOptionSingleton
import java.io.File
import java.io.FileOutputStream

/**
 * Wrapper for a scanned song that includes metadata not directly stored in [SongEntity],
 * such as the explicit [albumArtist] string. This is crucial for correctly populating
 * [AlbumEntity] rows (e.g. preserving "Various Artists" display text).
 */
/** What a walk of the chosen folders found, and which of them it could not read. */
data class LocalScanResult(
    val audio: List<ScannedLocalAudio>,
    val unreadableTreeUris: Set<String>,
    val playlistFiles: List<ScannedPlaylistFile> = emptyList(),
    val relativePathBySongId: Map<String, String> = emptyMap(),
    /**
     * Chosen folders that were read, but with a folder somewhere inside them that would not
     * answer. Their songs are not hidden, as for [unreadableTreeUris], but nothing missing
     * from the walk is taken for deleted either.
     */
    val partlyReadTreeUris: Set<String> = emptySet(),
)

/** An .m3u sitting in one of the chosen folders, not yet read. */
data class ScannedPlaylistFile(
    val uri: Uri,
    val name: String,
    /** The folder it sits in, relative to the chosen folder; "" at the root. */
    val directoryPath: String,
    val relativePath: String,
    /** What the file was when read -- see [M3uImporter] for why it is kept. */
    val lastModified: Long = 0,
    val size: Long = 0,
)

data class ScannedLocalAudio(
    val song: SongEntity,
    val albumArtist: String?,
)

object LocalMusicScanner {
    private val PLAYLIST_EXTENSIONS = setOf("m3u", "m3u8")

    /**
     * Formats where MediaMetadataRetriever will not give up an album artist, so the file has
     * to be copied out and read properly. Doing it for everything meant copying a whole card
     * through the cache on a first scan.
     */
    private val DEEP_READ_EXTENSIONS = setOf("flac", "ogg", "opus")

    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus")

    /**
     * Scan the given folders for audio files.
     */
    suspend fun scanFolders(
        context: Context,
        folderUris: Set<String>,
        existingSongsByUri: Map<String, SongEntity> = emptyMap(),
        lastScanMillis: Long = 0L,
        rereadTags: Boolean = false,
        /** Files to pass over: the app's own downloads, already in the library as downloads. */
        skipDocumentIds: Set<String> = emptySet(),
        onProgress: suspend (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): LocalScanResult {
        val result = mutableListOf<ScannedLocalAudio>()
        val covers = mutableMapOf<String, List<FolderCover>>()
        val unreadableTreeUris = mutableSetOf<String>()
        val partlyReadTreeUris = mutableSetOf<String>()
        // A file reached through two chosen folders - one inside the other - arrives with a
        // different tree-scoped uri each time and would otherwise be indexed twice. The
        // document id is the same either way, so it is what identifies the file here.
        val seenDocumentIds = mutableSetOf<String>()

        data class Candidate(
            val uri: Uri,
            val name: String,
            val relativePath: String,
            val lastModified: Long,
            val fileSize: Long,
            val existing: SongEntity?,
        )

        val candidates = mutableListOf<Candidate>()
        val playlistFiles = mutableListOf<ScannedPlaylistFile>()
        // Where each song sat inside the chosen folder. An .m3u names its entries by path,
        // and a song's id here is a content:// uri with no path in it to compare against.
        val relativePathBySongId = mutableMapOf<String, String>()

        for (uriString in folderUris) {
            val byDirectory = mutableMapOf<String, List<FolderCover>>()
            val treeUri = try {
                uriString.toUri()
            } catch (_: Exception) {
                continue
            }
            // A revoked grant, an unmounted card or a folder that has gone away. Whatever the
            // cause, the folder was not read, and its songs must not be taken for deleted.
            if (!FolderReach.isReadable(context, uriString)) {
                unreadableTreeUris.add(uriString)
                continue
            }
            // One query per folder, not five per file.
            //
            // DocumentFile answers every question with its own ContentResolver query -
            // isDirectory, isFile, name, lastModified and length are five round trips for a
            // single file, and a card with a few thousand songs on it is tens of thousands of
            // queries. Asking the children uri for the columns directly gets the same answers
            // in one cursor per folder. On his 256GB card the walk went from about fourteen
            // minutes to under one.
            val rootDocumentId = try {
                DocumentsContract.getTreeDocumentId(treeUri)
            } catch (_: Exception) {
                unreadableTreeUris.add(uriString)
                continue
            }

            val stack = ArrayDeque<Pair<String, String>>()
            stack.add(rootDocumentId to "")

            while (stack.isNotEmpty()) {
                val (documentId, dirPath) = stack.removeFirst()
                val childrenUri = try {
                    DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
                } catch (_: Exception) {
                    partlyReadTreeUris.add(uriString)
                    continue
                }

                data class Child(
                    val id: String,
                    val name: String,
                    val mimeType: String,
                    val lastModified: Long,
                    val size: Long,
                )

                val children = mutableListOf<Child>()
                val answered = try {
                    context.contentResolver.query(
                        childrenUri,
                        arrayOf(
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE,
                            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                            DocumentsContract.Document.COLUMN_SIZE,
                        ),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        while (cursor.moveToNext()) {
                            children.add(
                                Child(
                                    id = cursor.getString(0) ?: continue,
                                    name = cursor.getString(1) ?: continue,
                                    mimeType = cursor.getString(2) ?: "",
                                    lastModified = cursor.getLong(3),
                                    size = cursor.getLong(4),
                                ),
                            )
                        }
                    } != null
                } catch (_: Exception) {
                    false
                }
                if (!answered) {
                    // A folder that will not answer (or answers with nothing at all) is skipped
                    // rather than taken as empty: its songs stay in the library. The tree-level
                    // check above is what decides a whole grant is unreadable.
                    partlyReadTreeUris.add(uriString)
                    continue
                }

                // A folder carrying .nomedia is asking not to be indexed: ringtones, voice
                // notes and podcast caches all use it, and someone who granted a whole card
                // would otherwise get every one of them in the Songs list.
                if (children.any { it.name == ".nomedia" }) continue

                // A tag edit that was interrupted leaves its copy under a pending name; see
                // TagEditor. It is settled here, before anything is indexed.
                val siblingNames = children.mapTo(HashSet()) { it.name }
                val entries = children.mapNotNull { child ->
                    if (!child.name.endsWith(TagEditor.PENDING_SUFFIX)) return@mapNotNull child
                    if (TagEditor.isWriting) return@mapNotNull null
                    TagEditor.recoverPending(context, treeUri, child.id, child.name, siblingNames)
                        ?.let { child.copy(id = it, name = child.name.removeSuffix(TagEditor.PENDING_SUFFIX)) }
                }

                val images = if (com.wanderwildwood.jimeikin.BuildConfig.FLAVOR == "store") {
                    entries.mapNotNull { child ->
                        if (coverRank(child.name) == null || child.size > MAX_IMAGE ||
                            child.mimeType == DocumentsContract.Document.MIME_TYPE_DIR
                        ) return@mapNotNull null
                        FolderCover(child.name, DocumentsContract.buildDocumentUriUsingTree(treeUri, child.id).toString())
                    }.sortedWith(compareBy({ it.name }, { it.uri }))
                } else emptyList()
                if (images.isNotEmpty()) byDirectory[dirPath] = images
                val albumImages = if (DISC_FOLDER.matches(dirPath.substringAfterLast('/'))) {
                    images + byDirectory[dirPath.substringBeforeLast('/', "")].orEmpty()
                } else images

                for (child in entries) {
                    // A name beginning with a dot is not for reading. macOS leaves a "._"
                    // sidecar beside every file it touches on a non-Mac disk, carrying the
                    // same extension as the real thing - a library copied through a Mac has
                    // one per song, and matching on extension alone would index every one of
                    // them as a phantom track.
                    if (child.name.startsWith(".")) continue

                    val isDirectory = child.mimeType == DocumentsContract.Document.MIME_TYPE_DIR
                    if (isDirectory) {
                        stack.add(
                            child.id to if (dirPath.isEmpty()) child.name else "$dirPath/${child.name}",
                        )
                        continue
                    }

                    val name = child.name
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, child.id)

                    if (ext in PLAYLIST_EXTENSIONS) {
                        playlistFiles.add(
                            ScannedPlaylistFile(
                                uri = uri,
                                name = name,
                                directoryPath = dirPath,
                                relativePath = if (dirPath.isEmpty()) name else "$dirPath/$name",
                                lastModified = child.lastModified,
                                size = child.size,
                            ),
                        )
                    }

                    if (ext in AUDIO_EXTENSIONS) {
                        if (child.id in skipDocumentIds) continue
                        if (!seenDocumentIds.add(child.id)) continue
                        val uriString2 = uri.toString()
                        val relativePath = if (dirPath.isEmpty()) name else "$dirPath/$name"
                        relativePathBySongId[uriString2] = relativePath
                        if (albumImages.isNotEmpty()) covers[uriString2] = albumImages

                        candidates.add(
                            Candidate(
                                uri = uri,
                                name = name,
                                relativePath = relativePath,
                                lastModified = child.lastModified,
                                fileSize = child.size,
                                existing = existingSongsByUri[uriString2],
                            ),
                        )
                    }
                }
            }
        }

        CoverIndex.publish(covers)
        if (candidates.isEmpty()) {
            onProgress(0, 0)
            return LocalScanResult(emptyList(), unreadableTreeUris, playlistFiles, relativePathBySongId, partlyReadTreeUris)
        }

        val (unchanged, changed) = candidates.partition { candidate ->
            val existing = candidate.existing
            !rereadTags && existing != null &&
                    existing.sourceType == "LOCAL_FILE" &&
                    existing.localLastModifiedMillis == candidate.lastModified &&
                    existing.localFileSizeBytes == candidate.fileSize
        }

        val (recentChanged, olderChanged) = changed.partition { candidate ->
            candidate.lastModified > lastScanMillis
        }

        val orderedCandidates =
            (recentChanged.sortedByDescending { it.lastModified } +
                    olderChanged.sortedByDescending { it.lastModified } +
                    unchanged)

        val total = orderedCandidates.size
        var processed = 0
        var lastProgressUpdateTime = 0L

        suspend fun maybeReportProgress() {
            val now = System.currentTimeMillis()
            if (processed == total || now - lastProgressUpdateTime > 200L) {
                lastProgressUpdateTime = now
                onProgress(processed, total)
            }
        }

        for (candidate in orderedCandidates) {
            val existing = candidate.existing
            if (!rereadTags && existing != null &&
                existing.sourceType == "LOCAL_FILE" &&
                existing.localLastModifiedMillis == candidate.lastModified &&
                existing.localFileSizeBytes == candidate.fileSize
            ) {
                result.add(ScannedLocalAudio(existing, null))
                processed++
                maybeReportProgress()
                continue
            }

            val scanned = buildSongEntityFromFile(
                context = context,
                uri = candidate.uri,
                name = candidate.name,
                lastModified = candidate.lastModified,
                fileSize = candidate.fileSize,
                existing = existing,
                folderAlbum = folderAlbumOf(candidate.relativePath),
            )

            result.add(scanned)

            processed++
            maybeReportProgress()
        }

        onProgress(processed, total.coerceAtLeast(processed))

        return LocalScanResult(result, unreadableTreeUris, playlistFiles, relativePathBySongId, partlyReadTreeUris)
    }

    fun buildSongEntityFromFile(
        context: Context,
        uri: Uri,
        name: String,
        lastModified: Long,
        fileSize: Long,
        existing: SongEntity? = null,
        /** The album its folder names, for a file whose tags name none; see [folderAlbumOf]. */
        folderAlbum: FolderAlbum? = null,
    ): ScannedLocalAudio {
        val meta = extractMetadata(context, uri, name)
        val titleFromName = name.substringBeforeLast('.', name)

        val existingArtist = existing?.artist?.takeIf { it.isNotBlank() && !isPlaceholderTag(it) }
        val existingAlbum = existing?.album?.takeIf { it.isNotBlank() && !isPlaceholderTag(it) }
        val existingArtistId = existing?.artistId
        val existingAlbumId = existing?.albumId

        val explicitAlbumArtist = meta.albumArtist?.trim()?.takeIf { it.isNotBlank() }

        val baseArtistCandidate = meta.artist?.takeIf { it.isNotBlank() }
            ?: existingArtist
            ?: explicitAlbumArtist

        val trackArtistDisplay = baseArtistCandidate?.trim().orEmpty()
        val trackArtistIdComponent = trackArtistDisplay.takeIf { it.isNotBlank() }?.let(ArtistNames::artistKey)

        val artistId = trackArtistIdComponent?.let { "LOCAL_FILE:$it" } ?: existingArtistId

        val albumArtistIdComponent = explicitAlbumArtist?.let(ArtistNames::artistKey)

        val taggedAlbum = meta.album?.trim()?.takeIf { it.isNotBlank() } ?: existingAlbum
        // No album in the tags: the folder it sits in names one, as most people file music
        // album by album. Without this, such songs were in Songs and nowhere else.
        // A folder named for the artist ("Mara Quill/Lantern.mp3") is where their loose songs
        // are kept, not an album of theirs.
        val fromFolder = taggedAlbum == null && folderAlbum != null &&
            ArtistNames.artistKey(folderAlbum.name) != trackArtistIdComponent
        val albumNameDisplay = taggedAlbum ?: folderAlbum?.name
        val albumNameIdComponent = albumNameDisplay?.normalizeForIdComponent()
        // "Album/CD 2/track.mp3" belongs with "Album/CD 1": keyed by the album's folder.
        val albumFolder = folderOf(uri).let { if (fromFolder && folderAlbum?.disc != null) it.substringBeforeLast('/', it) else it }

        // An album tagged with who it is by is keyed by that. One that is not used to be keyed
        // by each track's own artist, so a record with a guest on two songs became three
        // albums. Without the tag, the album is the name in its folder - the name alone would
        // fold every untagged "Greatest Hits" on the card into one. (From upstream CalmMusic's
        // feature/full-cleanup, which keys by the name alone.) The empty artist, "LOCAL_FILE::",
        // is how a later scan knows no tag named the album's artist.
        val albumId = when {
            albumNameIdComponent == null -> existingAlbumId
            albumArtistIdComponent != null -> "LOCAL_FILE:${albumArtistIdComponent}:${albumNameIdComponent}"
            else -> "$UNTAGGED_ALBUM_PREFIX${albumFolder}:${albumNameIdComponent}"
        }

        val uriString = uri.toString()
        val song = SongEntity(
            id = uriString,
            title = meta.title ?: existing?.title ?: titleFromName,
            artist = trackArtistDisplay,
            album = albumNameDisplay,
            albumId = albumId,
            discNumber = meta.discNumber ?: existing?.discNumber ?: folderAlbum?.disc?.takeIf { fromFolder },
            trackNumber = meta.trackNumber ?: existing?.trackNumber,
            durationMillis = meta.durationMillis ?: existing?.durationMillis,
            sourceType = "LOCAL_FILE",
            audioUri = uriString,
            artistId = artistId,
            releaseYear = meta.year ?: existing?.releaseYear,
            localLastModifiedMillis = lastModified,
            localFileSizeBytes = fileSize,
        )

        return ScannedLocalAudio(song, explicitAlbumArtist)
    }

    private data class LocalMetadata(
        val title: String?,
        val artist: String?,
        val albumArtist: String?,
        val album: String?,
        val discNumber: Int?,
        val trackNumber: Int?,
        val durationMillis: Long?,
        val year: Int?,
    )

    private fun extractMetadata(context: Context, uri: Uri, name: String): LocalMetadata {
        val retriever = MediaMetadataRetriever()
        var meta = try {
            retriever.setDataSource(context, uri)

            val rawTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val rawArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val rawAlbumArtist = albumArtistOrCompilation(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).normalizeTagString(),
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPILATION),
            )
            val rawAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)

            val discStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
            val trackStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val yearStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)

            LocalMetadata(
                title = rawTitle.normalizeTagString(),
                artist = rawArtist.normalizeTagString().withoutPlaceholder(),
                albumArtist = rawAlbumArtist.normalizeTagString().withoutPlaceholder(),
                album = rawAlbum.normalizeTagString().withoutPlaceholder(),
                discNumber = discStr?.substringBefore('/')?.trim()?.toIntOrNull(),
                trackNumber = trackStr?.substringBefore('/')?.trim()?.toIntOrNull(),
                durationMillis = durationStr?.toLongOrNull(),
                year = yearStr?.take(4)?.trim()?.toIntOrNull(),
            )
        } catch (_: Exception) {
            LocalMetadata(null, null, null, null, null, null, null, null)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        if (meta.albumArtist.isNullOrBlank() &&
            name.substringAfterLast('.', "").lowercase() in DEEP_READ_EXTENSIONS
        ) {
            val tempFile = copyUriToTempFile(context, uri, name)
            if (tempFile != null) {
                try {
                    TagOptionSingleton.getInstance().isAndroid = true

                    val audioFile = AudioFileIO.read(tempFile)
                    val tag = audioFile.tag
                    if (tag != null) {
                        val deepAlbumArtist = albumArtistOrCompilation(
                            tag.getFirst(FieldKey.ALBUM_ARTIST).normalizeTagString(),
                            runCatching { tag.getFirst(FieldKey.IS_COMPILATION) }.getOrNull(),
                        )

                        if (!deepAlbumArtist.isNullOrBlank() && !isPlaceholderTag(deepAlbumArtist)) {
                            meta = meta.copy(albumArtist = deepAlbumArtist.normalizeTagString())
                        }

                        if (meta.artist.isNullOrBlank()) {
                            meta = meta.copy(artist = tag.getFirst(FieldKey.ARTIST).normalizeTagString().withoutPlaceholder())
                        }
                        if (meta.album.isNullOrBlank()) {
                            meta = meta.copy(album = tag.getFirst(FieldKey.ALBUM).normalizeTagString().withoutPlaceholder())
                        }
                    }
                } catch (_: Exception) {
                    // Ignore deep scan failures
                } finally {
                    tempFile.delete()
                }
            }
        }

        return meta
    }

    // jaudiotagger picks its reader by extension. This copy used to be named .tmp, which it
    // refuses outright, so the deep read never once succeeded and no FLAC or Ogg file's album
    // artist was ever read from its tags.
    private fun copyUriToTempFile(context: Context, uri: Uri, name: String): File? {
        val ext = name.substringAfterLast('.', "tmp").lowercase()
        val tempFile = try {
            File.createTempFile("scanner_probe", ".$ext", context.cacheDir)
        } catch (e: Exception) {
            return null
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: run {
                tempFile.delete()
                return null
            }
            tempFile
        } catch (e: Exception) {
            // A card pulled mid-scan used to leave its half-copied file in the cache for good.
            tempFile.delete()
            null
        }
    }
}

private fun String?.normalizeTagString(): String? {
    if (this == null) return null
    val trimmed = trim()
    if (trimmed.isEmpty()) return null
    return trimmed.fixCommonTagMojibake()
}

private fun String.fixCommonTagMojibake(): String {
    var fixed = this
    val replacements = mapOf(
        "â€™" to "’",
        "â€˜" to "‘",
        "â€œ" to "“",
        "â€ " to "”",
        "â€“" to "–",
        "â€”" to "—",
    )
    for ((bad, good) in replacements) {
        if (fixed.contains(bad)) {
            fixed = fixed.replace(bad, good)
        }
    }
    return fixed
}

/**
 * The same folding the artist grouping uses, so a song's artistId and the artist row it
 * belongs to agree. Album names go through it too: an album spelled two ways is the same
 * album for the same reasons.
 */
private fun String.normalizeForIdComponent(): String = ArtistNames.key(this)

/** An album id with no artist in it: no tag said who the album is by. */
const val UNTAGGED_ALBUM_PREFIX = "LOCAL_FILE::"

/** The folder a file sits in, as the document provider names it, or its path's parent. */
private fun folderOf(uri: Uri): String {
    val path = try {
        DocumentsContract.getDocumentId(uri)
    } catch (_: Exception) {
        uri.path
    } ?: return ""
    return path.substringBeforeLast('/', "").lowercase()
}

/** What a compilation is filed under when no Album Artist tag says otherwise. */
const val COMPILATION_ARTIST = "Various Artists"

/**
 * The album artist a file's tags give it. A compilation (iTunes' cpil, ID3 TCMP, Vorbis
 * COMPILATION) with no Album Artist tag is filed under [COMPILATION_ARTIST]: keyed by each
 * track's own artist it fell apart, one album a song, and the album page showed one song.
 */
fun albumArtistOrCompilation(albumArtist: String?, compilationFlag: String?): String? {
    if (!albumArtist.isNullOrBlank()) return albumArtist
    val flag = compilationFlag?.trim()?.lowercase() ?: return albumArtist
    return if (flag == "1" || flag == "true" || flag == "yes") COMPILATION_ARTIST else albumArtist
}

/**
 * A name a ripper or a phone writes when it knows none: "Unknown Album", "<unknown>". Taken as
 * a tag, it filed every such song on the card as one album by one artist.
 */
fun isPlaceholderTag(value: String): Boolean = value.trim().lowercase() in PLACEHOLDER_TAGS

private val PLACEHOLDER_TAGS = setOf(
    "<unknown>", "unknown", "unknown album", "unknown artist", "[unknown]", "(unknown)",
    "unknown album artist", "no album", "no artist",
)

private fun String?.withoutPlaceholder(): String? = this?.takeUnless { isPlaceholderTag(it) }

/** The album a file's folder names, and the disc, when the folder is one disc of it. */
data class FolderAlbum(val name: String, val disc: Int?)

/**
 * The album a folder names, for a file with no album in its tags, from its path inside the
 * chosen folder ("Mara Quill/Glass Orchard/03 Lantern.flac"). A file at the top of the chosen
 * folder has no album folder. A disc folder ("CD 2", "Disc 1") is the album above it, with
 * that disc number. A folder whose name says only that it holds music ("Music", "Downloads")
 * names no album.
 */
fun folderAlbumOf(relativePath: String): FolderAlbum? {
    val dirs = relativePath.split('/').dropLast(1).map { it.trim() }.filter { it.isNotEmpty() }
    if (dirs.isEmpty()) return null
    val disc = DISC_FOLDER.matchEntire(dirs.last())?.groupValues?.get(1)?.toIntOrNull()
    val name = if (disc != null) dirs.getOrNull(dirs.size - 2) ?: return null else dirs.last()
    if (name.lowercase() in GENERIC_FOLDERS || DISC_FOLDER.matches(name)) return null
    return FolderAlbum(name, disc)
}

private val DISC_FOLDER = Regex("""(?i)(?:cd|disc|disk)\s*[-_.]?\s*(\d{1,2})""")

private val GENERIC_FOLDERS = setOf(
    "music", "musik", "musique", "música", "musica", "audio", "songs", "mp3", "mp3s", "flac",
    "download", "downloads", "media", "sounds", "ringtones", "notifications", "alarms",
    "recordings", "podcasts", "audiobooks", "music box", "music box k", "various", "misc",
    "unknown", "unknown album", "unknown artist", "new folder",
)
