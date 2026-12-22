package com.wanderwildwood.jimeikin.data

import com.wanderwildwood.jimeikin.ui.AlbumUiModel
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionsTest {

    private fun album(id: String, title: String, artist: String? = "Ada Whitlock") = AlbumUiModel(id, title, artist, "LOCAL_FILE")
    private fun place(id: String, title: String, artist: String? = "Ada Whitlock") = CollectionAlbumEntity("c1", id, title, artist, 1)

    private val library = listOf(album("a", "Tide Tables"), album("b", "Low Field", "Tomas Reyes"), album("c", "Harbour Lights"))

    @Test fun heldByIdInTheLibrarysOrder() {
        val places = listOf(place("c", "Harbour Lights"), place("a", "Tide Tables"))
        assertEquals(listOf("a", "c"), Collections.albumsIn(places, library).map { it.id })
    }

    @Test fun anAlbumWhoseIdChangedIsFoundByTitleAndArtist() {
        val places = listOf(place("SUBSONIC:ALBUM:9", "low field", "TOMAS REYES"))
        assertEquals(listOf("b"), Collections.albumsIn(places, library).map { it.id })
        assertEquals(listOf("SUBSONIC:ALBUM:9"), Collections.placesOf(library[1], places, library))
    }

    @Test fun aPlaceStillInTheLibraryDoesNotDrawInItsNamesake() {
        val twins = library + album("b2", "Low Field", "Tomas Reyes")
        val places = listOf(place("b", "Low Field", "Tomas Reyes"))
        assertEquals(listOf("b"), Collections.albumsIn(places, twins).map { it.id })
        assertEquals(emptyList<String>(), Collections.placesOf(twins.last(), places, twins))
    }

    @Test fun theSameTitleByAnotherArtistIsAnotherAlbum() {
        assertEquals(emptyList<AlbumUiModel>(), Collections.albumsIn(listOf(place("gone", "Low Field", "Ada Whitlock")), library))
    }

    @Test fun aNamelessPlaceMatchesNothing() {
        assertEquals(emptyList<AlbumUiModel>(), Collections.albumsIn(listOf(place("gone", "—", null)), library + album("d", "…", null)))
    }
}
