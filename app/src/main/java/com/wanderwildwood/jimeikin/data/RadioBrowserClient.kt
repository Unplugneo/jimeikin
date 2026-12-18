package com.wanderwildwood.jimeikin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

/** The three ways into Radio Browser's directory, and the list each is read from. */
enum class RadioFacetKind(val path: String) { COUNTRY("countries"), LANGUAGE("languages"), GENRE("tags") }

/** One country, language or genre, and how many working stations it has. */
data class RadioFacet(val kind: RadioFacetKind, val name: String, val code: String, val stationCount: Int)

/** Where the next page of a Radio Browser list starts: the same question, further on. */
data class RadioMore(val query: String, val order: String, val offset: Int)

/** One page of stations, and the next page if this one came back full. */
data class RadioStationPage(val channels: List<RadioChannel>, val more: RadioMore?)

/**
 * Radio Browser (radio-browser.info), a community directory of stations, as a second source
 * behind radio.garden, and a second way in: by country, language or genre, where
 * radio.garden only knows places.
 *
 * As a search it is asked only when radio.garden errors or finds nothing. A station found here is kept the
 * same way as any other: the `url_resolved` address is stored as the stream, so a kept station
 * depends on neither directory afterwards.
 *
 * Servers are named in a fixed list and tried in turn. The documented way of finding them is a
 * DNS lookup, which does not work on every network, so it is not used. The "count a click" call
 * is not made: it would tell a third party what was played.
 */
object RadioBrowser {

    /** Checked live on 2026-11-01 (de1 and de2 answered; fi1, nl1 and at1 did not). */
    val MIRRORS = listOf(
        "de1.api.radio-browser.info",
        "de2.api.radio-browser.info",
        "all.api.radio-browser.info",
    )

    /** One page of stations. The next is fetched only when the reader asks for more. */
    const val LIMIT = 40

    /** Genres are tags anyone can add, so there are thousands; the most used are enough. */
    const val TAG_LIMIT = 300

    private const val BY_VOTES = "votes"
    private const val BY_CLICKS = "clickcount"

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** The user agent names the app and its version, as their guidance asks. */
    @Volatile
    var userAgent: String = "MusicBox/" + com.wanderwildwood.jimeikin.BuildConfig.VERSION_NAME

    /** First mirror that answers with a list wins; null if none does. */
    private fun get(path: String): String? {
        for (host in MIRRORS) {
            try {
                val request = Request.Builder()
                    .url("https://$host/json/$path")
                    .header("User-Agent", userAgent)
                    .build()
                http.newCall(request).execute().use { response ->
                    if (response.isSuccessful) response.body?.string()?.let { return it }
                }
            } catch (e: Exception) {
                android.util.Log.w("RadioBrowser", "$host failed", e)
            }
        }
        return null
    }

    private fun enc(s: String) = java.net.URLEncoder.encode(s.trim(), "UTF-8")

    /** The address of one page of stations, [offset] rows in. */
    fun pagePath(more: RadioMore): String =
        "stations/search?${more.query}&hidebroken=true&order=${more.order}&reverse=true&limit=$LIMIT&offset=${more.offset}"

    // A page that could not be fetched keeps its place, so "More stations" can be pressed again.
    private fun page(more: RadioMore): RadioStationPage {
        val body = get(pagePath(more)) ?: return RadioStationPage(emptyList(), more)
        return parsePage(body, more)
    }

    private val noPage = RadioStationPage(emptyList(), null)

    private fun searchByName(name: String): RadioStationPage =
        if (name.trim().length < 2) noPage else page(RadioMore("name=${enc(name)}", BY_VOTES, 0))

    private fun searchByTag(tag: String): RadioStationPage =
        if (tag.trim().length < 2) noPage else page(RadioMore("tag=${enc(tag)}", BY_VOTES, 0))

    /** A country's full name ("Germany") or its two-letter code ("DE"). */
    private fun searchByCountry(country: String): RadioStationPage {
        val c = country.trim()
        return when {
            c.length == 2 -> page(RadioMore("countrycode=${enc(c)}", BY_VOTES, 0))
            c.length > 2 -> page(RadioMore("country=${enc(c)}&countryExact=true", BY_VOTES, 0))
            else -> noPage
        }
    }

    /** What was typed, tried as a name, then a tag, then a country. */
    suspend fun search(query: String): RadioSearchResults = withContext(Dispatchers.IO) {
        val found = listOf(::searchByName, ::searchByTag, ::searchByCountry)
            .asSequence()
            .map { it(query) }
            .firstOrNull { it.channels.isNotEmpty() }
            ?: noPage
        RadioSearchResults(emptyList(), found.channels, found.more)
    }

    /** The next page of a list already showing. */
    suspend fun more(more: RadioMore): RadioStationPage = withContext(Dispatchers.IO) { page(more) }

    /** Every country, language or genre with a working station, the fullest first. */
    suspend fun facets(kind: RadioFacetKind): List<RadioFacet> = withContext(Dispatchers.IO) {
        get(facetPath(kind))?.let { parseFacets(kind, it) } ?: emptyList()
    }

    /** The first page of a country's, language's or genre's stations, the most listened to first. */
    suspend fun stationsFor(facet: RadioFacet): RadioStationPage = withContext(Dispatchers.IO) {
        page(RadioMore(facetQuery(facet), BY_CLICKS, 0))
    }

    fun facetPath(kind: RadioFacetKind): String =
        "${kind.path}?order=stationcount&reverse=true&hidebroken=true" +
            if (kind == RadioFacetKind.GENRE) "&limit=$TAG_LIMIT" else ""

    /** The station search that lists one facet's stations, matched exactly. */
    fun facetQuery(facet: RadioFacet): String = when (facet.kind) {
        RadioFacetKind.COUNTRY ->
            if (facet.code.length == 2) "countrycode=${enc(facet.code)}"
            else "country=${enc(facet.name)}&countryExact=true"
        RadioFacetKind.LANGUAGE -> "language=${enc(facet.name)}&languageExact=true"
        RadioFacetKind.GENRE -> "tag=${enc(facet.name)}&tagExact=true"
    }

    /**
     * Radio Browser's countries, languages or tags. Empty names and empty ones are left out, a
     * name listed twice (tags differ only in case) is kept once with its larger count, and the
     * fullest come first.
     */
    fun parseFacets(kind: RadioFacetKind, json: String): List<RadioFacet> {
        val array = try { JSONArray(json) } catch (e: Exception) { return emptyList() }
        val byKey = LinkedHashMap<String, RadioFacet>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            val count = o.optInt("stationcount", 0)
            if (name.isEmpty() || count <= 0) continue
            val code = if (kind == RadioFacetKind.COUNTRY) o.optString("iso_3166_1").trim() else name
            val facet = RadioFacet(kind, name, code, count)
            val key = name.lowercase()
            val had = byKey[key]
            if (had == null || had.stationCount < count) byKey[key] = facet
        }
        return byKey.values.sortedByDescending { it.stationCount }
    }

    /**
     * One page of stations. A page that came back full (counted before unusable rows are left
     * out) may have another after it; a short one is the end.
     */
    fun parsePage(json: String, asked: RadioMore): RadioStationPage {
        val rows = try { JSONArray(json).length() } catch (e: Exception) { 0 }
        val more = if (rows >= LIMIT) asked.copy(offset = asked.offset + rows) else null
        return RadioStationPage(parseStations(json), more)
    }

    /** A further page added under what is showing; a station already listed is not listed twice. */
    fun append(showing: List<RadioChannel>, next: List<RadioChannel>): List<RadioChannel> {
        val ids = showing.mapTo(HashSet()) { it.id }
        return showing + next.filter { ids.add(it.id) }
    }

    /** Maps Radio Browser's JSON array to the station model; unusable rows are left out. */
    fun parseStations(json: String): List<RadioChannel> {
        val array = try { JSONArray(json) } catch (e: Exception) { return emptyList() }
        val seen = HashSet<String>()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val uuid = o.optString("stationuuid").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val stream = o.optString("url_resolved").trim()
            if (!(stream.startsWith("http://") || stream.startsWith("https://"))) return@mapNotNull null
            if (o.has("lastcheckok") && o.optInt("lastcheckok", 1) == 0) return@mapNotNull null
            val title = o.optString("name").trim().ifBlank { return@mapNotNull null }
            if (!seen.add(uuid)) return@mapNotNull null
            RadioChannel(
                id = "RB:$uuid",
                title = title,
                place = o.optString("state").trim(),
                country = o.optString("country").trim(),
                streamUrl = stream,
            )
        }
    }

    /**
     * radio.garden first; Radio Browser only when it comes back empty or throws. Kept apart from
     * the two clients so the order can be tested without a network.
     */
    suspend fun searchWithFallback(
        query: String,
        primary: suspend (String) -> RadioSearchResults,
        fallback: suspend (String) -> RadioSearchResults,
    ): RadioSearchResults {
        val first = try { primary(query) } catch (e: Exception) { null }
        if (first != null && (first.channels.isNotEmpty() || first.places.isNotEmpty())) return first
        return try { fallback(query) } catch (e: Exception) { first ?: RadioSearchResults(emptyList(), emptyList()) }
    }
}
