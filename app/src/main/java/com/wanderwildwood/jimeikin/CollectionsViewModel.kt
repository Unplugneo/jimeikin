package com.wanderwildwood.jimeikin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wanderwildwood.jimeikin.data.AlbumCollectionEntity
import com.wanderwildwood.jimeikin.data.CalmMusicDatabase
import com.wanderwildwood.jimeikin.data.CollectionAlbumEntity
import com.wanderwildwood.jimeikin.ui.AlbumUiModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** A collection with the places it holds, as stored; the library says which of them are here. */
data class AlbumCollection(
    val id: String,
    val name: String,
    val places: List<CollectionAlbumEntity>,
)

/** The collections of albums. Read as a flow, so a restore or a change shows at once wherever they are drawn. */
class CollectionsViewModel(application: Application) : AndroidViewModel(application) {

    private val dao by lazy { CalmMusicDatabase.getDatabase(getApplication<Application>()).collectionDao() }

    /** Null until they have been read once, so "none yet" is never said too early. */
    val collections: StateFlow<List<AlbumCollection>?> by lazy {
        combine(dao.watchCollections(), dao.watchAlbums()) { rows, albums ->
            val byCollection = albums.groupBy { it.collectionId }
            rows.map { AlbumCollection(it.id, it.name, byCollection[it.id].orEmpty()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    suspend fun create(name: String): String {
        val id = UUID.randomUUID().toString()
        dao.insertCollections(listOf(AlbumCollectionEntity(id, name)))
        return id
    }

    suspend fun rename(id: String, name: String) = dao.rename(id, name)

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun add(collectionId: String, album: AlbumUiModel) =
        dao.addAlbums(listOf(CollectionAlbumEntity(collectionId, album.id, album.title, album.artist)))

    suspend fun remove(collectionId: String, albumIds: List<String>) = dao.removeAlbums(collectionId, albumIds)
}
