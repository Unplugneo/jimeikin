package com.wanderwildwood.jimeikin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserPagesTest {

    private fun stations(count: Int, from: Int = 0): String = (from until from + count).joinToString(",", "[", "]") { i ->
        """{"stationuuid":"s-$i","name":"Station $i","url_resolved":"https://stream.example.org/$i","country":"Nowhereland","lastcheckok":1}"""
    }

    @Test
    fun aFullPageHasAnotherAfterIt() {
        val asked = RadioMore("tag=jazz&tagExact=true", "clickcount", 0)
        val page = RadioBrowser.parsePage(stations(RadioBrowser.LIMIT), asked)
        assertEquals(RadioBrowser.LIMIT, page.channels.size)
        assertEquals(asked.copy(offset = RadioBrowser.LIMIT), page.more)
    }

    @Test
    fun aShortPageIsTheEnd() {
        val page = RadioBrowser.parsePage(stations(RadioBrowser.LIMIT - 1), RadioMore("q", "votes", 80))
        assertNull(page.more)
    }

    @Test
    fun rowsLeftOutStillCountTowardsAFullPage() {
        // A full page with a dead station in it is still full: the directory sent forty rows.
        val dead = """{"stationuuid":"dead","name":"Dead","url_resolved":"https://x/dead","lastcheckok":0}"""
        val json = "[" + dead + "," + stations(RadioBrowser.LIMIT - 1).removePrefix("[")
        val page = RadioBrowser.parsePage(json, RadioMore("q", "votes", 40))
        assertEquals(RadioBrowser.LIMIT - 1, page.channels.size)
        assertEquals(80, page.more?.offset)
    }

    @Test
    fun garbageIsTheEnd() {
        val page = RadioBrowser.parsePage("<html>", RadioMore("q", "votes", 0))
        assertTrue(page.channels.isEmpty())
        assertNull(page.more)
    }

    @Test
    fun thePageAddressCarriesTheOffset() {
        val path = RadioBrowser.pagePath(RadioMore("countrycode=DE", "clickcount", 120))
        assertEquals(
            "stations/search?countrycode=DE&hidebroken=true&order=clickcount&reverse=true&limit=40&offset=120",
            path,
        )
    }

    @Test
    fun aFurtherPageDoesNotRepeatAStation() {
        val first = RadioBrowser.parseStations(stations(3))
        val next = RadioBrowser.parseStations(stations(3, from = 2))
        assertEquals(listOf("RB:s-0", "RB:s-1", "RB:s-2", "RB:s-3", "RB:s-4"), RadioBrowser.append(first, next).map { it.id })
    }

    @Test
    fun countriesAreReadWithTheirCodesFullestFirst() {
        val json = """[
          {"name":"Nowhereland","iso_3166_1":"NW","stationcount":12},
          {"name":"Elsewhere","iso_3166_1":"EW","stationcount":340},
          {"name":"","iso_3166_1":"XX","stationcount":5},
          {"name":"Emptyland","iso_3166_1":"EM","stationcount":0}
        ]"""
        val out = RadioBrowser.parseFacets(RadioFacetKind.COUNTRY, json)
        assertEquals(listOf("Elsewhere", "Nowhereland"), out.map { it.name })
        assertEquals("EW", out[0].code)
        assertEquals(340, out[0].stationCount)
    }

    @Test
    fun aGenreListedTwiceIsKeptOnceWithTheLargerCount() {
        val json = """[
          {"name":"jazz","stationcount":900},
          {"name":"Jazz","stationcount":40},
          {"name":"news","stationcount":1200}
        ]"""
        val out = RadioBrowser.parseFacets(RadioFacetKind.GENRE, json)
        assertEquals(listOf("news" to 1200, "jazz" to 900), out.map { it.name to it.stationCount })
    }

    @Test
    fun garbageFacetsAreEmpty() {
        assertTrue(RadioBrowser.parseFacets(RadioFacetKind.LANGUAGE, "{}").isEmpty())
    }

    @Test
    fun eachFacetAsksForItsOwnStationsExactly() {
        assertEquals("countrycode=DE", RadioBrowser.facetQuery(RadioFacet(RadioFacetKind.COUNTRY, "Germany", "DE", 1)))
        assertEquals(
            "country=Kosovo+Republic&countryExact=true",
            RadioBrowser.facetQuery(RadioFacet(RadioFacetKind.COUNTRY, "Kosovo Republic", "", 1)),
        )
        assertEquals(
            "language=brazilian+portuguese&languageExact=true",
            RadioBrowser.facetQuery(RadioFacet(RadioFacetKind.LANGUAGE, "brazilian portuguese", "brazilian portuguese", 1)),
        )
        assertEquals("tag=r%26b&tagExact=true", RadioBrowser.facetQuery(RadioFacet(RadioFacetKind.GENRE, "r&b", "r&b", 1)))
    }

    @Test
    fun theListsAreAskedForFullestFirst() {
        assertEquals("countries?order=stationcount&reverse=true&hidebroken=true", RadioBrowser.facetPath(RadioFacetKind.COUNTRY))
        assertEquals(
            "tags?order=stationcount&reverse=true&hidebroken=true&limit=${RadioBrowser.TAG_LIMIT}",
            RadioBrowser.facetPath(RadioFacetKind.GENRE),
        )
    }
}
