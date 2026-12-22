package com.wanderwildwood.jimeikin

import com.wanderwildwood.jimeikin.ui.DarkWindow
import com.wanderwildwood.jimeikin.ui.DottedRule
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import com.wanderwildwood.jimeikin.ui.AlbumUiModel
import com.wanderwildwood.jimeikin.ui.Icons
import com.wanderwildwood.jimeikin.ui.LocalTopBarActions
import com.wanderwildwood.jimeikin.ui.PlaylistUiModel
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.nav_bar.NavigationBarItemMMD
import com.mudita.mmd.components.nav_bar.NavigationBarMMD
import com.mudita.mmd.components.search_bar.SearchBarDefaultsMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.top_app_bar.TopAppBarMMD
import com.mudita.mmd.components.menus.DropdownMenuItemMMD
import com.mudita.mmd.components.menus.DropdownMenuMMD
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.vector.rememberVectorPainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmMusicTopAppBar(
    currentDestination: NavDestination?,
    canNavigateBack: Boolean,
    focusRequester: FocusRequester,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPerformSearchClick: () -> Unit,
    selectedAlbum: AlbumUiModel?,
    selectedArtistName: String?,
    /** The open collection's name, or null while there is none. */
    collectionName: String? = null,
    selectedPlaylist: PlaylistUiModel?,
    isPlaylistsEditMode: Boolean,
    isPlaylistDetailsEditMode: Boolean,
    playlistEditSelectionCount: Int,
    playlistDetailsSelectionCount: Int,
    isPlaylistDetailsMenuExpanded: Boolean,
    hasNowPlaying: Boolean,
    isQueueRestored: Boolean,
    onBackClick: () -> Unit,
    onCancelPlaylistsEditClick: () -> Unit,
    onCancelPlaylistDetailsEditClick: () -> Unit,
    onRemoveSelectedFromPlaylistClick: () -> Unit,
    onNavigateToSearchClick: () -> Unit,
    onPlaylistDetailsMenuToggle: () -> Unit,
    onPlaylistDetailsEditClick: () -> Unit,
    onPlaylistDetailsAddSongsClick: () -> Unit,
    onPlaylistDetailsRenameClick: () -> Unit,
    onPlaylistDetailsDeleteClick: () -> Unit,
    onShowDeletePlaylistSongsConfirmationClick: () -> Unit,
    onShowDeletePlaylistsConfirmationClick: () -> Unit,
    onPlaylistAddSongsDoneClick: () -> Unit,
    onNowPlayingClick: () -> Unit,
    onNavigateToSettingsClick: () -> Unit,
    onShowAboutClick: () -> Unit,
    hasDownloads: Boolean = false,
    onNavigateToDownloadsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val navRoutes = remember { navItems.map { it.route } }
    val keyboardController = LocalSoftwareKeyboardController.current

    TopAppBarMMD(
        navigationIcon = {
            when {
                currentDestination.isPlaylistDetails() && isPlaylistDetailsEditMode -> {
                    IconButton(onClick = onCancelPlaylistDetailsEditClick) {
                        Icon(
                            imageVector = Icons.Close,
                            contentDescription = stringResource(R.string.main_cd_cancel_playlist_edits),
                        )
                    }
                }

                currentDestination?.route == Screen.Playlists.route && isPlaylistsEditMode -> {
                    IconButton(onClick = onCancelPlaylistsEditClick) {
                        Icon(
                            imageVector = Icons.Close,
                            contentDescription = stringResource(R.string.main_cd_cancel_playlist_edit),
                        )
                    }
                }

                canNavigateBack && currentDestination?.route !in navRoutes -> {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Back,
                            contentDescription = stringResource(R.string.main_cd_back),
                        )
                    }
                }
            }
        },
        title = {
            when {
                currentDestination?.route == Screen.Search.route -> {
                    SearchBarDefaultsMMD.InputField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSearch = {
                            keyboardController?.hide()
                            onPerformSearchClick()
                        },
                        expanded = true,
                        onExpandedChange = { },
                        placeholder = { TextMMD(stringResource(R.string.main_search_placeholder)) },
                        trailingIcon = {
                            // Emptying the field took a long press and a delete on a keyboard
                            // that e-ink redraws key by key. (From upstream CalmMusic's
                            // feature/full-cleanup.)
                            androidx.compose.foundation.layout.Row {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            onSearchQueryChange("")
                                            focusRequester.requestFocus()
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Close,
                                            contentDescription = stringResource(R.string.main_cd_clear_search),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        onPerformSearchClick()
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Search,
                                        contentDescription = stringResource(R.string.main_cd_search),
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .focusRequester(focusRequester),
                    )
                }

                currentDestination?.route == Screen.AlbumDetails.route && selectedAlbum != null -> {
                    androidx.compose.foundation.layout.Column {
                        TextMMD(
                            text = selectedAlbum.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val artist = selectedAlbum.artist
                        if (!artist.isNullOrBlank()) {
                            TextMMD(
                                text = com.wanderwildwood.jimeikin.ui.artistShown(artist),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                (currentDestination?.route == Screen.ArtistDetails.route ||
                    currentDestination?.route == Screen.OnlineArtistDetails.route) &&
                    selectedArtistName != null -> {
                    TextMMD(
                        text = com.wanderwildwood.jimeikin.ui.artistShown(selectedArtistName),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                currentDestination?.route == Screen.CollectionDetails.route && collectionName != null -> {
                    TextMMD(
                        text = collectionName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                currentDestination.isPlaylistDetails() && selectedPlaylist != null -> {
                    TextMMD(
                        text = selectedPlaylist.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                else -> {
                    TextMMD(
                        text = getAppBarTitle(
                            currentDestination,
                            isEditingPlaylist = selectedPlaylist != null,
                            isEditingCollection = collectionName != null,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                }
            }
        },
        actions = {
            CalmMusicTopAppBarActions(
                currentDestination = currentDestination,
                isPlaylistsEditMode = isPlaylistsEditMode,
                playlistEditSelectionCount = playlistEditSelectionCount,
                playlistDetailsSelectionCount = playlistDetailsSelectionCount,
                isPlaylistDetailsEditMode = isPlaylistDetailsEditMode,
                onRemoveSelectedFromPlaylistClick = onRemoveSelectedFromPlaylistClick,
                isPlaylistDetailsMenuExpanded = isPlaylistDetailsMenuExpanded,
                hasNowPlaying = hasNowPlaying,
                isQueueRestored = isQueueRestored,
                onNavigateToSearchClick = onNavigateToSearchClick,
                onPlaylistDetailsMenuToggle = onPlaylistDetailsMenuToggle,
                onPlaylistDetailsEditClick = onPlaylistDetailsEditClick,
                onPlaylistDetailsAddSongsClick = onPlaylistDetailsAddSongsClick,
                onPlaylistDetailsRenameClick = onPlaylistDetailsRenameClick,
                onPlaylistDetailsDeleteClick = onPlaylistDetailsDeleteClick,
                onShowDeletePlaylistSongsConfirmationClick = onShowDeletePlaylistSongsConfirmationClick,
                onShowDeletePlaylistsConfirmationClick = onShowDeletePlaylistsConfirmationClick,
                onPlaylistAddSongsDoneClick = onPlaylistAddSongsDoneClick,
                onNowPlayingClick = onNowPlayingClick,
                onNavigateToSettingsClick = onNavigateToSettingsClick,
                onShowAboutClick = onShowAboutClick,
                hasDownloads = hasDownloads,
                onNavigateToDownloadsClick = onNavigateToDownloadsClick,
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun CalmMusicTopAppBarActions(
    currentDestination: NavDestination?,
    isPlaylistsEditMode: Boolean,
    playlistEditSelectionCount: Int,
    playlistDetailsSelectionCount: Int,
    isPlaylistDetailsEditMode: Boolean,
    onRemoveSelectedFromPlaylistClick: () -> Unit,
    isPlaylistDetailsMenuExpanded: Boolean,
    hasNowPlaying: Boolean,
    isQueueRestored: Boolean,
    onNavigateToSearchClick: () -> Unit,
    onPlaylistDetailsMenuToggle: () -> Unit,
    onPlaylistDetailsEditClick: () -> Unit,
    onPlaylistDetailsAddSongsClick: () -> Unit,
    onPlaylistDetailsRenameClick: () -> Unit,
    onPlaylistDetailsDeleteClick: () -> Unit,
    onShowDeletePlaylistSongsConfirmationClick: () -> Unit,
    onShowDeletePlaylistsConfirmationClick: () -> Unit,
    onPlaylistAddSongsDoneClick: () -> Unit,
    onNowPlayingClick: () -> Unit,
    onNavigateToSettingsClick: () -> Unit,
    onShowAboutClick: () -> Unit,
    hasDownloads: Boolean = false,
    onNavigateToDownloadsClick: () -> Unit = {},
) {
    val navRoutes = remember { navItems.map { it.route } }

    // Editing playlists, the bar holds only the edit's own buttons: beside Cancel and Delete N,
    // Downloads, Search and Settings left the title no room.
    val editingPlaylists = currentDestination?.route == Screen.Playlists.route && isPlaylistsEditMode
    if (currentDestination?.route != Screen.Search.route && currentDestination?.route in navRoutes && !editingPlaylists) {
        // Downloads, once there is anything in it: it was only ever reached through Settings,
        // which is not where anyone looks for what the app is fetching.
        //
        // First of the row, not between Search and Settings. The row hangs from the right, so
        // the one button that comes and goes has to be on its left: in the middle it pushed
        // Search over whenever a download started, and a press aimed at Search opened
        // Downloads instead. On a panel you learn where a button is and stop looking.
        if (hasDownloads) {
            IconButton(onClick = onNavigateToDownloadsClick) {
                Icon(
                    imageVector = Icons.Download,
                    contentDescription = stringResource(R.string.main_cd_downloads),
                )
            }
        }

        IconButton(onClick = onNavigateToSearchClick) {
            Icon(
                imageVector = Icons.Search,
                contentDescription = stringResource(R.string.main_cd_search),
            )
        }

    }

    // About is not a setting, but it is what a stranger looks for before trusting an app, and
    // Settings is where they go looking. The other apps here put the i in the same corner of
    // the same screen.
    if (currentDestination?.route == Screen.Settings.route) {
        IconButton(onClick = onShowAboutClick) {
            Icon(
                imageVector = Icons.Info,
                contentDescription = stringResource(R.string.main_cd_about),
            )
        }
    }

    if (currentDestination.isPlaylistDetails() && !isPlaylistDetailsEditMode) {
        androidx.compose.foundation.layout.Box {
            IconButton(onClick = onPlaylistDetailsMenuToggle) {
                Icon(
                    imageVector = Icons.More,
                    contentDescription = stringResource(R.string.main_cd_playlist_options),
                )
            }

            DropdownMenuMMD(
                expanded = isPlaylistDetailsMenuExpanded,
                onDismissRequest = onPlaylistDetailsMenuToggle,
            ) {
                DarkWindow()
                DropdownMenuItemMMD(
                    text = { TextMMD(stringResource(R.string.main_menu_edit)) },
                    onClick = onPlaylistDetailsEditClick,
                )

                DottedRule()

                DropdownMenuItemMMD(
                    text = { TextMMD(stringResource(R.string.main_menu_add_songs)) },
                    onClick = onPlaylistDetailsAddSongsClick,
                )

                DottedRule()

                DropdownMenuItemMMD(
                    text = { TextMMD(stringResource(R.string.main_menu_rename)) },
                    onClick = onPlaylistDetailsRenameClick,
                )

                DottedRule()

                DropdownMenuItemMMD(
                    text = { TextMMD(stringResource(R.string.main_menu_delete)) },
                    onClick = onPlaylistDetailsDeleteClick,
                )
            }
        }
    }

    // A playlist's edit mode has always drawn a checkbox against every song and counted what
    // was ticked; nothing ever acted on the count, so songs could be put into a playlist and
    // never taken out again. The view model's removeSongsFromPlaylist was there the whole
    // time - this is the button it was missing.
    if (
        currentDestination.isPlaylistDetails() &&
        isPlaylistDetailsEditMode &&
        playlistDetailsSelectionCount > 0
    ) {
        OutlinedButtonMMD(
            contentPadding = PaddingValues(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
            onClick = onRemoveSelectedFromPlaylistClick,
        ) {
            TextMMD(
                text = stringResource(R.string.main_button_remove_count, playlistDetailsSelectionCount),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    if (
        currentDestination?.route == Screen.Playlists.route &&
        isPlaylistsEditMode &&
        playlistEditSelectionCount > 0
    ) {
        OutlinedButtonMMD(
            contentPadding = PaddingValues(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
            onClick = onShowDeletePlaylistsConfirmationClick,
        ) {
            TextMMD(
                text = stringResource(R.string.main_button_delete_count, playlistEditSelectionCount),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    if (currentDestination?.route == Screen.PlaylistAddSongs.route) {
        ButtonMMD(
            contentPadding = PaddingValues(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
            onClick = onPlaylistAddSongsDoneClick,
        ) {
            TextMMD(
                text = stringResource(R.string.main_button_done),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    // The screen's own buttons - shuffle, add, keep - sit next to the headphones.
    LocalTopBarActions.current.content?.invoke()

    if (
        hasNowPlaying &&
        currentDestination?.route != Screen.PlaylistAddSongs.route &&
        // The Radio tab used to be excluded, from when nothing on it could play. It plays
        // stations now, so hiding the way back to what is playing hid it exactly where it was
        // most likely to be wanted.

        !(currentDestination?.route == Screen.Playlists.route && isPlaylistsEditMode) &&
        !(currentDestination.isPlaylistDetails() && isPlaylistDetailsEditMode)
    ) {
        // Headphones, because that is already what marks the playing row in a list, and an
        // icon because the filled button this used to be was the heaviest thing on every
        // screen it appeared on - a solid black slab beside two hairline glyphs, and a
        // large black fill is the slowest, ghostiest thing you can ask an e-ink panel to
        // draw and undraw as you move between screens.
        IconButton(onClick = onNowPlayingClick) {
            Icon(
                imageVector = Icons.Headphones,
                contentDescription = stringResource(R.string.main_cd_now_playing),
            )
        }
    } else if (
        !isQueueRestored &&
        currentDestination?.route != Screen.Search.route &&
        currentDestination?.route in navItems.map { it.route }
    ) {
        // Its place is kept only at launch, until the last queue is read back, so Search and
        // Settings beside it do not step left a moment after the screen has drawn, under a
        // thumb already on its way to them. Kept for good, it was a hole at the end of the
        // bar on a phone where nothing had played yet, or once the queue was emptied.
        Spacer(modifier = Modifier.size(48.dp))
    }

    // A cog, top right, and the last of the row on every tab. Settings used to be two taps down
    // inside a "More" tab. It sat between Search and each tab's own buttons and the headphones,
    // so it stood somewhere else on every tab (22 Nov 2026); as the last button it stays put.
    if (currentDestination?.route != Screen.Search.route && currentDestination?.route in navRoutes && !editingPlaylists) {
        IconButton(onClick = onNavigateToSettingsClick) {
            Icon(
                imageVector = Icons.Settings,
                contentDescription = stringResource(R.string.main_cd_settings),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * A label on the bottom bar, always on one line and centered under its icon. The chosen tab's
 * label is bold, and bold is wider: "Playlists" fits its cell in regular type and did not in
 * bold, so choosing the tab broke the word and left its "s" on a line of its own. A label
 * wider than its cell is drawn at its own width and narrowed to fit, which costs a few percent
 * of its width rather than a letter.
 */
@Composable
private fun BarLabel(text: String, bold: Boolean) {
    Layout(
        content = {
            TextMMD(
                text = text,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
            )
        },
    ) { measurables, constraints ->
        val label = measurables.single().measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val width = label.width.coerceAtMost(constraints.maxWidth)
        layout(width, label.height) {
            label.placeWithLayer((width - label.width) / 2, 0) {
                scaleX = width.toFloat() / label.width.coerceAtLeast(1)
                transformOrigin = TransformOrigin.Center
            }
        }
    }
}

@Composable
fun CalmMusicBottomBar(
    currentDestination: NavDestination?,
    onNavigate: (String) -> Unit,
) {
    val navRoutes = remember { navItems.map { it.route } }

    if (currentDestination?.route in navRoutes) {
        NavigationBarMMD(
            modifier = Modifier.padding(bottom = 2.dp),
        ) {
            navItems.forEach { screen ->
                val isSelected =
                    currentDestination?.hierarchy?.any { it.route == screen.route } == true
                val label = stringResource(screen.labelRes)
                NavigationBarItemMMD(
                    icon = {
                        Icon(
                            painter = rememberVectorPainter(image = screen.icon),
                            contentDescription = label,
                        )
                    },
                    label = {
                        BarLabel(text = label, bold = isSelected)
                    },
                    selected = isSelected,
                    onClick = { onNavigate(screen.route) },
                )
            }
        }
    }
}
