package com.wanderwildwood.jimeikin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserTest {

    // A recorded-shaped response with made-up stations.
    private val json = """
    [
      {"stationuuid":"aaaa-1","name":"\tHarbour Jazz ","url":"http://example.org/a.m3u","url_resolved":"https://stream.example.org/harbour","state":"Oregon","country":"Nowhereland","lastcheckok":1,"hls":0},
      {"stationuuid":"aaaa-2","name":"Dead Air","url_resolved":"https://stream.example.org/dead","country":"Nowhereland","lastcheckok":0},
      {"stationuuid":"aaaa-3","name":"No Stream","url_resolved":"","country":"Nowhereland","lastcheckok":1},
      {"stationuuid":"aaaa-4","name":"Odd Scheme","url_resolved":"rtsp://example.org/x","lastcheckok":1},
      {"stationuuid":"aaaa-1","name":"Harbour Jazz again","url_resolved":"https://stream.example.org/harbour2","lastcheckok":1},
      {"stationuuid":"aaaa-5","name":"Hill Radio","url_resolved":"http://stream.example.org/hill","state":"","country":"Elsewhere","lastcheckok":1}
    ]
    """

    @Test
    fun mapsUsableStationsOnly() {
        val out = RadioBrowser.parseStations(json)
        assertEquals(listOf("RB:aaaa-1", "RB:aaaa-5"), out.map { it.id })
        assertEquals("Harbour Jazz", out[0].title)
        assertEquals("https://stream.example.org/harbour", out[0].streamUrl)
        assertEquals("Oregon", out[0].place)
        assertEquals("Elsewhere", out[1].country)
    }

    @Test
    fun garbageIsEmpty() {
        assertTrue(RadioBrowser.parseStations("<html>").isEmpty())
        assertTrue(RadioBrowser.parseStations("{}").isEmpty())
    }

    private val germany = RadioFacet(RadioFacetKind.COUNTRY, "Germany", "DE", 900)
    private val states = """
    [
      {"name":"Berlin","country":"Germany","countrycode":"DE","stationcount":321},
      {"name":"Bayern","country":"Germany","countrycode":"DE","stationcount":745},
      {"name":"Bayern","country":"Germany","countrycode":"DE","stationcount":3},
      {"name":"","country":"Germany","countrycode":"DE","stationcount":9},
      {"name":"Empty","country":"Germany","countrycode":"DE","stationcount":0},
      {"name":"Somewhere","country":"Austria","countrycode":"AT","stationcount":50}
    ]
    """

    @Test
    fun regionsAreThisCountrysOwnAndFullestFirst() {
        val out = RadioBrowser.parseRegions(germany, states)
        assertEquals(listOf("Bayern", "Berlin"), out.map { it.name })
        assertEquals(745, out[0].stationCount)
    }

    @Test
    fun aRegionIsMatchedExactlyAndAWholeCountryHasNoState() {
        val berlin = RadioRegion(germany, "Berlin", 321)
        assertEquals("countrycode=DE&state=Berlin&stateExact=true", RadioBrowser.regionQuery(berlin))
        assertEquals("countrycode=DE", RadioBrowser.regionQuery(RadioRegion(germany, "", 900)))
    }

    @Test
    fun aPointBecomesAGeoQueryInMetres() {
        assertEquals("geo_lat=52.5000&geo_long=13.4000&geo_distance=50000", RadioBrowser.geoQuery(52.5, 13.4, 50))
    }

    @Test
    fun aFullPageHasAnotherAfterIt() {
        val row = """{"stationuuid":"u%d","name":"S%d","url_resolved":"https://s.example/%d","lastcheckok":1}"""
        val full = (1..RadioBrowser.LIMIT).joinToString(",", "[", "]") { row.format(it, it, it) }
        val asked = RadioMore("tag=jazz", "votes", 0)
        assertEquals(RadioBrowser.LIMIT, RadioBrowser.parsePage(full, asked).more?.offset)
        assertNull(RadioBrowser.parsePage(json, asked).more)
    }
}
