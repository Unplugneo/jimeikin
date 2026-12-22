package com.wanderwildwood.jimeikin.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.wanderwildwood.jimeikin.ui.AlbumUiModel
import kotlinx.coroutines.flow.Flow

/** A collection of albums made in the app: jazz, cozy, work. */
@Entity(tableName = "album_collections")
data class AlbumCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * An album's place in a collection. The library's album rows are deleted and written again by
 * every scan and sync, so nothing here hangs on them: an album that is gone keeps its place and
 * comes back with it. Its title and artist are kept for the same reason; see [Collections].
 */
@Entity(
    tableName = "collection_albums",
    primaryKeys = ["collectionId", "albumId"],
    foreignKeys = [
        ForeignKey(
            entity = AlbumCollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CollectionAlbumEntity(
    val collectionId: String,
    val albumId: String,
    val title: String,
    val artist: String?,
    val addedAt: Long = System.currentTimeMillis(),
)

@Dao
interface CollectionDao {

    @Query("SELECT * FROM album_collections ORDER BY name COLLATE NOCASE, createdAt")
    fun watchCollections(): Flow<List<AlbumCollectionEntity>>

    @Query("SELECT * FROM collection_albums ORDER BY addedAt")
    fun watchAlbums(): Flow<List<CollectionAlbumEntity>>

    @Query("SELECT * FROM album_collections ORDER BY createdAt")
    suspend fun getCollections(): List<AlbumCollectionEntity>

    @Query("SELECT * FROM collection_albums ORDER BY addedAt")
    suspend fun getAlbums(): List<CollectionAlbumEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCollections(collections: List<AlbumCollectionEntity>)

    /** An update, not a replace: replacing the row would delete it first, and its albums with it. */
    @Query("UPDATE album_collections SET name = :name WHERE id = :id")
    suspend fun rename(id: String, name: String)

    @Query("DELETE FROM album_collections WHERE id = :id")
    suspend fun delete(id: String)

    /** An album already in the collection keeps the place it has. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAlbums(albums: List<CollectionAlbumEntity>)

    @Query("DELETE FROM collection_albums WHERE collectionId = :collectionId AND albumId IN (:albumIds)")
    suspend fun removeAlbums(collectionId: String, albumIds: List<String>)

    @Query("DELETE FROM collection_albums")
    suspend fun deleteAllAlbums()

    @Query("DELETE FROM album_collections")
    suspend fun deleteAllCollections()
}

/**
 * Which albums of the library a collection holds.
 *
 * An album is known by its id. The id can change under it: a server's album that is downloaded, or
 * a folder's album whose artist is spelled anew, is another row in the library. A place whose id
 * the library no longer has is then matched by title and artist, so the album stays where the
 * reader put it.
 */
object Collections {

    /** The albums of [library] that [places] holds, in the library's own order. */
    fun albumsIn(places: List<CollectionAlbumEntity>, library: List<AlbumUiModel>): List<AlbumUiModel> {
        if (places.isEmpty()) return emptyList()
        val ids = places.mapTo(HashSet()) { it.albumId }
        val lost = lostKeys(places, library)
        return library.filter { it.id in ids || key(it.title, it.artist)?.let(lost::contains) == true }
    }

    /** The ids of the places that make [album] part of the collection: what to delete to take it out. */
    fun placesOf(album: AlbumUiModel, places: List<CollectionAlbumEntity>, library: List<AlbumUiModel>): List<String> {
        val known = library.mapTo(HashSet()) { it.id }
        val albumKey = key(album.title, album.artist)
        return places.filter { p ->
            p.albumId == album.id || (p.albumId !in known && albumKey != null && key(p.title, p.artist) == albumKey)
        }.map { it.albumId }
    }

    private fun lostKeys(places: List<CollectionAlbumEntity>, library: List<AlbumUiModel>): Set<String> {
        val known = library.mapTo(HashSet()) { it.id }
        return places.filter { it.albumId !in known }.mapNotNullTo(HashSet()) { key(it.title, it.artist) }
    }

    /** Title and artist, compared as the library compares names; null for a title that says nothing. */
    private fun key(title: String, artist: String?): String? {
        val t = ArtistNames.key(title)
        return if (t.isEmpty()) null else t + "\u0000" + ArtistNames.key(artist.orEmpty())
    }
}
