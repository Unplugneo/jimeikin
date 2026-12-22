package com.wanderwildwood.jimeikin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.bottom_sheet.ModalBottomSheetMMD
import com.mudita.mmd.components.bottom_sheet.rememberModalBottomSheetMMDState
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.checkbox.CheckboxMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.jimeikin.AlbumCollection
import com.wanderwildwood.jimeikin.R
import com.wanderwildwood.jimeikin.data.ArtistNames
import com.wanderwildwood.jimeikin.data.Collections

/** The way into the collections, heading the Albums list as Hearted heads the playlists. */
@Composable
fun CollectionsRow(count: Int, onClick: () -> Unit) {
    CollectionLine(
        title = stringResource(R.string.main_title_collections),
        subtitle = if (count > 0) {
            pluralStringResource(R.plurals.collections_count, count, count)
        } else {
            stringResource(R.string.collections_row_note)
        },
        onClick = onClick,
        showDivider = true,
    )
}

@Composable
private fun CollectionLine(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean,
    /** A tick box in front, for a list that picks; null leaves the row plain. */
    checked: Boolean? = null,
) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(bottom = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (checked != null) CheckboxMMD(checked = checked, onCheckedChange = { onClick() })
            Column(modifier = Modifier.weight(1f).padding(start = if (checked != null) 12.dp else 0.dp)) {
                TextMMD(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextMMD(
                        text = subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (showDivider) DottedRule(start = 0.dp)
    }
}

/** A sentence and one button, for a page with nothing on it yet. */
@Composable
private fun CollectionsEmpty(text: String, button: String, onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            TextMMD(text = text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(16.dp))
            ButtonMMD(onClick = onClick) { TextMMD(text = button, textAlign = TextAlign.Center) }
        }
    }
}

/** How many of a collection's albums are in the library as it is shown now. */
private fun shownCount(collection: AlbumCollection, library: List<AlbumUiModel>, shownIds: Set<String>): Int =
    Collections.albumsIn(collection.places, library).count { it.id in shownIds }

@Composable
fun CollectionsScreen(
    collections: List<AlbumCollection>?,
    library: List<AlbumUiModel>,
    shown: List<AlbumUiModel>,
    onCollectionClick: (AlbumCollection) -> Unit,
    onNewClick: () -> Unit,
) {
    if (collections == null) return
    if (collections.isEmpty()) {
        CollectionsEmpty(
            stringResource(R.string.collections_empty),
            stringResource(R.string.main_title_new_collection),
            onNewClick,
        )
        return
    }
    val counts = remember(collections, library, shown) {
        val shownIds = shown.mapTo(HashSet()) { it.id }
        collections.associate { it.id to shownCount(it, library, shownIds) }
    }
    PagedColumnMMD(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp)) {
        items(items = collections, key = { it.id }) { collection ->
            val count = counts[collection.id] ?: 0
            CollectionLine(
                title = collection.name,
                subtitle = pluralStringResource(R.plurals.collection_album_count, count, count),
                onClick = { onCollectionClick(collection) },
                showDivider = collection.id != collections.last().id,
            )
        }
    }
    TopBarActions {
        IconButton(onClick = onNewClick) {
            Icon(Icons.Plus, contentDescription = stringResource(R.string.main_title_new_collection))
        }
    }
}

@Composable
fun CollectionDetailsScreen(
    collection: AlbumCollection?,
    library: List<AlbumUiModel>,
    shown: List<AlbumUiModel>,
    /** Said when On phone only leaves nothing of a collection that does hold albums. */
    emptyNote: String?,
    onAlbumClick: (AlbumUiModel) -> Unit,
    onChooseClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    if (collection == null) return
    val albums = remember(collection, library, shown) {
        val shownIds = shown.mapTo(HashSet()) { it.id }
        Collections.albumsIn(collection.places, library).filter { it.id in shownIds }
    }
    PagedColumnMMD(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp)) {
        if (albums.isEmpty()) {
            item(key = "empty") {
                TextMMD(
                    text = if (collection.places.isNotEmpty() && emptyNote != null) {
                        emptyNote
                    } else {
                        stringResource(R.string.collection_empty)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        items(items = albums, key = { it.id }) { album ->
            AlbumItem(album = album, onClick = { onAlbumClick(album) })
        }
        item(key = "choose") {
            FootButton(stringResource(R.string.collection_choose_albums), onClick = onChooseClick)
        }
        item(key = "delete") { DeleteCollectionButton(collection.id, onDeleteClick) }
    }
    TopBarActions {
        IconButton(onClick = onRenameClick) {
            Icon(Icons.Edit, contentDescription = stringResource(R.string.main_title_rename_collection))
        }
    }
}

@Composable
internal fun FootButton(text: String, bold: Boolean = false, onClick: () -> Unit) {
    OutlinedButtonMMD(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        contentPadding = PaddingValues(12.dp),
    ) {
        TextMMD(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
        )
    }
}

/** Pressed once it says what it will do; pressed again, before any other touch, it does it. */
@Composable
private fun DeleteCollectionButton(id: String, onConfirmed: () -> Unit) {
    var armed by rememberArmedFlag(id)
    FootButton(
        text = stringResource(if (armed) R.string.collection_delete_armed else R.string.collection_delete),
        bold = armed,
    ) { if (armed) onConfirmed() else armed = true }
}

/** The whole library with a tick for each album in the collection. A tick counts at once; Back is done. */
@Composable
fun CollectionAlbumsScreen(
    collection: AlbumCollection?,
    library: List<AlbumUiModel>,
    shown: List<AlbumUiModel>,
    onToggle: (AlbumUiModel, Boolean) -> Unit,
) {
    if (collection == null) return
    var filter by remember { mutableStateOf("") }
    val inside = remember(collection, library) {
        Collections.albumsIn(collection.places, library).mapTo(HashSet()) { it.id }
    }
    val found = remember(shown, filter) {
        val wanted = ArtistNames.key(filter)
        if (wanted.isEmpty()) shown else shown.filter {
            wanted in ArtistNames.key(it.title) || wanted in ArtistNames.key(it.artist.orEmpty())
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        TextFieldMMD(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            value = filter,
            onValueChange = { filter = it },
            label = { TextMMD(text = stringResource(R.string.collection_find_album)) },
            singleLine = true,
        )
        if (found.isEmpty()) {
            TextMMD(text = stringResource(R.string.collection_none_found), modifier = Modifier.padding(16.dp))
        } else {
            PagedColumnMMD(contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp)) {
                items(items = found, key = { it.id }) { album ->
                    val ticked = album.id in inside
                    CollectionLine(
                        title = album.title,
                        subtitle = album.artist?.let { artistShown(it) }.orEmpty(),
                        checked = ticked,
                        onClick = { onToggle(album, !ticked) },
                        showDivider = album.id != found.last().id,
                    )
                }
            }
        }
    }
}

/** From an album: every collection with a tick where the album is in it, and a new one to start. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToCollectionSheet(
    album: AlbumUiModel,
    collections: List<AlbumCollection>,
    library: List<AlbumUiModel>,
    onToggle: (AlbumCollection, Boolean) -> Unit,
    onNewClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheetMMD(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetMMDState(skipPartiallyExpanded = true)) {
        DarkWindow()
        DarkStatusIconsInSheet()
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextMMD(
                    text = stringResource(R.string.collection_add_title, album.title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Close, contentDescription = stringResource(R.string.collection_close))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (collections.isEmpty()) {
                TextMMD(text = stringResource(R.string.collections_none_yet), style = MaterialTheme.typography.titleSmall)
            } else {
                PagedColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.5f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    showCutRow = true,
                ) {
                    items(items = collections, key = { it.id }) { collection ->
                        val ticked = remember(collection, library, album.id) {
                            Collections.placesOf(album, collection.places, library).isNotEmpty()
                        }
                        CollectionLine(
                            title = collection.name,
                            subtitle = "",
                            checked = ticked,
                            onClick = { onToggle(collection, !ticked) },
                            showDivider = collection.id != collections.last().id,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            ButtonMMD(onClick = onNewClick, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                TextMMD(
                    text = stringResource(R.string.main_title_new_collection),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
