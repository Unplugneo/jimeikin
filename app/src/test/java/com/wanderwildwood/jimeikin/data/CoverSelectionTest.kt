package com.wanderwildwood.jimeikin.data

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.*
import org.junit.Test

class CoverSelectionTest {
    private val files = listOf("albumart.webp", "front.png", "Folder.JPG", "cover.png", "cover.jpeg")
        .map { FolderCover(it, it) }

    @Test fun frontAcrossDiscsBeatsFolder() {
        assertEquals("disc2", selectCover(listOf("disc1", "disc2"), files,
            { id, front -> id.takeIf { front && id == "disc2" } }, { it }))
    }

    @Test fun corruptOrDeniedCandidatesFallThrough() {
        assertEquals("Folder.JPG", selectCover(listOf("song"), files,
            { _, front -> if (front) throw SecurityException() else "other" },
            { if (it.startsWith("cover")) null else it }))
        assertTrue(coverRank("cover.jpeg")!! < coverRank("Cover.PNG")!!)
        assertNotNull(coverRank("ALBUMART.WEBP"))
        listOf("back.jpg", "holiday.jpg", "front-back.jpg", "cover.gif").forEach { assertNull(coverRank(it)) }
    }

    @Test fun unnamedPictureOnlyAfterFolder() {
        assertEquals("cover.jpeg", selectCover(listOf("song"), files,
            { _, front -> if (front) null else "other" }, { it }))
        assertNull(selectCover<String>(listOf("song"), emptyList(),
            { _, _ -> throw java.io.FileNotFoundException() }, { null }))
    }

    @Test fun albumIdentityIsIndependentOfTrackButIncludesArtist() {
        assertEquals(artworkKey("LOCAL_FILE:a:title", "1"), artworkKey("LOCAL_FILE:a:title", "2"))
        assertNotEquals(artworkKey("LOCAL_FILE:a:title", "1"), artworkKey("LOCAL_FILE:b:title", "1"))
        assertNotEquals(artworkKey(null, "1"), artworkKey(null, "2"))
    }

    private fun flac(vararg types: Int): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeBytes("fLaC")
            types.forEachIndexed { index, type ->
                out.writeInt((if (index == types.lastIndex) Int.MIN_VALUE else 0) or (6 shl 24) or 33)
                out.writeInt(type)
                repeat(6) { out.writeInt(0) }
                out.writeInt(1)
                out.writeByte(index)
            }
        }
        return bytes.toByteArray()
    }

    @Test fun corruptFrontDoesNotHideSecondFront() {
        assertEquals(2, readFlacCover(flac(4, 3, 3).inputStream(), true) {
            it.first().toInt().takeIf { n -> n != 1 }
        })
    }

    @Test fun rejectBackArtistAmbiguousAndTruncated() {
        for (types in listOf(intArrayOf(4), intArrayOf(8), intArrayOf(0, 0), intArrayOf(0, 4))) {
            assertNull(readFlacCover(flac(*types).inputStream(), false) { "wrong" })
        }
        assertEquals("other", readFlacCover(flac(0).inputStream(), false) { "other" })
        assertNull(tryCover { readFlacCover(flac(3).copyOf(12).inputStream(), true) { "wrong" } })
    }
}
