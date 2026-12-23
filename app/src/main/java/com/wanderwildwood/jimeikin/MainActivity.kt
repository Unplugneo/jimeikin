package com.wanderwildwood.jimeikin

import com.wanderwildwood.jimeikin.data.ArtistNames
import com.wanderwildwood.jimeikin.ui.DarkSelection
import com.wanderwildwood.jimeikin.data.clientFor
import com.wanderwildwood.jimeikin.data.serverClient
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.distinctUntilChanged
import android.os.Bundle
import android.content.pm.PackageManager
import android.content.Context
import android.net.Uri
import android.os.storage.StorageManager
import android.os.PowerManager
import android.provider.DocumentsContract
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation.NavDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wanderwildwood.jimeikin.ui.DarkWindow
import com.wanderwildwood.jimeikin.ui.ArtistUiModel
import com.wanderwildwood.jimeikin.ui.DarkStatusIconsInSheet
import com.wanderwildwood.jimeikin.ui.SearchSource
import com.wanderwildwood.jimeikin.ui.buildSearchResults
import com.wanderwildwood.jimeikin.ui.searchSourcesOn
import com.wanderwildwood.jimeikin.ui.toggledSearchSource
import com.wanderwildwood.jimeikin.ui.SearchResult
import com.wanderwildwood.jimeikin.ui.UpNextScreen
import com.wanderwildwood.jimeikin.ui.AboutDialog
import com.wanderwildwood.jimeikin.ui.EditDetailsScreen
import com.wanderwildwood.jimeikin.ui.editFailureText
import com.wanderwildwood.jimeikin.ui.FileUnderScreen
import com.wanderwildwood.jimeikin.ui.houseTypography
import com.wanderwildwood.jimeikin.ui.isEditable
import com.wanderwildwood.jimeikin.ui.LocalIsDownloaded
import com.wanderwildwood.jimeikin.ui.LocalAlbumActions
import com.wanderwildwood.jimeikin.ui.AlbumActions
import com.wanderwildwood.jimeikin.ui.LocalEditDetails
import com.wanderwildwood.jimeikin.data.TagEditor
import com.wanderwildwood.jimeikin.data.FolderReach
import com.wanderwildwood.jimeikin.data.MusicFolderSongs
import com.wanderwildwood.jimeikin.ui.LocalTopBarActions
import com.wanderwildwood.jimeikin.ui.TopBarActionsSlot
import com.wanderwildwood.jimeikin.ui.Icons
import com.wanderwildwood.jimeikin.ui.MusicServerScreen
import com.wanderwildwood.jimeikin.ui.AlbumDetailsScreen
import com.wanderwildwood.jimeikin.ui.AlbumUiModel
import com.wanderwildwood.jimeikin.ui.AlbumsScreen
import com.wanderwildwood.jimeikin.ui.ArtistDetailsScreen
import com.wanderwildwood.jimeikin.ui.ArtistsScreen
import com.wanderwildwood.jimeikin.ui.DownloadLineBar
import com.wanderwildwood.jimeikin.ui.DownloadsScreen
import com.wanderwildwood.jimeikin.ui.NowPlayingScreen
import com.wanderwildwood.jimeikin.playback.OpenedFile
import com.wanderwildwood.jimeikin.playback.SongLink
import com.wanderwildwood.jimeikin.ui.PlaylistAddSongsScreen
import com.wanderwildwood.jimeikin.ui.PlaylistDetailsScreen
import com.wanderwildwood.jimeikin.ui.PlaylistEditScreen
import com.wanderwildwood.jimeikin.ui.PlaylistItem
import com.wanderwildwood.jimeikin.ui.PlaylistUiModel
import com.wanderwildwood.jimeikin.ui.PlaylistsScreen
import com.wanderwildwood.jimeikin.ui.RadioScreen
import com.wanderwildwood.jimeikin.ui.PlayOnDialog
import com.wanderwildwood.jimeikin.ui.SearchScreen
import com.wanderwildwood.jimeikin.ui.SettingsScreen
import com.wanderwildwood.jimeikin.ui.SongUiModel
import com.wanderwildwood.jimeikin.ui.SongsScreen
import com.wanderwildwood.jimeikin.ui.OnlineArtistScreen
import com.wanderwildwood.jimeikin.ui.OnlineSignInScreen
import com.wanderwildwood.jimeikin.ui.onEachPress
import com.wanderwildwood.jimeikin.ui.EditNameDialog
import com.wanderwildwood.jimeikin.ui.HeartActions
import com.wanderwildwood.jimeikin.ui.HeartedScreen
import com.wanderwildwood.jimeikin.ui.LocalHearts
import com.wanderwildwood.jimeikin.ui.LocalNameEditing
import com.wanderwildwood.jimeikin.ui.LocalNames
import com.wanderwildwood.jimeikin.ui.NameEditing
import com.wanderwildwood.jimeikin.ui.NameTarget
import com.wanderwildwood.jimeikin.ui.toHeartedRow
import com.wanderwildwood.jimeikin.ui.toSongUiModel
import com.wanderwildwood.jimeikin.ui.OnlineArtistUiModel
import com.mudita.mmd.ThemeMMD
import com.mudita.mmd.components.bottom_sheet.ModalBottomSheetMMD
import com.mudita.mmd.components.bottom_sheet.SheetStateMMD
import com.mudita.mmd.components.bottom_sheet.rememberModalBottomSheetMMDState
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.wanderwildwood.jimeikin.ui.PagedColumn
import com.mudita.mmd.components.snackbar.SnackbarDataMMD
import com.mudita.mmd.components.snackbar.SnackbarDurationMMD
import com.mudita.mmd.components.snackbar.SnackbarMMD
import com.mudita.mmd.components.snackbar.SnackbarVisualsMMD
import com.mudita.mmd.components.snackbar.SnackbarHostStateMMD
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.jimeikin.ui.monochrome
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import com.wanderwildwood.jimeikin.data.Collections
import com.wanderwildwood.jimeikin.playback.PlaybackTrouble
import com.wanderwildwood.jimeikin.playback.Trouble
import com.wanderwildwood.jimeikin.ui.AddToCollectionSheet
import com.wanderwildwood.jimeikin.ui.TroubleDialog
import com.wanderwildwood.jimeikin.ui.ArmedScope
import com.wanderwildwood.jimeikin.ui.CollectionAlbumsScreen
import com.wanderwildwood.jimeikin.ui.CollectionDetailsScreen
import com.wanderwildwood.jimeikin.ui.CollectionsScreen

class MainActivity : ComponentActivity() {

    private val app: CalmMusic
        @androidx.annotation.OptIn(UnstableApi::class)
        get() = application as CalmMusic

    /** An audio file another app has asked this one to play, until it has been started. */
    private val opened = mutableStateOf<Uri?>(null)

    /** Set when the downloads notification was pressed, until Downloads has been opened. */
    private val openDownloads = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 15 on draws every app targeting it edge to edge, and on a white bar left the
        // status icons white too, an empty gap: dark icons on the white bar there. Android 12
        // is left exactly as it was.
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            )
        }
        // Only a fresh start: an activity rebuilt after rotating, or after Android reclaimed it,
        // is handed the same intent again, and the file was played the first time.
        if (savedInstanceState == null) {
            takeOpenedFile(intent)
            takeOpenDownloads(intent)
        }
        setContent {
            ThemeMMD(colorScheme = monochrome, typography = houseTypography) { DarkSelection {
                ArmedScope {
                    // A steady cursor: a blinking one repaints the panel twice a second for as long
                    // as a field has focus. Dialogs and sheets inherit it.
                    CompositionLocalProvider(
                        LocalTopBarActions provides remember { TopBarActionsSlot() },
                        LocalCursorBlinkEnabled provides false,
                    ) {
                        CalmMusic(
                            app,
                            openedFile = opened.value,
                            onOpenedFileTaken = { opened.value = null },
                            openDownloads = openDownloads.value,
                            onOpenDownloadsTaken = { openDownloads.value = false },
                        )
                    }
                }
            } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeOpenedFile(intent)
        takeOpenDownloads(intent)
    }

    private fun takeOpenDownloads(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false) == true) {
            intent.removeExtra(EXTRA_OPEN_DOWNLOADS)
            openDownloads.value = true
        }
    }

    companion object {
        /** On the intent the downloads notification opens the app with. */
        const val EXTRA_OPEN_DOWNLOADS = "com.wanderwildwood.jimeikin.OPEN_DOWNLOADS"
    }

    private fun takeOpenedFile(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data?.let { opened.value = it }
            // Shared text holding a web address (the full edition's manifest is the only one
            // that offers Music Box for sharing text).
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
                ?.let { Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(it)?.value }
                ?.let { opened.value = Uri.parse(it) }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmMusic(
    app: CalmMusic,
    openedFile: Uri? = null,
    onOpenedFileTaken: () -> Unit = {},
    openDownloads: Boolean = false,
    onOpenDownloadsTaken: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activity = context as? Activity
    val appContext = context.applicationContext
    val searchScope = rememberCoroutineScope()
    val playlistScope = rememberCoroutineScope()
    val libraryScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostStateMMD() }
    // The message at the foot, kept here until the next press rather than on the host's timer:
    // on this panel a message that goes by itself could be gone before it was read.
    var footNotice by remember { mutableStateOf<SnackbarVisualsMMD?>(null) }
    // Each press on the app, counted, for the lines below that wait for the next one.
    var presses by remember { mutableIntStateOf(0) }

    val settingsManager = app.settingsManager

    // Why a song is not playing, when it isn't: a dialog rather than silence (PlaybackTrouble).
    var playbackTrouble by remember { mutableStateOf<Trouble?>(null) }
    /** The chosen folder a song that would not play came from, when that folder is gone. */
    var troubleFolder by remember { mutableStateOf<String?>(null) }

    val viewModel: CalmMusicViewModel = viewModel(factory = CalmMusicViewModel.factory(app))
    // Only rendering skips position ticks. Playback commands read the controller or ViewModel.
    val uiPlayback = remember(viewModel) {
        if (BuildConfig.FLAVOR == "store") {
            viewModel.playbackState.distinctUntilChanged { previous, next ->
                previous.copy(nowPlayingPositionMs = next.nowPlayingPositionMs) == next
            }
        } else viewModel.playbackState
    }
    val playbackState by uiPlayback.collectAsState(initial = viewModel.playbackState.value)
    // A dropped station being asked for again: "Reconnecting…" where "Live" was (RejoinBudget).
    val reconnecting by PlaybackService.reconnecting.collectAsState()
    val sleepMinutesLeft by PlaybackService.sleepMinutesLeft.collectAsState()
    // A station sent to a speaker on the home network (DlnaCast), and the choice of where.
    val playingOn by com.wanderwildwood.jimeikin.data.DlnaCast.playingOn.collectAsState()
    var showPlayOn by remember { mutableStateOf(false) }
    val isQueueRestored by viewModel.isQueueRestored.collectAsState()
    val downloadQueue = app.downloadQueue
    val downloadStatuses by downloadQueue.items.collectAsState()
    val downloadRun by downloadQueue.run.collectAsState()

    // The notification is how a download says it is still going with the app closed. It is
    // asked for once, the first time something is downloaded, and never again: downloads work
    // the same without it, only more quietly.
    val askForNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    val askForNotificationsOnce: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val prefs = context.getSharedPreferences(DOWNLOAD_PREFS, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(ASKED_FOR_NOTIFICATIONS, false)) {
                prefs.edit().putBoolean(ASKED_FOR_NOTIFICATIONS, true).apply()
                askForNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // While this screen is on view the end of a run is said on the line along the bottom;
    // while it is not, the download service says it in a notification instead.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            downloadQueue.watch()
        }
    }
    val playlistsViewModel: PlaylistsViewModel = viewModel(factory = PlaylistsViewModel.factory(app))
    val collectionsViewModel: CollectionsViewModel = viewModel()

    var localMediaController by remember { mutableStateOf<MediaController?>(null) }
    // Null until the list has been seen once: the downloads remembered from an earlier day
    // are not news, and refreshing the library for each of them would be wasted work.
    var lastCompletedDownloadUUIDs by remember { mutableStateOf<Set<String>?>(null) }
    // Songs made AAC since their old files were last cleared away, and every one already
    // counted; see finishUpgrades.
    var upgradesLanded by remember { mutableStateOf(0) }
    var upgradesSeen by remember { mutableStateOf<Set<String>?>(null) }


    // Keyed on what has finished, not on the list: every percent a download moves changes the
    // list, and that restarted this effect and cut the library read short each time, so a batch
    // showed none of its songs as kept until it was over.
    val finishedDownloadIds = remember(downloadStatuses) {
        downloadStatuses.filter { it.state == DownloadState.DOWNLOADED }.map { it.id }.toSet()
    }
    val upgradesAreBusy = remember(downloadStatuses) { downloadQueue.upgradesBusy(downloadStatuses) }
    LaunchedEffect(finishedDownloadIds, upgradesAreBusy) {
        val currentCompletedDownloads = downloadStatuses
            .filter { it.state == DownloadState.DOWNLOADED }

        // A song made AAC changes nothing anyone sees, so the library is not read again for
        // each one: the old files are cleared away, after one read, when the run of them is
        // over or every ten songs, whichever comes first, so they do not pile up meanwhile.
        val upgraded = currentCompletedDownloads.filter { it.kind == DownloadKind.UPGRADE }.map { it.id }.toSet()
        upgradesLanded += (upgraded - (upgradesSeen ?: upgraded)).size
        upgradesSeen = upgraded
        if (upgradesLanded > 0 && (upgradesLanded >= 10 || !downloadQueue.upgradesBusy(downloadStatuses))) {
            upgradesLanded = 0
            viewModel.finishUpgrades { playlistsViewModel.refreshSongs() }
        }

        val currentCompletedUUIDs = currentCompletedDownloads.map { it.id }.toSet()
        val newCompletedUUIDs = (currentCompletedUUIDs - (lastCompletedDownloadUUIDs ?: currentCompletedUUIDs)) - upgraded

        // Refreshed as they land, so the rules turn solid one by one rather than the whole
        // list changing at the end.
        if (newCompletedUUIDs.isNotEmpty()) {
            viewModel.refreshLibraryFromDatabase()
            playlistsViewModel.refreshSongs()

            val newSongIds = currentCompletedDownloads
                .filter { it.id in newCompletedUUIDs }
                .map { it.songId }

            newSongIds.forEach { songId ->
                viewModel.onSongDownloaded(songId, localMediaController)
            }
        }
        lastCompletedDownloadUUIDs = currentCompletedUUIDs
    }

    val localMusicFoldersState = settingsManager.localMusicFolders.collectAsState()
    val localMusicFolders = localMusicFoldersState.value
    var hasBatteryOptimizationExemption by rememberSaveable { mutableStateOf(false) }
    var resumeCount by remember { mutableIntStateOf(0) }

    fun updateBatteryOptimizationState() {
        val powerManager = context.getSystemService(PowerManager::class.java)
        hasBatteryOptimizationExemption =
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    LaunchedEffect(Unit) {
        updateBatteryOptimizationState()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeCount += 1
                updateBatteryOptimizationState()

                val intent = activity?.intent
                val fromRadio = intent?.getBooleanExtra("FROM_RADIO_TUNER", false) ?: false
                if (fromRadio) {
                    if (viewModel.playbackState.value.isPlaybackPlaying) {
                        viewModel.togglePlayback(localMediaController)
                    }
                    intent?.removeExtra("FROM_RADIO_TUNER")
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }



    val overlayState by app.playbackStateManager.state.collectAsState()
    val addToPlaylistSheetState: SheetStateMMD = rememberModalBottomSheetMMDState(
        skipPartiallyExpanded = true,
    )
    val removeSongsSheetState: SheetStateMMD = rememberModalBottomSheetMMDState(
        skipPartiallyExpanded = true,
    )
    val deletePlaylistsSheetState: SheetStateMMD = rememberModalBottomSheetMMDState(
        skipPartiallyExpanded = true,
    )

    val canNavigateBack = navController.previousBackStackEntry != null

    val librarySongs by viewModel.librarySongs.collectAsState()
    val librarySongIds = remember(librarySongs) {
        librarySongs.map { it.id }.toSet()
    }
    // A YouTube song's download is a row of its own, keyed on the file; these are what a
    // YouTube listing's songs are looked for among before anything offers to download them.
    val onlineDownloads = remember(librarySongs) {
        librarySongs.filter { it.sourceType == "ONLINE_SEARCH_DOWNLOAD" }
    }
    val recordedOnlineCopies by app.online.recorded.collectAsState()
    val resumeMarks by app.resumePlaces.marks.collectAsState()
    val isDownloaded: (SongUiModel) -> Boolean = remember(onlineDownloads, recordedOnlineCopies) {
        { song -> app.online.copyIn(song, recordedOnlineCopies, onlineDownloads) != null }
    }

    val libraryAlbums by viewModel.libraryAlbums.collectAsState()
    val libraryArtists by viewModel.libraryArtists.collectAsState()

    // On phone only (KeptOnPhone): the Songs, Albums and Artists pages and search show the
    // library as the view model built it from the songs on the phone. Everything else - a
    // song's own album or artist page from Now playing, the queue - still knows the whole
    // library. Until the first read after it is turned on, the pages say Loading.
    val onPhoneOnly by viewModel.onPhoneOnly.collectAsState()
    val keptShelves by viewModel.keptShelves.collectAsState()
    val keptPending = onPhoneOnly && keptShelves == null
    val shownSongs = if (onPhoneOnly) keptShelves?.songs.orEmpty() else librarySongs
    val shownAlbums = if (onPhoneOnly) keptShelves?.albums.orEmpty() else libraryAlbums
    // Sorted past a leading "The" only when the reader turned that on (Settings, off to begin with).
    val artistsIgnoreThe by viewModel.artistsIgnoreThe.collectAsState()
    val artistsShelf = if (onPhoneOnly) keptShelves?.artists.orEmpty() else libraryArtists
    val shownArtists = remember(artistsShelf, artistsIgnoreThe) {
        if (artistsIgnoreThe) {
            artistsShelf.sortedWith(compareBy({ ArtistNames.sortIgnoringThe(it.name) }, { it.name.lowercase() }))
        } else {
            artistsShelf
        }
    }
    val landedForShelves by viewModel.landedDownloads.collectAsState()
    val onPhoneOnlyEmpty = if (onPhoneOnly) stringResource(R.string.library_on_phone_only_empty) else null
    val libraryPlaylistsState by playlistsViewModel.playlists.collectAsState()
    val isLoadingSongs by viewModel.isLoadingSongs.collectAsState()
    val isLoadingAlbums by viewModel.isLoadingAlbums.collectAsState()

    var libraryPlaylists by remember { mutableStateOf<List<PlaylistUiModel>>(emptyList()) }
    var songsError by remember { mutableStateOf<String?>(null) }
    var albumsError by remember { mutableStateOf<String?>(null) }

    var selectedAlbum by remember { mutableStateOf<AlbumUiModel?>(null) }
    val collections by collectionsViewModel.collections.collectAsState()
    var selectedCollectionId by rememberSaveable { mutableStateOf<String?>(null) }
    /** The name page is for renaming the open collection, not for starting one. */
    var renamingCollection by rememberSaveable { mutableStateOf(false) }
    val selectedCollection = collections?.firstOrNull { it.id == selectedCollectionId }
    // The album whose collections are being ticked, and the one a new collection is started for.
    var albumToCollect by remember { mutableStateOf<AlbumUiModel?>(null) }
    var newCollectionAlbum by remember { mutableStateOf<AlbumUiModel?>(null) }

    var selectedPlaylist by remember { mutableStateOf<PlaylistUiModel?>(null) }
    var playlistAddSongsSelectionIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var isPlaylistsEditMode by remember { mutableStateOf(false) }
    var isPlaylistDetailsMenuExpanded by remember { mutableStateOf(false) }
    val playlistEditSelectionIds = remember { mutableSetOf<String>() }
    var playlistEditSelectionCount by remember { mutableStateOf(0) }
    var showDeletePlaylistsConfirmation by remember { mutableStateOf(false) }

    var isPlaylistDetailsEditMode by remember { mutableStateOf(false) }
    val playlistDetailsSelectionIds = remember { mutableSetOf<String>() }
    var playlistDetailsSelectionCount by remember { mutableStateOf(0) }
    var showDeletePlaylistSongsConfirmation by remember { mutableStateOf(false) }

    var selectedArtist by remember { mutableStateOf<String?>(null) }
    var selectedArtistId by remember { mutableStateOf<String?>(null) }
    var selectedOnlineArtist by remember { mutableStateOf<OnlineArtistUiModel?>(null) }

    val playbackQueue = playbackState.playbackQueue
    val currentSongId = playbackState.currentSongId
    val nowPlayingSong = playbackState.nowPlayingSong
    var isPlaybackPlaying = playbackState.isPlaybackPlaying

    var showNowPlaying by remember { mutableStateOf(false) }
    var showUpNext by remember { mutableStateOf(false) }
    // Up next opens over Now Playing, and leaving Now Playing by any road leaves it too, so
    // the next song pressed does not open on the queue.
    LaunchedEffect(showNowPlaying) {
        if (!showNowPlaying) showUpNext = false
    }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var songsToAddToPlaylist by remember { mutableStateOf<List<SongUiModel>>(emptyList()) }
    var pendingAddToNewPlaylistSongs by remember { mutableStateOf<List<SongUiModel>>(emptyList()) }

    var searchQuery by remember { mutableStateOf("") }
    var searchSongs by remember { mutableStateOf<List<SongUiModel>>(emptyList()) }
    var searchAlbums by remember { mutableStateOf<List<AlbumUiModel>>(emptyList()) }
    var searchArtists by remember { mutableStateOf<List<OnlineArtistUiModel>>(emptyList()) }
    // What was last searched for, as submitted: the library's matches follow it, not the
    // letters still being typed.
    var searchedQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    // A link typed or pasted into search: what it points at, as the only result, in place of a
    // search for its letters (null when the search was words). A link that cannot be read, or
    // played in this edition, says so in [linkNotice].
    var linkResults by remember { mutableStateOf<List<SearchResult>?>(null) }
    var linkNotice by remember { mutableStateOf<String?>(null) }

    var isRescanningLocal by remember { mutableStateOf(false) }
    var localScanProgress by remember { mutableStateOf(0f) }
    var isIngestingLocal by remember { mutableStateOf(false) }
    var localIngestProgress by remember { mutableStateOf(0f) }
    var localScanTotalDiscovered by remember { mutableStateOf<Int?>(null) }
    var localScanSkippedUnchanged by remember { mutableStateOf<Int?>(null) }
    var localScanIndexedNewOrUpdated by remember { mutableStateOf<Int?>(null) }
    var localScanDeletedMissing by remember { mutableStateOf<Int?>(null) }
    var localScanUnreadableFolders by remember { mutableStateOf<Int?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    var editingSongs by remember { mutableStateOf<List<SongUiModel>>(emptyList()) }
    var editInitial by remember { mutableStateOf<TagEditor.Fields?>(null) }
    var isSavingEdit by remember { mutableStateOf(false) }
    var editProgressText by remember { mutableStateOf<String?>(null) }
    var editErrorText by remember { mutableStateOf<String?>(null) }
    var fileUnderArtist by remember { mutableStateOf<ArtistUiModel?>(null) }
    var fileUnderSongs by remember { mutableStateOf<List<SongUiModel>>(emptyList()) }
    var fileUnderCounts by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var fileUnderProgressText by remember { mutableStateOf<String?>(null) }
    var fileUnderErrorText by remember { mutableStateOf<String?>(null) }
    var isSavingFileUnder by remember { mutableStateOf(false) }

    // Edit name and hearts: kept by the app, laid over whatever the songs are.
    var nameTarget by remember { mutableStateOf<NameTarget?>(null) }
    val names by app.nameOverrides.names.collectAsState()
    val albumRowIds by viewModel.albumRowIds.collectAsState()
    val nameEditing = remember(albumRowIds) {
        NameEditing(canEditAlbum = { it.id in albumRowIds }, edit = { nameTarget = it })
    }
    val hearted by app.hearts.hearted.collectAsState()
    val heartActions = remember(hearted, recordedOnlineCopies) {
        HeartActions(
            isHearted = { song -> app.hearts.entryFor(song.id, hearted) != null },
            toggle = { song ->
                if (app.hearts.entryFor(song.id, hearted) != null) {
                    app.hearts.unheart(song.id)
                } else {
                    app.hearts.heart(song.toHeartedRow(System.currentTimeMillis()))
                }
            },
        )
    }
    // Each hearted song as the library has it where it is there - a streamed song that has since
    // been downloaded plays from its file - and as it was kept when hearted where it is not.
    val unreadableFolders by FolderReach.unreadable.collectAsState()
    val heartedSongs = remember(hearted, librarySongs, recordedOnlineCopies, names, unreadableFolders, onPhoneOnly, landedForShelves) {
        val byId = librarySongs.associateBy { it.id }
        // A song from a chosen folder that is not in the library now - its folder unreadable
        // (a card out) or let go - is not offered: it cannot play. Its heart is kept, and it is
        // back here when its folder is.
        hearted.filterNot { entry ->
            MusicFolderSongs.treeOf(entry.songId) != null && entry.songId !in byId
        }.map { entry ->
            byId[entry.songId]
                ?: recordedOnlineCopies[entry.songId]?.let { byId[it] }
                ?: entry.toSongUiModel(::formatDurationMillis).let { song ->
                    names?.songTitle(song.id)?.let { song.copy(title = it) } ?: song
                }
        }.distinctBy { it.id }
            .let { songs -> if (onPhoneOnly) KeptOnPhone.songs(songs, landedForShelves) else songs }
    }
    // Playlists counted again for On phone only, turned either way.
    LaunchedEffect(onPhoneOnly) {
        libraryPlaylists = playlistsViewModel.refreshPlaylists()
    }
    // A page open on something just renamed shows its new name.
    LaunchedEffect(libraryAlbums) {
        val open = selectedAlbum ?: return@LaunchedEffect
        libraryAlbums.firstOrNull { it.id == open.id }?.let { if (it != open) selectedAlbum = it }
    }
    LaunchedEffect(libraryArtists) {
        val id = selectedArtistId ?: return@LaunchedEffect
        libraryArtists.firstOrNull { it.id == id }?.let { selectedArtist = it.name }
    }
    val subsonicConfig by settingsManager.subsonicConfig.collectAsState()
    val subsonicSendsPassword by settingsManager.subsonicSendsPassword.collectAsState()
    val subsonicMaxBitrate by settingsManager.subsonicMaxBitrate.collectAsState()
    // Held by the view model, which also runs the read: see CalmMusicViewModel.launchServerWork.
    var isServerBusy by viewModel.serverBusy
    var serverStatus by viewModel.serverStatus

    val isLibrarySyncInProgress by remember {
        derivedStateOf { isRescanningLocal || isIngestingLocal }
    }
    val hasAnySongs by remember {
        derivedStateOf { librarySongs.isNotEmpty() }
    }


    var searchSources by remember {
        mutableStateOf(
            settingsManager.getSearchSources()
                ?.let { names -> SearchSource.entries.filterTo(HashSet()) { it.name in names } as Set<SearchSource> }
                ?: SearchSource.entries.toSet(),
        )
    }
    val searchSourcesOffered = buildList {
        add(SearchSource.PHONE)
        if (subsonicConfig != null) add(SearchSource.SERVER)
        if (app.online.available) add(SearchSource.ONLINE)
    }
    fun sourcesOn() = searchSourcesOn(searchSources, searchSourcesOffered)

    fun performSearch() {
        if (searchQuery.isBlank()) return
        // On phone only: the library's own matches show as you type, and nothing is asked of
        // the internet, a link included.
        if (onPhoneOnly) return

        // A link is not searched for: what it points at is read instead, and shown as one row.
        val asked = searchQuery.trim()
        if (app.online.isLink(asked)) {
            if (isSearching) return
            searchedQuery = ""
            searchError = null
            searchSongs = emptyList()
            searchAlbums = emptyList()
            searchArtists = emptyList()
            linkResults = emptyList()
            linkNotice = null
            searchScope.launch {
                isSearching = true
                try {
                    val found = runCatching { app.online.searchLink(asked) }
                        .getOrElse { LinkSearch.Cannot(R.string.library_search_failed) }
                    when (found) {
                        is LinkSearch.Song -> {
                            linkResults = listOf(SearchResult.Song(found.song))
                            app.online.precacheSearch(listOf(found.song.id))
                        }
                        is LinkSearch.Album -> linkResults = listOf(
                            SearchResult.Album(
                                album = found.album,
                                kindLabel = context.resources.getQuantityString(
                                    if (found.isPlaylist) R.plurals.search_link_playlist_count else R.plurals.search_link_album_count,
                                    found.songCount,
                                    found.songCount,
                                ),
                            ),
                        )
                        is LinkSearch.Cannot -> linkNotice = context.getString(found.message)
                    }
                } finally {
                    isSearching = false
                }
            }
            return
        }
        linkResults = null
        linkNotice = null

        // The library answers at once and without a signal; the online catalogue's results join
        // below it when they come.
        searchedQuery = searchQuery.trim()

        // An edition without the online catalogue searches the library alone, and so does a
        // search with YouTube turned off: nothing goes out for it.
        if (isSearching || !app.online.available || SearchSource.ONLINE !in sourcesOn()) return

        searchScope.launch {
            isSearching = true
            searchError = null
            // The last search's YouTube results would otherwise sit under this one's library
            // matches until the new ones arrived.
            searchSongs = emptyList()
            searchAlbums = emptyList()
            searchArtists = emptyList()
            try {
                val found = app.online.search(searchQuery)
                searchSongs = found.songs
                searchAlbums = found.albums
                searchArtists = found.artists

                val topVideoIds = found.songs.take(5).map { it.id }
                app.online.precacheSearch(topVideoIds)
            } catch (e: Exception) {
                searchError = context.getString(R.string.main_search_error)
                searchSongs = emptyList()
                searchAlbums = emptyList()
                searchArtists = emptyList()
            } finally {
                isSearching = false
            }
        }
    }

    suspend fun resyncLocalLibrary(
        folders: Set<String>,
        /** False for the rescan that takes in what a MusicBrainz pass found. */
        lookUp: Boolean = true,
    ) {
        if (isRescanningLocal) return
        isRescanningLocal = true
        localScanProgress = 0f
        isIngestingLocal = false
        localIngestProgress = 0f
        localScanTotalDiscovered = null
        localScanSkippedUnchanged = null
        localScanIndexedNewOrUpdated = null
        localScanDeletedMissing = null
        localScanUnreadableFolders = null
        songsError = null
        try {
            val result = viewModel.resyncLocalLibrary(
                folders = folders,
                onScanProgress = { progress ->
                    localScanProgress = progress.coerceIn(0f, 1f)
                },
                onIngestProgress = { progress ->
                    isIngestingLocal = true
                    localIngestProgress = progress.coerceIn(0f, 1f)
                },
            )

            songsError = result.errorMessage

            result.stats?.let { stats ->
                localScanTotalDiscovered = stats.totalDiscovered
                localScanSkippedUnchanged = stats.skippedUnchanged
                localScanIndexedNewOrUpdated = stats.indexedNewOrUpdated
                localScanDeletedMissing = stats.deletedMissing
                localScanUnreadableFolders = stats.unreadableFolders
            }
            // A playlist counts only what it can play: a folder gone or back changes that.
            playlistsViewModel.refreshPlaylists()
        } finally {
            isRescanningLocal = false
            isIngestingLocal = false
        }
        // Albums whose tags leave gaps are looked up afterwards (full edition), when the reader
        // has turned that on; what is found is taken in by one more scan. Albums already asked
        // about are not asked again, so most scans send nothing.
        if (lookUp && folders.isNotEmpty() && settingsManager.getAlbumDetailsLookupSync()) {
            libraryScope.launch {
                val found = com.wanderwildwood.jimeikin.data.AlbumDetailsLookup.lookUp(appContext) {
                    settingsManager.getAlbumDetailsLookupSync()
                }
                if (found > 0 && settingsManager.getAlbumDetailsLookupSync()) resyncLocalLibrary(folders, lookUp = false)
            }
        }
    }

    fun togglePlayback() {
        nowPlayingSong ?: return
        viewModel.togglePlayback(localMediaController)
        isPlaybackPlaying = !isPlaybackPlaying
    }

    fun startPlaybackFromQueue(
        queue: List<SongUiModel>,
        startIndex: Int,
        isNewQueue: Boolean = true,
    ) {
        if (queue.isEmpty() || startIndex !in queue.indices) return

        val song = queue[startIndex]
        val controller = localMediaController

        val needsLocalController = song.sourceType == "LOCAL_FILE" || song.sourceType == "ONLINE_SEARCH" || song.sourceType == "ONLINE_SEARCH_DOWNLOAD"
        if (needsLocalController && controller == null) {
            libraryScope.launch {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.main_playback_still_starting),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
            return
        }

        viewModel.startPlaybackFromQueue(
            queue = queue,
            startIndex = startIndex,
            isNewQueue = isNewQueue,
            localController = controller,
        )

        showNowPlaying = true
    }

    fun startShuffledPlaybackFromQueue(queue: List<SongUiModel>) {
        if (queue.isEmpty()) return

        viewModel.startShuffledPlaybackFromQueue(
            queue = queue,
            localController = localMediaController,
        )

        showNowPlaying = true
    }

    fun addSongToPlaylist(song: SongUiModel, playlist: PlaylistUiModel) {
        playlistScope.launch {
            var snackbarMessage: String?
            try {
                val result = playlistsViewModel.addSongToPlaylist(song, playlist)
                if (result.newSongCount != null) {
                    val count = result.newSongCount
                    libraryPlaylists = libraryPlaylists.map { existingPlaylist ->
                        if (existingPlaylist.id == playlist.id) {
                            existingPlaylist.copy(songCount = count)
                        } else {
                            existingPlaylist
                        }
                    }
                }
                snackbarMessage = when {
                    result.wasAdded -> context.getString(R.string.main_added_song_to_playlist, song.title, playlist.name)
                    result.alreadyInPlaylist -> context.getString(R.string.main_song_already_in_playlist, playlist.name)
                    else -> null
                }
                if (result.wasAdded || result.alreadyInPlaylist) {
                    showAddToPlaylistDialog = false
                }
            } catch (_: Exception) {
                snackbarMessage = context.getString(R.string.main_song_not_added)
            }
            snackbarMessage?.let { message ->
                snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
        }
    }

    /** A whole album or a whole artist, through the same picker as one song. */
    fun addSongsToPlaylist(songs: List<SongUiModel>, playlist: PlaylistUiModel) {
        playlistScope.launch {
            val message = try {
                val result = playlistsViewModel.addSongsInOrder(
                    playlistId = playlist.id,
                    songs = songs,
                )
                libraryPlaylists = libraryPlaylists.map { existingPlaylist ->
                    if (existingPlaylist.id == playlist.id) {
                        existingPlaylist.copy(songCount = result.totalSongCount)
                    } else {
                        existingPlaylist
                    }
                }
                when {
                    result.addedCount == 0 -> context.getString(R.string.main_all_already_in_playlist, playlist.name)
                    else -> context.resources.getQuantityString(R.plurals.main_added_songs_to_playlist, result.addedCount, result.addedCount, playlist.name)
                }
            } catch (_: Exception) {
                context.getString(R.string.main_songs_not_added)
            }
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = false,
                duration = SnackbarDurationMMD.Short,
            )
        }
    }

    /**
     * Reads the server's whole library in one go and files it beside the music on the card.
     * Browsing then works away from the network; playing one of its songs does not, which the
     * dotted rule under the row says.
     */
    fun connectToMusicServer(entered: com.wanderwildwood.jimeikin.data.SubsonicConfig) {
        if (isServerBusy) return
        isServerBusy = true
        serverStatus = appContext.getString(R.string.main_server_connecting)
        // In the view model's scope, not the screen's, so leaving the screen never cuts a read
        // off half-way; and with the application's context, not the activity's, which a read
        // still going can outlive.
        viewModel.launchServerWork<Unit> {
            // Jellyfin is sent the password once, here, and hands back a token to keep instead.
            // Connecting again with the password left empty uses the sign-in already kept.
            var login = entered
            if (entered.kind == com.wanderwildwood.jimeikin.data.ServerKind.JELLYFIN && entered.password.isNotEmpty()) {
                when (
                    val signedIn = com.wanderwildwood.jimeikin.data.JellyfinClient.signIn(
                        entered,
                        appContext.resources,
                        settingsManager.jellyfinDeviceId(),
                    )
                ) {
                    is com.wanderwildwood.jimeikin.data.SubsonicResult.Failure -> {
                        serverStatus = signedIn.message
                        isServerBusy = false
                        return@launchServerWork
                    }
                    is com.wanderwildwood.jimeikin.data.SubsonicResult.Success -> login = signedIn.value
                }
            }
            val client = settingsManager.clientFor(login, appContext.resources)
            if (client == null) {
                serverStatus = appContext.getString(R.string.service_subsonic_login_refused)
                isServerBusy = false
                return@launchServerWork
            }
            when (val ping = client.ping()) {
                is com.wanderwildwood.jimeikin.data.SubsonicResult.Failure -> {
                    serverStatus = ping.message
                    isServerBusy = false
                    return@launchServerWork
                }
                is com.wanderwildwood.jimeikin.data.SubsonicResult.Success -> Unit
            }

            settingsManager.setSubsonicConfig(login)
            serverStatus = appContext.getString(R.string.main_server_reading_library)

            val database = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app)
            val result = com.wanderwildwood.jimeikin.data.SubsonicSync.sync(
                client = client,
                songDao = database.songDao(),
                albumDao = database.albumDao(),
                artistDao = database.artistDao(),
                playlistDao = database.playlistDao(),
                database = database,
                onProgress = { progress ->
                    serverStatus = when (progress) {
                        is com.wanderwildwood.jimeikin.data.SubsonicProgress.Songs ->
                            appContext.getString(R.string.main_server_reading_songs, progress.done, progress.total)
                        is com.wanderwildwood.jimeikin.data.SubsonicProgress.Albums ->
                            appContext.getString(R.string.main_server_reading_album, progress.done, progress.total)
                        is com.wanderwildwood.jimeikin.data.SubsonicProgress.Folders ->
                            appContext.getString(R.string.main_server_reading_folders, progress.done)
                    }
                },
            )
            serverStatus = when (result) {
                is com.wanderwildwood.jimeikin.data.SubsonicResult.Failure -> result.message
                is com.wanderwildwood.jimeikin.data.SubsonicResult.Success -> {
                    val read = appContext.resources.getQuantityString(R.plurals.main_server_songs_in_library, result.value, result.value)
                    // Said here, to the few it applies to, rather than on the screen for everyone.
                    if (client.sendsPassword) appContext.getString(R.string.main_server_sends_password, read) else read
                }
            }
            viewModel.refreshLibraryFromDatabase()
            // The server's playlists came across too; without this they showed only after a restart.
            playlistsViewModel.refreshPlaylists()
            // Keep server favorites and playlists on the phone, when on: after the read, as part of it.
            if (result is com.wanderwildwood.jimeikin.data.SubsonicResult.Success) {
                ServerKeeping.keep(app, client)?.let { said ->
                    serverStatus = listOfNotNull(serverStatus, said).joinToString("\n")
                }
            }
            isServerBusy = false
        }
    }

    // What a swipe down on a library list set going, said in one line above the list: what it is
    // doing while it does it, then how it went, until the next press.
    var pullSaid by remember { mutableStateOf<String?>(null) }
    var pullOver by remember { mutableStateOf(false) }

    /**
     * A swipe down at the top of Artists, Albums, Songs or Playlists: the server's library is read
     * again where one is connected, and the music folders on the phone after it -- that walk skips
     * every file it has seen unchanged, so it is the same cheap pass Settings' "Read them again" is.
     */
    fun refreshLibraryFromPull() {
        if (isServerBusy || isRescanningLocal) return
        val config = subsonicConfig
        val folders = localMusicFolders
        if (config == null && folders.isEmpty()) return
        libraryScope.launch {
            pullOver = false
            var failure: String? = null
            var favoritesSaid: String? = null
            if (config != null) {
                pullSaid = context.getString(R.string.main_pull_checking_server)
                // The server part runs in the view model's scope (see connectToMusicServer): only
                // the waiting for it ends with the screen, never the read itself.
                val read = viewModel.launchServerWork {
                    val client = settingsManager.clientFor(config, appContext.resources)
                    val database = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app)
                    val result = if (client == null) {
                        com.wanderwildwood.jimeikin.data.SubsonicResult.Failure(appContext.getString(R.string.service_jellyfin_signed_out))
                    } else com.wanderwildwood.jimeikin.data.SubsonicSync.sync(
                        client = client,
                        songDao = database.songDao(),
                        albumDao = database.albumDao(),
                        artistDao = database.artistDao(),
                        playlistDao = database.playlistDao(),
                        onProgress = {},
                        database = database,
                    )
                    viewModel.refreshLibraryFromDatabase()
                    playlistsViewModel.refreshPlaylists()
                    // Keep server favorites and playlists on the phone, when on: after the read, as part of it.
                    val favorites = if (client != null && result is com.wanderwildwood.jimeikin.data.SubsonicResult.Success) {
                        ServerKeeping.keep(app, client)
                    } else {
                        null
                    }
                    result to favorites
                }.await()
                val result = read.first
                favoritesSaid = read.second
                if (result is com.wanderwildwood.jimeikin.data.SubsonicResult.Failure) failure = result.message
            }
            if (folders.isNotEmpty()) {
                pullSaid = context.getString(R.string.main_pull_reading_folders)
                resyncLocalLibrary(folders)
                if (failure == null) failure = songsError
            }
            // The card's .m3u files are read by the walk too.
            if (folders.isNotEmpty()) playlistsViewModel.refreshPlaylists()
            pullSaid = failure
                ?: listOfNotNull(context.getString(R.string.main_pull_up_to_date), favoritesSaid).joinToString(" ")
            pullOver = true
        }
    }
    val libraryPull: (() -> Unit)? =
        if (subsonicConfig != null || localMusicFolders.isNotEmpty()) ({ refreshLibraryFromPull() }) else null

    // The stations kept from the directory. They are not in the library and never join a queue
    // of songs: a live stream has no length, cannot be shuffled, and would be the one row in a
    // list of records that is not a record.
    var keptRadioStations by remember { mutableStateOf<List<com.wanderwildwood.jimeikin.data.RadioStationEntity>>(emptyList()) }

    // The magnifying glass in the top bar means something different on the Radio tab: stations
    // and places, not songs. The chrome flips this rather than navigating away.
    var radioSearchOpen by remember { mutableStateOf(false) }

    suspend fun reloadRadioStations() {
        val dao = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app).radioStationDao()
        keptRadioStations = withContext(Dispatchers.IO) { dao.getAll() }
    }

    LaunchedEffect(Unit) { reloadRadioStations() }

    // Favourite stations and the music server's radio list kept the same (RadioServerSync).
    // Quiet unless asked for with a pull, which says how it went.
    fun syncRadioWithServer(asked: Boolean = false) {
        libraryScope.launch {
            val outcome = com.wanderwildwood.jimeikin.data.RadioServerSync.sync(app)
            reloadRadioStations()
            if (!asked) return@launch
            val message = when (outcome) {
                com.wanderwildwood.jimeikin.data.RadioServerSync.Outcome.NoServer -> null
                is com.wanderwildwood.jimeikin.data.RadioServerSync.Outcome.Synced ->
                    context.getString(if (outcome.readOnly) R.string.radio_sync_read_only else R.string.radio_sync_done)
                is com.wanderwildwood.jimeikin.data.RadioServerSync.Outcome.Failed ->
                    context.getString(R.string.radio_sync_failed, outcome.message)
            } ?: return@launch
            snackbarHostState.showSnackbar(message = message, withDismissAction = false, duration = SnackbarDurationMMD.Short)
        }
    }

    fun keepRadioStation(channel: com.wanderwildwood.jimeikin.data.RadioChannel) {
        libraryScope.launch {
            // The stream url is stored, rather than looked up again at play time. That is what
            // lets a kept station outlive the directory it was found in.
            val stream = channel.streamUrl
            val dao = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app).radioStationDao()
            withContext(Dispatchers.IO) {
                dao.keep(
                    com.wanderwildwood.jimeikin.data.RadioStationEntity(
                        id = channel.id,
                        title = channel.title,
                        place = channel.place,
                        country = channel.country,
                        streamUrl = stream,
                        keptAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            reloadRadioStations()
            syncRadioWithServer()
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.main_station_kept, channel.title),
                withDismissAction = false,
                duration = SnackbarDurationMMD.Short,
            )
        }
    }

    /**
     * Hearing a station that has not been kept.
     *
     * Its stream is used now and not written down, which is the difference between listening
     * and keeping: nothing is stored until you hold the row.
     */
    fun playRadioChannel(channel: com.wanderwildwood.jimeikin.data.RadioChannel) {
        libraryScope.launch {
            val stream = channel.streamUrl
            startPlaybackFromQueue(
                queue = listOf(
                    SongUiModel(
                        id = "RADIO:" + channel.id,
                        title = channel.title,
                        artist = listOf(channel.place, channel.country)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        sourceType = "RADIO",
                        audioUri = stream,
                    ),
                ),
                startIndex = 0,
            )
        }
    }

    /**
     * A station added by its address, already checked to play. Kept in the same table as the
     * directory ones and played the same way; its id is its address, so adding the same
     * stream twice keeps it once, and the line under it names the server it comes from.
     */
    fun keepAddressStation(name: String, streamUrl: String) {
        libraryScope.launch {
            val dao = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app).radioStationDao()
            withContext(Dispatchers.IO) {
                dao.keep(
                    com.wanderwildwood.jimeikin.data.RadioStationEntity(
                        id = "ADDRESS:$streamUrl",
                        title = name,
                        place = android.net.Uri.parse(streamUrl).host.orEmpty(),
                        country = "",
                        streamUrl = streamUrl,
                        keptAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            reloadRadioStations()
            syncRadioWithServer()
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.main_station_kept, name),
                withDismissAction = false,
                duration = SnackbarDurationMMD.Short,
            )
        }
    }

    fun forgetRadioStation(station: com.wanderwildwood.jimeikin.data.RadioStationEntity) {
        libraryScope.launch {
            val dao = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app).radioStationDao()
            withContext(Dispatchers.IO) { dao.forget(station.id) }
            reloadRadioStations()
            syncRadioWithServer()
        }
    }

    fun moveRadioStation(station: com.wanderwildwood.jimeikin.data.RadioStationEntity, folder: String) {
        libraryScope.launch {
            val dao = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app).radioStationDao()
            withContext(Dispatchers.IO) { dao.setFolder(station.id, folder.trim()) }
            reloadRadioStations()
        }
    }

    fun renameRadioFolder(from: String, to: String) {
        libraryScope.launch {
            val dao = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app).radioStationDao()
            withContext(Dispatchers.IO) { dao.renameFolder(from, to.trim()) }
            reloadRadioStations()
        }
    }

    /** The server keeps everything; this phone stops listing it. */
    fun forgetMusicServer() {
        libraryScope.launch {
            // A Jellyfin sign-in is ended on the server too, so the token kept until now stops
            // working there. Forgetting goes ahead whether or not the server can be reached.
            (settingsManager.serverClient(context.resources) as? com.wanderwildwood.jimeikin.data.JellyfinClient)?.signOut()
            val database = com.wanderwildwood.jimeikin.data.CalmMusicDatabase.getDatabase(app)
            com.wanderwildwood.jimeikin.data.SubsonicSync.forget(
                songDao = database.songDao(),
                albumDao = database.albumDao(),
                artistDao = database.artistDao(),
                playlistDao = database.playlistDao(),
            )
            settingsManager.setSubsonicConfig(null)
            com.wanderwildwood.jimeikin.data.RadioServerSync.forget(app)
            serverStatus = context.getString(R.string.main_server_forgotten)
            viewModel.refreshLibraryFromDatabase()
            playlistsViewModel.refreshPlaylists()
        }
    }

    /**
     * Downloads a whole album, everything by an artist, or a playlist.
     *
     * Into the one queue, which takes them one at a time and in order: a phone on a home
     * network gains nothing from six downloads competing, and in sequence the list fills from
     * the top, which is legible while it happens. Songs already here are skipped, and so is
     * one already waiting, so pressing it twice costs nothing and finishes what a first press
     * did not. How it goes is said along the bottom of the screen and in Downloads.
     */
    /**
     * Who a YouTube download is filed under. On an album's page, or from an album's own row, the
     * album's artist: a record with a guest on most tracks was otherwise filed under a different
     * collaboration for each song, and showed as the same album five times. Elsewhere the
     * library's album of that name where there is one, and otherwise the song's own artist.
     */
    fun albumArtistFor(song: SongUiModel, pageAlbum: AlbumUiModel?): String? =
        pageAlbum?.artist?.takeIf { it.isNotBlank() }
            ?: song.album?.let { title -> libraryAlbums.find { it.title.equals(title, ignoreCase = true) }?.artist }

    fun keepAllOnPhone(songs: List<SongUiModel>, pageAlbum: AlbumUiModel?) {
        // Asked for by hand, those "Keep recently played songs" already kept included: they are
        // the reader's now, and that rule never takes them off the phone again.
        RecentKeeping.release(
            app,
            songs.filter { it.sourceType == com.wanderwildwood.jimeikin.data.SubsonicDownloader.SOURCE_TYPE }.map { it.id },
        )
        val fromOnline = if (app.online.available) {
            // Not one already downloaded: a listing from YouTube names its songs by video
            // even once they are here, and every one of them used to be fetched again.
            app.online.leftToDownload(songs, onlineDownloads, downloadQueue::isUnderway)
        } else {
            emptyList()
        }
        val fromServer = songs.filter {
            it.sourceType == com.wanderwildwood.jimeikin.data.SubsonicSync.SOURCE_TYPE && !downloadQueue.isUnderway(it.id)
        }
        if (fromServer.isEmpty() && fromOnline.isEmpty()) {
            libraryScope.launch {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.main_all_on_phone_already),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
        } else {
            askForNotificationsOnce()
            // In the order they were listed, so an album arrives from its first track.
            songs.forEach { song ->
                when (song) {
                    in fromServer -> downloadQueue.enqueueServer(song)
                    in fromOnline -> downloadQueue.enqueueOnline(song, albumArtistFor(song, pageAlbum))
                }
            }
            val total = fromServer.size + fromOnline.size
            libraryScope.launch {
                snackbarHostState.showSnackbar(
                    message = context.resources.getQuantityString(R.plurals.main_keeping_songs, total, total),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
        }
    }

    val onKeepAllOnPhone: (List<SongUiModel>) -> Unit = { songs -> keepAllOnPhone(songs, null) }

    /**
     * Downloads one song from its menu: a server song, or a YouTube one where YouTube is the
     * streaming provider. Into the same queue as everything else.
     */
    fun keepOnPhone(song: SongUiModel, pageAlbum: AlbumUiModel?) {
        if (song.sourceType == "ONLINE_SEARCH" && app.online.copyOf(song, onlineDownloads) != null) {
            libraryScope.launch {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.main_song_on_phone_already, song.title),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
            return
        }
        val queued = when {
            song.sourceType == com.wanderwildwood.jimeikin.data.SubsonicSync.SOURCE_TYPE -> {
                downloadQueue.enqueueServer(song)
                true
            }
            song.sourceType == "ONLINE_SEARCH" && app.online.available -> {
                downloadQueue.enqueueOnline(song, albumArtistFor(song, pageAlbum))
                true
            }
            else -> false
        }
        if (queued) askForNotificationsOnce()
        libraryScope.launch {
            snackbarHostState.showSnackbar(
                message = if (queued) {
                    context.getString(R.string.main_keeping_song, song.title)
                } else {
                    context.getString(R.string.main_not_on_a_server)
                },
                withDismissAction = false,
                duration = SnackbarDurationMMD.Short,
            )
        }
    }

    val onKeepOnPhone: (SongUiModel) -> Unit = { song -> keepOnPhone(song, null) }

    val onAddToPlaylist: (SongUiModel) -> Unit = { song ->
        songsToAddToPlaylist = listOf(song)
        showAddToPlaylistDialog = true
    }

    // Queueing changes nothing the reader can see - the same song goes on playing - so each
    // of these says what it did. Naming the song rather than the position, because "next"
    // and "last" are the two things the reader already knows from which one they pressed.
    val onPlayNext: (SongUiModel) -> Unit = { song ->
        viewModel.enqueue(listOf(song), playNext = true, localController = localMediaController)
        libraryScope.launch {
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.main_plays_next, song.title),
                withDismissAction = false,
                duration = SnackbarDurationMMD.Short,
            )
        }
    }

    val onAddToQueue: (SongUiModel) -> Unit = { song ->
        viewModel.enqueue(listOf(song), playNext = false, localController = localMediaController)
        libraryScope.launch {
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.main_added_to_queue, song.title),
                withDismissAction = false,
                duration = SnackbarDurationMMD.Short,
            )
        }
    }

    val onAddAllToPlaylist: (List<SongUiModel>) -> Unit = { songs ->
        if (songs.isNotEmpty()) {
            songsToAddToPlaylist = songs
            showAddToPlaylistDialog = true
        }
    }

    val onRemoveFromLibrary: (SongUiModel) -> Unit = { song ->
        libraryScope.launch {
            try {
                val removed = viewModel.removeSongFromLibrary(song)
                snackbarHostState.showSnackbar(
                    message = context.getString(if (removed) R.string.main_removed_from_library else R.string.main_download_file_kept),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.main_failed_to_remove, e.message),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
        }
    }

    val onDelete: (SongUiModel) -> Unit = { song ->
        libraryScope.launch {
            when (song.sourceType) {
                "ONLINE_SEARCH" -> {
                    if (downloadQueue.isUnderway(song.id)) {
                        downloadQueue.cancelSong(song.id)
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.main_deleting_download),
                            withDismissAction = false,
                            duration = SnackbarDurationMMD.Short,
                        )
                    }
                }

                com.wanderwildwood.jimeikin.data.SubsonicDownloader.SOURCE_TYPE -> {
                    val success = runCatching { viewModel.unkeepServerSong(song) }.getOrDefault(false)
                    snackbarHostState.showSnackbar(
                        message = if (success) context.getString(R.string.main_removed_download) else context.getString(R.string.main_could_not_remove_download),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }

                "LOCAL_FILE", "ONLINE_SEARCH_DOWNLOAD" -> {
                    val success = try {
                        viewModel.deleteLocalMediaSong(song)
                    } catch (_: Exception) {
                        false
                    }
                    val isDownload = song.sourceType == "ONLINE_SEARCH_DOWNLOAD"

                    snackbarHostState.showSnackbar(
                        message = when {
                            isDownload && success -> context.getString(R.string.main_removed_download)
                            isDownload -> context.getString(R.string.main_download_file_kept)
                            success -> context.getString(R.string.main_deleted_file)
                            else -> context.getString(R.string.main_could_not_delete_file)
                        },
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }

                else -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.main_streamed_nothing_to_delete),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
            }
        }
    }

    LaunchedEffect(currentDestination) {
        if (currentDestination?.route == Screen.Search.route) {
            focusRequester.requestFocus()
        } else {
            app.online.clearSearchWindow()
        }
        if (currentDestination?.route != Screen.Playlists.route && isPlaylistsEditMode) {
            isPlaylistsEditMode = false
            playlistEditSelectionIds.clear()
            playlistEditSelectionCount = 0
        }
        val isPlaylistDetails = currentDestination.isPlaylistDetails()

        if (!isPlaylistDetails && isPlaylistDetailsEditMode) {
            isPlaylistDetailsEditMode = false
            playlistDetailsSelectionIds.clear()
            playlistDetailsSelectionCount = 0
        }
    }

    // On screen the back affordance in an edit mode is an X that cancels; the hardware
    // button used to leave the screen instead, silently dropping the selection. The two
    // agree now.
    BackHandler(enabled = isPlaylistsEditMode || isPlaylistDetailsEditMode) {
        if (isPlaylistsEditMode) {
            isPlaylistsEditMode = false
            playlistEditSelectionIds.clear()
            playlistEditSelectionCount = 0
        }
        if (isPlaylistDetailsEditMode) {
            isPlaylistDetailsEditMode = false
            playlistDetailsSelectionIds.clear()
            playlistDetailsSelectionCount = 0
        }
    }

    LaunchedEffect(libraryPlaylistsState) {
        libraryPlaylists = libraryPlaylistsState
    }

    LaunchedEffect(playbackQueue) {
        app.playbackStateManager.updateQueue(playbackQueue)
    }

    LaunchedEffect(nowPlayingSong, isPlaybackPlaying) {
        if (nowPlayingSong != null) {
            app.playbackStateManager.updateState(
                songId = nowPlayingSong.id,
                title = nowPlayingSong.title,
                artist = nowPlayingSong.artist,
                isPlaying = isPlaybackPlaying,
                sourceType = nowPlayingSong.sourceType,
            )
        } else {
            app.playbackStateManager.clearState()
        }
    }

    // One controller per screen, let go with the screen. A screen rebuilt (a language or font
    // size change) used to leave its old controller bound to the service for the rest of the
    // process, keeping the service from ever going idle.
    DisposableEffect(Unit) {
        val context = appContext
        val future = try {
            val sessionToken = SessionToken(
                context,
                ComponentName(context, PlaybackService::class.java)
            )
            MediaController.Builder(context, sessionToken).buildAsync().also { future ->
                future.addListener({
                    try {
                        localMediaController = future.get()
                    } catch (_: Exception) {
                    }
                }, ContextCompat.getMainExecutor(context))
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to connect to PlaybackService", e)
            null
        }
        onDispose {
            // The view model outlives this screen; it stops reading the controller before it goes.
            viewModel.stopLocalPlaybackMonitoring()
            PlaybackService.registerErrorCallback(null)
            future?.let { MediaController.releaseFuture(it) }
        }
    }

    // A file another app handed over, played on its own as soon as there is a player to play
    // it. Also after the library's first load, which puts the last queue back and would
    // otherwise land on top of this one.
    var fileToOpen by remember { mutableStateOf<Uri?>(null) }
    LaunchedEffect(openedFile) {
        if (openedFile != null) {
            fileToOpen = openedFile
            onOpenedFileTaken()
        }
    }
    // Android's own question before a download another install wrote can be deleted.
    val deleteConsent by viewModel.deleteConsent.collectAsState()
    val askToDelete = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.answerDeleteConsent(result.resultCode == android.app.Activity.RESULT_OK)
    }
    LaunchedEffect(deleteConsent) {
        val asked = deleteConsent ?: return@LaunchedEffect
        runCatching {
            askToDelete.launch(androidx.activity.result.IntentSenderRequest.Builder(asked.request).build())
        }.onFailure { viewModel.answerDeleteConsent(false) }
    }
    var fileWaitingForAccess by remember { mutableStateOf<Uri?>(null) }
    val askForMediaAccess = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val uri = fileWaitingForAccess
        fileWaitingForAccess = null
        if (granted) {
            fileToOpen = uri
        } else {
            libraryScope.launch {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.opened_file_needs_access),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
        }
    }
    LaunchedEffect(fileToOpen, localMediaController, isLoadingSongs) {
        val uri = fileToOpen ?: return@LaunchedEffect
        if (localMediaController == null || isLoadingSongs) return@LaunchedEffect
        // Taken off before the work is started elsewhere: clearing it changes this effect's
        // key, which cancels the effect, and would cancel the reading with it.
        fileToOpen = null
        libraryScope.launch {
            // A web address: the catalogue plays it or says why it cannot (never a crash).
            if (uri.scheme == "http" || uri.scheme == "https") {
                val outcome = runCatching { app.online.openLink(uri.toString()) }.getOrNull()
                when (outcome) {
                    is LinkOutcome.Play -> {
                        startPlaybackFromQueue(queue = outcome.songs, startIndex = 0)
                        if (outcome.note != 0) {
                            snackbarHostState.showSnackbar(
                                message = context.getString(outcome.note),
                                withDismissAction = false,
                                duration = SnackbarDurationMMD.Short,
                            )
                        }
                        // The rest of a playlist, read while the first songs play, joins the
                        // end of the queue.
                        val more = outcome.more?.let { fetch -> runCatching { fetch() }.getOrNull() }
                        if (more != null) {
                            viewModel.enqueue(more.songs, playNext = false, localController = localMediaController)
                            more.message?.let {
                                snackbarHostState.showSnackbar(
                                    message = it,
                                    withDismissAction = false,
                                    duration = SnackbarDurationMMD.Short,
                                )
                            }
                        }
                    }
                    is LinkOutcome.Cannot -> snackbarHostState.showSnackbar(
                        message = context.getString(outcome.message),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                    null -> snackbarHostState.showSnackbar(
                        message = context.getString(R.string.opened_file_unreadable),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
                return@launch
            }
            val song = withContext(Dispatchers.IO) {
                if (SongLink.isLink(uri)) SongLink.read(appContext, uri) else OpenedFile.read(appContext, uri)
            }
            if (song != null) {
                startPlaybackFromQueue(queue = listOf(song), startIndex = 0)
                return@launch
            }
            // A file named by its path can only be read with access to the phone's music files,
            // which is asked for here, when it is needed, and nowhere else.
            val permission = if (android.os.Build.VERSION.SDK_INT >= 33) {
                android.Manifest.permission.READ_MEDIA_AUDIO
            } else {
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val allowed = ContextCompat.checkSelfPermission(context, permission) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (OpenedFile.needsMediaAccess(uri) && !allowed) {
                fileWaitingForAccess = uri
                askForMediaAccess.launch(permission)
            } else {
                snackbarHostState.showSnackbar(
                    message = context.getString(R.string.opened_file_unreadable),
                    withDismissAction = false,
                    duration = SnackbarDurationMMD.Short,
                )
            }
        }
    }

    LaunchedEffect(localMediaController) {
        val controller = localMediaController ?: return@LaunchedEffect
        viewModel.startLocalPlaybackMonitoring(controller)

        // The song stopped for want of a login has already said why, and still raises a player
        // error a moment later; that one is not said twice. Cleared when play is pressed again.
        var stoppedFor: String? = null
        var wasPlaying = false
        PlaybackService.registerErrorCallback { error ->
            var cause: Throwable? = error
            var lastCause: Throwable? = null
            while (cause != null && cause !== lastCause) {
                lastCause = cause
                cause = cause.cause
            }
            val root = lastCause ?: error
            val className = root.javaClass.name
            val message = root.message ?: error.message ?: ""

            val unplayable = app.online.unplayableMessage(className, message)
            if (unplayable != null) {
                libraryScope.launch {
                    snackbarHostState.showSnackbar(
                        message = context.getString(unplayable),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
                viewModel.playNextInQueue(controller)
            } else {
                val failedId = controller.currentMediaItem?.mediaId
                // Whatever the dialog says, the player is stopped: playWhenReady stays on after
                // an error, which left the notification and the lock screen saying Playing.
                // Play prepares the song again.
                controller.pause()
                if (failedId != null && failedId == stoppedFor) return@registerErrorCallback
                val status = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                    .firstOrNull()?.responseCode
                val server = streamsFromServer(viewModel, failedId)
                val online = isOnline(appContext)
                val signedIn = settingsManager.subsonicConfig.value != null
                // A song from a chosen folder: is that folder still there? A card swapped for
                // another fails deep in Android with an argument error, which on its own would
                // only have said "something went wrong". Asked off the main thread: it is a
                // question to the card.
                val songUri = viewModel.playbackState.value.nowPlayingSong
                    ?.takeIf { it.id == failedId }?.audioUri ?: failedId
                val songTree = songUri?.let(MusicFolderSongs::treeOf)
                launch {
                    val treeReadable = songTree?.let { withContext(Dispatchers.IO) { FolderReach.isReadable(appContext, it) } }
                    val gone = MusicFolderSongs.folderGone(songUri, treeReadable)
                    troubleFolder = if (gone) {
                        MusicFolderSongs.folderOf(songUri!!, settingsManager.getLocalMusicFoldersSync()) ?: songTree
                    } else {
                        null
                    }
                    playbackTrouble = PlaybackTrouble.fromError(
                        errorCode = error.errorCode,
                        httpStatus = status,
                        streamsFromServer = server,
                        online = online,
                        serverSignedIn = signedIn,
                        folderGone = gone,
                    )
                    // The library hides that folder's songs from now on, until it reads again.
                    if (gone && songTree != null && songTree !in FolderReach.unreadable.value &&
                        songTree in settingsManager.getLocalMusicFoldersSync()
                    ) {
                        FolderReach.update(settingsManager.getLocalMusicFoldersSync(), FolderReach.unreadable.value + songTree)
                        viewModel.refreshLibraryFromDatabase()
                        playlistsViewModel.refreshPlaylists()
                    }
                }
            }
        }

        // Two failures raise no error at all: a server song with no login, which sat "playing"
        // at 0:00, and a server song that never finishes loading. Both are watched for on the
        // player's own events, not on a timer, so nothing runs while it is idle.
        var stalledFor: String? = null
        var stallWatch: Job? = null
        fun check() {
            val id = controller.currentMediaItem?.mediaId
            if (!controller.playWhenReady) stalledFor = null
            if (controller.playWhenReady && !wasPlaying) stoppedFor = null
            wasPlaying = controller.playWhenReady
            val server = streamsFromServer(viewModel, id)
            val signedIn = settingsManager.subsonicConfig.value != null
            if (controller.playWhenReady && id != null && id != stoppedFor) {
                PlaybackTrouble.beforePlaying(server, signedIn)?.let { trouble ->
                    stoppedFor = id
                    controller.pause()
                    playbackTrouble = trouble
                    return
                }
            }
            stallWatch?.cancel()
            if (server && controller.playWhenReady && controller.playbackState == Player.STATE_BUFFERING) {
                stallWatch = launch {
                    delay(PlaybackTrouble.STALL_MS)
                    val stillId = controller.currentMediaItem?.mediaId
                    if (controller.playWhenReady && controller.playbackState == Player.STATE_BUFFERING &&
                        stillId == id && id != stalledFor
                    ) {
                        stalledFor = id
                        playbackTrouble = PlaybackTrouble.stalled(
                            online = isOnline(appContext),
                            serverSignedIn = settingsManager.subsonicConfig.value != null,
                        )
                    }
                }
            }
        }
        val watcher = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = check()
        }
        controller.addListener(watcher)
        check()
        try {
            awaitCancellation()
        } finally {
            controller.removeListener(watcher)
            stallWatch?.cancel()
        }
    }

    LaunchedEffect(localMusicFolders) {
        delay(500L)
        resyncLocalLibrary(localMusicFolders)
    }

    // The activity is singleTask, so coming back to a resident app never re-ran the scan:
    // songs copied to the card while the app sat in the background stayed invisible until it
    // was killed. Files whose size and date are unchanged are skipped, so a repeat is the
    // directory walk and nothing else.
    //
    // Six hours, not five minutes. Five minutes meant that on a large card every return to
    // the app after a short absence started another full walk - work the reader did not ask
    // for, in the background, on battery. A card gains music on the order of days, so the
    // rare case where a rescan is wanted has a button on it: Settings, "Read them again".
    LaunchedEffect(resumeCount) {
        if (resumeCount == 0 || localMusicFolders.isEmpty()) return@LaunchedEffect
        val sinceLastScan = System.currentTimeMillis() - settingsManager.getLastLocalLibraryScanMillis()
        // Each folder is looked at on every return - one question to the card each - and the
        // folders read at once when one has gone (a card taken out or swapped while the app was
        // away) or come back: its songs leave the lists, or return to them, without waiting
        // six hours or a trip to Settings.
        val unreadable = FolderReach.unreadable.value
        val changed = withContext(Dispatchers.IO) {
            localMusicFolders.any { folder -> FolderReach.isReadable(appContext, folder) == (folder in unreadable) }
        }
        if (changed || sinceLastScan > 6 * 60 * 60 * 1000L) {
            resyncLocalLibrary(localMusicFolders)
        }
    }

    // Read once, before the graph is built: a NavHost keeps the start destination it was
    // given, so this is a question with one chance to be asked.
    val startTabRoute = remember {
        settingsManager.getLastLibraryTab(navItems.map { it.route }, Screen.Songs.route)
    }

    val openStreamingSettings: () -> Unit = {
        navController.navigate(Screen.Settings.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openLocalSettings: () -> Unit = {
        navController.navigate(Screen.Settings.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // The picker itself, from the empty library as from Settings: a "Choose a folder" that only
    // led to Settings left the choosing still to find. The new folder is read at once, by the
    // LaunchedEffect on the folder list.
    // A folder chosen in place of one that cannot be read any more (a card swapped or
    // reformatted): the old one is let go when the new one is taken, and the scan that follows
    // hands its songs' hearts and playlist places to the same songs found in the new one.
    var replacingFolder by rememberSaveable { mutableStateOf<String?>(null) }
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = FilesOpenTree(),
    ) { uri ->
        val replacing = replacingFolder
        replacingFolder = null
        if (uri != null) {
            val flags =
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
            }
            val chosen = uri.toString()
            if (replacing != null && replacing in settingsManager.getLocalMusicFoldersSync()) {
                if (replacing == chosen) {
                    // The same folder, readable again (the card back in): read it now.
                    libraryScope.launch { resyncLocalLibrary(settingsManager.getLocalMusicFoldersSync()) }
                } else {
                    settingsManager.replaceLocalMusicFolder(replacing, chosen)
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(replacing), flags)
                    }
                }
            } else {
                settingsManager.addLocalMusicFolder(chosen)
            }
        }
    }
    val chooseFolder: () -> Unit = {
        runCatching { folderPickerLauncher.launch(initialFolderPickerUri(context)) }
            .onFailure { openLocalSettings() }
    }
    val chooseFolderAgain: (String) -> Unit = { folder ->
        replacingFolder = folder
        runCatching { folderPickerLauncher.launch(initialFolderPickerUri(context)) }
            .onFailure {
                replacingFolder = null
                openLocalSettings()
            }
    }
    // An empty library whose only folder cannot be read (the card swapped) chooses one in its place.
    val chooseFolderForEmptyLibrary: () -> Unit = {
        FolderReach.unreadable.value.singleOrNull()?.let { chooseFolderAgain(it) } ?: chooseFolder()
    }

    val openMusicServer: () -> Unit = {
        navController.navigate(Screen.MusicServer.route) { launchSingleTop = true }
    }

    playbackTrouble?.let { trouble ->
        TroubleDialog(
            trouble = trouble,
            onFix = { t ->
                playbackTrouble = null
                when (t) {
                    Trouble.SERVER_SIGNED_OUT, Trouble.SERVER_REFUSED, Trouble.SERVER_UNREACHABLE -> {
                        // The server page sits under the full-screen player, so the player goes first.
                        showNowPlaying = false
                        openMusicServer()
                    }
                    Trouble.FOLDER_GONE -> troubleFolder?.let(chooseFolderAgain) ?: chooseFolder()
                    Trouble.NO_INTERNET -> openSystemPage(context, Intent(Settings.ACTION_WIRELESS_SETTINGS))
                    Trouble.NO_FILE_ACCESS -> openSystemPage(
                        context,
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                    else -> Unit
                }
            },
            onDismiss = { playbackTrouble = null },
        )
    }

    fun NavGraphBuilder.playlistsNavGraph() {
        composable(Screen.Playlists.route) {
            PlaylistsScreen(
                playlists = libraryPlaylists,
                isInEditMode = isPlaylistsEditMode,
                onPlaylistClick = { playlist: PlaylistUiModel ->
                    selectedPlaylist = playlist
                    navController.navigate(playlistDetailsRoute(playlist.id)) {
                        launchSingleTop = true
                    }
                },
                onAddPlaylistClick = {
                    selectedPlaylist = null
                    navController.navigate(Screen.PlaylistEdit.route) {
                        launchSingleTop = true
                    }
                },
                onSelectionChanged = { selectedIds ->
                    playlistEditSelectionIds.clear()
                    playlistEditSelectionIds.addAll(selectedIds)
                    playlistEditSelectionCount = selectedIds.size
                },
                heartedCount = heartedSongs.size,
                onHeartedClick = {
                    navController.navigate(Screen.Hearted.route) { launchSingleTop = true }
                },
                onPullAtTop = libraryPull,
                onEditClick = { isPlaylistsEditMode = true },
                emptyNote = onPhoneOnlyEmpty,
            )
        }

        composable(Screen.Hearted.route) {
            HeartedScreen(
                songs = heartedSongs,
                currentSongId = currentSongId,
                librarySongIds = librarySongIds,
                onPlaySongClick = { song, songs ->
                    val index = songs.indexOfFirst { it.id == song.id }
                    startPlaybackFromQueue(songs, if (index >= 0) index else 0)
                },
                onShuffleClick = { songs -> startShuffledPlaybackFromQueue(songs) },
                onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                onRemoveFromLibraryClick = onRemoveFromLibrary,
                onDeleteClick = onDelete,
                onKeepOnPhoneClick = onKeepOnPhone,
                onKeepAllClick = onKeepAllOnPhone,
                canKeepOnline = app.online.available,
            )
        }

        composable(
            route = "${Screen.PlaylistDetails.route}/{playlistId}",
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
        ) { backStackEntry ->
            val playlistId = backStackEntry.arguments?.getString("playlistId")

            LaunchedEffect(playlistId, libraryPlaylists) {
                if (playlistId != null && (selectedPlaylist == null || selectedPlaylist?.id != playlistId)) {
                    val found = libraryPlaylists.find { it.id == playlistId }
                    if (found != null) {
                        selectedPlaylist = found
                    }
                }
            }

            PlaylistDetailsScreen(
                playlistId = playlistId,
                playbackViewModel = viewModel,
                playlistsViewModel = playlistsViewModel,
                isInEditMode = isPlaylistDetailsEditMode,
                selectedSongIds = playlistDetailsSelectionIds.toSet(),
                onSongSelectionChange = { songId, isSelected ->
                    if (isSelected) {
                        playlistDetailsSelectionIds.add(songId)
                    } else {
                        playlistDetailsSelectionIds.remove(songId)
                    }
                    playlistDetailsSelectionCount = playlistDetailsSelectionIds.size
                },
                onPlaySongClick = { song: SongUiModel, songs: List<SongUiModel> ->
                    val index = songs.indexOfFirst { it.id == song.id }
                    val startIndex = if (index >= 0) index else 0
                    startPlaybackFromQueue(songs, startIndex)
                },
                onAddSongsClick = {
                    if (selectedPlaylist != null) {
                        playlistAddSongsSelectionIds = emptySet()
                        navController.navigate(Screen.PlaylistAddSongs.route) {
                            launchSingleTop = true
                        }
                    }
                },
                onShuffleClick = { songs ->
                    startShuffledPlaybackFromQueue(songs)
                },
                onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                onRemoveFromLibraryClick = onRemoveFromLibrary,
                onDeleteClick = onDelete,
                onKeepOnPhoneClick = onKeepOnPhone,
                onKeepAllClick = onKeepAllOnPhone,
                canKeepOnline = app.online.available,
            )
        }
        composable(Screen.PlaylistAddSongs.route) {
            var existingIds by remember { mutableStateOf(emptySet<String>()) }
            LaunchedEffect(selectedPlaylist?.id) {
                val id = selectedPlaylist?.id
                if (id != null) {
                    try {
                        val songs = playlistsViewModel.getPlaylistSongs(id)
                        existingIds = songs.map { it.id }.toSet()
                    } catch (_: Exception) {
                    }
                }
            }
            val candidateSongs = librarySongs.filter { it.id !in existingIds }

            PlaylistAddSongsScreen(
                songs = candidateSongs,
                initialSelectedSongIds = playlistAddSongsSelectionIds,
                onSelectionChanged = { selectedIds ->
                    playlistAddSongsSelectionIds = selectedIds
                },
            )
        }
        composable(Screen.PlaylistEdit.route) {
            val editing = selectedPlaylist
            PlaylistEditScreen(
                initialName = editing?.name ?: "",
                isEditing = editing != null,
                onConfirm = { newName ->
                    val trimmed = newName.trim()
                    if (trimmed.isEmpty()) return@PlaylistEditScreen
                    playlistScope.launch {
                        var navigatedToDetails = false
                        var shouldPopBack = false
                        try {
                            val songsToAdd = pendingAddToNewPlaylistSongs
                            val editingPlaylist = editing

                            val result = playlistsViewModel.createOrUpdatePlaylist(
                                params = PlaylistsViewModel.EditPlaylistParams(
                                    playlistId = editingPlaylist?.id,
                                    name = trimmed,
                                    description = editingPlaylist?.description,
                                    songsToAdd = songsToAdd,
                                )
                            )

                            val playlists = playlistsViewModel.refreshPlaylists()
                            libraryPlaylists = playlists

                            val finalPlaylistId = result.playlistId
                            val targetPlaylist = libraryPlaylists.firstOrNull { it.id == finalPlaylistId }
                                ?: PlaylistUiModel(
                                    id = finalPlaylistId,
                                    name = trimmed,
                                    description = null,
                                    songCount = result.songCount,
                                )

                            selectedPlaylist = targetPlaylist
                            navigatedToDetails = true

                            // The name screen gives way to the playlist, whatever it was
                            // opened from. This used to pop back to the Playlists tab, which
                            // is not on the stack when the playlist was made from a song's
                            // menu on another tab - so back from the new playlist landed on
                            // the name screen again. A rename also drops the page it was
                            // opened from, so back does not show the playlist twice.
                            navController.popBackStack(Screen.PlaylistEdit.route, inclusive = true)
                            if (navController.currentDestination.isPlaylistDetails()) {
                                navController.popBackStack()
                            }
                            navController.navigate(playlistDetailsRoute(finalPlaylistId)) {
                                launchSingleTop = true
                            }
                        } catch (_: Exception) {
                            shouldPopBack = true
                        } finally {
                            pendingAddToNewPlaylistSongs = emptyList()
                            if (shouldPopBack && !navigatedToDetails) {
                                navController.popBackStack()
                            }
                        }
                    }
                },
                onCancel = {
                    pendingAddToNewPlaylistSongs = emptyList()
                    navController.popBackStack()
                },
            )
        }
    }

    val openEditor: (List<SongUiModel>) -> Unit = { songs ->
        editingSongs = songs
        editInitial = null
        editErrorText = null
        navController.navigate(Screen.EditDetails.route) { launchSingleTop = true }
    }

    val openDownloadsScreen: () -> Unit = {
        showNowPlaying = false
        navController.navigate(Screen.Downloads.route) { launchSingleTop = true }
    }
    LaunchedEffect(openDownloads) {
        if (openDownloads) {
            onOpenDownloadsTaken()
            openDownloadsScreen()
        }
    }

    // A long press on any album row, in whichever list: the four things a song's menu does,
    // on the whole record. Queueing names the album, as queueing a song names the song.
    // Built fresh each time so its handlers see today's library, and handed down through one
    // object that stays the same, so the rows reading it are not redrawn for the rebuild.
    val setCollected: (AlbumCollection, AlbumUiModel, Boolean) -> Unit = { collection, album, inside ->
        libraryScope.launch {
            if (inside) {
                collectionsViewModel.add(collection.id, album)
            } else {
                collectionsViewModel.remove(collection.id, Collections.placesOf(album, collection.places, libraryAlbums))
            }
        }
    }
    val latestAlbumActions by rememberUpdatedState(
        AlbumActions(
            songs = { album -> viewModel.getAlbumSongsForDetails(album) },
            canKeepOnline = app.online.available,
            onPlayNext = { album, songs ->
                viewModel.enqueue(songs, playNext = true, localController = localMediaController)
                libraryScope.launch {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.main_plays_next, album.title),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
            },
            onAddToQueue = { album, songs ->
                viewModel.enqueue(songs, playNext = false, localController = localMediaController)
                libraryScope.launch {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.main_added_to_queue, album.title),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
            },
            onAddToPlaylist = onAddAllToPlaylist,
            canCollect = { it.id in albumRowIds },
            onAddToCollection = { albumToCollect = it },
            onHeartAlbum = { album, songs ->
                val now = System.currentTimeMillis()
                songs.filter { app.hearts.entryFor(it.id) == null }
                    .forEach { app.hearts.heart(it.toHeartedRow(now)) }
                libraryScope.launch {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.main_album_hearted, album.title),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
            },
            onDownload = { album, songs -> keepAllOnPhone(songs, album) },
            onLoadFailed = {
                libraryScope.launch {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.library_album_load_failed),
                        withDismissAction = false,
                        duration = SnackbarDurationMMD.Short,
                    )
                }
            },
        )
    )
    val albumActions = remember {
        AlbumActions(
            songs = { latestAlbumActions.songs(it) },
            canKeepOnline = app.online.available,
            onPlayNext = { album, songs -> latestAlbumActions.onPlayNext(album, songs) },
            onAddToQueue = { album, songs -> latestAlbumActions.onAddToQueue(album, songs) },
            onAddToPlaylist = { latestAlbumActions.onAddToPlaylist(it) },
            canCollect = { latestAlbumActions.canCollect(it) },
            onAddToCollection = { latestAlbumActions.onAddToCollection(it) },
            onHeartAlbum = { album, songs -> latestAlbumActions.onHeartAlbum(album, songs) },
            onDownload = { album, songs -> latestAlbumActions.onDownload(album, songs) },
            onLoadFailed = { latestAlbumActions.onLoadFailed() },
        )
    }

    // The download line sits under everything, Now Playing included, so it is wherever the
    // listener is rather than only in Downloads.
    Column(
        modifier = Modifier.fillMaxSize().onEachPress {
            footNotice = null
            if (pullOver) pullSaid = null
            com.wanderwildwood.jimeikin.ui.MenuHint.pressed()
            presses++
        },
    ) {
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        CompositionLocalProvider(
            LocalEditDetails provides openEditor,
            LocalIsDownloaded provides isDownloaded,
            com.wanderwildwood.jimeikin.ui.LocalResumeMarks provides resumeMarks,
            LocalAlbumActions provides albumActions,
            LocalNameEditing provides nameEditing,
            LocalNames provides names,
            LocalHearts provides heartActions,
        ) {
        Scaffold(
            topBar = {
                Column {
                    CalmMusicTopAppBar(
                        currentDestination = currentDestination,
                        canNavigateBack = canNavigateBack,
                        focusRequester = focusRequester,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onPerformSearchClick = { performSearch() },
                        selectedAlbum = selectedAlbum,
                        // Each page is named by its own artist. Preferring the library's here
                        // titled a YouTube artist's page with whichever library artist was
                        // opened last.
                        selectedArtistName = if (currentDestination?.route == Screen.OnlineArtistDetails.route) {
                            selectedOnlineArtist?.name
                        } else {
                            selectedArtist
                        },
                        collectionName = selectedCollection?.name
                            .takeIf { renamingCollection || currentDestination?.route == Screen.CollectionDetails.route },
                        selectedPlaylist = selectedPlaylist,
                        isPlaylistsEditMode = isPlaylistsEditMode,
                        isPlaylistDetailsEditMode = isPlaylistDetailsEditMode,
                        playlistEditSelectionCount = playlistEditSelectionCount,
                        playlistDetailsSelectionCount = playlistDetailsSelectionCount,
                        isPlaylistDetailsMenuExpanded = isPlaylistDetailsMenuExpanded,
                        hasNowPlaying = nowPlayingSong != null,
                        isQueueRestored = isQueueRestored,
                        onBackClick = { navController.navigateUp() },
                        onCancelPlaylistsEditClick = {
                            isPlaylistsEditMode = false
                            playlistEditSelectionIds.clear()
                            playlistEditSelectionCount = 0
                        },
                        onCancelPlaylistDetailsEditClick = {
                            isPlaylistDetailsEditMode = false
                            playlistDetailsSelectionIds.clear()
                            playlistDetailsSelectionCount = 0
                        },
                        onRemoveSelectedFromPlaylistClick = {
                            val playlist = selectedPlaylist
                            val chosen = playlistDetailsSelectionIds.toSet()
                            if (playlist != null && chosen.isNotEmpty()) {
                                playlistScope.launch {
                                    try {
                                        playlistsViewModel.removeSongsFromPlaylist(playlist.id, chosen)
                                        playlistsViewModel.refreshPlaylists()
                                    } catch (_: Exception) {
                                    }
                                    // Out of edit mode either way: leaving it on with the
                                    // ticks cleared looks like nothing happened.
                                    isPlaylistDetailsEditMode = false
                                    playlistDetailsSelectionIds.clear()
                                    playlistDetailsSelectionCount = 0
                                }
                            }
                        },
                        onNavigateToSearchClick = {
                            if (currentDestination?.route == Screen.Radio.route) {
                                radioSearchOpen = true
                            } else {
                                navController.navigate(Screen.Search.route) { launchSingleTop = true }
                            }
                        },
                        onPlaylistDetailsMenuToggle = {
                            isPlaylistDetailsMenuExpanded = !isPlaylistDetailsMenuExpanded
                        },
                        onPlaylistDetailsEditClick = {
                            if (!isPlaylistDetailsEditMode) {
                                isPlaylistDetailsMenuExpanded = false
                                isPlaylistDetailsEditMode = true
                                playlistDetailsSelectionIds.clear()
                                playlistDetailsSelectionCount = 0
                            }
                        },
                        onPlaylistDetailsAddSongsClick = {
                            isPlaylistDetailsMenuExpanded = false
                            val playlist = selectedPlaylist
                            if (playlist != null) {
                                playlistAddSongsSelectionIds = emptySet()
                                navController.navigate(Screen.PlaylistAddSongs.route) { launchSingleTop = true }
                            }
                        },
                        onPlaylistDetailsRenameClick = {
                            isPlaylistDetailsMenuExpanded = false
                            pendingAddToNewPlaylistSongs = emptyList()
                            playlistAddSongsSelectionIds = emptySet()
                            navController.navigate(Screen.PlaylistEdit.route) { launchSingleTop = true }
                        },
                        onPlaylistDetailsDeleteClick = {
                            isPlaylistDetailsMenuExpanded = false
                            val playlist = selectedPlaylist
                            if (playlist != null) {
                                playlistEditSelectionIds.clear()
                                playlistEditSelectionIds.add(playlist.id)
                                playlistEditSelectionCount = 1
                                showDeletePlaylistsConfirmation = true
                            }
                        },
                        onShowDeletePlaylistSongsConfirmationClick = {
                            if (playlistDetailsSelectionCount > 0) {
                                showDeletePlaylistSongsConfirmation = true
                            }
                        },
                        onShowDeletePlaylistsConfirmationClick = {
                            if (playlistEditSelectionCount > 0) {
                                showDeletePlaylistsConfirmation = true
                            }
                        },
                        onPlaylistAddSongsDoneClick = {
                            val playlist = selectedPlaylist
                            val selectedIds = playlistAddSongsSelectionIds
                            if (playlist == null || selectedIds.isEmpty()) {
                                navController.popBackStack()
                            } else {
                                playlistScope.launch {
                                    var snackbarMessage: String?
                                    try {
                                        val result = playlistsViewModel.addSongsToPlaylist(
                                            playlistId = playlist.id,
                                            selectedSongIds = selectedIds,
                                        )

                                        libraryPlaylists = libraryPlaylists.map { existingPlaylist ->
                                            if (existingPlaylist.id == playlist.id) {
                                                existingPlaylist.copy(songCount = result.totalSongCount)
                                            } else {
                                                existingPlaylist
                                            }
                                        }

                                        snackbarMessage = when {
                                            result.addedCount >= 1 ->
                                                context.resources.getQuantityString(R.plurals.main_added_picked_songs_to_playlist, result.addedCount, result.addedCount, playlist.name)
                                            result.allSelectedAlreadyPresent ->
                                                context.getString(R.string.main_all_selected_already_in_playlist, playlist.name)
                                            else -> null
                                        }
                                    } catch (_: Exception) {
                                        snackbarMessage = context.getString(R.string.main_could_not_add_songs)
                                    } finally {
                                        playlistAddSongsSelectionIds = emptySet()
                                        navController.popBackStack()
                                    }

                                    snackbarMessage?.let { message ->
                                        snackbarHostState.showSnackbar(
                                            message = message,
                                            withDismissAction = false,
                                            duration = SnackbarDurationMMD.Short,
                                        )
                                    }
                                }
                            }
                        },
                        onNowPlayingClick = { showNowPlaying = true },
                        onNavigateToSettingsClick = {
                            navController.navigate(Screen.Settings.route) { launchSingleTop = true }
                        },
                        onShowAboutClick = { showAbout = true },
                        hasDownloads = downloadStatuses.isNotEmpty(),
                        onNavigateToDownloadsClick = openDownloadsScreen,
                    )
                }
            },
            bottomBar = {
                CalmMusicBottomBar(
                    currentDestination = currentDestination,
                    onNavigate = { route ->
                        // Written on the tap rather than watched for on the destination, so
                        // that the places reached from the cog or from a row - Settings, an
                        // album, an artist - never become the place the app opens on.
                        settingsManager.setLastLibraryTab(route)
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            },
            snackbarHost = {},
        ) { paddingValues ->
            Column(Modifier.padding(paddingValues)) {
            // While On phone only is on, the library pages say so, and a tap shows everything.
            val onLibraryPage = currentDestination?.route?.let { route ->
                route in setOf(Screen.Songs.route, Screen.Albums.route, Screen.Artists.route, Screen.Playlists.route, Screen.Search.route, Screen.Collections.route, Screen.CollectionDetails.route)
            } == true
            if (onPhoneOnly && onLibraryPage) {
                TextMMD(
                    text = stringResource(R.string.library_on_phone_only_line),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setOnPhoneOnly(false) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            pullSaid?.let { said ->
                TextMMD(
                    text = said,
                    style = MaterialTheme.typography.labelSmall,
                    // Two, for a server's answer when something went wrong.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            NavHost(
                navController = navController,
                startDestination = startTabRoute,
                modifier = Modifier.weight(1f),
                // No crossfade: Navigation's own is 700 ms, so the title above changed at once
                // and the list under it came in some frames later. On e-ink a fade is only a
                // smear; the page now changes with its title.
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                playlistsNavGraph()

                composable(Screen.Artists.route) {
                    ArtistsScreen(
                        artists = shownArtists,
                        isLoading = isLoadingSongs || isLoadingAlbums || keptPending,
                        errorMessage = null,
                        isSyncInProgress = isLibrarySyncInProgress,
                        hasAnySongs = hasAnySongs,
                        onOpenStreamingSettingsClick = openStreamingSettings,
                        onOpenLocalSettingsClick = chooseFolderForEmptyLibrary,
                        onOpenMusicServerClick = openMusicServer,
                        onArtistClick = { artist ->
                            val artistName = artist.name
                            selectedArtist = artistName
                            selectedArtistId = artist.id
                            navController.navigate(Screen.ArtistDetails.route) {
                                launchSingleTop = true
                            }
                        },
                        onFileUnderClick = { artist ->
                            fileUnderArtist = artist
                            fileUnderSongs = emptyList()
                            fileUnderCounts = null
                            fileUnderProgressText = null
                            fileUnderErrorText = null
                            navController.navigate(Screen.FileUnder.route) { launchSingleTop = true }
                        },
                        onPullAtTop = libraryPull,
                        emptyNote = onPhoneOnlyEmpty,
                    )
                }
                composable(Screen.FileUnder.route) {
                    val artist = fileUnderArtist
                    if (artist == null) {
                        LaunchedEffect(Unit) { navController.navigateUp() }
                        return@composable
                    }
                    LaunchedEffect(artist.id) {
                        val all = runCatching { viewModel.getArtistContent(artist.id).songs }.getOrDefault(emptyList())
                        fileUnderSongs = all.filter { it.isEditable() }
                        fileUnderCounts = fileUnderSongs.size to all.size
                    }
                    FileUnderScreen(
                        artist = artist,
                        others = libraryArtists.filter { it.id != artist.id },
                        counts = fileUnderCounts,
                        isSaving = isSavingFileUnder,
                        progressText = fileUnderProgressText,
                        errorText = fileUnderErrorText,
                        onChoose = { target ->
                            val songs = fileUnderSongs
                            libraryScope.launch {
                                isSavingFileUnder = true
                                fileUnderErrorText = null
                                val (written, failure) = try {
                                    // Filed in the app for every song, streamed ones too; the
                                    // files on the phone also carry it in their tags.
                                    viewModel.fileArtistUnder(artist, target)
                                    if (songs.isEmpty()) {
                                        0 to null
                                    } else {
                                        viewModel.writeTags(songs, TagEditor.Fields(albumArtist = target.name)) { done, total ->
                                            fileUnderProgressText = context.getString(R.string.edit_details_progress, done, total)
                                        }
                                    }
                                } finally {
                                    isSavingFileUnder = false
                                    fileUnderProgressText = null
                                }
                                if (written > 0) {
                                    while (isRescanningLocal) delay(200L)
                                    resyncLocalLibrary(localMusicFolders)
                                }
                                fileUnderErrorText = failure?.let { editFailureText(context, it, songs.size, written) }
                                if (failure == null) navController.navigateUp()
                            }
                        },
                    )
                }
                composable(Screen.Songs.route) {
                    SongsScreen(
                        songs = shownSongs,
                        isLoading = isLoadingSongs || keptPending,
                        errorMessage = songsError,
                        currentSongId = currentSongId,
                        isSyncInProgress = isLibrarySyncInProgress,
                        onPlaySongClick = { song: SongUiModel ->
                            val index = shownSongs.indexOfFirst { it.id == song.id }
                            val startIndex = if (index >= 0) index else 0
                            startPlaybackFromQueue(shownSongs, startIndex)
                        },
                        onShuffleClick = {
                            startShuffledPlaybackFromQueue(shownSongs)
                        },
                        onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                        onRemoveFromLibraryClick = onRemoveFromLibrary,
                        onDeleteClick = onDelete,
                        onKeepOnPhoneClick = onKeepOnPhone,
                        onOpenStreamingSettingsClick = openStreamingSettings,
                        onOpenLocalSettingsClick = chooseFolderForEmptyLibrary,
                        onOpenMusicServerClick = openMusicServer,
                        onPullAtTop = libraryPull,
                        emptyNote = onPhoneOnlyEmpty,
                    )
                }
                composable(Screen.Albums.route) {
                    AlbumsScreen(
                        albums = shownAlbums,
                        isLoading = isLoadingAlbums || keptPending,
                        errorMessage = albumsError,
                        isSyncInProgress = isLibrarySyncInProgress,
                        hasAnySongs = hasAnySongs,
                        onOpenStreamingSettingsClick = openStreamingSettings,
                        onOpenLocalSettingsClick = chooseFolderForEmptyLibrary,
                        onOpenMusicServerClick = openMusicServer,
                        onAlbumClick = { album ->
                            selectedAlbum = album
                            navController.navigate(Screen.AlbumDetails.route) {
                                launchSingleTop = true
                            }
                        },
                        onPullAtTop = libraryPull,
                        emptyNote = onPhoneOnlyEmpty,
                        collectionCount = collections?.size ?: 0,
                        onCollectionsClick = { navController.navigate(Screen.Collections.route) { launchSingleTop = true } },
                    )
                }
                composable(Screen.Collections.route) {
                    CollectionsScreen(
                        collections = collections,
                        library = libraryAlbums,
                        shown = shownAlbums,
                        onCollectionClick = { collection ->
                            selectedCollectionId = collection.id
                            navController.navigate(Screen.CollectionDetails.route) { launchSingleTop = true }
                        },
                        onNewClick = {
                            renamingCollection = false
                            newCollectionAlbum = null
                            navController.navigate(Screen.CollectionEdit.route) { launchSingleTop = true }
                        },
                    )
                }
                composable(Screen.CollectionDetails.route) {
                    CollectionDetailsScreen(
                        collection = selectedCollection,
                        library = libraryAlbums,
                        shown = shownAlbums,
                        emptyNote = onPhoneOnlyEmpty,
                        onAlbumClick = { album ->
                            selectedAlbum = album
                            navController.navigate(Screen.AlbumDetails.route) { launchSingleTop = true }
                        },
                        onChooseClick = { navController.navigate(Screen.CollectionAlbums.route) { launchSingleTop = true } },
                        onRenameClick = {
                            renamingCollection = true
                            navController.navigate(Screen.CollectionEdit.route) { launchSingleTop = true }
                        },
                        onDeleteClick = {
                            selectedCollectionId?.let { id -> libraryScope.launch { collectionsViewModel.delete(id) } }
                            navController.popBackStack()
                        },
                    )
                }
                composable(Screen.CollectionAlbums.route) {
                    CollectionAlbumsScreen(
                        collection = selectedCollection,
                        library = libraryAlbums,
                        shown = shownAlbums,
                        onToggle = { album, inside -> selectedCollection?.let { setCollected(it, album, inside) } },
                    )
                }
                composable(Screen.CollectionEdit.route) {
                    val editing = selectedCollection.takeIf { renamingCollection }
                    PlaylistEditScreen(
                        initialName = editing?.name.orEmpty(),
                        isEditing = editing != null,
                        nameLabel = R.string.collection_name,
                        onConfirm = { name ->
                            val album = newCollectionAlbum
                            newCollectionAlbum = null
                            libraryScope.launch {
                                if (editing != null) {
                                    collectionsViewModel.rename(editing.id, name)
                                    navController.popBackStack()
                                    return@launch
                                }
                                val id = collectionsViewModel.create(name)
                                navController.popBackStack(Screen.CollectionEdit.route, inclusive = true)
                                if (album != null) {
                                    // Started from an album: back to that album, now in it.
                                    collectionsViewModel.add(id, album)
                                    snackbarHostState.showSnackbar(
                                        message = context.getString(R.string.collection_added, album.title, name),
                                        withDismissAction = false,
                                        duration = SnackbarDurationMMD.Short,
                                    )
                                } else {
                                    selectedCollectionId = id
                                    navController.navigate(Screen.CollectionDetails.route) { launchSingleTop = true }
                                }
                            }
                        },
                        onCancel = {
                            newCollectionAlbum = null
                            navController.popBackStack()
                        },
                    )
                }
                composable(Screen.Search.route) {
                    val searchResults = remember(
                        searchedQuery, shownSongs, shownAlbums, shownArtists,
                        searchSongs, searchAlbums, searchArtists, recordedOnlineCopies, linkResults,
                        searchSources, subsonicConfig,
                    ) {
                        // A link's song is its file where it has been downloaded, as below.
                        linkResults?.map { result ->
                            if (result !is SearchResult.Song) result
                            else SearchResult.Song(
                                app.online.withCopiesIn(listOf(result.song), recordedOnlineCopies, onlineDownloads).firstOrNull() ?: result.song,
                            )
                        } ?: buildSearchResults(
                            query = searchedQuery,
                            librarySongs = shownSongs,
                            libraryAlbums = shownAlbums,
                            libraryArtists = shownArtists,
                            // A song already downloaded is its file here too, as on an album
                            // page: found only by the video it came from, it was offered to
                            // stream as though it were not on the phone.
                            onlineSongs = app.online.withCopiesIn(searchSongs, recordedOnlineCopies, onlineDownloads),
                            onlineAlbums = searchAlbums,
                            onlineArtists = searchArtists,
                            sources = sourcesOn(),
                        )
                    }
                    SearchScreen(
                        isSearching = isSearching,
                        errorMessage = searchError.takeIf { SearchSource.ONLINE in sourcesOn() },
                        sourcesOffered = searchSourcesOffered,
                        sourcesOn = sourcesOn(),
                        onToggleSource = { source ->
                            val was = sourcesOn()
                            val now = toggledSearchSource(was, source, searchSourcesOffered)
                            searchSources = now
                            settingsManager.setSearchSources(now.mapTo(HashSet()) { it.name })
                            // Turned on with a search standing: that search has not been to
                            // YouTube yet, so it goes now rather than at the next one.
                            if (SearchSource.ONLINE in now && SearchSource.ONLINE !in was && searchedQuery.isNotBlank()) {
                                performSearch()
                            }
                        },
                        results = searchResults,
                        notice = linkNotice,
                        onPlaySongClick = { song: SongUiModel ->
                            // Plays on down the list, through whatever songs follow it.
                            val songs = searchResults.filterIsInstance<SearchResult.Song>().map { it.song }
                            val index = songs.indexOfFirst { it.id == song.id }
                            startPlaybackFromQueue(songs, if (index >= 0) index else 0)
                        },
                        onAlbumClick = { album: AlbumUiModel ->
                            selectedAlbum = album
                            navController.navigate(Screen.AlbumDetails.route) {
                                launchSingleTop = true
                            }
                        },
                        onLibraryArtistClick = { artist: ArtistUiModel ->
                            selectedArtist = artist.name
                            selectedArtistId = artist.id
                            navController.navigate(Screen.ArtistDetails.route) {
                                launchSingleTop = true
                            }
                        },
                        onArtistClick = { artist: OnlineArtistUiModel ->
                            selectedOnlineArtist = artist
                            navController.navigate(Screen.OnlineArtistDetails.route) {
                                launchSingleTop = true
                            }
                        },
                        currentSongId = currentSongId,
                        librarySongIds = librarySongIds,
                        onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                        onRemoveFromLibraryClick = onRemoveFromLibrary,
                        onDeleteClick = onDelete,
                        onKeepOnPhoneClick = onKeepOnPhone,
                    )
                }
                composable(Screen.AlbumDetails.route) {
                    AlbumDetailsScreen(
                        album = selectedAlbum,
                        viewModel = viewModel,
                        onPlaySongClick = { song, songs ->
                            val index = songs.indexOfFirst { it.id == song.id }
                            val startIndex = if (index >= 0) index else 0
                            startPlaybackFromQueue(songs, startIndex)
                        },
                        onShuffleClick = { songs ->
                            startShuffledPlaybackFromQueue(songs)
                        },
                        librarySongIds = librarySongIds,
                        onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                        onRemoveFromLibraryClick = onRemoveFromLibrary,
                        onDeleteClick = onDelete,
                        onKeepOnPhoneClick = { keepOnPhone(it, selectedAlbum) },
                        onKeepAllClick = { keepAllOnPhone(it, selectedAlbum) },
                        canKeepOnline = app.online.available,
                        onAddAllToPlaylistClick = onAddAllToPlaylist,
                        onRemoveAlbumClick = { songs ->
                            libraryScope.launch {
                                val removed = runCatching { viewModel.removeSongsFromLibrary(songs) }.getOrDefault(0)
                                // The album has gone from the library, so its page goes too.
                                navController.popBackStack()
                                snackbarHostState.showSnackbar(
                                    message = context.resources.getQuantityString(R.plurals.main_removed_album, removed, removed),
                                    withDismissAction = false,
                                    duration = SnackbarDurationMMD.Short,
                                )
                            }
                        },
                    )
                }
                composable(Screen.ArtistDetails.route) {
                    ArtistDetailsScreen(
                        artistId = selectedArtistId ?: libraryArtists.find { it.name == selectedArtist }?.id,
                        viewModel = viewModel,
                        onPlaySongClick = { song, songs ->
                            val index = songs.indexOfFirst { it.id == song.id }
                            val startIndex = if (index >= 0) index else 0
                            startPlaybackFromQueue(songs, startIndex)
                        },
                        onAlbumClick = { album ->
                            selectedAlbum = album
                            navController.navigate(Screen.AlbumDetails.route) { launchSingleTop = true }
                        },
                        onShuffleSongsClick = { songs ->
                            startShuffledPlaybackFromQueue(songs)
                        },
                        onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                        onRemoveFromLibraryClick = onRemoveFromLibrary,
                        onDeleteClick = onDelete,
                        onKeepOnPhoneClick = onKeepOnPhone,
                        onKeepAllClick = onKeepAllOnPhone,
                        canKeepOnline = app.online.available,
                        onAddAllToPlaylistClick = onAddAllToPlaylist,
                    )
                }
                composable(Screen.OnlineArtistDetails.route) {
                    OnlineArtistScreen(
                        browseId = selectedOnlineArtist?.browseId,
                        viewModel = viewModel,
                        onPlaySongClick = { song, songs ->
                            val index = songs.indexOfFirst { it.id == song.id }
                            val startIndex = if (index >= 0) index else 0
                            startPlaybackFromQueue(songs, startIndex)
                        },
                        onAlbumClick = { album ->
                            selectedAlbum = album
                            navController.navigate(Screen.AlbumDetails.route) { launchSingleTop = true }
                        },
                        onShuffleSongsClick = { songs ->
                            startShuffledPlaybackFromQueue(songs)
                        },
                        onAddToPlaylistClick = onAddToPlaylist,
                onPlayNextClick = onPlayNext,
                onAddToQueueClick = onAddToQueue,
                        onRemoveFromLibraryClick = onRemoveFromLibrary,
                        onDeleteClick = onDelete,
                        onKeepOnPhoneClick = onKeepOnPhone,
                    )
                }

                composable(Screen.Radio.route) {
                    LaunchedEffect(Unit) { syncRadioWithServer() }
                    RadioScreen(
                        searchOpen = radioSearchOpen,
                        onSearchOpenChange = { radioSearchOpen = it },
                        keptStations = keptRadioStations,
                        onPlayStation = { station ->
                            // A stream is queued on its own: it has no end, so it cannot sit in
                            // a queue of songs and be followed by one.
                            startPlaybackFromQueue(
                                queue = listOf(
                                    SongUiModel(
                                        id = "RADIO:" + station.id,
                                        title = station.title,
                                        artist = listOf(station.place, station.country)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        sourceType = "RADIO",
                                        audioUri = station.streamUrl,
                                    ),
                                ),
                                startIndex = 0,
                            )
                        },
                        onPlayChannel = { channel -> playRadioChannel(channel) },
                        onKeepStation = { channel -> keepRadioStation(channel) },
                        onForgetStation = { station -> forgetRadioStation(station) },
                        onKeepAddressStation = { name, stream -> keepAddressStation(name, stream) },
                        onPausePlayback = { viewModel.togglePlayback(localMediaController) },
                        isAppPlaying = playbackState.isPlaybackPlaying,
                        onMoveStation = { station, folder -> moveRadioStation(station, folder) },
                        onRenameFolder = { from, to -> renameRadioFolder(from, to) },
                        onPullAtTop = if (subsonicConfig != null) ({ syncRadioWithServer(asked = true) }) else null,
                    )
                }

                composable(Screen.Sound.route) {
                    com.wanderwildwood.jimeikin.ui.SoundScreen()
                }

                composable(Screen.Downloads.route) {
                    DownloadsScreen(
                        downloads = downloadStatuses,
                        onCancelDownload = { id -> downloadQueue.cancel(id) },
                        onRetry = { id -> downloadQueue.retry(id) },
                        onRetryAll = { downloadQueue.retryAll() },
                        onClear = { downloadQueue.clearFinished() },
                    )
                }

                composable(Screen.Settings.route) {
                    val context = LocalContext.current
                    val lifecycleOwner = LocalLifecycleOwner.current

                    var hasBatteryOptimizationExemption by remember { mutableStateOf(false) }

                    fun updateBatteryOptimizationState() {
                        val powerManager = context.getSystemService(PowerManager::class.java)
                        hasBatteryOptimizationExemption =
                            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    }

                    LaunchedEffect(Unit) {
                        updateBatteryOptimizationState()
                    }

                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                updateBatteryOptimizationState()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    fun requestBatteryOptimizationExemption() {
                        val powerManager = context.getSystemService(PowerManager::class.java)
                        if (powerManager != null && !powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = "package:${context.packageName}".toUri()
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            // Some phones have nothing that answers the request: go to the list of battery settings
                            // instead, and if that is missing too, leave things as they are.
                            if (runCatching { context.startActivity(intent) }.isFailure) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            }
                        }
                    }

                    SettingsScreen(
                        localFolders = localMusicFolders.toList(),
                        onOpenOnlineAccountClick = {
                            navController.navigate(Screen.OnlineSignIn.route)
                        },
                        hasBatteryOptimizationExemption = hasBatteryOptimizationExemption,
                        onRequestBatteryOptimizationExemption = { requestBatteryOptimizationExemption() },
                        onAddFolderClick = chooseFolder,
                        onRemoveFolderClick = { uri ->
                            settingsManager.removeLocalMusicFolder(uri)
                        },
                        unreadableFolders = unreadableFolders,
                        onChooseFolderAgainClick = chooseFolderAgain,
                        onNavigateToDownloadsClick = {
                            navController.navigate(Screen.Downloads.route) { launchSingleTop = true }
                        },
                        onNavigateToSoundClick = {
                            navController.navigate(Screen.Sound.route) { launchSingleTop = true }
                        },
                        musicServerSummary = if (subsonicConfig == null) {
                            stringResource(R.string.main_server_not_connected)
                        } else {
                            subsonicConfig!!.baseUrl
                        },
                        onNavigateToMusicServerClick = {
                            serverStatus = null
                            navController.navigate(Screen.MusicServer.route) { launchSingleTop = true }
                        },
                        isMusicServerConnected = subsonicConfig != null,
                        serverMaxBitrateKbps = subsonicMaxBitrate,
                        onServerMaxBitrateChange = { settingsManager.setSubsonicMaxBitrate(it) },
                        onRescanLocalMusicClick = {
                            libraryScope.launch {
                                resyncLocalLibrary(localMusicFolders)
                            }
                        },
                        isRescanningLocal = isRescanningLocal,
                        localScanProgress = localScanProgress,
                        isIngestingLocal = isIngestingLocal,
                        localIngestProgress = localIngestProgress,
                        localScanTotalDiscovered = localScanTotalDiscovered,
                        localScanSkippedUnchanged = localScanSkippedUnchanged,
                        localScanIndexedNewOrUpdated = localScanIndexedNewOrUpdated,
                        localScanDeletedMissing = localScanDeletedMissing,
                        localScanUnreadableFolders = localScanUnreadableFolders,
                        onLibraryRestored = {
                            // The restored list replaces the old one: a station missing now was
                            // not removed, so the sync forgets what was agreed and only adds.
                            com.wanderwildwood.jimeikin.data.RadioServerSync.forget(app)
                            libraryScope.launch {
                                playlistsViewModel.refreshPlaylists()
                                reloadRadioStations()
                                syncRadioWithServer()
                            }
                        },
                        onStationsImported = { syncRadioWithServer() },
                        onNotice = { message ->
                            libraryScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = message,
                                    withDismissAction = false,
                                    duration = SnackbarDurationMMD.Short,
                                )
                            }
                        },
                        // Turned on: run once now from the library already read, in the view
                        // model's scope like a library read, and say how it went.
                        onKeepRuleOn = {
                            val config = subsonicConfig
                            if (config != null && !isServerBusy) {
                                libraryScope.launch {
                                    val said = viewModel.launchServerWork {
                                        settingsManager.clientFor(config, appContext.resources)
                                            ?.let { client -> ServerKeeping.keep(app, client) }
                                    }.await()
                                    if (said != null) {
                                        snackbarHostState.showSnackbar(
                                            message = said,
                                            withDismissAction = false,
                                            duration = SnackbarDurationMMD.Short,
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
                composable(Screen.MusicServer.route) {
                    MusicServerScreen(
                        config = subsonicConfig,
                        sendsPassword = subsonicSendsPassword,
                        isBusy = isServerBusy,
                        statusMessage = serverStatus,
                        onConnectClick = { entered -> connectToMusicServer(entered) },
                        onForgetClick = { forgetMusicServer() },
                    )
                }

                composable(Screen.EditDetails.route) {
                    val songs = editingSongs
                    LaunchedEffect(songs) {
                        if (songs.isNotEmpty()) editInitial = viewModel.readTagsForEditing(songs)
                    }
                    EditDetailsScreen(
                        songCount = songs.size,
                        initial = editInitial,
                        isSaving = isSavingEdit,
                        progressText = editProgressText,
                        errorText = editErrorText,
                        onCancel = { navController.navigateUp() },
                        onSave = { fields ->
                            libraryScope.launch {
                                isSavingEdit = true
                                editErrorText = null
                                val (written, failure) = try {
                                    viewModel.writeTags(songs, fields) { done, total ->
                                        editProgressText = if (total > 1) {
                                            context.getString(R.string.edit_details_progress, done, total)
                                        } else {
                                            null
                                        }
                                    }
                                } finally {
                                    isSavingEdit = false
                                    editProgressText = null
                                }
                                if (written > 0) {
                                    // A scan already under way may have walked past the file.
                                    while (isRescanningLocal) delay(200L)
                                    resyncLocalLibrary(localMusicFolders)
                                }
                                editErrorText = failure?.let { editFailureText(context, it, songs.size, written) }
                                if (failure == null) {
                                    // An album renamed, or given who it is by, is a different
                                    // album to the library, and the page it was edited from
                                    // would show none of its songs. Back to the list, where
                                    // the album is under its new name.
                                    val leftAlbum = songs.size > 1 &&
                                        navController.popBackStack(Screen.AlbumDetails.route, inclusive = true)
                                    if (!leftAlbum) navController.navigateUp()
                                }
                            }
                        },
                    )
                }

                composable(Screen.OnlineSignIn.route) {
                    OnlineSignInScreen(
                        onDone = { navController.navigateUp() },
                        onBackClick = { navController.navigateUp() },
                    )
                }
            }
            }
        }
        }

        if (showAbout) {
            AboutDialog(onDismiss = { showAbout = false })
        }

        nameTarget?.let { target ->
            EditNameDialog(
                name = when (target) {
                    is NameTarget.Song -> names?.songTitle(target.song.id) ?: target.song.title
                    is NameTarget.Album -> target.album.title
                    is NameTarget.Artist -> target.artist.name
                },
                artist = if (target is NameTarget.Album) target.album.artist.orEmpty() else null,
                onSave = { name, artist ->
                    nameTarget = null
                    libraryScope.launch {
                        when (target) {
                            is NameTarget.Song -> viewModel.renameSong(target.song, name)
                            is NameTarget.Album -> viewModel.renameAlbum(target.album, name, artist)
                            is NameTarget.Artist -> viewModel.renameArtist(target.artist, name)
                        }
                        playlistsViewModel.refreshSongs()
                    }
                },
                onDismiss = { nameTarget = null },
            )
        }

        if (showNowPlaying && playbackState.nowPlayingSong != null) {
            val song = playbackState.nowPlayingSong!!

            val displayDuration = when {
                playbackState.nowPlayingDurationMs > 0L -> playbackState.nowPlayingDurationMs
                song.durationMillis != null && song.durationMillis > 0L -> song.durationMillis
                else -> 0L
            }

            val isLocalVideo = if (song.sourceType == "LOCAL_FILE" || song.sourceType == "ONLINE_SEARCH_DOWNLOAD") {
                val uriString = song.audioUri ?: song.id
                try {
                    val lastSegment = uriString.toUri().lastPathSegment ?: ""
                    lastSegment.substringAfterLast('.', "").lowercase() == "mp4"
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }

            BackHandler {
                showNowPlaying = false
            }

            val localFileLabel = stringResource(R.string.main_local_file)

            NowPlayingScreen(
                artwork = if (BuildConfig.FLAVOR == "store") {
                    { com.wanderwildwood.jimeikin.ui.AlbumArtwork(viewModel, song.id.takeIf { song.sourceType == "LOCAL_FILE" }) }
                } else null,
                title = names?.songTitle(song.id) ?: song.title,
                artist = song.artist.ifBlank { if (song.sourceType == "LOCAL_FILE" || song.sourceType == "ONLINE_SEARCH_DOWNLOAD") localFileLabel else "" },
                album = song.album,
                isPlaying = playbackState.isPlaybackPlaying,
                isLoading = playbackState.isBuffering,
                currentPosition = playbackState.nowPlayingPositionMs.coerceAtMost(displayDuration),
                duration = displayDuration,
                repeatMode = playbackState.repeatMode,
                isShuffleOn = playbackState.isShuffleOn,
                onPlayPauseClick = { togglePlayback() },
                onSeek = { positionMs ->
                    // Everything except a live stream plays through this controller, so
                    // everything except a live stream can be seeked. This named three source
                    // types and was never told about the server: a song on Navidrome drew a
                    // full scrubber, let you drag it, and then ignored you - and the thumb
                    // sprang back, because the only thing that moves it is a position that
                    // nothing had changed. A kept server song is a file on the card and could
                    // always have been seeked; a streamed one seeks over http like any other.
                    //
                    // Radio never reaches here - a live stream is given the word "Live" where
                    // the bar goes - but it is named rather than assumed, so that a source
                    // added later is seekable by default and only what cannot seek is listed.
                    if (song.sourceType != "RADIO") {
                        localMediaController?.seekTo(positionMs)
                    }
                },
                onPreviousClick = {
                    viewModel.playPreviousOrRestart(localMediaController)
                },
                onNextClick = {
                    viewModel.playNextInQueue(localMediaController)
                },
                // The same test the scrubber uses: everything but a live stream plays through
                // this controller, so everything but a live stream can be moved within.
                onRewindClick = {
                    if (song.sourceType != "RADIO") {
                        localMediaController?.let { controller ->
                            controller.seekTo((controller.currentPosition - 10_000L).coerceAtLeast(0L))
                        }
                    }
                },
                onFastForwardClick = {
                    if (song.sourceType != "RADIO") {
                        localMediaController?.let { controller ->
                            val end = controller.duration
                            val target = controller.currentPosition + 10_000L
                            controller.seekTo(if (end > 0L) target.coerceAtMost(end) else target)
                        }
                    }
                },
                onShuffleClick = {
                    viewModel.toggleShuffleMode(localMediaController)
                },
                onRepeatClick = {
                    viewModel.cycleRepeatMode(localMediaController)
                },
                onAddToPlaylistClick = {
                    songsToAddToPlaylist = listOfNotNull(playbackState.nowPlayingSong)
                    showAddToPlaylistDialog = true
                },
                onUpNextClick = { showUpNext = true },
                onBackClick = { showNowPlaying = false },
                // A station has no artist or album of its own - those lines carry what the
                // stream says is playing - so they lead nowhere on the radio.
                onArtistClick = if (song.sourceType == "RADIO") null else {
                    {
                        libraryScope.launch {
                            when (val page = viewModel.artistPageFor(song)) {
                                is CalmMusicViewModel.ArtistPage.Library -> {
                                    selectedArtist = page.artist.name
                                    selectedArtistId = page.artist.id
                                    showNowPlaying = false
                                    navController.navigate(Screen.ArtistDetails.route) { launchSingleTop = true }
                                }
                                is CalmMusicViewModel.ArtistPage.Online -> {
                                    selectedOnlineArtist = page.artist
                                    showNowPlaying = false
                                    navController.navigate(Screen.OnlineArtistDetails.route) { launchSingleTop = true }
                                }
                                null -> snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.main_no_artist_page),
                                    withDismissAction = false,
                                    duration = SnackbarDurationMMD.Short,
                                )
                            }
                        }
                    }
                },
                onAlbumClick = if (song.sourceType == "RADIO") null else {
                    {
                        libraryScope.launch {
                            val album = viewModel.albumPageFor(song)
                            if (album != null) {
                                selectedAlbum = album
                                showNowPlaying = false
                                navController.navigate(Screen.AlbumDetails.route) { launchSingleTop = true }
                            } else {
                                snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.main_no_album_page),
                                    withDismissAction = false,
                                    duration = SnackbarDurationMMD.Short,
                                )
                            }
                        }
                    }
                },
                isVideo = isLocalVideo,
                isLive = song.sourceType == "RADIO",
                isReconnecting = song.sourceType == "RADIO" && reconnecting,
                sleepMinutesLeft = sleepMinutesLeft,
                onSleepChoose = { minutes -> PlaybackService.setSleepTimer(minutes) },
                playingOnName = if (song.sourceType == "RADIO") playingOn?.name else null,
                onPlayOnClick = if (song.sourceType == "RADIO") ({ showPlayOn = true }) else null,
                player = if (isLocalVideo) localMediaController else null,
                // Not for a YouTube song already downloaded from somewhere else - a search,
                // an album page - and playing here from YouTube's listing.
                canDownload = app.online.available && song.sourceType == "ONLINE_SEARCH" &&
                    !isDownloaded(song),
                isDownloadInProgress = downloadStatuses.any { it.songId == song.id && it.state.isActive },
                onDownloadClick = {
                    var albumArtist: String? = null

                    if (song.album != null) {
                        val libraryMatch = libraryAlbums.find {
                            it.title.equals(song.album, ignoreCase = true)
                        }
                        if (libraryMatch != null) {
                            albumArtist = libraryMatch.artist
                        } else {
                            if (selectedAlbum?.title.equals(song.album, ignoreCase = true)) {
                                albumArtist = selectedAlbum?.artist
                            }
                        }
                    }

                    downloadQueue.enqueueOnline(song, albumArtist)
                    askForNotificationsOnce()
                    libraryScope.launch {
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.main_download_started),
                            withDismissAction = false,
                            duration = SnackbarDurationMMD.Short,
                        )
                    }
                },
                onCancelDownloadClick = {
                    downloadQueue.cancelSong(song.id)
                },
                // A completed download replaces the streamed song in the queue with the
                // local one, so the source type is the durable answer to "is this on the
                // phone" - Downloads forgets what it finished after a week.
                isDownloaded = song.sourceType == "ONLINE_SEARCH_DOWNLOAD",
                // Undoing a download deletes the file and the library row, which is to say
                // it deletes the song this screen is about: the row it came from is gone
                // from the library, and leaving the screen up would leave a crossed-out
                // button offering to delete it again. What is playing keeps playing - the
                // file is already open - and this closes the page, the way deleting a song
                // from the library closes its row.
                onDeleteDownloadClick = {
                    onDelete(song)
                    showNowPlaying = false
                },
                sourceType = song.sourceType,
                streamResolverLabel = if (song.sourceType == "ONLINE_SEARCH") overlayState.streamResolverLabel else null,
            )

            if (showPlayOn && song.sourceType == "RADIO") {
                PlayOnDialog(
                    playingOn = playingOn,
                    onPick = { speaker ->
                        showPlayOn = false
                        val stream = song.audioUri
                        val stationName = names?.songTitle(song.id) ?: song.title
                        libraryScope.launch {
                            // The phone goes quiet first, so the two never play at once; if the
                            // speaker will not take the station, the phone carries on.
                            val wasPlaying = localMediaController?.isPlaying == true
                            localMediaController?.pause()
                            val taken = stream != null &&
                                com.wanderwildwood.jimeikin.data.DlnaCast.play(speaker, stream, stationName)
                            if (!taken) {
                                if (wasPlaying) localMediaController?.play()
                                snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.play_on_failed, speaker.name),
                                    withDismissAction = false,
                                    duration = SnackbarDurationMMD.Short,
                                )
                            }
                        }
                    },
                    onThisPhone = {
                        showPlayOn = false
                        if (playingOn != null) {
                            libraryScope.launch {
                                com.wanderwildwood.jimeikin.data.DlnaCast.stop()
                                localMediaController?.play()
                            }
                        }
                    },
                    onDismiss = { showPlayOn = false },
                )
            }

            if (showUpNext) {
                BackHandler {
                    showUpNext = false
                }

                CompositionLocalProvider(LocalNames provides names) {
                UpNextScreen(
                    queue = playbackState.playbackQueue,
                    currentIndex = playbackState.playbackQueueIndex ?: 0,
                    onBackClick = { showUpNext = false },
                    onSongClick = { at -> viewModel.playFromQueue(at, localMediaController) },
                    onMove = { from, to -> viewModel.moveInQueue(from, to, localMediaController) },
                    onRemove = { at -> viewModel.removeFromQueue(at, localMediaController) },
                    onSaveAsPlaylist = {
                        songsToAddToPlaylist = playbackState.playbackQueue
                        showAddToPlaylistDialog = true
                    },
                )
                }
            }
        }

        albumToCollect?.let { album ->
            AddToCollectionSheet(
                album = album,
                collections = collections.orEmpty(),
                library = libraryAlbums,
                onToggle = { collection, inside -> setCollected(collection, album, inside) },
                onNewClick = {
                    albumToCollect = null
                    newCollectionAlbum = album
                    renamingCollection = false
                    showNowPlaying = false
                    navController.navigate(Screen.CollectionEdit.route) { launchSingleTop = true }
                },
                onDismiss = { albumToCollect = null },
            )
        }

        if (showAddToPlaylistDialog && songsToAddToPlaylist.isNotEmpty()) {
            val songs = songsToAddToPlaylist
            val song = songs.first()
            val configuration = LocalConfiguration.current
            val screenHeight = configuration.screenHeightDp.dp

            ModalBottomSheetMMD(
                onDismissRequest = { showAddToPlaylistDialog = false },
                sheetState = addToPlaylistSheetState,
            ) {
                DarkWindow()
                DarkStatusIconsInSheet()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextMMD(
                            text = if (songs.size == 1) {
                                stringResource(R.string.main_add_to_playlist)
                            } else {
                                pluralStringResource(R.plurals.main_add_songs_to_playlist, songs.size, songs.size)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )

                        IconButton(
                            onClick = { showAddToPlaylistDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Close,
                                contentDescription = stringResource(R.string.main_cd_cancel_add_to_playlist)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (libraryPlaylists.isEmpty()) {
                        TextMMD(
                            text = stringResource(R.string.main_no_playlists_yet),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Normal
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    } else {
                        val lastPlaylistId = libraryPlaylists.lastOrNull()?.id
                        PagedColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = screenHeight * 0.6f),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            showCutRow = true,
                        ) {
                            items(
                                items = libraryPlaylists,
                                key = { it.id },
                            ) { playlist ->
                                val isLast = playlist.id == lastPlaylistId
                                PlaylistItem(
                                    playlist = playlist,
                                    onClick = {
                                        showAddToPlaylistDialog = false
                                        if (songs.size == 1) {
                                            addSongToPlaylist(song, playlist)
                                        } else {
                                            addSongsToPlaylist(songs, playlist)
                                        }
                                    },
                                    showDivider = !isLast,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ButtonMMD(
                        onClick = {
                            pendingAddToNewPlaylistSongs = songs
                            showAddToPlaylistDialog = false
                            showNowPlaying = false
                            selectedPlaylist = null
                            navController.navigate(Screen.PlaylistEdit.route) {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        TextMMD(
                            text = stringResource(R.string.main_title_new_playlist),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        if (showDeletePlaylistSongsConfirmation && playlistDetailsSelectionCount > 0 && selectedPlaylist != null) {
            val playlist = selectedPlaylist
            val idsToRemove = playlistDetailsSelectionIds.toSet()
            if (playlist != null && idsToRemove.isNotEmpty()) {
                ModalBottomSheetMMD(
                    onDismissRequest = { showDeletePlaylistSongsConfirmation = false },
                    sheetState = removeSongsSheetState,
                ) {
                    DarkWindow()
                    DarkStatusIconsInSheet()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextMMD(
                                text = pluralStringResource(R.plurals.main_remove_songs_from_playlist_title, playlistDetailsSelectionCount, playlist.name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )

                            IconButton(
                                onClick = { showDeletePlaylistSongsConfirmation = false },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Close,
                                    contentDescription = stringResource(R.string.main_cd_cancel_song_removal),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        TextMMD(
                            text = pluralStringResource(R.plurals.main_remove_songs_from_playlist_body, playlistDetailsSelectionCount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Normal,
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        ButtonMMD(
                            onClick = {
                                playlistScope.launch {
                                    var snackbarMessage: String?
                                    try {
                                        val updatedCount = playlistsViewModel.removeSongsFromPlaylist(
                                            playlistId = playlist.id,
                                            songIds = idsToRemove,
                                        )

                                        libraryPlaylists = libraryPlaylists.map { existingPlaylist ->
                                            if (existingPlaylist.id == playlist.id) {
                                                existingPlaylist.copy(songCount = updatedCount)
                                            } else {
                                                existingPlaylist
                                            }
                                        }

                                        val removedCount = idsToRemove.size
                                        snackbarMessage = context.resources.getQuantityString(R.plurals.main_removed_songs_from_playlist, removedCount, removedCount, playlist.name)
                                    } catch (_: Exception) {
                                        snackbarMessage = context.getString(R.string.main_could_not_remove_songs)
                                    } finally {
                                        playlistDetailsSelectionIds.clear()
                                        playlistDetailsSelectionCount = 0
                                        isPlaylistDetailsEditMode = false
                                        showDeletePlaylistSongsConfirmation = false
                                    }

                                    snackbarMessage?.let { message ->
                                        snackbarHostState.showSnackbar(
                                            message = message,
                                            withDismissAction = false,
                                            duration = SnackbarDurationMMD.Short,
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            TextMMD(
                                text = stringResource(R.string.main_button_remove),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButtonMMD(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            onClick = { showDeletePlaylistSongsConfirmation = false },
                        ) {
                            TextMMD(
                                text = stringResource(R.string.main_button_back),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        if (showDeletePlaylistsConfirmation && playlistEditSelectionCount > 0) {
            val idsToDelete = playlistEditSelectionIds.toSet()
            if (idsToDelete.isNotEmpty()) {
                ModalBottomSheetMMD(
                    onDismissRequest = { showDeletePlaylistsConfirmation = false },
                    sheetState = deletePlaylistsSheetState,
                ) {
                    DarkWindow()
                    DarkStatusIconsInSheet()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextMMD(
                                text = pluralStringResource(R.plurals.main_delete_playlists_title, playlistEditSelectionCount),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )

                            IconButton(
                                onClick = { showDeletePlaylistsConfirmation = false },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Close,
                                    contentDescription = stringResource(R.string.main_cd_cancel_playlist_deletion),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        TextMMD(
                            text = pluralStringResource(R.plurals.main_delete_playlists_body, playlistEditSelectionCount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Normal,
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        ButtonMMD(
                            onClick = {
                                playlistScope.launch {
                                    val currentPlaylistsById = libraryPlaylists.associateBy { it.id }
                                    var snackbarMessage: String?

                                    try {
                                        val playlistsToDelete = idsToDelete.mapNotNull { id ->
                                            currentPlaylistsById[id]
                                        }
                                        val remainingPlaylists = playlistsViewModel.deletePlaylists(playlistsToDelete)
                                        libraryPlaylists = remainingPlaylists

                                        val deletedIds = idsToDelete
                                        val currentDetailsPlaylist = selectedPlaylist
                                        if (
                                            currentDestination.isPlaylistDetails() &&
                                            currentDetailsPlaylist != null &&
                                            deletedIds.contains(currentDetailsPlaylist.id)
                                        ) {
                                            selectedPlaylist = null
                                            navController.popBackStack(
                                                Screen.Playlists.route,
                                                inclusive = false
                                            )
                                        }

                                        val deletedCount = idsToDelete.size
                                        snackbarMessage = context.resources.getQuantityString(R.plurals.main_deleted_playlists, deletedCount, deletedCount)
                                    } catch (_: Exception) {
                                        snackbarMessage = context.getString(R.string.main_could_not_delete_playlists)
                                    } finally {
                                        playlistEditSelectionIds.clear()
                                        playlistEditSelectionCount = 0
                                        isPlaylistsEditMode = false
                                        showDeletePlaylistsConfirmation = false
                                    }

                                    snackbarMessage?.let { message ->
                                        snackbarHostState.showSnackbar(
                                            message = message,
                                            withDismissAction = false,
                                            duration = SnackbarDurationMMD.Short,
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            TextMMD(
                                text = stringResource(R.string.main_button_delete),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButtonMMD(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            onClick = { showDeletePlaylistsConfirmation = false },
                        ) {
                            TextMMD(
                                text = stringResource(R.string.main_button_back),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }

    // Each message is taken from the host as it comes, so whatever said it carries on at once,
    // and a newer one takes the place of the last.
    val incoming = snackbarHostState.currentSnackbarData
    LaunchedEffect(incoming) {
        if (incoming != null) {
            footNotice = incoming.visuals
            incoming.dismiss()
        }
    }

    val runItems = downloadStatuses.filter { it.id in downloadRun }
    val line = com.wanderwildwood.jimeikin.Downloads.line(runItems)
    // How a run ended is said until the next press, then the line goes: the listener may have
    // looked away for the minutes it took.
    LaunchedEffect(presses) {
        if (presses > 0 && line is DownloadLine.Finished) downloadQueue.forgetRun()
    }
    // Under the page rather than over it: a message that stays must not hide the tabs.
    footNotice?.let { SnackbarMMD(KeptNotice(it)) }
    if (line != null) {
        val words = DownloadWords(context.resources)
        DownloadLineBar(
            text = com.wanderwildwood.jimeikin.Downloads.text(line, words, withPercent = false),
            progress = (line as? DownloadLine.Underway)?.percent?.let { words.percent(it) },
            onClick = openDownloadsScreen,
        )
    }
    }
}

/** A message kept on screen after the host has let it go: drawn the way the host drew it. */
private class KeptNotice(override val visuals: SnackbarVisualsMMD) : SnackbarDataMMD {
    override fun performAction() {}
    override fun dismiss() {}
}
private const val DOWNLOAD_PREFS = "downloads"
private const val ASKED_FOR_NOTIFICATIONS = "asked_for_notifications"

@Composable
fun getAppBarTitle(currentDestination: NavDestination?, isEditingPlaylist: Boolean = false, isEditingCollection: Boolean = false): String {
    return when {
        currentDestination?.route == Screen.Playlists.route -> stringResource(R.string.main_title_playlists)
        currentDestination?.route == Screen.Songs.route -> stringResource(R.string.main_title_songs)
        currentDestination?.route == Screen.Albums.route -> stringResource(R.string.main_title_albums)
        currentDestination?.route == Screen.AlbumDetails.route -> stringResource(R.string.main_title_album)
        currentDestination?.route == Screen.Artists.route -> stringResource(R.string.main_title_artists)
        currentDestination?.route == Screen.ArtistDetails.route -> stringResource(R.string.main_title_artist)
        currentDestination?.route == Screen.OnlineArtistDetails.route -> stringResource(R.string.main_title_artist)
        currentDestination?.route == Screen.Search.route -> stringResource(R.string.main_title_search)
        currentDestination?.route == Screen.Radio.route -> stringResource(R.string.main_title_radio)
        currentDestination?.route == Screen.Downloads.route -> stringResource(R.string.main_title_downloads)
        currentDestination?.route == Screen.Settings.route -> stringResource(R.string.main_title_settings)
        currentDestination?.route == Screen.MusicServer.route -> stringResource(R.string.main_title_music_server)
        currentDestination?.route == Screen.Sound.route -> stringResource(R.string.main_title_sound)
        currentDestination?.route == Screen.OnlineSignIn.route -> stringResource(R.string.main_title_online_sign_in)
        currentDestination?.route == Screen.EditDetails.route -> stringResource(R.string.main_title_edit_details)
        currentDestination?.route == Screen.FileUnder.route -> stringResource(R.string.main_title_file_under)
        currentDestination?.route == Screen.Hearted.route -> stringResource(R.string.hearted_title)
        currentDestination?.route == Screen.PlaylistEdit.route -> if (isEditingPlaylist) stringResource(R.string.main_title_rename_playlist) else stringResource(R.string.main_title_new_playlist)
        currentDestination?.route == Screen.Collections.route -> stringResource(R.string.main_title_collections)
        currentDestination?.route == Screen.CollectionAlbums.route -> stringResource(R.string.collection_choose_albums)
        currentDestination?.route == Screen.CollectionEdit.route ->
            stringResource(if (isEditingCollection) R.string.main_title_rename_collection else R.string.main_title_new_collection)
        currentDestination?.route == Screen.PlaylistAddSongs.route -> stringResource(R.string.main_title_add_songs)
        currentDestination.isPlaylistDetails() -> stringResource(R.string.main_title_playlist)
        currentDestination?.route?.startsWith("playlistDetails/") == true -> stringResource(R.string.main_title_playlist)
        else -> ""
    }
}

fun formatDurationMillis(millis: Long?): String? {
    val totalMillis = millis ?: return null
    if (totalMillis <= 0) return null
    val totalSeconds = totalMillis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

/**
 * Where the folder picker should open.
 *
 * It used to open wherever the system felt like, which on this phone is internal storage
 * with the card reachable only through a burger menu the app never mentions - the single
 * thing two readers of the review thread could not find. This points it at the card when
 * there is one, and at the phone's own Music folder when there is not.
 */
private fun initialFolderPickerUri(context: Context): Uri? {
    return try {
        val storageManager = context.getSystemService(StorageManager::class.java)
        val removable = storageManager?.storageVolumes?.firstOrNull {
            it.isRemovable && !it.uuid.isNullOrBlank()
        }
        val documentId = if (removable != null) "${removable.uuid}:" else "primary:Music"
        DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            documentId,
        )
    } catch (_: Exception) {
        null
    }
}


/**
 * Whether the song with this id plays from the music server just now: a server song that has
 * not been kept on the phone. One that has been kept is a file and needs no server.
 */
private fun streamsFromServer(viewModel: CalmMusicViewModel, mediaId: String?): Boolean {
    val song = viewModel.playbackState.value.nowPlayingSong ?: return false
    return mediaId != null && song.id == mediaId && song.sourceType == "SUBSONIC"
}

/** Whether the phone has a network that reaches the internet. For [PlaybackTrouble]. */
private fun isOnline(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(android.net.ConnectivityManager::class.java) ?: return@runCatching false
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return@runCatching false
    caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
}.getOrDefault(false)

/** Opens one of Android's own settings pages; a phone without that page says nothing. */
private fun openSystemPage(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}
