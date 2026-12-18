package com.wanderwildwood.jimeikin.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.jimeikin.R
import com.wanderwildwood.jimeikin.data.ArtistNames
import com.wanderwildwood.jimeikin.data.RadioAddress
import com.wanderwildwood.jimeikin.data.RadioChannel
import com.wanderwildwood.jimeikin.data.RadioBrowser
import com.wanderwildwood.jimeikin.data.RadioFacet
import com.wanderwildwood.jimeikin.data.RadioFacetKind
import com.wanderwildwood.jimeikin.data.RadioMore
import com.wanderwildwood.jimeikin.data.RadioGarden
import com.wanderwildwood.jimeikin.data.RadioPlace
import com.wanderwildwood.jimeikin.data.RadioSearchResults
import com.wanderwildwood.jimeikin.data.RadioStationEntity
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Two radios, which are not the same thing.
 *
 * **FM** is the phone's own tuner, and this screen does one thing with it: opens it. It used to
 * drive it from here - press play through an accessibility service, read the frequency out of a
 * notification, offer up and down - and every part of that was a worse version of the tuner the
 * phone already has. The tuner shows the frequency, holds the presets, and scans; a remote
 * control for it that could not show what it was tuned to was not worth the two permissions it
 * cost. So the row opens the tuner and gets out of the way.
 *
 * **Stations** are on the internet, and they are what a phone with a network can do that a
 * tuner cannot: hear somewhere else. They come from radio.garden, browsed the way that site is
 * worth browsing - by place - and kept by name once found.
 */
@Composable
fun RadioScreen(
    searchOpen: Boolean,
    onSearchOpenChange: (Boolean) -> Unit,
    keptStations: List<RadioStationEntity>,
    onPlayStation: (RadioStationEntity) -> Unit,
    onPlayChannel: (RadioChannel) -> Unit,
    onKeepStation: (RadioChannel) -> Unit,
    onForgetStation: (RadioStationEntity) -> Unit,
    onKeepAddressStation: (name: String, streamUrl: String) -> Unit,
    onPausePlayback: () -> Unit,
    isAppPlaying: Boolean,
    /** Puts a favourite in a folder ("" takes it out of any). */
    onMoveStation: (RadioStationEntity, String) -> Unit = { _, _ -> },
    onRenameFolder: (from: String, to: String) -> Unit = { _, _ -> },
    /** A pull down on the favourites syncs them with the music server; null without one. */
    onPullAtTop: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Asked once. On a phone with no tuner the row is simply not there, rather than being there
    // and doing nothing.
    val tunerPackage = remember { findRadioPackage(context) }

    var browsingCountry by remember { mutableStateOf<String?>(null) }
    var browsingPlace by remember { mutableStateOf<RadioPlace?>(null) }
    var countries by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }
    var placesHere by remember { mutableStateOf<List<RadioPlace>>(emptyList()) }
    var channelsHere by remember { mutableStateOf<List<RadioChannel>>(emptyList()) }
    var allPlaces by remember { mutableStateOf<List<RadioPlace>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var browsing by remember { mutableStateOf(false) }
    var addingByAddress by remember { mutableStateOf(false) }

    // Radio Browser's directory, the second way in: a page of three (country, language, genre),
    // the list of one of them, and one country's, language's or genre's stations. Each list is
    // read once a visit; the stations come forty at a time, the next forty on asking.
    var directoryOpen by remember { mutableStateOf(false) }
    var directoryKind by remember { mutableStateOf<RadioFacetKind?>(null) }
    var directoryFacet by remember { mutableStateOf<RadioFacet?>(null) }
    var facetsByKind by remember { mutableStateOf<Map<RadioFacetKind, List<RadioFacet>>>(emptyMap()) }
    var directoryChannels by remember { mutableStateOf<List<RadioChannel>>(emptyList()) }
    var directoryMore by remember { mutableStateOf<RadioMore?>(null) }
    var loadingMore by remember { mutableStateOf(false) }

    // Favourites in folders: the folder open, the favourite whose hold asked where it goes, and
    // the folder whose hold asked for a new name. Each is a page of its own, as Add by address is.
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var holding by remember { mutableStateOf<RadioStationEntity?>(null) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }

    // One box per level, cleared on the way in. Two hundred and twenty-seven countries and, in
    // France alone, over a thousand towns: a list that can only be paged through is a list you
    // give up on.
    var query by remember { mutableStateOf("") }

    // What the magnifying glass in the top bar asks radio.garden. Unlike the filter on a list,
    // which narrows what is already on screen, this reaches the two things a list cannot hold:
    // every station's name, and a town whose country you would otherwise have to think of
    // first. A postcode is answered differently again - see [RadioGarden.nearest].
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(RadioSearchResults(emptyList(), emptyList())) }
    var nearbyPlaces by remember { mutableStateOf<List<RadioPlace>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchedFor by remember { mutableStateOf("") }

    BackHandler(enabled = browsing || searchOpen || addingByAddress || holding != null || renaming != null || openFolder != null || directoryOpen) {
        when {
            holding != null -> holding = null
            renaming != null -> renaming = null
            addingByAddress -> addingByAddress = false
            browsingPlace != null -> browsingPlace = null
            browsingCountry != null && !searchOpen -> browsingCountry = null
            searchOpen -> onSearchOpenChange(false)
            browsing -> browsing = false
            directoryFacet != null -> directoryFacet = null
            directoryKind != null -> directoryKind = null
            directoryOpen -> directoryOpen = false
            else -> openFolder = null
        }
    }

    // A folder that has emptied is gone, so its page closes.
    if (openFolder != null && keptStations.none { it.folder == openFolder }) openFolder = null
    val folders = keptStations.map { it.folder }.filter { it.isNotBlank() }.distinct().sortedBy { it.lowercase() }

    holding?.let { station ->
        StationFolderPage(
            station = keptStations.firstOrNull { it.id == station.id } ?: station,
            folders = folders,
            onMove = { folder ->
                holding = null
                onMoveStation(station, folder)
            },
            onRemove = {
                holding = null
                onForgetStation(station)
            },
        )
        return
    }
    renaming?.let { folder ->
        RenameFolderPage(
            folder = folder,
            onRename = { to ->
                renaming = null
                if (openFolder == folder) openFolder = to
                onRenameFolder(folder, to)
            },
        )
        return
    }

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            searchQuery = ""
            searchedFor = ""
            searchResults = RadioSearchResults(emptyList(), emptyList())
            nearbyPlaces = emptyList()
        }
    }

    LaunchedEffect(browsing) {
        if (browsing && countries.isEmpty()) {
            loading = true
            countries = RadioGarden.countries()
            allPlaces = RadioGarden.places()
            loading = false
        }
        if (browsing) query = ""

    }

    LaunchedEffect(browsingCountry) {
        val country = browsingCountry
        query = ""
        if (country != null) {
            loading = true
            placesHere = RadioGarden.placesIn(country)
            loading = false
        }
    }

    LaunchedEffect(browsingPlace) {
        val place = browsingPlace
        if (place != null) {
            loading = true
            channelsHere = RadioGarden.channelsIn(place)
            loading = false
        }
    }

    LaunchedEffect(directoryKind) {
        val kind = directoryKind
        query = ""
        if (kind != null && facetsByKind[kind].isNullOrEmpty()) {
            loading = true
            facetsByKind = facetsByKind + (kind to RadioBrowser.facets(kind))
            loading = false
        }
    }

    LaunchedEffect(directoryFacet) {
        val facet = directoryFacet
        if (facet != null) {
            loading = true
            val page = RadioBrowser.stationsFor(facet)
            directoryChannels = page.channels
            directoryMore = page.more
            loading = false
        }
    }

    if (loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextMMD(stringResource(R.string.player_radio_reading_list), style = MaterialTheme.typography.titleSmall)
        }
        return
    }

    if (searchOpen && browsingPlace == null) {
        RadioSearch(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onSubmit = {
                val asked = searchQuery.trim()
                if (asked.length >= 2) {
                    scope.launch {
                        searching = true
                        searchedFor = asked
                        nearbyPlaces = RadioGarden.locatePostcode(asked)
                            ?.let { (lat, lon) -> RadioGarden.nearest(lat, lon) }
                            ?: emptyList()
                        searchResults = if (nearbyPlaces.isEmpty()) {
                            // radio.garden first; Radio Browser only if it errs or finds nothing.
                            RadioBrowser.searchWithFallback(asked, RadioGarden::search, RadioBrowser::search)
                        } else {
                            RadioSearchResults(emptyList(), emptyList())
                        }
                        searching = false
                    }
                }
            },
            searching = searching,
            searchedFor = searchedFor,
            results = searchResults,
            nearby = nearbyPlaces,
            keptIds = keptStations.map { it.id }.toSet(),
            onPlay = { channel ->
                if (isAppPlaying) onPausePlayback()
                onPlayChannel(channel)
            },
            onToggleFavourite = { channel ->
                val already = keptStations.firstOrNull { it.id == channel.id }
                if (already != null) onForgetStation(already) else onKeepStation(channel)
            },
            onOpenPlace = { place -> browsingPlace = place },
            onMore = searchResults.more?.let { more ->
                {
                    if (!loadingMore) scope.launch {
                        loadingMore = true
                        val page = RadioBrowser.more(more)
                        searchResults = searchResults.copy(
                            channels = RadioBrowser.append(searchResults.channels, page.channels),
                            more = page.more,
                        )
                        loadingMore = false
                    }
                }
            },
            loadingMore = loadingMore,
        )
        return
    }

    if (addingByAddress) {
        AddByAddress(
            onKept = { name, stream ->
                addingByAddress = false
                onKeepAddressStation(name, stream)
            },
        )
        return
    }

    val playChannel = { channel: RadioChannel ->
        if (isAppPlaying) onPausePlayback()
        onPlayChannel(channel)
    }
    val toggleFavourite = { channel: RadioChannel ->
        val already = keptStations.firstOrNull { it.id == channel.id }
        if (already != null) onForgetStation(already) else onKeepStation(channel)
    }

    when {
        browsingPlace != null -> ChannelList(
            heading = browsingPlace!!.title,
            channels = channelsHere,
            keptIds = keptStations.map { it.id }.toSet(),
            onPlay = { channel ->
                if (isAppPlaying) onPausePlayback()
                onPlayChannel(channel)
            },
            onToggleFavourite = { channel ->
                val already = keptStations.firstOrNull { it.id == channel.id }
                if (already != null) onForgetStation(already) else onKeepStation(channel)
            },
        )

        browsingCountry != null -> RowList(
            heading = browsingCountry!!,
            query = query,
            onQueryChange = { query = it },
            hint = stringResource(R.string.player_radio_find_town),
            rows = placesHere
                .filter { it.title.matches(query) }
                .map { place ->
                    Row3(place.title, plural(place.stationCount)) { browsingPlace = place }
                },
        )

        browsing -> {
            val matchingCountries = countries.filter { it.first.matches(query) }
            // Typing a town's name on the country list finds the town. Nobody looking for
            // Reykjavík wants to be told to think of Iceland first.
            val matchingTowns = if (query.trim().length < 2) emptyList() else {
                allPlaces
                    .filter { it.stationCount > 0 && it.title.matches(query) }
                    .sortedByDescending { it.stationCount }
                    .take(40)
            }
            RowList(
                heading = stringResource(R.string.player_radio_everywhere),
                query = query,
                onQueryChange = { query = it },
                hint = stringResource(R.string.player_radio_find_country_or_town),
                rows = matchingCountries.map { (country, stations) ->
                    Row3(country, plural(stations)) { browsingCountry = country }
                } + matchingTowns.map { place ->
                    Row3(place.title, place.country + " • " + plural(place.stationCount)) {
                        browsingPlace = place
                    }
                },
            )
        }

        directoryFacet != null -> ChannelList(
            heading = directoryFacet!!.shownName(),
            channels = directoryChannels,
            keptIds = keptStations.map { it.id }.toSet(),
            onPlay = playChannel,
            onToggleFavourite = toggleFavourite,
            showWhere = true,
            onMore = directoryMore?.let { more ->
                {
                    if (!loadingMore) scope.launch {
                        loadingMore = true
                        val page = RadioBrowser.more(more)
                        directoryChannels = RadioBrowser.append(directoryChannels, page.channels)
                        directoryMore = page.more
                        loadingMore = false
                    }
                }
            },
            loadingMore = loadingMore,
        )

        directoryKind != null -> RowList(
            heading = stringResource(directoryKind!!.heading()),
            query = query,
            onQueryChange = { query = it },
            hint = stringResource(directoryKind!!.hint()),
            rows = facetsByKind[directoryKind!!].orEmpty()
                .filter { it.name.matches(query) }
                .map { facet -> Row3(facet.shownName(), plural(facet.stationCount)) { directoryFacet = facet } },
        )

        directoryOpen -> DirectoryHub(onPick = { directoryKind = it })

        else -> RadioHome(
            keptStations = keptStations,
            folders = folders,
            openFolder = openFolder,
            onOpenFolder = { openFolder = it },
            onHoldFolder = { renaming = it },
            onHoldStation = { holding = it },
            onPullAtTop = onPullAtTop,
            hasTuner = tunerPackage != null,
            onPlayStation = { station ->
                if (isAppPlaying) onPausePlayback()
                onPlayStation(station)
            },
            onBrowse = { browsing = true },
            onDirectory = { directoryOpen = true },
            onAddByAddress = { addingByAddress = true },
            onOpenTuner = {
                tunerPackage?.let { pkg ->
                    scope.launch {
                        if (isAppPlaying) onPausePlayback()
                        launchSystemRadioApp(context, pkg)
                    }
                }
            },
        )
    }
}

/**
 * A station: tap to hear it, hold to keep or drop it.
 *
 * Tapping used to mean "keep", which put a list of stations one tap away from a list you had
 * committed to and no taps away from hearing any of them - the wrong way round for a thing
 * whose whole point is that you do not know yet whether you like it. Holding is the deliberate
 * gesture, so holding is what changes the list. The same hold takes one back off it, here and
 * on the favourites at the top of the screen, so there is one rule to remember rather than two.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StationRow(
    title: String,
    subtitle: String?,
    isFavourite: Boolean,
    onPlay: () -> Unit,
    onToggleFavourite: () -> Unit,
    /** What holding does, said under the row; null for the usual add / remove line. */
    holdHint: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onPlay, onLongClick = onToggleFavourite)
            .padding(vertical = 10.dp),
    ) {
        TextMMD(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 2)
        if (subtitle != null) TextMMD(subtitle, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        TextMMD(
            text = holdHint
                ?: if (isFavourite) stringResource(R.string.player_radio_favorite_hold_to_remove) else stringResource(R.string.player_radio_hold_to_add),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun plural(count: Int) = pluralStringResource(R.plurals.player_radio_station_count, count, count)

private data class Row3(val title: String, val subtitle: String?, val onClick: () -> Unit)

/** Case and accents ignored, so "reykjavik" finds Reykjavík and "cote" finds Côte d'Ivoire. */
private fun String.matches(query: String): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    return ArtistNames.key(this).contains(ArtistNames.key(needle))
}

@Composable
private fun RowList(
    heading: String,
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    rows: List<Row3>,
) {
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            TextFieldMMD(
                modifier = Modifier.fillMaxWidth(),
                value = query,
                onValueChange = onQueryChange,
                label = { TextMMD(text = hint) },
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            TextMMD(heading, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (rows.isEmpty()) {
            item {
                Spacer(Modifier.height(24.dp))
                TextMMD(
                    text = stringResource(R.string.player_radio_nothing_by_that_name),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(rows.size) { index ->
            val row = rows[index]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { row.onClick() }
                    .padding(vertical = 10.dp),
            ) {
                TextMMD(row.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                if (row.subtitle != null) {
                    TextMMD(row.subtitle, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
            if (index != rows.lastIndex) DottedRule(start = 0.dp)
        }
    }
}

@Composable
private fun ChannelList(
    heading: String,
    channels: List<RadioChannel>,
    keptIds: Set<String>,
    onPlay: (RadioChannel) -> Unit,
    onToggleFavourite: (RadioChannel) -> Unit,
    /** Each station's town and country under its name: for lists that are not one town's. */
    showWhere: Boolean = false,
    /** Fetches the next page; null when there is none. */
    onMore: (() -> Unit)? = null,
    loadingMore: Boolean = false,
) {
    if (channels.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextMMD(stringResource(R.string.player_radio_no_stations_here), style = MaterialTheme.typography.titleSmall)
        }
        return
    }
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            TextMMD(heading, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 8.dp))
        }
        items(channels.size) { index ->
            val channel = channels[index]
            StationRow(
                title = channel.title,
                subtitle = if (showWhere) channel.where() else null,
                isFavourite = channel.id in keptIds,
                onPlay = { onPlay(channel) },
                onToggleFavourite = { onToggleFavourite(channel) },
            )
            if (index != channels.lastIndex || onMore != null) DottedRule(start = 0.dp)
        }
        if (onMore != null) item { MoreStationsRow(loadingMore, onMore) }
    }
}

private fun RadioChannel.where(): String? =
    listOf(place, country).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { null }

/**
 * The end of a page of Radio Browser stations that came back full. The PagedColumn has no
 * hook for reaching its end, and fetching on arrival would redraw a page the reader is still
 * reading, so the next forty come on a press and land under the last row.
 */
@Composable
private fun MoreStationsRow(loading: Boolean, onMore: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !loading) { onMore() }
            .padding(vertical = 10.dp),
    ) {
        TextMMD(
            stringResource(if (loading) R.string.player_radio_more_loading else R.string.player_radio_more),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
        )
        TextMMD(
            stringResource(R.string.player_radio_more_subtitle, RadioBrowser.LIMIT),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/** Languages and genres come lower-case from the directory; a list reads better capitalised. */
private fun RadioFacet.shownName(): String = name.replaceFirstChar { it.titlecase() }

private fun RadioFacetKind.heading(): Int = when (this) {
    RadioFacetKind.COUNTRY -> R.string.player_radio_countries
    RadioFacetKind.LANGUAGE -> R.string.player_radio_languages
    RadioFacetKind.GENRE -> R.string.player_radio_genres
}

private fun RadioFacetKind.hint(): Int = when (this) {
    RadioFacetKind.COUNTRY -> R.string.player_radio_find_country
    RadioFacetKind.LANGUAGE -> R.string.player_radio_find_language
    RadioFacetKind.GENRE -> R.string.player_radio_find_genre
}

/**
 * Radio Browser's three ways in. radio.garden's places answer "where"; these answer what a
 * place cannot: a language heard anywhere, or a kind of music.
 */
@Composable
private fun DirectoryHub(onPick: (RadioFacetKind) -> Unit) {
    val ways = listOf(
        Triple(RadioFacetKind.COUNTRY, R.string.player_radio_countries, R.string.player_radio_countries_subtitle),
        Triple(RadioFacetKind.LANGUAGE, R.string.player_radio_languages, R.string.player_radio_languages_subtitle),
        Triple(RadioFacetKind.GENRE, R.string.player_radio_genres, R.string.player_radio_genres_subtitle),
    )
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            TextMMD(
                stringResource(R.string.player_radio_directory),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(ways.size) { index ->
            val (kind, title, subtitle) = ways[index]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(kind) }
                    .padding(vertical = 10.dp),
            ) {
                TextMMD(stringResource(title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                TextMMD(stringResource(subtitle), style = MaterialTheme.typography.labelSmall)
            }
            if (index != ways.lastIndex) DottedRule(start = 0.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RadioHome(
    keptStations: List<RadioStationEntity>,
    folders: List<String>,
    openFolder: String?,
    onOpenFolder: (String) -> Unit,
    onHoldFolder: (String) -> Unit,
    onHoldStation: (RadioStationEntity) -> Unit,
    hasTuner: Boolean,
    onPlayStation: (RadioStationEntity) -> Unit,
    onBrowse: () -> Unit,
    onDirectory: () -> Unit,
    onAddByAddress: () -> Unit,
    onOpenTuner: () -> Unit,
    onPullAtTop: (() -> Unit)? = null,
) {
    if (openFolder != null) {
        FolderStations(
            folder = openFolder,
            stations = keptStations.filter { it.folder == openFolder },
            onPlayStation = onPlayStation,
            onHoldStation = onHoldStation,
            onHoldFolder = { onHoldFolder(openFolder) },
        )
        return
    }
    // Folders first, by name, then the favourites in none.
    val loose = keptStations.filter { it.folder.isBlank() }
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        onPullAtTop = onPullAtTop,
    ) {
        // The two ways in stay at the top. They were under the favourites, which was fine with
        // three of them and would not have been with thirty: the doors would have walked off
        // the bottom of the screen as the list grew, and the list is meant to grow.
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onBrowse() }
                    .padding(vertical = 10.dp),
            ) {
                TextMMD(stringResource(R.string.player_radio_by_place), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                TextMMD(stringResource(R.string.player_radio_by_place_subtitle), style = MaterialTheme.typography.labelSmall)
            }
            DottedRule(start = 0.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDirectory() }
                    .padding(vertical = 10.dp),
            ) {
                TextMMD(stringResource(R.string.player_radio_by_kind), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                TextMMD(stringResource(R.string.player_radio_by_kind_subtitle), style = MaterialTheme.typography.labelSmall)
            }
            DottedRule(start = 0.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAddByAddress() }
                    .padding(vertical = 10.dp),
            ) {
                TextMMD(stringResource(R.string.player_radio_by_address), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                TextMMD(stringResource(R.string.player_radio_by_address_subtitle), style = MaterialTheme.typography.labelSmall)
            }
            if (hasTuner) {
                DottedRule(start = 0.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTuner() }
                        .padding(vertical = 10.dp),
                ) {
                    TextMMD(stringResource(R.string.player_radio_fm), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    TextMMD(stringResource(R.string.player_radio_fm_subtitle), style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDividerMMD(thickness = 2.dp)
            Spacer(Modifier.height(12.dp))
            TextMMD(
                text = if (keptStations.isEmpty()) stringResource(R.string.player_radio_no_favorites) else stringResource(R.string.player_radio_favorites),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            if (keptStations.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                TextMMD(
                    text = stringResource(R.string.player_radio_favorites_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        items(folders.size) { index ->
            val folder = folders[index]
            FolderRow(
                name = folder,
                count = keptStations.count { it.folder == folder },
                onOpen = { onOpenFolder(folder) },
                onHold = { onHoldFolder(folder) },
            )
            if (index != folders.lastIndex || loose.isNotEmpty()) DottedRule(start = 0.dp)
        }

        items(loose.size) { index ->
            val station = loose[index]
            FavouriteRow(station, onPlay = { onPlayStation(station) }, onHold = { onHoldStation(station) })
            if (index != loose.lastIndex) DottedRule(start = 0.dp)
        }
    }
}

/** A favourite: tap to hear it, hold to put it in a folder or take it off the list. */
@Composable
private fun FavouriteRow(station: RadioStationEntity, onPlay: () -> Unit, onHold: () -> Unit) {
    StationRow(
        title = station.title,
        subtitle = listOf(station.place, station.country).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { null },
        isFavourite = true,
        onPlay = onPlay,
        onToggleFavourite = onHold,
        holdHint = stringResource(R.string.player_radio_favorite_hold_for_folder),
    )
}

/** A folder of favourites: tap to open it, hold to rename it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderRow(name: String, count: Int, onOpen: () -> Unit, onHold: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = onHold)
            .padding(vertical = 10.dp),
    ) {
        TextMMD(
            stringResource(R.string.player_radio_folder_row, name),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
        )
        TextMMD(plural(count), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** One folder open: its name at the head (hold it to rename), its stations under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderStations(
    folder: String,
    stations: List<RadioStationEntity>,
    onPlayStation: (RadioStationEntity) -> Unit,
    onHoldStation: (RadioStationEntity) -> Unit,
    onHoldFolder: () -> Unit,
) {
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = {}, onLongClick = onHoldFolder)
                    .padding(vertical = 10.dp),
            ) {
                TextMMD(folder, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                TextMMD(stringResource(R.string.player_radio_folder_hold_to_rename), style = MaterialTheme.typography.labelSmall)
            }
            HorizontalDividerMMD(thickness = 2.dp)
        }
        items(stations.size) { index ->
            val station = stations[index]
            FavouriteRow(station, onPlay = { onPlayStation(station) }, onHold = { onHoldStation(station) })
            if (index != stations.lastIndex) DottedRule(start = 0.dp)
        }
    }
}

/**
 * Where a held favourite goes: one of the folders (its own filled), none, a new folder by name,
 * or off the list. One tap does it and the page closes.
 */
@Composable
private fun StationFolderPage(
    station: RadioStationEntity,
    folders: List<String>,
    onMove: (String) -> Unit,
    onRemove: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val make = { newName.trim().takeIf { it.isNotEmpty() }?.let { focus.clearFocus(); onMove(it) } }
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            TextMMD(station.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            Spacer(Modifier.height(12.dp))
            TextMMD(stringResource(R.string.player_radio_folder_put_in), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(4.dp))
        }
        item {
            HouseButton(
                label = stringResource(R.string.player_radio_folder_none),
                onClick = { onMove("") },
                on = station.folder.isBlank(),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
        }
        items(folders.size) { index ->
            val folder = folders[index]
            HouseButton(
                label = folder,
                onClick = { onMove(folder) },
                on = station.folder == folder,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
        }
        item {
            Spacer(Modifier.height(12.dp))
            TextFieldMMD(
                modifier = Modifier.fillMaxWidth(),
                value = newName,
                onValueChange = { newName = it },
                label = { TextMMD(text = stringResource(R.string.player_radio_folder_new_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { make() }),
            )
            Spacer(Modifier.height(8.dp))
            HouseButton(
                label = stringResource(R.string.player_radio_folder_new),
                onClick = { make() },
                enabled = newName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Spacer(Modifier.height(16.dp))
            HorizontalDividerMMD(thickness = 2.dp)
            Spacer(Modifier.height(12.dp))
            HouseButton(
                label = stringResource(R.string.player_radio_remove_favorite),
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** A folder's new name. Renaming onto a folder that exists puts the two together. */
@Composable
private fun RenameFolderPage(folder: String, onRename: (String) -> Unit) {
    var name by remember { mutableStateOf(folder) }
    val focus = LocalFocusManager.current
    val done = { name.trim().takeIf { it.isNotEmpty() }?.let { focus.clearFocus(); onRename(it) } }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextFieldMMD(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = { name = it },
            label = { TextMMD(text = stringResource(R.string.player_radio_folder_rename_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { done() }),
        )
        Spacer(Modifier.height(12.dp))
        HouseButton(
            label = stringResource(R.string.player_radio_folder_rename),
            onClick = { done() },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * A station radio.garden does not list, added by its stream's address and a name for it.
 *
 * The button checks before it keeps: the address is followed through any playlist file to the
 * stream and the stream is played, silently, until it is ready to sound - see [RadioAddress].
 * Only then is it kept, beside the stations kept from radio.garden and played the same way.
 * Anything short of that is said plainly and nothing is kept.
 */
@Composable
private fun AddByAddress(onKept: (name: String, streamUrl: String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var address by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Int?>(null) }
    val focus = LocalFocusManager.current
    val check = {
        if (address.isNotBlank() && name.isNotBlank() && !checking) scope.launch {
            checking = true
            problem = null
            when (val outcome = RadioAddress.check(context, address)) {
                is RadioAddress.Outcome.Plays -> onKept(name.trim(), outcome.streamUrl)
                RadioAddress.Outcome.NotAnAddress -> problem = R.string.player_radio_address_not_an_address
                RadioAddress.Outcome.Unreachable -> problem = R.string.player_radio_address_unreachable
                RadioAddress.Outcome.EmptyPlaylist -> problem = R.string.player_radio_address_empty_playlist
                RadioAddress.Outcome.DoesNotPlay -> problem = R.string.player_radio_address_does_not_play
            }
            checking = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        TextFieldMMD(
            modifier = Modifier.fillMaxWidth(),
            value = address,
            onValueChange = { address = it; problem = null },
            label = { TextMMD(text = stringResource(R.string.player_radio_address_label)) },
            placeholder = { TextMMD(text = "https://") },
            singleLine = true,
            readOnly = checking,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(12.dp))
        TextFieldMMD(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = { name = it },
            label = { TextMMD(text = stringResource(R.string.player_radio_address_name_label)) },
            singleLine = true,
            readOnly = checking,
            // Done on the keyboard is the button under it; the keyboard goes so its answer shows.
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); check() }),
        )
        Spacer(Modifier.height(20.dp))
        ButtonMMD(
            onClick = { check() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextMMD(
                text = stringResource(if (checking) R.string.player_radio_address_checking else R.string.player_radio_address_check),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        problem?.let {
            Spacer(Modifier.height(16.dp))
            TextMMD(text = stringResource(it), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        if (com.wanderwildwood.jimeikin.data.PlainHttp.onOpenNetwork(address)) {
            Spacer(Modifier.height(16.dp))
            TextMMD(text = stringResource(R.string.player_radio_address_plain), style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(24.dp))
        TextMMD(text = stringResource(R.string.player_radio_address_note), style = MaterialTheme.typography.labelSmall)
    }
}

private fun findRadioPackage(context: Context): String? {
    val candidates = listOf("com.android.fmradio", "com.mediatek.fmradio", "com.caf.fmradio")
    return candidates.firstOrNull {
        context.packageManager.getLaunchIntentForPackage(it) != null
    }
}

private fun launchSystemRadioApp(context: Context, packageName: String) {
    try {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) context.startActivity(intent)
    } catch (e: Exception) {
        android.util.Log.w("RadioScreen", "could not open the tuner", e)
    }
}

/**
 * The search behind the magnifying glass: station names, towns, and postcodes.
 *
 * Three questions with one box, because they are the same question asked three ways. A name is
 * put to radio.garden's own index, which knows every station's title and every town's; a
 * postcode is turned into a point and answered with the towns nearest it, which is what
 * somebody typing a postcode means and what no amount of name matching would give them.
 */
@Composable
private fun RadioSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    searching: Boolean,
    searchedFor: String,
    results: RadioSearchResults,
    nearby: List<RadioPlace>,
    keptIds: Set<String>,
    onPlay: (RadioChannel) -> Unit,
    onToggleFavourite: (RadioChannel) -> Unit,
    onOpenPlace: (RadioPlace) -> Unit,
    /** The next page of Radio Browser's answer; null when there is none (or radio.garden answered). */
    onMore: (() -> Unit)? = null,
    loadingMore: Boolean = false,
) {
    PagedColumnMMD(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            TextFieldMMD(
                modifier = Modifier.fillMaxWidth(),
                value = query,
                onValueChange = onQueryChange,
                label = { TextMMD(text = stringResource(R.string.player_radio_search_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            )
            Spacer(Modifier.height(12.dp))
        }

        if (searching) {
            item {
                TextMMD(stringResource(R.string.player_radio_searching), style = MaterialTheme.typography.titleSmall)
            }
            return@PagedColumnMMD
        }

        if (nearby.isNotEmpty()) {
            item {
                TextMMD(
                    text = stringResource(R.string.player_radio_near, searchedFor),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            items(nearby.size) { index ->
                val place = nearby[index]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlace(place) }
                        .padding(vertical = 10.dp),
                ) {
                    TextMMD(place.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    TextMMD(
                        text = place.country + " • " + plural(place.stationCount),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                if (index != nearby.lastIndex) DottedRule(start = 0.dp)
            }
            return@PagedColumnMMD
        }

        if (results.channels.isNotEmpty()) {
            item {
                TextMMD(stringResource(R.string.player_radio_stations), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 8.dp))
            }
            items(results.channels.size) { index ->
                val channel = results.channels[index]
                StationRow(
                    title = channel.title,
                    subtitle = listOf(channel.place, channel.country)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                        .ifBlank { stringResource(R.string.player_radio_somewhere) },
                    isFavourite = channel.id in keptIds,
                    onPlay = { onPlay(channel) },
                    onToggleFavourite = { onToggleFavourite(channel) },
                )
                DottedRule(start = 0.dp)
            }
            if (onMore != null) {
                item {
                    MoreStationsRow(loadingMore, onMore)
                    DottedRule(start = 0.dp)
                }
            }
        }

        if (results.places.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                TextMMD(stringResource(R.string.player_radio_places), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 8.dp))
            }
            items(results.places.size) { index ->
                val place = results.places[index]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlace(place) }
                        .padding(vertical = 10.dp),
                ) {
                    TextMMD(place.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    TextMMD(place.country, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                if (index != results.places.lastIndex) DottedRule(start = 0.dp)
            }
        }

        if (searchedFor.isNotBlank() && results.channels.isEmpty() && results.places.isEmpty()) {
            item {
                Spacer(Modifier.height(24.dp))
                TextMMD(
                    text = stringResource(R.string.player_radio_nothing_for, searchedFor),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
